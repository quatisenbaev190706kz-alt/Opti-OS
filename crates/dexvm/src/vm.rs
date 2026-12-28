//! Classes, heap, garbage collector and calls. The instruction loop is in
//! `interp`, native methods in `native`.

use crate::apk::Res;
use crate::dex::{Code, Dex, Init};
use crate::native::{self, NativeFn};
use crate::threads::{Monitor, Thread, Wait, PAUSED};
use std::collections::{HashMap, HashSet};
use std::rc::Rc;

/// Heap reference; 0 is null.
pub type Ref = u32;
/// What a native method returns to have `Vm::tail` called instead of it.
pub const TAIL: Ref = u32::MAX - 1;
/// `Err` carries the thrown exception object.
pub type R<T> = Result<T, Ref>;
pub type ClassId = u32;
pub type MethodId = u32;

/// public or protected
const ACC_VISIBLE: u32 = 0x5;
pub const ACC_STATIC: u32 = 0x8;
pub const ACC_NATIVE: u32 = 0x100;
pub const ACC_INTERFACE: u32 = 0x200;
pub const ACC_ABSTRACT: u32 = 0x400;

pub enum Body {
    Free,
    Fields(Box<[u64]>),
    Str(Rc<[u16]>),
    Builder(Vec<u16>),
    /// boolean[] and byte[]
    Bytes(Vec<i8>),
    Chars(Vec<u16>),
    Shorts(Vec<i16>),
    /// int[] and float[]
    Ints(Vec<u32>),
    /// long[] and double[]
    Longs(Vec<u64>),
    Refs(Vec<Ref>),
    Class(ClassId),
}

impl Body {
    fn bytes(&self) -> usize {
        match self {
            Body::Free | Body::Class(_) => 0,
            Body::Fields(v) => v.len() * 8,
            Body::Str(v) => v.len() * 2,
            Body::Builder(v) | Body::Chars(v) => v.capacity() * 2,
            Body::Bytes(v) => v.len(),
            Body::Shorts(v) => v.len() * 2,
            Body::Ints(v) | Body::Refs(v) => v.len() * 4,
            Body::Longs(v) => v.len() * 8,
        }
    }
}

pub struct Obj {
    pub class: ClassId,
    mark: bool,
    pub body: Body,
}

#[derive(Clone)]
pub struct Field {
    pub name: Rc<str>,
    pub ty: Rc<str>,
    pub slot: usize,
    pub class: ClassId,
    pub flags: u32,
    /// its number in the DEX file
    pub idx: u32,
}

#[derive(Clone, Copy, PartialEq)]
enum State {
    Linked,
    /// by this thread
    Running(usize),
    Ready,
}

pub struct Class {
    pub name: Rc<str>,
    pub superclass: Option<ClassId>,
    /// every class and interface this one can be cast to
    pub supers: HashSet<ClassId>,
    pub interfaces: Vec<ClassId>,
    pub flags: u32,
    /// the DEX file it is from and where in it
    pub def: Option<(usize, usize)>,
    pub elem: Option<ClassId>,
    pub instance: Vec<Field>,
    pub statics: Vec<Field>,
    pub static_vals: Vec<u64>,
    ref_slots: Vec<usize>,
    pub methods: HashMap<(Rc<str>, Rc<str>), MethodId>,
    pub vtable: Vec<MethodId>,
    pub vindex: HashMap<(Rc<str>, Rc<str>), u32>,
    state: State,
    /// a WeakReference: its first field does not keep the object
    weak: bool,
    /// the java.lang.Class object
    pub mirror: Ref,
}

pub struct Method {
    pub class: ClassId,
    pub name: Rc<str>,
    pub sig: Rc<str>,
    pub flags: u32,
    /// argument registers, `this` included
    pub ins: usize,
    pub code: Option<Rc<Code>>,
    pub native: Option<NativeFn>,
    pub dex: usize,
    /// its number in the DEX file; for a method of a proxy the one it stands for
    pub idx: u32,
}

#[derive(Clone, Copy)]
pub struct Target {
    pub method: MethodId,
    /// index into vtables; MAX for direct, static and interface methods
    pub slot: u32,
}

