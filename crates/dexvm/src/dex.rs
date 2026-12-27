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

/// Modified UTF-8: each UTF-16 unit is encoded on its own, NUL as two bytes.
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
                let h = p.u8()?;
                let (kind, arg) = (h & 0x1f, (h >> 5) as usize);
                if kind >= 0x1e {
                    c.init.push(Init::Bits(if kind == 0x1f { arg as u64 } else { 0 }));
                    continue;
                }
                if kind >= 0x1c {
                    return Err("unsupported static initialiser".into());
                }
                let mut v = 0u64;
                for i in 0..=arg {
                    v |= (p.u8()? as u64) << (8 * i);
                }
                let bits = 8 * (arg + 1);
                let signed = if bits < 64 { ((v << (64 - bits)) as i64 >> (64 - bits)) as u64 } else { v };
                c.init.push(match kind {
                    0x00 | 0x02 | 0x04 => Init::Bits(signed as u32 as u64),
                    0x06 => Init::Bits(signed),
                    0x03 => Init::Bits(v),
                    // Floats are stored with their zero low bytes cut off.
                    0x10 => Init::Bits(v << (32 - bits.min(32))),
                    0x11 => Init::Bits(v << (64 - bits)),
                    0x17 => Init::Str(v as u32),
                    0x18 => Init::Type(v as u32),
                    _ => return Err("unsupported static initialiser".into()),
                });
            }
        }
        Ok(c)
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
