//! `opti-dex check <framework.dex> <apk> [package]`: what of Android an app
//! uses and the framework does not have. Looks at the code in the given
//! package, by default the app's own, and at the libraries only in total.
//! Prints how many classes need each missing thing, the most wanted first.

use crate::apk;
use crate::dex::Dex;
use std::collections::{BTreeMap, BTreeSet, HashMap, HashSet};
use std::rc::Rc;

/// What a class has itself.
struct Has {
    parents: Vec<Rc<str>>,
    members: HashSet<String>,
}

#[derive(Default)]
struct World(HashMap<Rc<str>, Has>);

fn member(d: &Dex, field: bool, i: u32) -> (Rc<str>, String) {
    if field {
        let (c, t, n) = d.fields[i as usize];
        (d.types[c as usize].clone(), format!("{} {}", d.string(n), d.types[t as usize]))
    } else {
        let (c, p, n) = d.methods[i as usize];
        (d.types[c as usize].clone(), format!("{}{}", d.string(n), d.protos[p as usize]))
    }
}

impl World {
    fn add(&mut self, d: &Dex) -> Result<(), String> {
        for (name, def) in &d.classes {
            let c = d.class(*def)?;
            let parents = c.superclass.iter().chain(&c.interfaces).map(|t| d.types[*t as usize].clone()).collect();
            let fields = c.static_fields.iter().chain(&c.instance_fields).map(|f| member(d, true, f.0).1);
            let methods = c.direct.iter().chain(&c.virt).map(|m| member(d, false, m.idx).1);
            let members = fields.chain(methods).collect();
            // The framework comes first and wins, as it does when an app runs.
            self.0.entry(name.clone()).or_insert(Has { parents, members });
        }
        Ok(())
    }

    /// Whether the class or something above it has the member. True as well if
    /// a class above is missing, which is a finding of its own.
    fn has(&self, class: &str, member: &str) -> bool {
        let Some(c) = self.0.get(class) else { return true };
        c.members.contains(member) || c.parents.iter().any(|p| !self.0.contains_key(p) || self.has(p, member))
            // Interfaces have what every object has.
            || class != "Ljava/lang/Object;" && self.0["Ljava/lang/Object;"].members.contains(member)
    }
}

/// How long an instruction is, in units of 16 bits.
fn length(code: &[u16], i: usize) -> usize {
    let at = |k: usize| code.get(i + k).copied().unwrap_or(0) as usize;
    match code[i] {
        0x0100 => return at(1) * 2 + 4,
        0x0200 => return at(1) * 4 + 2,
        0x0300 => return (at(1) * (at(2) | at(3) << 16)).div_ceil(2) + 4,
        _ => {}
    }
    match code[i] as u8 {
        0x18 => 5,
        0xfa | 0xfb => 4,
        0x03 | 0x06 | 0x09 | 0x14 | 0x17 | 0x1b | 0x24..=0x26 | 0x2a..=0x2c | 0x6e..=0x72 | 0x74..=0x78 | 0xfc | 0xfd => 3,
        0x02 | 0x05 | 0x08 | 0x13 | 0x15 | 0x16 | 0x19 | 0x1a | 0x1c | 0x1f | 0x20 | 0x22 | 0x23 | 0x29 => 2,
        0x2d..=0x3d | 0x44..=0x6d | 0x90..=0xaf | 0xd0..=0xe2 | 0xfe | 0xff => 2,
        _ => 1,
    }
}

/// Descriptors like `Landroid/view/View;` in the shape people write them.
fn plain(s: &str) -> String {
    s.trim_start_matches('[').trim_start_matches('L').trim_end_matches(';').replace('/', ".")
}

fn platform(class: &str) -> bool {
    ["Landroid/", "Ljava/", "Ljavax/", "Ldalvik/", "Lorg/json/", "Lorg/xml", "Lorg/w3c/", "Lorg/apache/http/"].iter().any(|p| class.starts_with(p))
}