pub struct Loaded {
    pub dex: Dex,
    pub types: Vec<Option<ClassId>>,
    pub methods: Vec<Option<Target>>,
    pub fields: Vec<Option<(ClassId, usize)>>,
    pub strings: Vec<Ref>,
}

pub struct Frame {
    pub method: MethodId,
    pub code: Rc<Code>,
    pub pc: usize,
    pub base: usize,
}

pub struct Vm {
    pub dexes: Vec<Loaded>,
    pub classes: Vec<Class>,
    by_name: HashMap<Rc<str>, ClassId>,
    pub methods: Vec<Method>,
    pub objs: Vec<Obj>,
    free: Vec<Ref>,
    pub stack: Vec<u32>,
    pub top: usize,
    pub frames: Vec<Frame>,
    pub threads: Vec<Thread>,
    /// the thread whose stack and frames these are
    pub cur: usize,
    pub monitors: Vec<Monitor>,
    pub waits_begun: u64,
    /// loops and calls until the next `tick`
    pub fuel: i32,
    pub slice_end: u64,
    /// more than 0: do not let others run just because time is up
    pub hold: u32,
    /// extra roots held by native code
    pub roots: Vec<Ref>,
    pub interned: HashMap<Rc<[u16]>, Ref>,
    pub icache: HashMap<(u32, ClassId), MethodId>,
    pub allocated: usize,
    threshold: usize,
    pub collections: usize,
    natives: HashMap<&'static str, NativeFn>,
    pub host: native::Host,
    /// weak references whose object is gone, until their queue hears of it
    pub cleared: Vec<Ref>,
    /// the native method that runs, and what is to run after it
    pub native: MethodId,
    pub tail: MethodId,
    /// for move-exception
    pub caught: Ref,
    string_class: ClassId,
    builder_class: ClassId,
    class_class: ClassId,
}

const STACK: usize = 1 << 18;
const MAX_FRAMES: usize = 2000;
const FIRST_GC: usize = 4 << 20;
/// An app may hold this much before OutOfMemoryError.
const MAX_HEAP: usize = 256 << 20;

/// Registers taken by the parameters of "(IJLjava/lang/String;)V".
pub fn arg_words(sig: &str) -> usize {
    let mut n = 0;
    let mut c = sig[1..].chars();
    while let Some(ch) = c.next() {
        match ch {
            ')' => break,
            'J' | 'D' => n += 2,
            'L' => {
                n += 1;
                for x in c.by_ref() {
                    if x == ';' {
                        break;
                    }
                }
            }
            '[' => {
                n += 1;
                let mut x = c.next();
                while x == Some('[') {
                    x = c.next();
                }
                if x == Some('L') {
                    for x in c.by_ref() {
                        if x == ';' {
                            break;
                        }
                    }
                }
            }
            _ => n += 1,
        }
    }
    n
}

/// "Lcom/foo/Bar;" -> "com.foo.Bar"
pub fn pretty(desc: &str) -> String {
    match desc.strip_prefix('L').and_then(|d| d.strip_suffix(';')) {
        Some(d) => d.replace('/', "."),
        None => desc.replace('/', "."),
    }
}

impl Vm {
    pub fn new(dexes: Vec<Dex>) -> Vm {
        let dexes = dexes
            .into_iter()
            .map(|dex| Loaded {
                types: vec![None; dex.types.len()],
                methods: vec![None; dex.methods.len()],
                fields: vec![None; dex.fields.len()],
                strings: vec![0; dex.string_count()],
                dex,
            })
            .collect();
        let mut vm = Vm {
            dexes,
            classes: vec![],
            by_name: HashMap::new(),
            methods: vec![],
            objs: vec![Obj { class: 0, mark: false, body: Body::Free }],
            free: vec![],
            stack: vec![0; STACK],
            top: 0,
            frames: vec![],
            threads: vec![Thread::new(0, 0)],
            cur: 0,
            monitors: vec![],
            waits_begun: 0,
            fuel: 0,
            slice_end: 0,
            hold: 0,
            roots: vec![],
            interned: HashMap::new(),
            icache: HashMap::new(),
            allocated: 0,
            threshold: FIRST_GC,
            collections: 0,
            natives: native::table(),
            host: native::Host::default(),
            cleared: vec![],
            native: 0,
            tail: 0,
            caught: 0,
            string_class: u32::MAX,
            builder_class: u32::MAX,
            class_class: u32::MAX,
        };
        let core = |vm: &mut Vm, n: &str| vm.class(n).unwrap_or_else(|_| panic!("framework lacks {n}"));
        vm.string_class = core(&mut vm, "Ljava/lang/String;");
        vm.builder_class = core(&mut vm, "Ljava/lang/StringBuilder;");
        vm.class_class = core(&mut vm, "Ljava/lang/Class;");
        vm
    }

