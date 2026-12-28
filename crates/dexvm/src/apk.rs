//! Reading APKs: the ZIP container, binary XML, and the resource table.

use std::collections::HashMap;

pub type Res<T> = Result<T, String>;

pub fn u16_at(b: &[u8], o: usize) -> Res<u16> {
    let s = b.get(o..o.wrapping_add(2)).ok_or("truncated file")?;
    Ok(u16::from_le_bytes(s.try_into().unwrap()))
}

pub fn u32_at(b: &[u8], o: usize) -> Res<u32> {
    let s = b.get(o..o.wrapping_add(4)).ok_or("truncated file")?;
    Ok(u32::from_le_bytes(s.try_into().unwrap()))
}

const MAX_ENTRY: usize = 128 << 20;

pub struct Zip {
    data: Vec<u8>,
    /// name -> (method, compressed size, size, local header offset)
    files: HashMap<String, (u16, usize, usize, usize)>,
}

impl Zip {
    pub fn new(data: Vec<u8>) -> Res<Zip> {
        let from = data.len().saturating_sub(65557);
        let end = data[from..].windows(4).rposition(|w| w == b"PK\x05\x06").ok_or("not a ZIP file")? + from;
        let count = u16_at(&data, end + 10)? as usize;
        let mut o = u32_at(&data, end + 16)? as usize;
        let mut files = HashMap::new();
        for _ in 0..count {
            if u32_at(&data, o)? != 0x02014b50 {
                return Err("damaged ZIP directory".into());
            }
            let n = u16_at(&data, o + 28)? as usize;
            let extra = u16_at(&data, o + 30)? as usize + u16_at(&data, o + 32)? as usize;
            let name = data.get(o + 46..o + 46 + n).ok_or("truncated file")?;
            let e = (
                u16_at(&data, o + 10)?,
                u32_at(&data, o + 20)? as usize,
                u32_at(&data, o + 24)? as usize,
                u32_at(&data, o + 42)? as usize,
            );
            files.insert(String::from_utf8_lossy(name).into_owned(), e);
            o += 46 + n + extra;
        }
        Ok(Zip { data, files })
    }

    pub fn has(&self, name: &str) -> bool {
        self.files.contains_key(name)
    }

    pub fn read(&self, name: &str) -> Res<Vec<u8>> {
        let &(method, csize, size, o) = self.files.get(name).ok_or_else(|| format!("no {name} in the APK"))?;
        let start = o + 30 + u16_at(&self.data, o + 26)? as usize + u16_at(&self.data, o + 28)? as usize;
        let raw = self.data.get(start..start.wrapping_add(csize)).ok_or("truncated file")?;
        match method {
            0 => Ok(raw.to_vec()),
            8 if size <= MAX_ENTRY => {
                let out = miniz_oxide::inflate::decompress_to_vec_with_limit(raw, size);
                out.map_err(|_| format!("{name}: damaged data"))
            }
            _ => Err(format!("{name}: unsupported compression")),
        }
    }
}

fn string_pool(b: &[u8], o: usize) -> Res<Vec<String>> {
    let count = u32_at(b, o + 8)? as usize;
    let utf8 = u32_at(b, o + 16)? & 0x100 != 0;
    let data = o + u32_at(b, o + 20)? as usize;
    let mut v = Vec::new();
    for i in 0..count {
        let mut p = data + u32_at(b, o + 28 + 4 * i)? as usize;
        if utf8 {
            // Two lengths, in UTF-16 units and in bytes, each of 1 or 2 bytes.
            let mut n = 0;
            for _ in 0..2 {
                n = *b.get(p).ok_or("truncated file")? as usize;
                p += 1;
                if n & 0x80 != 0 {
                    n = (n & 0x7f) << 8 | *b.get(p).ok_or("truncated file")? as usize;
                    p += 1;
                }
            }
            v.push(String::from_utf8_lossy(b.get(p..p + n).ok_or("truncated file")?).into_owned());
        } else {
            let mut n = u16_at(b, p)? as usize;
            p += 2;
            if n & 0x8000 != 0 {
                n = (n & 0x7fff) << 16 | u16_at(b, p)? as usize;
                p += 2;
            }
            let s = b.get(p..p + 2 * n).ok_or("truncated file")?;
            let u: Vec<u16> = s.chunks_exact(2).map(|c| u16::from_le_bytes([c[0], c[1]])).collect();
            v.push(String::from_utf16_lossy(&u));
        }
    }
    Ok(v)
}

/// Typed value as both binary XML and the resource table store it.
#[derive(Clone, Debug, PartialEq)]
pub enum Value {
    Ref(u32),
    Str(String),
    /// (type byte, raw data)
    Raw(u8, u32),
}