/// The missing things a class uses.
fn wants(w: &World, d: &Dex, def: usize) -> Result<BTreeSet<String>, String> {
    let c = d.class(def)?;
    let (mut out, mut lacks) = (BTreeSet::new(), BTreeSet::new());
    let mut class = |t: &str| {
        let t = t.trim_start_matches('[');
        if t.starts_with('L') && !w.0.contains_key(t) && platform(t) {
            out.insert(plain(t));
        }
    };
    c.superclass.iter().chain(&c.interfaces).for_each(|t| class(&d.types[*t as usize]));
    let mut refs = BTreeSet::new();
    for m in c.direct.iter().chain(&c.virt) {
        let Some(code) = &m.code else { continue };
        code.tries.iter().flat_map(|t| &t.catches).for_each(|t| class(&d.types[t.0 as usize]));
        let (v, mut i) = (&code.insns, 0);
        while i < v.len() {
            let arg = v.get(i + 1).copied().unwrap_or(0) as u32;
            match v[i] as u8 {
                0x1c | 0x1f | 0x20 | 0x22..=0x25 => class(&d.types[arg as usize]),
                0x52..=0x6d => _ = refs.insert((true, arg)),
                0x6e..=0x72 | 0x74..=0x78 => _ = refs.insert((false, arg)),
                _ => {}
            }
            i += length(v, i);
        }
    }
    for (field, i) in refs {
        let (owner, m) = member(d, field, i);
        class(&owner);
        if !owner.starts_with('[') && !w.has(&owner, &m) {
            // Name it after the class that ought to have it.
            let mut at = owner;
            while !platform(&at) {
                match w.0.get(&at).and_then(|h| h.parents.first()) {
                    Some(p) => at = p.clone(),
                    None => break,
                }
            }
            lacks.insert(format!("{}.{m}", plain(&at)));
        }
    }
    out.append(&mut lacks);
    Ok(out)
}

pub fn run(core: &str, path: &str, package: Option<&str>) -> Result<(), String> {
    let rd = |p: &str| std::fs::read(p).map_err(|e| format!("{p}: {e}"));
    let z = apk::Zip::new(rd(path)?)?;
    let mut w = World::default();
    w.add(&Dex::parse(rd(core)?)?)?;
    let mut dexes = Vec::new();
    for i in 1.. {
        let name = if i == 1 { "classes.dex".to_string() } else { format!("classes{i}.dex") };
        if !z.has(&name) {
            break;
        }
        let d = Dex::parse(z.read(&name)?)?;
        w.add(&d)?;
        dexes.push(d);
    }
    let package = match package {
        Some(p) => p.to_string(),
        None => apk::manifest(&z, &crate::res::Screen::default())?.package,
    };
    let prefix = format!("L{}/", package.replace('.', "/"));
    let mut wanted: BTreeMap<String, usize> = BTreeMap::new();
    // Outer class -> whether it and its inner classes have all they need.
    let mut own: BTreeMap<String, bool> = BTreeMap::new();
    let (mut libs, mut good) = (0, 0);
    for d in &dexes {
        for (name, def) in &d.classes {
            let v = wants(&w, d, *def)?;
            if !name.starts_with(&prefix) {
                libs += 1;
                good += v.is_empty() as usize;
                continue;
            }
            let outer = plain(name).split('$').next().unwrap().to_string();
            *own.entry(outer).or_insert(true) &= v.is_empty();
            v.into_iter().for_each(|x| *wanted.entry(x).or_default() += 1);
        }
    }
    let mut v: Vec<_> = wanted.into_iter().collect();
    v.sort_by(|a, b| b.1.cmp(&a.1).then(a.0.cmp(&b.0)));
    v.iter().for_each(|(k, n)| println!("{n}\t{k}"));
    println!("{package}: {} of {} classes have all they use, {} things are missing", own.values().filter(|g| **g).count(), own.len(), v.len());
    println!("libraries: {good} of {libs} classes have all they use");
    Ok(())
}
