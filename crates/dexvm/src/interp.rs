//! The instruction loop.

use crate::threads::{MAIN, PAUSED};
use crate::vm::{pretty, Body, ClassId, Ref, Vm, R};
use std::rc::Rc;

const NPE: &str = "Ljava/lang/NullPointerException;";
const ARITH: &str = "Ljava/lang/ArithmeticException;";
const BOUNDS: &str = "Ljava/lang/ArrayIndexOutOfBoundsException;";

impl Vm {
    /// Runs until the frame at `depth` returns.
    pub fn run(&mut self, depth: usize) -> R<u64> {
        loop {
            match self.exec(depth) {
                Ok(v) => return Ok(v),
                // A background thread leaves; anybody else has callers on the
                // stack of the operating system and waits here.
                Err(PAUSED) if depth == 0 && self.cur != MAIN => return Err(PAUSED),
                Err(PAUSED) => self.pause(),
                Err(e) => self.unwind(e, depth)?,
            }
        }
    }

    /// Finds the handler for `e` above `depth` and moves execution there.
    fn unwind(&mut self, e: Ref, depth: usize) -> R<()> {
        while self.frames.len() > depth {
            let f = self.frames.last().unwrap();
            let (code, pc, d) = (f.code.clone(), f.pc as u32, self.methods[f.method as usize].dex);
            let class = self.objs[e as usize].class;
            for t in code.tries.iter().filter(|t| pc >= t.start && pc < t.end) {
                let mut to = None;
                for &(ty, addr) in &t.catches {
                    // A catch of a class that does not exist cannot match.
                    if self.type_ref(d, ty).is_ok_and(|c| self.assignable(class, c)) {
                        to = Some(addr);
                        break;
                    }
                }
                if let Some(a) = to.or(t.catch_all) {
                    let f = self.frames.last_mut().unwrap();
                    f.pc = a as usize;
                    self.top = f.base + f.code.regs;
                    self.caught = e;
                    return Ok(());
                }
            }
            let f = self.frames.pop().unwrap();
            self.top = f.base;
        }
        Err(e)
    }

    fn array_len(&mut self, a: Ref) -> R<usize> {
        Ok(match &self.objs[a as usize].body {
            Body::Bytes(v) => v.len(),
            Body::Chars(v) => v.len(),
            Body::Shorts(v) => v.len(),
            Body::Ints(v) => v.len(),
            Body::Longs(v) => v.len(),
            Body::Refs(v) => v.len(),
            _ => return Err(self.throw(NPE, "array is null")),
        })
    }

    #[cold]
    fn bad_index(&mut self, a: Ref, i: u32) -> Ref {
        match self.array_len(a) {
            Ok(n) => self.throw(BOUNDS, &format!("length={n}; index={}", i as i32)),
            Err(e) => e,
        }
    }

    #[cold]
    fn null_field(&mut self, d: usize, i: u32) -> Ref {
        let n = self.dexes[d].dex.fields[i as usize].2;
        let n = self.dexes[d].dex.string(n);
        self.throw(NPE, &format!("field {n} of a null object"))
    }