impl Value {
    fn read(b: &[u8], o: usize, pool: &[String]) -> Res<Value> {
        let t = *b.get(o + 3).ok_or("truncated file")?;
        let d = u32_at(b, o + 4)?;
        Ok(match t {
            1 | 7 => Value::Ref(d),
            3 => Value::Str(pool.get(d as usize).cloned().unwrap_or_default()),
            t => Value::Raw(t, d),
        })
    }
}

#[derive(Debug)]
pub struct Attr {
    pub name: String,
    pub value: Value,
}

#[derive(Debug)]
pub struct Element {
    pub name: String,
    pub attrs: Vec<Attr>,
    pub children: Vec<Element>,
}

impl Element {
    pub fn attr(&self, name: &str) -> Option<&Value> {
        self.attrs.iter().find(|a| a.name == name).map(|a| &a.value)
    }
}

pub fn parse_xml(b: &[u8]) -> Res<Element> {
    if u16_at(b, 0)? != 3 {
        return Err("not a binary XML file".into());
    }
    let mut o = u16_at(b, 2)? as usize;
    let mut pool = Vec::new();
    let mut open: Vec<Element> = Vec::new();
    while o + 8 <= b.len() {
        let (typ, head, size) = (u16_at(b, o)?, u16_at(b, o + 2)? as usize, u32_at(b, o + 4)? as usize);
        if size < 8 {
            return Err("damaged XML".into());
        }
        let name = |o: usize| -> Res<String> { Ok(pool.get(u32_at(b, o)? as usize).cloned().unwrap_or_default()) };
        match typ {
            1 => pool = string_pool(b, o)?,
            0x102 => {
                let e = o + head;
                let start = e + u16_at(b, e + 8)? as usize;
                let step = u16_at(b, e + 10)? as usize;
                let mut attrs = Vec::new();
                for i in 0..u16_at(b, e + 12)? as usize {
                    let a = start + i * step;
                    attrs.push(Attr {
                        name: name(a + 4)?,
                        value: Value::read(b, a + 12, &pool)?,
                    });
                }
                open.push(Element { name: name(e + 4)?, attrs, children: vec![] });
            }
            0x103 => {
                let e = open.pop().ok_or("damaged XML")?;
                match open.last_mut() {
                    Some(p) => p.children.push(e),
                    None => return Ok(e),
                }
            }
            _ => {}
        }
        o += size;
    }
    Err("damaged XML".into())
}

/// resources.arsc: resource id -> values, one per configuration.
#[derive(Default)]
pub struct Resources {
    /// id -> [(language, value)]
    values: HashMap<u32, Vec<(String, Value)>>,
    bags: HashMap<u32, Vec<(String, Bag)>>,
}

/// A style, an array or plurals.
pub struct Bag {
    pub parent: u32,
    /// (attribute id or index, value)
    pub items: Vec<(u32, Value)>,
}

fn choose<'a, T>(v: &'a [(String, T)], lang: &str) -> Option<&'a T> {
    v.iter().find(|v| v.0 == lang).or_else(|| v.iter().find(|v| v.0.is_empty())).or(v.first()).map(|v| &v.1)
}

impl Resources {
    pub fn parse(b: &[u8]) -> Res<Resources> {
        let mut r = Resources::default();
        let mut o = u16_at(b, 2)? as usize;
        let mut pool = Vec::new();
        while o + 8 <= b.len() {
            let (typ, head, size) = (u16_at(b, o)?, u16_at(b, o + 2)? as usize, u32_at(b, o + 4)? as usize);
            if size < 8 {
                return Err("damaged resource table".into());
            }
            match typ {
                1 => pool = string_pool(b, o)?,
                0x200 => {
                    let pkg = u32_at(b, o + 8)?;
                    let types = string_pool(b, o + u32_at(b, o + 268)? as usize)?;
                    let (mut p, end) = (o + head, o + size);
                    while p + 8 <= end {
                        let n = u32_at(b, p + 4)? as usize;
                        if n < 8 {
                            return Err("damaged resource table".into());
                        }
                        // Ids are only names; their values mean nothing.
                        let typ = *b.get(p + 8).ok_or("truncated file")? as usize;
                        let ids = types.get(typ.wrapping_sub(1)).is_some_and(|t| t == "id");
                        if u16_at(b, p)? == 0x201 && !ids {
                            r.table(b, p, pkg, &pool)?;
                        }
                        p += n;
                    }
                }
                _ => {}
            }
            o += size;
        }
        Ok(r)
    }