    // --- classes ---

    pub fn class(&mut self, desc: &str) -> R<ClassId> {
        if let Some(&c) = self.by_name.get(desc) {
            return Ok(c);
        }
        if let Some(e) = desc.strip_prefix('[') {
            let elem = self.class(e)?;
            let object = self.class("Ljava/lang/Object;")?;
            let id = self.add_class(desc.into(), Some(object), vec![]);
            self.classes[id as usize].elem = Some(elem);
            return Ok(id);
        }
        if desc.len() == 1 {
            return Ok(self.add_class(desc.into(), None, vec![]));
        }
        // The framework comes first, as on Android: an app cannot replace
        // system classes.
        for d in 0..self.dexes.len() {
            if let Some(&def) = self.dexes[d].dex.classes.get(desc) {
                return self.link(d, def, desc);
            }
        }
        Err(self.throw("Ljava/lang/NoClassDefFoundError;", &pretty(desc)))
    }

    pub fn add_class(&mut self, name: Rc<str>, superclass: Option<ClassId>, interfaces: Vec<ClassId>) -> ClassId {
        let id = self.classes.len() as ClassId;
        let mut supers = HashSet::from([id]);
        for s in superclass.iter().chain(&interfaces) {
            supers.extend(&self.classes[*s as usize].supers);
        }
        let sup = superclass.map(|s| &self.classes[s as usize]);
        let c = Class {
            name: name.clone(),
            superclass,
            supers,
            interfaces,
            flags: 0x11,
            def: None,
            elem: None,
            instance: sup.map_or(vec![], |s| s.instance.clone()),
            statics: vec![],
            static_vals: vec![],
            ref_slots: sup.map_or(vec![], |s| s.ref_slots.clone()),
            methods: HashMap::new(),
            vtable: sup.map_or(vec![], |s| s.vtable.clone()),
            vindex: sup.map_or(HashMap::new(), |s| s.vindex.clone()),
            state: State::Ready,
            weak: sup.is_some_and(|s| s.weak),
            mirror: 0,
        };
        self.classes.push(c);
        self.by_name.insert(name, id);
        id
    }