    fn exec(&mut self, depth: usize) -> R<u64> {
        let (mut code, mut pc, mut base, mut dex);
        macro_rules! load {
            () => {{
                let f = self.frames.last().unwrap();
                code = Rc::clone(&f.code);
                pc = f.pc;
                base = f.base;
                dex = self.methods[f.method as usize].dex;
            }};
        }
        load!();
        // Result of the last call, for move-result.
        let mut result = 0u64;

        macro_rules! save { () => { self.frames.last_mut().unwrap().pc = pc }; }
        macro_rules! r { ($i:expr) => { self.stack[base + $i as usize] }; }
        macro_rules! wide { ($i:expr) => { r!($i) as u64 | (r!($i as usize + 1) as u64) << 32 }; }
        macro_rules! set_wide { ($i:expr, $v:expr) => {{
            let v: u64 = $v;
            r!($i) = v as u32;
            r!($i as usize + 1) = (v >> 32) as u32;
        }}; }
        macro_rules! ins { ($o:expr) => { code.insns[pc + $o] }; }
        // Runs something that may throw; the pc must be saved for the handler.
        macro_rules! tri { ($e:expr) => {{
            save!();
            $e?
        }}; }
        macro_rules! fail { ($c:expr, $m:expr) => {{
            save!();
            return Err(self.throw($c, $m));
        }}; }

        loop {
            let w = ins!(0);
            let hi = (w >> 8) as u32;
            let (a4, b4) = (hi & 15, hi >> 4);
            macro_rules! un { ($get:ident, $f:expr) => {{ // int-sized result
                let v = $get!(b4);
                r!(a4) = $f(v);
                pc += 1;
            }}; }
            macro_rules! un_wide { ($get:ident, $f:expr) => {{
                let v = $get!(b4);
                set_wide!(a4, $f(v));
                pc += 1;
            }}; }
            macro_rules! bin { ($f:expr) => {{
                let x = ins!(1);
                r!(hi) = $f(r!(x & 255), r!(x >> 8));
                pc += 2;
            }}; }
            macro_rules! bin_wide { ($f:expr) => {{
                let x = ins!(1);
                let v = $f(wide!(x & 255), wide!(x >> 8));
                set_wide!(hi, v);
                pc += 2;
            }}; }
            macro_rules! two { ($f:expr) => {{
                r!(a4) = $f(r!(a4), r!(b4));
                pc += 1;
            }}; }
            macro_rules! two_wide { ($f:expr) => {{
                let v = $f(wide!(a4), wide!(b4));
                set_wide!(a4, v);
                pc += 1;
            }}; }
            macro_rules! jump { ($off:expr) => {{
                let off = $off as i32;
                if off <= 0 {
                    self.fuel -= 1;
                    if self.fuel < 0 {
                        tri!(self.tick());
                    }
                }
                pc = (pc as i32 + off) as usize;
            }}; }
            macro_rules! if2 { ($op:tt) => {{
                if (r!(a4) as i32) $op (r!(b4) as i32) { jump!(ins!(1) as i16) } else { pc += 2 }
            }}; }
            macro_rules! ifz { ($op:tt) => {{
                if (r!(hi) as i32) $op 0 { jump!(ins!(1) as i16) } else { pc += 2 }
            }}; }
            macro_rules! aget { ($var:ident, $v:ident => $e:expr) => {{
                let x = ins!(1);
                let (a, i) = (r!(x & 255), r!(x >> 8));
                match &self.objs[a as usize].body {
                    Body::$var(v) if (i as usize) < v.len() => { let $v = v[i as usize]; r!(hi) = $e; }
                    _ => { save!(); return Err(self.bad_index(a, i)); }
                }
                pc += 2;
            }}; }
            macro_rules! aput { ($var:ident, $t:ty) => {{
                let x = ins!(1);
                let (a, i, v) = (r!(x & 255), r!(x >> 8), r!(hi));
                match &mut self.objs[a as usize].body {
                    Body::$var(d) if (i as usize) < d.len() => d[i as usize] = v as $t,
                    _ => { save!(); return Err(self.bad_index(a, i)); }
                }
                pc += 2;
            }}; }
            macro_rules! iget { ($v:ident => $set:expr) => {{
                let (_, slot) = tri!(self.field_ref(dex, ins!(1) as u32, false));
                match &self.objs[r!(b4) as usize].body {
                    Body::Fields(f) => { let $v = f[slot]; $set; }
                    _ => { save!(); return Err(self.null_field(dex, ins!(1) as u32)); }
                }
                pc += 2;
            }}; }
            macro_rules! iput { ($v:expr) => {{
                let (_, slot) = tri!(self.field_ref(dex, ins!(1) as u32, false));
                let v: u64 = $v;
                match &mut self.objs[r!(b4) as usize].body {
                    Body::Fields(f) => f[slot] = v,
                    _ => { save!(); return Err(self.null_field(dex, ins!(1) as u32)); }
                }
                pc += 2;
            }}; }
            macro_rules! stat { () => {{
                let (c, slot) = tri!(self.field_ref(dex, ins!(1) as u32, true));
                if !self.is_ready(c) {
                    tri!(self.init_class(c));
                }
                (c as usize, slot)
            }}; }
            macro_rules! div { ($a:expr, $b:expr, $f:ident) => {{
                let (a, b) = ($a as i32, $b as i32);
                if b == 0 { fail!(ARITH, "/ by zero") }
                a.$f(b) as u32
            }}; }
            macro_rules! ldiv { ($a:expr, $b:expr, $f:ident) => {{
                let (a, b) = ($a as i64, $b as i64);
                if b == 0 { fail!(ARITH, "/ by zero") }
                a.$f(b) as u64
            }}; }
            macro_rules! f32op { ($op:tt) => { |a: u32, b: u32| (f32::from_bits(a) $op f32::from_bits(b)).to_bits() }; }
            macro_rules! f64op { ($op:tt) => { |a: u64, b: u64| (f64::from_bits(a) $op f64::from_bits(b)).to_bits() }; }
            // `nan` is the answer when either side is not a number.
            macro_rules! cmp { ($a:expr, $b:expr, $nan:expr) => {{
                let (a, b) = ($a, $b);
                (if a > b { 1 } else if a == b { 0 } else if a < b { -1 } else { $nan }) as u32
            }}; }

            match w & 255 {
                0x00 => pc += 1,
                0x01 | 0x07 => { r!(a4) = r!(b4); pc += 1 }
                0x02 | 0x08 => { r!(hi) = r!(ins!(1)); pc += 2 }
                0x03 | 0x09 => { r!(ins!(1)) = r!(ins!(2)); pc += 3 }
                0x04 => { let v = wide!(b4); set_wide!(a4, v); pc += 1 }
                0x05 => { let v = wide!(ins!(1)); set_wide!(hi, v); pc += 2 }
                0x06 => { let v = wide!(ins!(2)); set_wide!(ins!(1), v); pc += 3 }
                0x0a | 0x0c => { r!(hi) = result as u32; pc += 1 }
                0x0b => { set_wide!(hi, result); pc += 1 }
                0x0d => { r!(hi) = self.caught; pc += 1 }
                0x0e..=0x11 => {
                    result = match w & 255 {
                        0x0e => 0,
                        0x10 => wide!(hi),
                        _ => r!(hi) as u64,
                    };
                    let f = self.frames.pop().unwrap();
                    self.top = f.base;
                    if self.frames.len() == depth {
                        return Ok(result);
                    }
                    load!();
                    pc += 3; // past the call
                }
                0x12 => { r!(a4) = ((w as i16) >> 12) as i32 as u32; pc += 1 }
                0x13 => { r!(hi) = ins!(1) as i16 as i32 as u32; pc += 2 }
                0x14 => { r!(hi) = ins!(1) as u32 | (ins!(2) as u32) << 16; pc += 3 }
                0x15 => { r!(hi) = (ins!(1) as u32) << 16; pc += 2 }
                0x16 => { set_wide!(hi, ins!(1) as i16 as i64 as u64); pc += 2 }
                0x17 => { set_wide!(hi, (ins!(1) as u32 | (ins!(2) as u32) << 16) as i32 as i64 as u64); pc += 3 }
                0x18 => {
                    let v = (0..4).fold(0u64, |v, i| v | (ins!(1 + i) as u64) << (16 * i));
                    set_wide!(hi, v);
                    pc += 5
                }
                0x19 => { set_wide!(hi, (ins!(1) as u64) << 48); pc += 2 }
                0x1a => { r!(hi) = self.dex_string(dex, ins!(1) as u32); pc += 2 }
                0x1b => { r!(hi) = self.dex_string(dex, ins!(1) as u32 | (ins!(2) as u32) << 16); pc += 3 }
                0x1c => {
                    let c = tri!(self.type_ref(dex, ins!(1) as u32));
                    r!(hi) = self.mirror(c);
                    pc += 2
                }
                op @ (0x1d | 0x1e) => {
                    let o = r!(hi);
                    if o == 0 { fail!(NPE, "synchronized on null") }
                    if op == 0x1d { tri!(self.lock(o)) } else { tri!(self.unlock(o)) }
                    pc += 1
                }
                0x1f => {
                    let o = r!(hi);
                    let c = tri!(self.type_ref(dex, ins!(1) as u32));
                    if o != 0 {
                        let from = self.objs[o as usize].class;
                        if !self.assignable(from, c) {
                            let n = |i: ClassId| pretty(&self.classes[i as usize].name);
                            let m = format!("{} cannot be cast to {}", n(from), n(c));
                            fail!("Ljava/lang/ClassCastException;", &m)
                        }
                    }
                    pc += 2
                }
                0x20 => {
                    let o = r!(b4);
                    let c = tri!(self.type_ref(dex, ins!(1) as u32));
                    r!(a4) = (o != 0 && self.assignable(self.objs[o as usize].class, c)) as u32;
                    pc += 2
                }
                0x21 => { r!(a4) = tri!(self.array_len(r!(b4))) as u32; pc += 1 }
                0x22 => {
                    let c = tri!(self.type_ref(dex, ins!(1) as u32));
                    if !self.is_ready(c) { tri!(self.init_class(c)); }
                    if self.wants_gc() { self.collect(); }
                    r!(hi) = self.new_object(c);
                    pc += 2
                }
                0x23 => {
                    let c = tri!(self.type_ref(dex, ins!(1) as u32));
                    if self.wants_gc() { self.collect(); }
                    r!(a4) = tri!(self.new_array(c, r!(b4) as i32));
                    pc += 2
                }
                0x24 | 0x25 => {
                    if self.wants_gc() { self.collect(); }
                    let c = tri!(self.type_ref(dex, ins!(1) as u32));
                    let vals: Vec<u32> = if w & 255 == 0x24 {
                        let x = ins!(2) as u32 | a4 << 16;
                        (0..b4).map(|i| r!(x >> (4 * i) & 15)).collect()
                    } else {
                        (0..hi).map(|i| r!(ins!(2) as u32 + i)).collect()
                    };
                    let a = tri!(self.new_array(c, vals.len() as i32));
                    match &mut self.objs[a as usize].body {
                        Body::Refs(v) | Body::Ints(v) => *v = vals,
                        Body::Chars(v) => *v = vals.iter().map(|v| *v as u16).collect(),
                        Body::Bytes(v) => *v = vals.iter().map(|v| *v as i8).collect(),
                        Body::Shorts(v) => *v = vals.iter().map(|v| *v as i16).collect(),
                        _ => {}
                    }
                    result = a as u64;
                    pc += 3
                }
                0x26 => {
                    let t = (pc as i32 + (ins!(1) as u32 | (ins!(2) as u32) << 16) as i32) as usize;
                    let n = (code.insns[t + 2] as u32 | (code.insns[t + 3] as u32) << 16) as usize;
                    let (a, d) = (r!(hi), &code.insns[t + 4..]);
                    let len = tri!(self.array_len(a));
                    if n > len { fail!(BOUNDS, &format!("length={len}; index={n}")) }
                    let i4 = |i: usize| d[2 * i] as u32 | (d[2 * i + 1] as u32) << 16;
                    match &mut self.objs[a as usize].body {
                        Body::Bytes(v) => (0..n).for_each(|i| v[i] = (d[i / 2] >> (8 * (i % 2))) as i8),
                        Body::Chars(v) => v[..n].copy_from_slice(&d[..n]),
                        Body::Shorts(v) => (0..n).for_each(|i| v[i] = d[i] as i16),
                        Body::Ints(v) => (0..n).for_each(|i| v[i] = i4(i)),
                        Body::Longs(v) => (0..n).for_each(|i| v[i] = i4(2 * i) as u64 | (i4(2 * i + 1) as u64) << 32),
                        _ => {}
                    }
                    pc += 3
                }
                0x27 => {
                    let e = r!(hi);
                    if e == 0 { fail!(NPE, "throw null") }
                    save!();
                    return Err(e);
                }
                0x28 => jump!(hi as u8 as i8),
                0x29 => jump!(ins!(1) as i16),
                0x2a => jump!(ins!(1) as u32 | (ins!(2) as u32) << 16),
                0x2b | 0x2c => {
                    let t = (pc as i32 + (ins!(1) as u32 | (ins!(2) as u32) << 16) as i32) as usize;
                    let v = r!(hi) as i32;
                    let n = code.insns[t + 1] as usize;
                    let i4 = |o: usize| (code.insns[t + o] as u32 | (code.insns[t + o + 1] as u32) << 16) as i32;
                    let hit = if w & 255 == 0x2b {
                        let i = v.wrapping_sub(i4(2)) as u32 as usize;
                        (i < n).then(|| i4(4 + 2 * i))
                    } else {
                        (0..n).find(|k| i4(2 + 2 * k) == v).map(|k| i4(2 + 2 * n + 2 * k))
                    };
                    match hit {
                        Some(o) => jump!(o),
                        None => pc += 3,
                    }
                }
                0x2d..=0x31 => {
                    let x = ins!(1);
                    let (a, b) = (x & 255, x >> 8);
                    r!(hi) = match w & 255 {
                        0x2d => cmp!(f32::from_bits(r!(a)), f32::from_bits(r!(b)), -1),
                        0x2e => cmp!(f32::from_bits(r!(a)), f32::from_bits(r!(b)), 1),
                        0x2f => cmp!(f64::from_bits(wide!(a)), f64::from_bits(wide!(b)), -1),
                        0x30 => cmp!(f64::from_bits(wide!(a)), f64::from_bits(wide!(b)), 1),
                        _ => cmp!(wide!(a) as i64, wide!(b) as i64, 0),
                    };
                    pc += 2
                }
                0x32 => if2!(==),
                0x33 => if2!(!=),
                0x34 => if2!(<),
                0x35 => if2!(>=),
                0x36 => if2!(>),
                0x37 => if2!(<=),
                0x38 => ifz!(==),
                0x39 => ifz!(!=),
                0x3a => ifz!(<),
                0x3b => ifz!(>=),
                0x3c => ifz!(>),
                0x3d => ifz!(<=),

                0x44 => aget!(Ints, v => v),
                0x45 => {
                    let x = ins!(1);
                    let (a, i) = (r!(x & 255), r!(x >> 8));
                    match &self.objs[a as usize].body {
                        Body::Longs(v) if (i as usize) < v.len() => { let v = v[i as usize]; set_wide!(hi, v) }
                        _ => { save!(); return Err(self.bad_index(a, i)); }
                    }
                    pc += 2
                }
                0x46 => aget!(Refs, v => v),
                0x47 | 0x48 => aget!(Bytes, v => v as i32 as u32),
                0x49 => aget!(Chars, v => v as u32),
                0x4a => aget!(Shorts, v => v as i32 as u32),
                0x4b => aput!(Ints, u32),
                0x4c => {
                    let x = ins!(1);
                    let (a, i, v) = (r!(x & 255), r!(x >> 8), wide!(hi));
                    match &mut self.objs[a as usize].body {
                        Body::Longs(d) if (i as usize) < d.len() => d[i as usize] = v,
                        _ => { save!(); return Err(self.bad_index(a, i)); }
                    }
                    pc += 2
                }
                0x4d => {
                    let (a, v) = (r!(ins!(1) & 255), r!(hi));
                    if v != 0 {
                        let (arr, val) = (self.objs[a as usize].class, self.objs[v as usize].class);
                        let elem = self.classes[arr as usize].elem;
                        if a != 0 && elem.is_some_and(|e| e != val && !self.assignable(val, e)) {
                            let n = pretty(&self.classes[val as usize].name.clone());
                            fail!("Ljava/lang/ArrayStoreException;", &n);
                        }
                    }
                    aput!(Refs, u32)
                }
                0x4e | 0x4f => aput!(Bytes, i8),
                0x50 => aput!(Chars, u16),
                0x51 => aput!(Shorts, i16),

                0x53 => iget!(v => set_wide!(a4, v)),
                0x52..=0x58 => iget!(v => r!(a4) = v as u32),
                0x5a => iput!(wide!(a4)),
                0x59..=0x5f => iput!(r!(a4) as u64),
                0x61 => { let (c, s) = stat!(); set_wide!(hi, self.classes[c].static_vals[s]); pc += 2 }
                0x60..=0x66 => { let (c, s) = stat!(); r!(hi) = self.classes[c].static_vals[s] as u32; pc += 2 }
                0x68 => { let (c, s) = stat!(); self.classes[c].static_vals[s] = wide!(hi); pc += 2 }
                0x67..=0x6d => { let (c, s) = stat!(); self.classes[c].static_vals[s] = r!(hi) as u64; pc += 2 }

                op @ (0x6e..=0x72 | 0x74..=0x78) => {
                    self.fuel -= 1;
                    if self.fuel < 0 { tri!(self.tick()) }
                    if self.wants_gc() { self.collect(); }
                    let idx = ins!(1) as u32;
                    let t = tri!(self.method_ref(dex, idx));
                    // Copy the arguments above the current frame.
                    let top = self.top;
                    let first;
                    if op < 0x74 {
                        let x = ins!(2) as u32 | a4 << 16;
                        first = r!(x & 15);
                        for i in 0..b4 {
                            self.stack[top + i as usize] = r!(x >> (4 * i) & 15);
                        }
                    } else {
                        let from = base + ins!(2) as usize;
                        first = self.stack[from];
                        self.stack.copy_within(from..from + hi as usize, top);
                    }
                    let kind = if op < 0x74 { op - 0x6e } else { op - 0x74 };
                    if kind != 3 && first == 0 {
                        let n = self.methods[t.method as usize].name.clone();
                        fail!(NPE, &format!("calling {n} on null"))
                    }
                    let m = match kind {
                        0 | 4 => {
                            let class = self.objs[first as usize].class;
                            if t.slot != u32::MAX && kind == 0 {
                                self.classes[class as usize].vtable[t.slot as usize]
                            } else {
                                let k = ((dex as u32) << 24 | idx, class);
                                match self.icache.get(&k) {
                                    Some(&m) => m,
                                    None => {
                                        let me = &self.methods[t.method as usize];
                                        let m = self.dispatch(class, &me.name, &me.sig).unwrap_or(t.method);
                                        self.icache.insert(k, m);
                                        m
                                    }
                                }
                            }
                        }
                        1 => {
                            // Relative to the class the code was written in.
                            let me = self.methods[self.frames.last().unwrap().method as usize].class;
                            let sup = self.classes[me as usize].superclass;
                            match (sup, t.slot) {
                                (Some(s), i) if (i as usize) < self.classes[s as usize].vtable.len() => {
                                    self.classes[s as usize].vtable[i as usize]
                                }
                                _ => t.method,
                            }
                        }
                        3 => {
                            let c = self.methods[t.method as usize].class;
                            if !self.is_ready(c) {
                                // The initialiser must not overwrite our arguments.
                                self.top = top + self.methods[t.method as usize].ins;
                                let r = self.init_class(c);
                                self.top = top;
                                tri!(r);
                            }
                            t.method
                        }
                        _ => t.method,
                    };
                    save!();
                    match self.enter(m)? {
                        Some(v) => {
                            result = v;
                            pc += 3;
                        }
                        // The caller's pc stays on the call while it runs, so
                        // exception handlers and stack traces see the right place.
                        None => load!(),
                    }
                }

                0x7b => un!(r, |v: u32| (v as i32).wrapping_neg() as u32),
                0x7c => un!(r, |v: u32| !v),
                0x7d => un_wide!(wide, |v: u64| (v as i64).wrapping_neg() as u64),
                0x7e => un_wide!(wide, |v: u64| !v),
                0x7f => un!(r, |v: u32| v ^ 1 << 31),
                0x80 => un_wide!(wide, |v: u64| v ^ 1 << 63),
                0x81 => un_wide!(r, |v: u32| v as i32 as i64 as u64),
                0x82 => un!(r, |v: u32| (v as i32 as f32).to_bits()),
                0x83 => un_wide!(r, |v: u32| (v as i32 as f64).to_bits()),
                0x84 => un!(wide, |v: u64| v as u32),
                0x85 => un!(wide, |v: u64| (v as i64 as f32).to_bits()),
                0x86 => un_wide!(wide, |v: u64| (v as i64 as f64).to_bits()),
                0x87 => un!(r, |v: u32| f32::from_bits(v) as i32 as u32),
                0x88 => un_wide!(r, |v: u32| f32::from_bits(v) as i64 as u64),
                0x89 => un_wide!(r, |v: u32| (f32::from_bits(v) as f64).to_bits()),
                0x8a => un!(wide, |v: u64| f64::from_bits(v) as i32 as u32),
                0x8b => un_wide!(wide, |v: u64| f64::from_bits(v) as i64 as u64),
                0x8c => un!(wide, |v: u64| (f64::from_bits(v) as f32).to_bits()),
                0x8d => un!(r, |v: u32| v as i8 as i32 as u32),
                0x8e => un!(r, |v: u32| v as u16 as u32),
                0x8f => un!(r, |v: u32| v as i16 as i32 as u32),

                0x90 => bin!(u32::wrapping_add),
                0x91 => bin!(u32::wrapping_sub),
                0x92 => bin!(u32::wrapping_mul),
                0x93 => { let x = ins!(1); r!(hi) = div!(r!(x & 255), r!(x >> 8), wrapping_div); pc += 2 }
                0x94 => { let x = ins!(1); r!(hi) = div!(r!(x & 255), r!(x >> 8), wrapping_rem); pc += 2 }
                0x95 => bin!(|a, b| a & b),
                0x96 => bin!(|a, b| a | b),
                0x97 => bin!(|a, b| a ^ b),
                0x98 => bin!(|a: u32, b| a.wrapping_shl(b)),
                0x99 => bin!(|a: u32, b| (a as i32).wrapping_shr(b) as u32),
                0x9a => bin!(|a: u32, b| a.wrapping_shr(b)),
                0x9b => bin_wide!(u64::wrapping_add),
                0x9c => bin_wide!(u64::wrapping_sub),
                0x9d => bin_wide!(u64::wrapping_mul),
                0x9e => { let x = ins!(1); let v = ldiv!(wide!(x & 255), wide!(x >> 8), wrapping_div); set_wide!(hi, v); pc += 2 }
                0x9f => { let x = ins!(1); let v = ldiv!(wide!(x & 255), wide!(x >> 8), wrapping_rem); set_wide!(hi, v); pc += 2 }
                0xa0 => bin_wide!(|a, b| a & b),
                0xa1 => bin_wide!(|a, b| a | b),
                0xa2 => bin_wide!(|a, b| a ^ b),
                0xa3..=0xa5 => {
                    // The shift distance is an int register, not a pair.
                    let x = ins!(1);
                    let (a, s) = (wide!(x & 255), r!(x >> 8));
                    set_wide!(hi, shift(w & 255, 0xa3, a, s));
                    pc += 2
                }
                0xa6 => bin!(f32op!(+)),
                0xa7 => bin!(f32op!(-)),
                0xa8 => bin!(f32op!(*)),
                0xa9 => bin!(f32op!(/)),
                0xaa => bin!(f32op!(%)),
                0xab => bin_wide!(f64op!(+)),
                0xac => bin_wide!(f64op!(-)),
                0xad => bin_wide!(f64op!(*)),
                0xae => bin_wide!(f64op!(/)),
                0xaf => bin_wide!(f64op!(%)),

                0xb0 => two!(u32::wrapping_add),
                0xb1 => two!(u32::wrapping_sub),
                0xb2 => two!(u32::wrapping_mul),
                0xb3 => { r!(a4) = div!(r!(a4), r!(b4), wrapping_div); pc += 1 }
                0xb4 => { r!(a4) = div!(r!(a4), r!(b4), wrapping_rem); pc += 1 }
                0xb5 => two!(|a, b| a & b),
                0xb6 => two!(|a, b| a | b),
                0xb7 => two!(|a, b| a ^ b),
                0xb8 => two!(|a: u32, b| a.wrapping_shl(b)),
                0xb9 => two!(|a: u32, b| (a as i32).wrapping_shr(b) as u32),
                0xba => two!(|a: u32, b| a.wrapping_shr(b)),
                0xbb => two_wide!(u64::wrapping_add),
                0xbc => two_wide!(u64::wrapping_sub),
                0xbd => two_wide!(u64::wrapping_mul),
                0xbe => { let v = ldiv!(wide!(a4), wide!(b4), wrapping_div); set_wide!(a4, v); pc += 1 }
                0xbf => { let v = ldiv!(wide!(a4), wide!(b4), wrapping_rem); set_wide!(a4, v); pc += 1 }
                0xc0 => two_wide!(|a, b| a & b),
                0xc1 => two_wide!(|a, b| a | b),
                0xc2 => two_wide!(|a, b| a ^ b),
                0xc3..=0xc5 => {
                    let (a, s) = (wide!(a4), r!(b4));
                    set_wide!(a4, shift(w & 255, 0xc3, a, s));
                    pc += 1
                }
                0xc6 => two!(f32op!(+)),
                0xc7 => two!(f32op!(-)),
                0xc8 => two!(f32op!(*)),
                0xc9 => two!(f32op!(/)),
                0xca => two!(f32op!(%)),
                0xcb => two_wide!(f64op!(+)),
                0xcc => two_wide!(f64op!(-)),
                0xcd => two_wide!(f64op!(*)),
                0xce => two_wide!(f64op!(/)),
                0xcf => two_wide!(f64op!(%)),

                op @ 0xd0..=0xe2 => {
                    // Literal operand: 16 bits (d0-d7) or 8 bits (d8-e2).
                    let (dst, a, b, op) = if op < 0xd8 {
                        (a4, r!(b4), ins!(1) as i16 as i32 as u32, op - 0xd0)
                    } else {
                        let x = ins!(1);
                        (hi, r!(x & 255), (x >> 8) as u8 as i8 as i32 as u32, op - 0xd8)
                    };
                    r!(dst) = match op {
                        0 => a.wrapping_add(b),
                        1 => b.wrapping_sub(a),
                        2 => a.wrapping_mul(b),
                        3 => div!(a, b, wrapping_div),
                        4 => div!(a, b, wrapping_rem),
                        5 => a & b,
                        6 => a | b,
                        7 => a ^ b,
                        8 => a.wrapping_shl(b),
                        9 => (a as i32).wrapping_shr(b) as u32,
                        _ => a.wrapping_shr(b),
                    };
                    pc += 2
                }
                op => fail!("Ljava/lang/VerifyError;", &format!("unsupported instruction {op:#04x}")),
            }
        }
    }
}

fn shift(op: u16, first: u16, a: u64, s: u32) -> u64 {
    match op - first {
        0 => a.wrapping_shl(s),
        1 => (a as i64).wrapping_shr(s) as u64,
        _ => a.wrapping_shr(s),
    }
}