    fn table(&mut self, b: &[u8], p: usize, pkg: u32, pool: &[String]) -> Res<()> {
        let typ = *b.get(p + 8).ok_or("truncated file")? as u32;
        let sparse = *b.get(p + 9).ok_or("truncated file")? & 1 != 0;
        let count = u32_at(b, p + 12)? as usize;
        let start = p + u32_at(b, p + 16)? as usize;
        let l = b.get(p + 28..p + 30).ok_or("truncated file")?; // config.language
        let lang = if l[0] == 0 { String::new() } else { String::from_utf8_lossy(l).into_owned() };
        let idx = p + u16_at(b, p + 2)? as usize;
        for i in 0..count {
            let v = u32_at(b, idx + 4 * i)?;
            let (entry, off) = if sparse { (v & 0xffff, (v >> 16) * 4) } else { (i as u32, v) };
            if off == u32::MAX {
                continue;
            }
            let e = start + off as usize;
            let id = pkg << 24 | typ << 16 | entry;
            let body = e + u16_at(b, e)? as usize;
            if u16_at(b, e + 2)? & 1 != 0 {
                let items = (0..u32_at(b, e + 12)? as usize)
                    .map(|i| Ok((u32_at(b, body + 12 * i)?, Value::read(b, body + 12 * i + 4, pool)?)))
                    .collect::<Res<_>>()?;
                let bag = Bag { parent: u32_at(b, e + 8)?, items };
                self.bags.entry(id).or_default().push((lang.clone(), bag));
                continue;
            }
            let val = Value::read(b, body, pool)?;
            self.values.entry(id).or_default().push((lang.clone(), val));
        }
        Ok(())
    }

    /// Follows references; prefers `lang`, then the default configuration.
    pub fn get(&self, mut id: u32, lang: &str) -> Option<&Value> {
        for _ in 0..8 {
            match choose(self.values.get(&id)?, lang)? {
                Value::Ref(n) if *n != 0 => id = *n,
                v => return Some(v),
            }
        }
        None
    }

    pub fn bag(&self, id: u32, lang: &str) -> Option<&Bag> {
        choose(self.bags.get(&id)?, lang)
    }

    /// Attributes of a style and the styles it extends, the nearest first.
    pub fn style(&self, mut id: u32, lang: &str) -> Vec<&(u32, Value)> {
        let mut out: Vec<&(u32, Value)> = Vec::new();
        for _ in 0..32 {
            let Some(b) = self.bag(id, lang) else { break };
            for i in &b.items {
                if !out.iter().any(|o| o.0 == i.0) {
                    out.push(i);
                }
            }
            id = b.parent;
        }
        out
    }

    pub fn string(&self, v: &Value, lang: &str) -> Option<String> {
        match v {
            Value::Str(s) => Some(s.clone()),
            Value::Ref(id) => match self.get(*id, lang)? {
                Value::Str(s) => Some(s.clone()),
                _ => None,
            },
            _ => None,
        }
    }
}

pub struct Manifest {
    pub package: String,
    pub label: String,
    pub activity: String,
    /// class of the Application object, if the app has its own
    pub application: Option<String>,
    /// style resource, 0 if none
    pub theme: u32,
    /// what the app asks for with uses-permission
    pub permissions: Vec<String>,
}

pub fn manifest(z: &Zip, lang: &str) -> Res<Manifest> {
    let x = parse_xml(&z.read("AndroidManifest.xml")?)?;
    let res = if z.has("resources.arsc") { Resources::parse(&z.read("resources.arsc")?)? } else { Resources::default() };
    let text = |v: Option<&Value>| v.and_then(|v| res.string(v, lang));
    let package = text(x.attr("package")).ok_or("no package name")?;
    let app = x.children.iter().find(|e| e.name == "application").ok_or("no application in the manifest")?;
    let names = |e: &Element, tag: &str, want: &str| {
        e.children.iter().any(|c| c.name == tag && text(c.attr("name")).as_deref() == Some(want))
    };
    let main = app
        .children
        .iter()
        .find(|a| {
            a.name == "activity"
                && a.children.iter().any(|f| {
                    f.name == "intent-filter"
                        && names(f, "action", "android.intent.action.MAIN")
                        && names(f, "category", "android.intent.category.LAUNCHER")
                })
        })
        .ok_or("the app has no launcher activity")?;
    let class = |n: String| match n.find('.') {
        Some(0) => format!("{package}{n}"),
        Some(_) => n,
        None => format!("{package}.{n}"),
    };
    let activity = class(text(main.attr("name")).ok_or("activity without a name")?);
    let application = text(app.attr("name")).map(class);
    let label = text(main.attr("label")).or_else(|| text(app.attr("label"))).unwrap_or_else(|| package.clone());
    let theme = match main.attr("theme").or_else(|| app.attr("theme")) {
        Some(Value::Ref(id)) => *id,
        _ => 0,
    };
    let asks = x.children.iter().filter(|e| e.name == "uses-permission");
    let permissions = asks.filter_map(|e| text(e.attr("name"))).collect();
    Ok(Manifest { permissions, package, label, activity, application, theme })
}