    fn link(&mut self, d: usize, def: usize, desc: &str) -> R<ClassId> {
        let raw = match self.dexes[d].dex.class(def) {
            Ok(r) => r,
            Err(e) => return Err(self.throw("Ljava/lang/ClassFormatError;", &e)),
        };
        let ty = |vm: &Vm, i: u32| vm.dexes[d].dex.types[i as usize].clone();
        let sup = match raw.superclass {
            Some(s) => {
                let n = ty(self, s);
                Some(self.class(&n)?)
            }
            None => None,
        };
        let mut ifs = Vec::new();
        for i in &raw.interfaces {
            let n = ty(self, *i);
            ifs.push(self.class(&n)?);
        }
        let id = self.add_class(desc.into(), sup, ifs.clone());
        self.classes[id as usize].flags = raw.flags;
        self.classes[id as usize].weak |= matches!(desc, "Ljava/lang/ref/WeakReference;" | "Ljava/lang/ref/PhantomReference;");
        self.classes[id as usize].def = Some((d, def));
        let field = |vm: &Vm, idx: u32, flags: u32, slot: usize| {
            let (_, t, n) = vm.dexes[d].dex.fields[idx as usize];
            Field { name: vm.dexes[d].dex.string(n).into(), ty: ty(vm, t as u32), slot, class: id, flags, idx }
        };
        for (i, flags) in &raw.instance_fields {
            let f = field(self, *i, *flags, self.classes[id as usize].instance.len());
            let c = &mut self.classes[id as usize];
            if f.ty.starts_with(['L', '[']) {
                c.ref_slots.push(f.slot);
            }
            c.instance.push(f);
        }
        for (slot, (i, flags)) in raw.static_fields.iter().enumerate() {
            let f = field(self, *i, *flags, slot);
            let v = match raw.init.get(slot) {
                Some(Init::Bits(b)) => *b,
                Some(Init::Str(s)) => self.dex_string(d, *s) as u64,
                Some(Init::Type(t)) => {
                    let n = ty(self, *t);
                    let c = self.class(&n)?;
                    self.mirror(c) as u64
                }
                None => 0,
            };
            let c = &mut self.classes[id as usize];
            c.statics.push(f);
            c.static_vals.push(v);
        }
        let virt = raw.direct.len();
        for (i, m) in raw.direct.into_iter().chain(raw.virt).enumerate() {
            let (_, p, n) = self.dexes[d].dex.methods[m.idx as usize];
            let name: Rc<str> = self.dexes[d].dex.string(n).into();
            let sig = self.dexes[d].dex.protos[p as usize].clone();
            // Only the framework has native methods. Constructors cannot be
            // declared native, so the table wins over their (empty) code.
            let native = if d == 0 { self.natives.get(format!("{desc}{name}{sig}").as_str()).copied() } else { None };
            let mid = self.methods.len() as MethodId;
            self.methods.push(Method {
                class: id,
                ins: arg_words(&sig) + (m.flags & ACC_STATIC == 0) as usize,
                name: name.clone(),
                sig: sig.clone(),
                flags: m.flags,
                code: m.code.filter(|_| native.is_none()).map(Rc::new),
                native,
                dex: d,
                idx: m.idx,
            });
            let key = (name, sig);
            self.classes[id as usize].methods.insert(key.clone(), mid);
            if i >= virt && raw.flags & ACC_INTERFACE == 0 {
                if self.hidden(id, &key) {
                    self.classes[id as usize].vindex.remove(&key);
                }
                Self::put_virtual(&mut self.classes[id as usize], key, mid);
            }
        }
        // Default methods of interfaces, unless a class provides its own.
        let mut todo = ifs;
        while let Some(i) = todo.pop() {
            let ic = &self.classes[i as usize];
            todo.extend(&ic.interfaces);
            let defaults: Vec<_> = ic
                .methods
                .iter()
                .filter(|(_, m)| {
                    let m = &self.methods[**m as usize];
                    m.code.is_some() && m.flags & ACC_STATIC == 0
                })
                .map(|(k, m)| (k.clone(), *m))
                .collect();
            for (k, m) in defaults {
                let c = &mut self.classes[id as usize];
                if raw.flags & ACC_INTERFACE == 0 && !c.vindex.contains_key(&k) {
                    Self::put_virtual(c, k, m);
                }
            }
        }
        self.classes[id as usize].state = State::Linked;
        Ok(id)
    }

    /// A package-private method of another package has this name: the new
    /// method is unrelated to it and gets a slot of its own.
    fn hidden(&self, c: ClassId, key: &(Rc<str>, Rc<str>)) -> bool {
        let c = &self.classes[c as usize];
        let Some(&i) = c.vindex.get(key) else { return false };
        let old = &self.methods[c.vtable[i as usize] as usize];
        let package = |n: &str| n[..n.rfind('/').unwrap_or(0)].to_string();
        old.flags & ACC_VISIBLE == 0 && package(&self.classes[old.class as usize].name) != package(&c.name)
    }

    pub fn put_virtual(c: &mut Class, key: (Rc<str>, Rc<str>), m: MethodId) {
        match c.vindex.get(&key) {
            Some(&i) => c.vtable[i as usize] = m,
            None => {
                c.vindex.insert(key, c.vtable.len() as u32);
                c.vtable.push(m);
            }
        }
    }

    /// Runs the static initialiser if it has not run yet.
    pub fn init_class(&mut self, id: ClassId) -> R<()> {
        match self.classes[id as usize].state {
            State::Linked => {}
            State::Running(t) if t != self.cur => return self.wait_for(Wait::Class(id)),
            _ => return Ok(()),
        }
        self.classes[id as usize].state = State::Running(self.cur);
        if let Some(s) = self.classes[id as usize].superclass {
            self.init_class(s)?;
        }
        if let Some(&m) = self.classes[id as usize].methods.get(&("<clinit>".into(), "()V".into())) {
            // Nobody should see the class half ready.
            self.hold += 1;
            let r = self.call(m, &[]);
            self.hold -= 1;
            if r.is_err() {
                self.classes[id as usize].state = State::Ready;
            }
            r?;
        }
        self.classes[id as usize].state = State::Ready;
        Ok(())
    }

