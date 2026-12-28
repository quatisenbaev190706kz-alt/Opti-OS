//! DEX file format.

use crate::apk::{u16_at, u32_at, Res};
use std::collections::HashMap;
use std::rc::Rc;

pub struct Dex {
    data: Vec<u8>,
    /// string index -> offset of its text; decoded when it is needed
    strings: Vec<u32>,
    /// type index -> descriptor
    pub types: Vec<Rc<str>>,
    /// proto index -> "(II)V"
    pub protos: Vec<Rc<str>>,
    /// (class type, field type, name)
    pub fields: Vec<(u16, u16, u32)>,
    /// (class type, proto, name)
    pub methods: Vec<(u16, u16, u32)>,
    /// class descriptor -> offset of its class_def
    pub classes: HashMap<Rc<str>, usize>,
}

pub struct Try {
    pub start: u32,
    pub end: u32,
    /// (exception type index, handler address)
    pub catches: Vec<(u32, u32)>,
    pub catch_all: Option<u32>,
}

pub struct Code {
    pub regs: usize,
    pub ins: usize,
    pub insns: Vec<u16>,
    pub tries: Vec<Try>,
}

pub struct RawMethod {
    pub idx: u32,
    pub flags: u32,
    pub code: Option<Code>,
}

/// Initial value of a static field.
#[derive(Clone, Copy)]
pub enum Init {
    Bits(u64),
    Str(u32),
    Type(u32),
}

/// A value in an annotation or the initial one of a static field.
pub enum Value {
    /// the letter of its type and its bits
    Bits(char, u64),
    Str(u32),
    Type(u32),
    /// index of the field with the constant
    Enum(u32),
    Method(u32),
    Array(Vec<Value>),
    Note(Note),
    Null,
}

/// An annotation.
pub struct Note {
    /// 0 for the build only, 1 to be seen by the app, 2 for the VM
    pub visibility: u8,
    pub ty: u32,
    /// (string index of the name, value)
    pub values: Vec<(u32, Value)>,
}

/// What an annotation is on.
#[derive(Clone, Copy)]
pub enum On {
    Class,
    Field(u32),
    Method(u32),
}

pub struct RawClass {
    pub flags: u32,
    pub superclass: Option<u32>,
    pub interfaces: Vec<u32>,
    pub static_fields: Vec<(u32, u32)>,
    pub instance_fields: Vec<(u32, u32)>,
    pub direct: Vec<RawMethod>,
    pub virt: Vec<RawMethod>,
    pub init: Vec<Init>,
}

struct Cur<'a> {
    b: &'a [u8],
    o: usize,
}

impl Cur<'_> {
    fn u8(&mut self) -> Res<u8> {
        let v = *self.b.get(self.o).ok_or("truncated file")?;
        self.o += 1;
        Ok(v)
    }
    fn uleb(&mut self) -> Res<u32> {
        let mut v = 0u32;
        for i in 0..5 {
            let b = self.u8()?;
            v |= ((b & 0x7f) as u32) << (7 * i);
            if b & 0x80 == 0 {
                return Ok(v);
            }
        }
        Err("bad number".into())
    }
    fn sleb(&mut self) -> Res<i32> {
        let (mut v, mut s) = (0i32, 0);
        loop {
            let b = self.u8()?;
            v |= ((b & 0x7f) as i32) << s;
            s += 7;
            if b & 0x80 == 0 || s >= 35 {
                return Ok(if s < 32 && b & 0x40 != 0 { v | -1 << s } else { v });
            }
        }
    }
}

/// Decodes Java's variant of UTF-8 up to the terminating zero.
fn mutf8(b: &[u8]) -> Rc<[u16]> {
    let mut v = Vec::new();
    let mut i = 0;
    let at = |i: usize| b.get(i).copied().unwrap_or(0) as u16;
    while i < b.len() && b[i] != 0 {
        let c = at(i);
        if c < 0x80 {
            v.push(c);
            i += 1;
        } else if c < 0xe0 {
            v.push((c & 0x1f) << 6 | at(i + 1) & 0x3f);
            i += 2;
        } else {
            v.push((c & 0x0f) << 12 | (at(i + 1) & 0x3f) << 6 | at(i + 2) & 0x3f);
            i += 3;
        }
    }
    v.into()
}

impl Dex {
    pub fn string_count(&self) -> usize {
        self.strings.len()
    }

    pub fn utf16(&self, i: u32) -> Rc<[u16]> {
        mutf8(self.data.get(self.strings[i as usize] as usize..).unwrap_or_default())
    }

