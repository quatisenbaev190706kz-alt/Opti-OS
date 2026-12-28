//! resources.arsc: the values an app has for each resource id, which of them
//! suits the screen, and what styles and themes come out as.

use crate::apk::{spans, string_pool, Spans, u16_at, u32_at, Res, Value, Zip};
use crate::stock;
use std::collections::HashMap;
use std::rc::Rc;

/// The API level this system claims to have.
pub const SDK: u16 = 23;

/// What resources are chosen for. Sizes in dp.
#[derive(Clone, Debug, PartialEq)]
pub struct Screen {
    pub lang: String,
    pub dark: bool,
    /// dots per inch
    pub dpi: u16,
    pub w: u16,
    pub h: u16,
}

impl Default for Screen {
    fn default() -> Self {
        Screen { lang: "ru".into(), dark: false, dpi: 320, w: 360, h: 776 }
    }
}

/// The qualifiers of a resource directory; zero where it has none.
#[derive(Clone, Copy, Debug, Default, PartialEq)]
struct Config {
    lang: [u8; 2],
    region: [u8; 2],
    land: u8,
    dpi: u16,
    sdk: u16,
    /// the size class: 1 small to 4 extra large
    size: u8,
    night: u8,
    sw: u16,
    w: u16,
    h: u16,
}

const ANY_DPI: u16 = 0xfffe;

impl Config {
    /// None for a screen that this is never going to be: a watch, a TV, a
    /// language the system does not speak.
    fn read(b: &[u8], o: usize) -> Res<Option<Config>> {
        let size = u32_at(b, o)? as usize;
        let c = b.get(o..o + size).ok_or("truncated file")?;
        let b1 = |i: usize| c.get(i).copied().unwrap_or(0);
        let b2 = |i: usize| b1(i) as u16 | (b1(i + 1) as u16) << 8;
        let v = Config {
            lang: [b1(8), b1(9)],
            region: [b1(10), b1(11)],
            land: b1(12),
            dpi: b2(14),
            sdk: b2(24),
            size: b1(28) & 15,
            night: b1(29) >> 4 & 3,
            sw: b2(30),
            w: b2(32),
            h: b2(34),
        };
        let speaks = matches!(&v.lang, [0, 0] | b"ru" | b"en");
        let foreign = b2(4) != 0 || b2(6) != 0 || b1(28) >> 6 == 2 || b1(29) & 15 > 1 || b1(16) > 1;
        Ok((speaks && !foreign && v.sdk <= SDK).then_some(v))
    }

    fn fits(&self, s: &Screen) -> bool {
        (self.lang == [0, 0] || self.lang == *s.lang.as_bytes())
            && self.land != 2 - (s.w > s.h) as u8
            && self.size <= 2
            && (self.night == 0 || (self.night == 2) == s.dark)
            && self.sw <= s.w.min(s.h)
            && self.w <= s.w
            && self.h <= s.h
    }

    /// Of two that fit, the greater is the better one; the order of the
    /// qualifiers is the one Android documents.
    fn rank(&self, s: &Screen) -> impl Ord {
        let density = match self.dpi {
            ANY_DPI => (3, 0),
            // Larger pictures shrink well, smaller ones do not grow well.
            d if d == 0 || d == 0xffff => (0, 160 - s.dpi as i32),
            d if d >= s.dpi => (2, -(d as i32)),
            d => (0, d as i32 - s.dpi as i32),
        };
        // English as spoken in no particular country before the others.
        let home = self.region == [0, 0] || self.region == *b"RU" || self.region == *b"US";
        (self.lang != [0, 0], home, self.sw, self.w, self.h, self.size, self.land, self.night, density, self.sdk)
    }
}

/// A style, an array or plurals.
pub struct Bag {
    pub parent: u32,
    /// (attribute id or index, value)
    pub items: Vec<(u32, Value)>,
}

pub type Style = HashMap<u32, Value>;

#[derive(Default)]
pub struct Resources {
    values: HashMap<u32, Vec<(Config, Value)>>,
    bags: HashMap<u32, Vec<(Config, Bag)>>,
    /// package and type -> type name; id -> entry name
    types: HashMap<u32, String>,
    names: HashMap<u32, Rc<str>>,
    pub package: String,
    /// parts of the strings that look different
    pub spans: Spans,
}