    pub fn initialising(&self, id: ClassId) -> bool {
        matches!(self.classes[id as usize].state, State::Running(_))
    }

    #[inline(always)]
    pub fn is_ready(&self, id: ClassId) -> bool {
        self.classes[id as usize].state == State::Ready
    }

    pub fn assignable(&self, from: ClassId, to: ClassId) -> bool {
        let f = &self.classes[from as usize];
        if f.supers.contains(&to) {
            return true;
        }
        match (f.elem, self.classes[to as usize].elem) {
            // Arrays of objects are covariant; primitive arrays are not.
            (Some(a), Some(b)) => self.classes[a as usize].name.len() > 1 && self.assignable(a, b),
            (Some(_), None) => matches!(&*self.classes[to as usize].name, "Ljava/lang/Cloneable;"),
            _ => false,
        }
    }

    /// Method by name in the class itself or its ancestors.
    pub fn find(&self, class: ClassId, name: &str, sig: &str) -> Option<MethodId> {
        let key = (Rc::from(name), Rc::from(sig));
        let mut c = Some(class);
        while let Some(i) = c {
            let k = &self.classes[i as usize];
            if let Some(&m) = k.methods.get(&key) {
                return Some(m);
            }
            c = k.superclass;
        }
        self.classes[class as usize].supers.iter().find_map(|i| self.classes[*i as usize].methods.get(&key).copied())
    }

    /// What a call of (name, sig) on an object of `class` runs.
    pub fn dispatch(&self, class: ClassId, name: &str, sig: &str) -> Option<MethodId> {
        let c = &self.classes[class as usize];
        c.vindex.get(&(Rc::from(name), Rc::from(sig))).map(|i| c.vtable[*i as usize])
    }

    // --- per-DEX references, resolved once ---

    pub fn type_ref(&mut self, d: usize, i: u32) -> R<ClassId> {
        if let Some(c) = self.dexes[d].types[i as usize] {
            return Ok(c);
        }
        let n = self.dexes[d].dex.types[i as usize].clone();
        let c = self.class(&n)?;
        self.dexes[d].types[i as usize] = Some(c);
        Ok(c)
    }

    pub fn method_ref(&mut self, d: usize, i: u32) -> R<Target> {
        if let Some(t) = self.dexes[d].methods[i as usize] {
            return Ok(t);
        }
        let (c, p, n) = self.dexes[d].dex.methods[i as usize];
        let class = self.type_ref(d, c as u32)?;
        let name = self.dexes[d].dex.string(n);
        let sig = self.dexes[d].dex.protos[p as usize].clone();
        let Some(method) = self.find(class, &name, &sig) else {
            let who = pretty(&self.classes[class as usize].name.clone());
            return Err(self.throw("Ljava/lang/NoSuchMethodError;", &format!("{who}.{name}{sig}")));
        };
        let slot = self.classes[class as usize].vindex.get(&(name.into(), sig)).copied().unwrap_or(u32::MAX);
        let t = Target { method, slot };
        self.dexes[d].methods[i as usize] = Some(t);
        Ok(t)
    }

    pub fn field_ref(&mut self, d: usize, i: u32, is_static: bool) -> R<(ClassId, usize)> {
        if let Some(f) = self.dexes[d].fields[i as usize] {
            return Ok(f);
        }
        let (c, _, n) = self.dexes[d].dex.fields[i as usize];
        let class = self.type_ref(d, c as u32)?;
        let name = self.dexes[d].dex.string(n);
        let found = if is_static {
            let mut chain = vec![class];
            let mut k = 0;
            let mut hit = None;
            while k < chain.len() && hit.is_none() {
                let c = &self.classes[chain[k] as usize];
                hit = c.statics.iter().find(|f| *f.name == *name).map(|f| (f.class, f.slot));
                chain.extend(c.interfaces.iter().chain(&c.superclass));
                k += 1;
            }
            hit
        } else {
            // The last match is the most derived one when names repeat.
            self.classes[class as usize].instance.iter().rfind(|f| *f.name == *name).map(|f| (f.class, f.slot))
        };
        let Some(f) = found else {
            let who = pretty(&self.classes[class as usize].name.clone());
            return Err(self.throw("Ljava/lang/NoSuchFieldError;", &format!("{who}.{name}")));
        };
        self.dexes[d].fields[i as usize] = Some(f);
        Ok(f)
    }