    pub fn parse(data: Vec<u8>) -> Res<Dex> {
        let b = &data[..];
        if !b.starts_with(b"dex\n") {
            return Err("not a DEX file".into());
        }
        let table = |o: usize| -> Res<(usize, usize)> { Ok((u32_at(b, o)? as usize, u32_at(b, o + 4)? as usize)) };
        let (n, o) = table(0x38)?;
        let mut strings = Vec::with_capacity(n.min(b.len()));
        for i in 0..n {
            let mut c = Cur { b, o: u32_at(b, o + 4 * i)? as usize };
            c.uleb()?;
            strings.push(c.o as u32);
        }
        let text = |i: u32| -> Res<String> {
            let o = *strings.get(i as usize).ok_or("bad string index")? as usize;
            Ok(String::from_utf16_lossy(&mutf8(b.get(o..).ok_or("truncated file")?)))
        };
        let (n, o) = table(0x40)?;
        let types: Vec<Rc<str>> = (0..n).map(|i| Ok(text(u32_at(b, o + 4 * i)?)?.into())).collect::<Res<_>>()?;
        let ty = |i: usize| -> Res<&Rc<str>> { types.get(i).ok_or_else(|| "bad type index".into()) };
        let (n, o) = table(0x48)?;
        let mut protos: Vec<Rc<str>> = Vec::new();
        for i in 0..n {
            let ret = u32_at(b, o + 12 * i + 4)? as usize;
            let params = u32_at(b, o + 12 * i + 8)? as usize;
            let mut s = String::from("(");
            if params != 0 {
                for k in 0..u32_at(b, params)? as usize {
                    s += ty(u16_at(b, params + 4 + 2 * k)? as usize)?;
                }
            }
            s = s + ")" + ty(ret)?;
            protos.push(s.into());
        }
        let refs = |at: usize| -> Res<Vec<(u16, u16, u32)>> {
            let (n, o) = table(at)?;
            (0..n).map(|i| Ok((u16_at(b, o + 8 * i)?, u16_at(b, o + 8 * i + 2)?, u32_at(b, o + 8 * i + 4)?))).collect()
        };
        let (fields, methods) = (refs(0x50)?, refs(0x58)?);
        let (n, o) = table(0x60)?;
        let mut classes = HashMap::new();
        for i in 0..n {
            classes.insert(ty(u32_at(b, o + 32 * i)? as usize)?.clone(), o + 32 * i);
        }
        Ok(Dex { strings, types, protos, fields, methods, classes, data })
    }

    pub fn string(&self, i: u32) -> String {
        String::from_utf16_lossy(&self.utf16(i))
    }

    pub fn class(&self, def: usize) -> Res<RawClass> {
        let b = &self.data[..];
        let sup = u32_at(b, def + 8)?;
        let mut interfaces = Vec::new();
        let list = u32_at(b, def + 12)? as usize;
        if list != 0 {
            for i in 0..u32_at(b, list)? as usize {
                interfaces.push(u16_at(b, list + 4 + 2 * i)? as u32);
            }
        }
        let mut c = RawClass {
            flags: u32_at(b, def + 4)?,
            superclass: (sup != u32::MAX).then_some(sup),
            interfaces,
            static_fields: vec![],
            instance_fields: vec![],
            direct: vec![],
            virt: vec![],
            init: vec![],
        };
        let data = u32_at(b, def + 24)? as usize;
        if data != 0 {
            let mut p = Cur { b, o: data };
            let n = [p.uleb()?, p.uleb()?, p.uleb()?, p.uleb()?];
            for (k, count) in n.into_iter().enumerate() {
                let mut idx = 0u32;
                for _ in 0..count {
                    idx = idx.wrapping_add(p.uleb()?);
                    let flags = p.uleb()?;
                    match k {
                        0 => c.static_fields.push((idx, flags)),
                        1 => c.instance_fields.push((idx, flags)),
                        _ => {
                            let off = p.uleb()? as usize;
                            let code = if off != 0 { Some(self.code(off)?) } else { None };
                            let m = RawMethod { idx, flags, code };
                            if k == 2 { &mut c.direct } else { &mut c.virt }.push(m);
                        }
                    }
                }
            }
        }
        let vals = u32_at(b, def + 28)? as usize;
        if vals != 0 {
            let mut p = Cur { b, o: vals };
            for _ in 0..p.uleb()? {
                c.init.push(match self.value(&mut p, 0)? {
                    Value::Bits(_, v) => Init::Bits(v),
                    Value::Str(i) => Init::Str(i),
                    Value::Type(i) => Init::Type(i),
                    Value::Null => Init::Bits(0),
                    _ => return Err("unsupported static initialiser".into()),
                });
            }
        }
        Ok(c)
    }