fn choose<'a, T>(v: &'a [(Config, T)], s: &Screen) -> Option<&'a (Config, T)> {
    v.iter().filter(|v| v.0.fits(s)).max_by_key(|v| v.0.rank(s)).or(v.first())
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
                1 => {
                    pool = string_pool(b, o)?;
                    r.spans = spans(b, o, &pool)?;
                }
                0x200 => {
                    let pkg = u32_at(b, o + 8)?;
                    let name: Vec<u16> = (0..128).map(|i| u16_at(b, o + 12 + 2 * i)).collect::<Res<_>>()?;
                    r.package = String::from_utf16_lossy(name.split(|c| *c == 0).next().unwrap());
                    let types = string_pool(b, o + u32_at(b, o + 268)? as usize)?;
                    let keys: Vec<Rc<str>> = string_pool(b, o + u32_at(b, o + 276)? as usize)?.into_iter().map(Rc::from).collect();
                    let (mut p, end) = (o + head, o + size);
                    while p + 8 <= end {
                        let n = u32_at(b, p + 4)? as usize;
                        if n < 8 {
                            return Err("damaged resource table".into());
                        }
                        if u16_at(b, p)? == 0x201 {
                            let typ = *b.get(p + 8).ok_or("truncated file")? as usize;
                            let name = types.get(typ.wrapping_sub(1)).cloned().unwrap_or_default();
                            r.types.insert(pkg << 8 | typ as u32, name);
                            r.table(b, p, pkg, &pool, &keys)?;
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

    fn table(&mut self, b: &[u8], p: usize, pkg: u32, pool: &[String], keys: &[Rc<str>]) -> Res<()> {
        let typ = *b.get(p + 8).ok_or("truncated file")? as u32;
        let flags = *b.get(p + 9).ok_or("truncated file")?;
        let count = u32_at(b, p + 12)? as usize;
        let start = p + u32_at(b, p + 16)? as usize;
        let Some(config) = Config::read(b, p + 20)? else { return Ok(()) };
        let idx = p + u16_at(b, p + 2)? as usize;
        for i in 0..count {
            let (entry, off) = if flags & 1 != 0 {
                let v = u32_at(b, idx + 4 * i)?;
                (v & 0xffff, (v >> 16) * 4)
            } else if flags & 2 != 0 {
                let v = u16_at(b, idx + 2 * i)? as u32;
                (i as u32, if v == 0xffff { u32::MAX } else { v * 4 })
            } else {
                (i as u32, u32_at(b, idx + 4 * i)?)
            };
            if off == u32::MAX {
                continue;
            }
            let e = start + off as usize;
            let id = pkg << 24 | typ << 16 | entry;
            let flags = u16_at(b, e + 2)?;
            // A compact entry has the value where others have the key.
            let compact = flags & 8 != 0;
            let key = if compact { u16_at(b, e)? as u32 } else { u32_at(b, e + 4)? };
            if let Some(k) = keys.get(key as usize) {
                self.names.entry(id).or_insert_with(|| k.clone());
            }
            if compact {
                let v = Value::typed((flags >> 8) as u8, u32_at(b, e + 4)?, pool);
                self.values.entry(id).or_default().push((config, v));
                continue;
            }
            let body = e + u16_at(b, e)? as usize;
            if flags & 1 != 0 {
                let items = (0..u32_at(b, e + 12)? as usize)
                    .map(|i| Ok((u32_at(b, body + 12 * i)?, Value::read(b, body + 12 * i + 4, pool)?)))
                    .collect::<Res<_>>()?;
                let bag = Bag { parent: u32_at(b, e + 8)?, items };
                self.bags.entry(id).or_default().push((config, bag));
                continue;
            }
            let v = Value::read(b, body, pool)?;
            self.values.entry(id).or_default().push((config, v));
        }
        Ok(())
    }

    /// Follows references. Also the density the value is meant for, 0 for any.
    pub fn find(&self, mut id: u32, s: &Screen) -> Option<(Value, u16)> {
        for _ in 0..16 {
            if id >> 24 == 1 {
                return stock::value(id, s.lang == "ru").map(|v| (v, 0));
            }
            match choose(self.values.get(&id)?, s)? {
                (_, Value::Ref(n)) if *n != 0 => id = *n,
                (c, v) => return Some((v.clone(), if c.dpi >= ANY_DPI { 0 } else { c.dpi.max(160) })),
            }
        }
        None
    }

    pub fn get(&self, id: u32, s: &Screen) -> Option<Value> {
        self.find(id, s).map(|v| v.0)
    }

    pub fn bag(&self, id: u32, s: &Screen) -> Option<&Bag> {
        choose(self.bags.get(&id)?, s).map(|v| &v.1)
    }

    pub fn string(&self, v: &Value, s: &Screen) -> Option<String> {
        match v {
            Value::Str(v) => Some(v.clone()),
            Value::Ref(id) => match self.get(*id, s)? {
                Value::Str(v) => Some(v),
                _ => None,
            },
            _ => None,
        }
    }

    /// The path in the APK of a resource that is a file.
    pub fn file(&self, id: u32, s: &Screen, z: &Zip) -> Option<(String, u16)> {
        match self.find(id, s)? {
            (Value::Str(p), d) if z.has(&p) => Some((p, d)),
            _ => None,
        }
    }

    /// "type/name"
    pub fn name(&self, id: u32) -> Option<String> {
        if id >> 24 == 1 {
            return stock::name(id).map(|(t, n)| format!("{t}/{n}"));
        }
        Some(format!("{}/{}", self.types.get(&(id >> 16))?, self.names.get(&id)?))
    }

    pub fn id(&self, typ: &str, name: &str) -> Option<u32> {
        self.names.iter().find(|(id, n)| ***n == *name && self.types.get(&(**id >> 16)).is_some_and(|t| t == typ)).map(|n| *n.0)
    }

    /// Attributes of a style and the styles it extends; the nearest wins.
    pub fn style(&self, mut id: u32, s: &Screen) -> Style {
        let mut out = Style::new();
        for _ in 0..64 {
            if id >> 24 == 1 {
                stock::style(id).into_iter().for_each(|(a, v)| _ = out.entry(a).or_insert(v));
                break;
            }
            let Some(b) = self.bag(id, s) else { break };
            b.items.iter().for_each(|(a, v)| _ = out.entry(*a).or_insert_with(|| v.clone()));
            id = b.parent;
        }
        out
    }
}

#[cfg(test)]
mod tests {
    use super::*;

    fn best(v: &[Config], s: &Screen) -> usize {
        let v: Vec<_> = v.iter().enumerate().map(|(i, c)| (*c, i)).collect();
        choose(&v, s).unwrap().1
    }

    #[test]
    fn the_closest_configuration_wins() {
        let (d, s) = (Config::default(), Screen::default());
        let dpi = |dpi| Config { dpi, ..d };
        assert_eq!(best(&[dpi(160), dpi(240), dpi(320), dpi(480)], &s), 2);
        assert_eq!(best(&[dpi(160), dpi(240), dpi(480), dpi(640)], &s), 2);
        assert_eq!(best(&[dpi(120), dpi(240), d], &s), 1);
        assert_eq!(best(&[dpi(320), dpi(ANY_DPI)], &s), 1);
        let ru = Config { lang: *b"ru", ..d };
        assert_eq!(best(&[d, Config { lang: *b"en", ..d }, ru], &s), 2);
        assert_eq!(best(&[Config { sw: 600, ..d }, d], &s), 1);
        assert_eq!(best(&[d, Config { sw: 320, ..d }, Config { sdk: 21, ..d }], &s), 1);
        assert_eq!(best(&[Config { land: 2, ..d }, Config { land: 1, ..d }, d], &s), 1);
        assert_eq!(best(&[Config { night: 2, ..d }, Config { night: 1, ..d }], &s), 1);
        assert_eq!(best(&[Config { night: 2, ..d }, d], &Screen { dark: true, ..s }), 0);
    }
}