    pub fn dex_string(&mut self, d: usize, i: u32) -> Ref {
        let r = self.dexes[d].strings[i as usize];
        if r != 0 {
            return r;
        }
        let s = self.dexes[d].dex.utf16(i);
        let r = self.intern(s);
        self.dexes[d].strings[i as usize] = r;
        r
    }

    // --- heap ---

    pub fn alloc(&mut self, class: ClassId, body: Body) -> Ref {
        self.allocated += body.bytes() + 48;
        let o = Obj { class, mark: false, body };
        match self.free.pop() {
            Some(r) => {
                self.objs[r as usize] = o;
                r
            }
            None => {
                self.objs.push(o);
                self.objs.len() as u32 - 1
            }
        }
    }

    pub fn new_object(&mut self, class: ClassId) -> Ref {
        let body = if class == self.string_class {
            Body::Str(Rc::from([]))
        } else if class == self.builder_class {
            Body::Builder(Vec::new())
        } else {
            Body::Fields(vec![0; self.classes[class as usize].instance.len()].into())
        };
        self.alloc(class, body)
    }

    pub fn new_array(&mut self, class: ClassId, n: i32) -> R<Ref> {
        if n < 0 {
            return Err(self.throw("Ljava/lang/NegativeArraySizeException;", &n.to_string()));
        }
        let n = n as usize;
        if self.allocated + n * 8 > MAX_HEAP {
            self.collect();
            if self.allocated + n * 8 > MAX_HEAP {
                return Err(self.throw("Ljava/lang/OutOfMemoryError;", &format!("array of {n}")));
            }
        }
        let body = match &self.classes[class as usize].name.as_bytes()[1] {
            b'Z' | b'B' => Body::Bytes(vec![0; n]),
            b'C' => Body::Chars(vec![0; n]),
            b'S' => Body::Shorts(vec![0; n]),
            b'I' | b'F' => Body::Ints(vec![0; n]),
            b'J' | b'D' => Body::Longs(vec![0; n]),
            _ => Body::Refs(vec![0; n]),
        };
        Ok(self.alloc(class, body))
    }

    pub fn string16(&mut self, s: Rc<[u16]>) -> Ref {
        self.alloc(self.string_class, Body::Str(s))
    }

    pub fn string(&mut self, s: &str) -> Ref {
        self.string16(s.encode_utf16().collect::<Vec<_>>().into())
    }

    pub fn intern(&mut self, s: Rc<[u16]>) -> Ref {
        if let Some(&r) = self.interned.get(&s) {
            return r;
        }
        let r = self.string16(s.clone());
        self.interned.insert(s, r);
        r
    }

    pub fn units(&mut self, r: Ref) -> R<Rc<[u16]>> {
        match &self.objs[r as usize].body {
            Body::Str(s) => Ok(s.clone()),
            _ => Err(self.throw("Ljava/lang/NullPointerException;", "string is null")),
        }
    }

    pub fn text(&mut self, r: Ref) -> R<String> {
        Ok(String::from_utf16_lossy(&*self.units(r)?))
    }

    pub fn mirror(&mut self, c: ClassId) -> Ref {
        if self.classes[c as usize].mirror == 0 {
            let r = self.alloc(self.class_class, Body::Class(c));
            self.classes[c as usize].mirror = r;
        }
        self.classes[c as usize].mirror
    }

    /// Field of the topmost class that has one of this name.
    pub fn get_field(&self, o: Ref, name: &str) -> u64 {
        let obj = &self.objs[o as usize];
        let f = self.classes[obj.class as usize].instance.iter().find(|f| *f.name == *name);
        match (&obj.body, f) {
            (Body::Fields(v), Some(f)) => v[f.slot],
            _ => 0,
        }
    }