    fn value(&self, p: &mut Cur, depth: usize) -> Res<Value> {
        let h = p.u8()?;
        let (kind, arg) = (h & 0x1f, (h >> 5) as usize);
        match kind {
            _ if depth > 20 => return Err("annotations nested too deeply".into()),
            0x1f => return Ok(Value::Bits('Z', arg as u64)),
            0x1e => return Ok(Value::Null),
            0x1d => return Ok(Value::Note(self.note(p, 1, depth)?)),
            0x1c => {
                let mut v = Vec::new();
                for _ in 0..p.uleb()? {
                    v.push(self.value(p, depth + 1)?);
                }
                return Ok(Value::Array(v));
            }
            _ => {}
        }
        let mut v = 0u64;
        for i in 0..=arg {
            v |= (p.u8()? as u64) << (8 * i);
        }
        let bits = 8 * (arg + 1);
        let signed = if bits < 64 { ((v << (64 - bits)) as i64 >> (64 - bits)) as u64 } else { v };
        Ok(match kind {
            0x00 => Value::Bits('B', signed as u32 as u64),
            0x02 => Value::Bits('S', signed as u32 as u64),
            0x04 => Value::Bits('I', signed as u32 as u64),
            0x06 => Value::Bits('J', signed),
            0x03 => Value::Bits('C', v),
            // Floats are stored with their zero low bytes cut off.
            0x10 => Value::Bits('F', v << (32 - bits.min(32))),
            0x11 => Value::Bits('D', v << (64 - bits)),
            0x17 => Value::Str(v as u32),
            0x18 => Value::Type(v as u32),
            0x1a => Value::Method(v as u32),
            0x1b => Value::Enum(v as u32),
            _ => return Err("unsupported value".into()),
        })
    }

    fn note(&self, p: &mut Cur, visibility: u8, depth: usize) -> Res<Note> {
        let ty = p.uleb()?;
        let mut values = Vec::new();
        for _ in 0..p.uleb()? {
            let name = p.uleb()?;
            values.push((name, self.value(p, depth + 1)?));
        }
        Ok(Note { visibility, ty, values })
    }

    fn notes_at(&self, set: usize) -> Res<Vec<Note>> {
        let b = &self.data[..];
        let n = if set == 0 { 0 } else { u32_at(b, set)? as usize };
        (0..n)
            .map(|i| {
                let mut p = Cur { b, o: u32_at(b, set + 4 + 4 * i)? as usize };
                let v = p.u8()?;
                self.note(&mut p, v, 0)
            })
            .collect()
    }

    /// The annotations on a class or a member of it.
    pub fn notes(&self, def: usize, on: On) -> Res<Vec<Note>> {
        let b = &self.data[..];
        let dir = u32_at(b, def + 20)? as usize;
        if dir == 0 {
            return Ok(vec![]);
        }
        let (fields, methods) = (u32_at(b, dir + 4)? as usize, u32_at(b, dir + 8)? as usize);
        let (from, n, want) = match on {
            On::Class => return self.notes_at(u32_at(b, dir)? as usize),
            On::Field(i) => (dir + 16, fields, i),
            On::Method(i) => (dir + 16 + 8 * fields, methods, i),
        };
        for at in (0..n).map(|i| from + 8 * i) {
            if u32_at(b, at)? == want {
                return self.notes_at(u32_at(b, at + 4)? as usize);
            }
        }
        Ok(vec![])
    }

    /// Those on each parameter of a method; empty if there are none at all.
    pub fn parameter_notes(&self, def: usize, method: u32) -> Res<Vec<Vec<Note>>> {
        let b = &self.data[..];
        let dir = u32_at(b, def + 20)? as usize;
        if dir == 0 {
            return Ok(vec![]);
        }
        let skip = u32_at(b, dir + 4)? as usize + u32_at(b, dir + 8)? as usize;
        for at in (0..u32_at(b, dir + 12)? as usize).map(|i| dir + 16 + 8 * (skip + i)) {
            if u32_at(b, at)? == method {
                let list = u32_at(b, at + 4)? as usize;
                return (0..u32_at(b, list)? as usize).map(|i| self.notes_at(u32_at(b, list + 4 + 4 * i)? as usize)).collect();
            }
        }
        Ok(vec![])
    }

    fn code(&self, o: usize) -> Res<Code> {
        let b = &self.data[..];
        let tries_n = u16_at(b, o + 6)? as usize;
        let n = u32_at(b, o + 12)? as usize;
        let raw = b.get(o + 16..o + 16 + 2 * n).ok_or("truncated file")?;
        let insns = raw.chunks_exact(2).map(|c| u16::from_le_bytes([c[0], c[1]])).collect();
        let mut tries = Vec::new();
        let t0 = o + 16 + 2 * n + if tries_n > 0 && n % 2 == 1 { 2 } else { 0 };
        let handlers = t0 + 8 * tries_n;
        for i in 0..tries_n {
            let t = t0 + 8 * i;
            let start = u32_at(b, t)?;
            let mut p = Cur { b, o: handlers + u16_at(b, t + 6)? as usize };
            let k = p.sleb()?;
            let mut catches = Vec::new();
            for _ in 0..k.unsigned_abs() {
                catches.push((p.uleb()?, p.uleb()?));
            }
            let catch_all = if k <= 0 { Some(p.uleb()?) } else { None };
            tries.push(Try { start, end: start + u16_at(b, t + 4)? as u32, catches, catch_all });
        }
        Ok(Code { regs: u16_at(b, o)? as usize, ins: u16_at(b, o + 2)? as usize, insns, tries })
    }
}