    pub fn set_field(&mut self, o: Ref, name: &str, v: u64) {
        let class = self.objs[o as usize].class as usize;
        let slot = self.classes[class].instance.iter().find(|f| *f.name == *name).map(|f| f.slot);
        if let (Body::Fields(b), Some(s)) = (&mut self.objs[o as usize].body, slot) {
            b[s] = v;
        }
    }

    pub fn wants_gc(&self) -> bool {
        self.allocated > self.threshold
    }

    /// Mark and sweep. Object fields are typed, so marking them is exact;
    /// registers are not, so any register that looks like a reference counts.
    /// Only called where every live reference is in a register or a root.
    pub fn collect(&mut self) {
        let mut todo: Vec<Ref> = self.stack[..self.top].to_vec();
        self.thread_roots(&mut todo);
        todo.extend(&self.roots);
        todo.extend(self.interned.values());
        for c in &self.classes {
            todo.push(c.mirror);
            for (f, v) in c.statics.iter().zip(&c.static_vals) {
                if f.ty.starts_with(['L', '[']) {
                    todo.push(*v as Ref);
                }
            }
        }
        todo.extend(&self.cleared);
        let mut weak = Vec::new();
        while let Some(r) = todo.pop() {
            let Some(o) = self.objs.get_mut(r as usize) else { continue };
            if r == 0 || o.mark || matches!(o.body, Body::Free) {
                continue;
            }
            o.mark = true;
            match &o.body {
                Body::Refs(v) => todo.extend(v),
                Body::Fields(v) => {
                    let c = &self.classes[o.class as usize];
                    if c.weak {
                        weak.push(r);
                    }
                    todo.extend(c.ref_slots.iter().skip(c.weak as usize).map(|s| v[*s] as Ref));
                }
                _ => {}
            }
        }
        for r in weak {
            let Body::Fields(v) = &self.objs[r as usize].body else { continue };
            let to = v[0] as usize;
            if to != 0 && !self.objs[to].mark {
                let Body::Fields(v) = &mut self.objs[r as usize].body else { continue };
                v[0] = 0;
                self.cleared.push(r);
            }
        }
        let objs = &self.objs;
        self.host.net.retain(|r| objs[r as usize].mark);
        self.host.inflaters.retain(|r, _| objs[*r as usize].mark);
        self.host.images.bitmaps.retain(|r, _| objs[*r as usize].mark);
        self.host.files.retain(|r, _| objs[*r as usize].mark);
        self.free.clear();
        self.allocated = self.host.images.bitmaps.values().map(|b| b.px.len() * 4).sum();
        for (i, o) in self.objs.iter_mut().enumerate().skip(1).rev() {
            if std::mem::take(&mut o.mark) {
                self.allocated += o.body.bytes() + 48;
            } else {
                o.body = Body::Free;
                self.free.push(i as Ref);
            }
        }
        self.threshold = (self.allocated * 2).max(FIRST_GC);
        self.collections += 1;
    }

    // --- exceptions ---

    /// Creates an exception of the given class, ready to be returned as `Err`.
    pub fn throw(&mut self, class: &str, msg: &str) -> Ref {
        let c = match self.class(class) {
            Ok(c) => c,
            Err(e) => return e,
        };
        let e = self.new_object(c);
        self.roots.push(e);
        if !msg.is_empty() {
            let m = self.string(msg);
            self.set_field(e, "message", m as u64);
        }
        let t = self.trace();
        let t = self.string(&t);
        self.set_field(e, "trace", t as u64);
        self.roots.pop();
        e
    }

    pub fn trace(&self) -> String {
        let mut s = String::new();
        for f in self.frames.iter().rev().take(24) {
            let m = &self.methods[f.method as usize];
            let c = pretty(&self.classes[m.class as usize].name);
            s += &format!("\tat {c}.{} (+{:#x})\n", m.name, f.pc);
        }
        s
    }

    /// "Class: message" plus the stack, following causes.
    pub fn describe(&mut self, mut e: Ref) -> String {
        let mut s = String::new();
        for _ in 0..5 {
            s += &pretty(&self.classes[self.objs[e as usize].class as usize].name.clone());
            let m = self.get_field(e, "message") as Ref;
            if m != 0 {
                s += &format!(": {}", self.text(m).unwrap_or_default());
            }
            s.push('\n');
            let t = self.get_field(e, "trace") as Ref;
            if t != 0 {
                s += &self.text(t).unwrap_or_default();
            }
            let c = self.get_field(e, "cause") as Ref;
            if c == 0 || c == e {
                break;
            }
            s += "Caused by: ";
            e = c;
        }
        s
    }

    // --- calls ---

    /// Pushes a frame for `m` whose arguments are already at `self.top`, or
    /// runs it on the spot if it is native. Returns the result in that case.
    pub fn enter(&mut self, m: MethodId) -> R<Option<u64>> {
        let me = &self.methods[m as usize];
        let args = self.top;
        if let Some(code) = me.code.clone() {
            if self.frames.len() >= MAX_FRAMES || args + code.regs + 512 > self.stack.len() {
                return Err(self.throw("Ljava/lang/StackOverflowError;", ""));
            }
            // Parameters live in the last registers of the frame.
            let shift = code.regs - code.ins;
            if shift > 0 {
                self.stack.copy_within(args..args + code.ins, args + shift);
                self.stack[args..args + shift].fill(0);
            }
            self.top = args + code.regs;
            self.frames.push(Frame { method: m, code, pc: 0, base: args });
            return Ok(None);
        }
        let Some(f) = me.native else {
            let who = format!("{}.{}{}", pretty(&self.classes[me.class as usize].name), me.name, me.sig);
            let kind = if me.flags & ACC_NATIVE != 0 {
                "Ljava/lang/UnsatisfiedLinkError;"
            } else {
                "Ljava/lang/AbstractMethodError;"
            };
            return Err(self.throw(kind, &who));
        };
        self.top = args + me.ins;
        self.native = m;
        let r = f(self, args);
        self.top = args;
        // It has put other arguments there, for a method to run in its place.
        if r == Err(TAIL) {
            return self.enter(self.tail);
        }
        r.map(Some)
    }

    /// Calls a method from native code and waits for its result.
    pub fn call(&mut self, m: MethodId, args: &[u32]) -> R<u64> {
        let (top, depth) = (self.top, self.frames.len());
        let r = loop {
            self.stack[top..top + args.len()].copy_from_slice(args);
            match self.enter(m) {
                Ok(Some(v)) => break Ok(v),
                Ok(None) => break self.run(depth),
                Err(PAUSED) => self.pause(),
                Err(e) => break Err(e),
            }
        };
        self.top = top;
        self.frames.truncate(depth);
        r
    }

    pub fn call_virtual(&mut self, o: Ref, name: &str, sig: &str, args: &[u32]) -> R<u64> {
        if o == 0 {
            return Err(self.throw("Ljava/lang/NullPointerException;", &format!("calling {name} on null")));
        }
        let class = self.objs[o as usize].class;
        let Some(m) = self.dispatch(class, name, sig) else {
            return Err(self.throw("Ljava/lang/NoSuchMethodError;", name));
        };
        let mut a = vec![o];
        a.extend(args);
        self.call(m, &a)
    }

    pub fn call_static(&mut self, class: &str, name: &str, sig: &str, args: &[u32]) -> R<u64> {
        let c = self.class(class)?;
        self.init_class(c)?;
        let Some(m) = self.find(c, name, sig) else {
            return Err(self.throw("Ljava/lang/NoSuchMethodError;", &format!("{}.{name}{sig}", pretty(class))));
        };
        self.call(m, args)
    }
}

pub fn load(framework: Vec<u8>, app: Vec<Vec<u8>>) -> Res<Vm> {
    let mut d = vec![Dex::parse(framework)?];
    for a in app {
        d.push(Dex::parse(a)?);
    }
    Ok(Vm::new(d))
}

#[cfg(test)]
mod tests {
    use super::*;
    #[test]
    fn argument_words() {
        assert_eq!(arg_words("()V"), 0);
        assert_eq!(arg_words("(IJ)V"), 3);
        assert_eq!(arg_words("([[JLjava/lang/String;D[Ljava/lang/Object;Z)I"), 6);
    }
}
