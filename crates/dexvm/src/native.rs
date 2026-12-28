//! Methods the framework declares `native`: strings, numbers, reflection
//! basics, and the bridge to the screen (`opti.Native`).

use crate::apk::{parse_xml, Element, Value, Zip};
use crate::res::{Resources, Screen, Style};
use crate::stock;
use crate::vm::{pretty, Body, Ref, Vm, R};
use optikit::proto::AppMsg;
use optikit::geom::Rect;
use optikit::raster::Outline;
use optikit::scene::{Cmd, Op};
use optikit::{font, Font};
use std::collections::HashMap;

/// Receives the index of the first argument on the VM stack.
pub type NativeFn = fn(&mut Vm, usize) -> R<u64>;

#[derive(Default)]
pub struct Host {
    pub dens: f32,
    /// language, brightness and size, as resources are chosen by them
    pub screen: Screen,
    /// minutes east of Greenwich
    pub utc_offset: i32,
    pub cmds: Vec<Cmd>,
    pub clip: Rect,
    pub toasts: Vec<String>,
    pub notices: Vec<AppMsg>,
    pub finished: bool,
    pub keyboard: bool,
    pub zip: Option<Zip>,
    pub res: Resources,
    pub package: String,
    /// style of the app, 0 if it does not say
    pub theme: u32,
    /// What each theme in use says; the first is empty.
    pub themes: Vec<Style>,
    theme_ids: HashMap<(u32, u32, bool), u32>,
    /// The manifest, for opti.Packages.
    pub manifest: Option<Element>,
    pub application: Option<String>,
    pub permissions: Vec<String>,
    pub net: crate::net::Net,
    pub inflaters: HashMap<Ref, crate::streams::Inflater>,
    pub images: crate::images::Images,
    pub files: crate::files::Files,
    /// The main thread has something to do: look at it before sleeping.
    pub wake: bool,
    /// What the app logs goes to standard output, not to the kernel log.
    pub console: bool,
}

pub const STYLES: [Font; 4] = [Font::Regular, Font::Bold, Font::Light, Font::Mono];

fn f(vm: &Vm, i: usize) -> f32 {
    f32::from_bits(vm.stack[i])
}
fn wide(vm: &Vm, i: usize) -> u64 {
    vm.stack[i] as u64 | (vm.stack[i + 1] as u64) << 32
}
fn d(vm: &Vm, i: usize) -> f64 {
    f64::from_bits(wide(vm, i))
}
fn bits(v: f32) -> R<u64> {
    Ok(v.to_bits() as u64)
}
fn int(v: i32) -> R<u64> {
    Ok(v as u32 as u64)
}

/// Double.toString and Float.toString as Java defines them.
fn java_number(plain: String, sci: String, v: f64) -> String {
    let dot = |s: String| if s.contains('.') { s } else { s + ".0" };
    if v.is_nan() {
        "NaN".into()
    } else if v.is_infinite() {
        if v > 0.0 { "Infinity" } else { "-Infinity" }.into()
    } else if v == 0.0 || (1e-3..1e7).contains(&v.abs()) {
        dot(plain)
    } else {
        let (m, e) = sci.split_once('e').unwrap();
        format!("{}E{e}", dot(m.into()))
    }
}

/// Rounds half up on the shortest decimal form, as java.util.Formatter does.
fn fixed(v: f64, digits: usize) -> String {
    let s = java_number(format!("{v}"), String::new(), if v.is_finite() { 1.0 } else { v });
    let (int, frac) = match s.split_once('.') {
        Some(p) if v.is_finite() => p,
        _ => return s,
    };
    if frac.len() <= digits {
        return if digits == 0 { int.into() } else { format!("{int}.{frac:0<digits$}") };
    }
    let mut d: Vec<u8> = [int.trim_start_matches('-'), &frac[..digits]].concat().into_bytes();
    if frac.as_bytes()[digits] >= b'5' {
        let mut i = d.len();
        while i > 0 && d[i - 1] == b'9' {
            d[i - 1] = b'0';
            i -= 1;
        }
        if i > 0 { d[i - 1] += 1 } else { d.insert(0, b'1') }
    }
    if digits > 0 {
        d.insert(d.len() - digits, b'.');
    }
    let sign = if int.starts_with('-') { "-" } else { "" };
    sign.to_string() + &String::from_utf8(d).unwrap()
}

fn builder<'a>(vm: &'a mut Vm, i: usize) -> &'a mut Vec<u16> {
    let r = vm.stack[i] as usize;
    match &mut vm.objs[r].body {
        Body::Builder(v) => v,
        _ => panic!("not a StringBuilder"),
    }
}

fn append(vm: &mut Vm, a: usize, s: &str) -> R<u64> {
    builder(vm, a).extend(s.encode_utf16());
    Ok(vm.stack[a] as u64)
}

fn chars(vm: &mut Vm, r: Ref) -> R<Vec<u16>> {
    match &vm.objs[r as usize].body {
        Body::Chars(v) => Ok(v.clone()),
        _ => Err(vm.throw("Ljava/lang/NullPointerException;", "char array is null")),
    }
}

fn set_str(vm: &mut Vm, a: usize, v: &[u16]) -> R<u64> {
    let r = vm.stack[a] as usize;
    vm.objs[r].body = Body::Str(v.into());
    Ok(0)
}

/// Checks a Java range and returns it as usize bounds.
fn range(vm: &mut Vm, from: u32, to: u32, len: usize) -> R<(usize, usize)> {
    let (a, b) = (from as i32, to as i32);
    if a < 0 || b < a || b as usize > len {
        let m = format!("begin {a}, end {b}, length {len}");
        return Err(vm.throw("Ljava/lang/StringIndexOutOfBoundsException;", &m));
    }
    Ok((a as usize, b as usize))
}

fn find(h: &[u16], n: &[u16], from: i32) -> i32 {
    let from = from.max(0) as usize;
    if n.is_empty() {
        return from.min(h.len()) as i32;
    }
    (from..(h.len() + 1).saturating_sub(n.len())).find(|&i| h[i..].starts_with(n)).map_or(-1, |i| i as i32)
}

fn parsed<T: std::str::FromStr>(vm: &mut Vm, a: usize) -> R<T> {
    let s = vm.text(vm.stack[a])?;
    s.parse().map_err(|_| vm.throw("Ljava/lang/NumberFormatException;", &format!("For input string: \"{s}\"")))
}

fn arraycopy(vm: &mut Vm, a: usize) -> R<u64> {
    let [src, sp, dst, dp, n] = [0, 1, 2, 3, 4].map(|i| vm.stack[a + i]);
    if src == 0 || dst == 0 {
        return Err(vm.throw("Ljava/lang/NullPointerException;", "arraycopy"));
    }
    macro_rules! copy {
        ($($v:ident),*) => {
            match (&vm.objs[src as usize].body, &vm.objs[dst as usize].body) {
                $((Body::$v(s), Body::$v(d)) => {
                    let ok = |p: u32, l: usize| (p as i32) >= 0 && (n as i32) >= 0 && p as usize + n as usize <= l;
                    if !ok(sp, s.len()) || !ok(dp, d.len()) {
                        let m = format!("src {sp}/{}, dst {dp}/{}, count {}", s.len(), d.len(), n as i32);
                        return Err(vm.throw("Ljava/lang/ArrayIndexOutOfBoundsException;", &m));
                    }
                    let (sp, dp, n) = (sp as usize, dp as usize, n as usize);
                    if src == dst {
                        if let Body::$v(v) = &mut vm.objs[src as usize].body { v.copy_within(sp..sp + n, dp); }
                    } else {
                        let t = s[sp..sp + n].to_vec();
                        if let Body::$v(v) = &mut vm.objs[dst as usize].body { v[dp..dp + n].copy_from_slice(&t); }
                    }
                })*
                _ => return Err(vm.throw("Ljava/lang/ArrayStoreException;", "arraycopy between different types")),
            }
        };
    }
    copy!(Bytes, Chars, Shorts, Ints, Longs, Refs);
    Ok(0)
}

fn clone(vm: &mut Vm, a: usize) -> R<u64> {
    let r = vm.stack[a];
    let o = &vm.objs[r as usize];
    let class = o.class;
    let body = match &o.body {
        Body::Fields(v) => Body::Fields(v.clone()),
        Body::Bytes(v) => Body::Bytes(v.clone()),
        Body::Chars(v) => Body::Chars(v.clone()),
        Body::Shorts(v) => Body::Shorts(v.clone()),
        Body::Ints(v) => Body::Ints(v.clone()),
        Body::Longs(v) => Body::Longs(v.clone()),
        Body::Refs(v) => Body::Refs(v.clone()),
        _ => return Err(vm.throw("Ljava/lang/CloneNotSupportedException;", "")),
    };
    Ok(vm.alloc(class, body) as u64)
}

fn new_instance(vm: &mut Vm, a: usize) -> R<u64> {
    let Body::Class(c) = vm.objs[vm.stack[a] as usize].body else { unreachable!() };
    vm.init_class(c)?;
    let Some(m) = vm.find(c, "<init>", "()V").filter(|m| vm.methods[*m as usize].class == c) else {
        let n = pretty(&vm.classes[c as usize].name.clone());
        return Err(vm.throw("Ljava/lang/InstantiationException;", &format!("{n} has no empty constructor")));
    };
    let o = vm.new_object(c);
    vm.roots.push(o);
    let r = vm.call(m, &[o]);
    vm.roots.pop();
    r.map(|_| o as u64)
}

fn class_for_name(vm: &mut Vm, a: usize) -> R<u64> {
    let n = vm.text(vm.stack[a])?;
    let elem = n.trim_start_matches('[');
    let known = if elem.len() < n.len() { n.replace('.', "/") } else { format!("L{};", n.replace('.', "/")) };
    let class = known.trim_start_matches('[');
    // A name with a slash is wrong here, though it could be found.
    if n.contains('/') || class.len() > 1 && !vm.dexes.iter().any(|d| d.dex.classes.contains_key(class)) {
        return Err(vm.throw("Ljava/lang/ClassNotFoundException;", &n));
    }
    let c = vm.class(&known)?;
    Ok(vm.mirror(c) as u64)
}

fn class_name(vm: &mut Vm, a: usize) -> R<u64> {
    let Body::Class(c) = vm.objs[vm.stack[a] as usize].body else { unreachable!() };
    let n = match &*vm.classes[c as usize].name {
        "Z" => "boolean".into(),
        "B" => "byte".into(),
        "C" => "char".into(),
        "S" => "short".into(),
        "I" => "int".into(),
        "J" => "long".into(),
        "F" => "float".into(),
        "D" => "double".into(),
        "V" => "void".into(),
        n => pretty(n),
    };
    Ok(vm.string(&n) as u64)
}

pub fn strings(vm: &mut Vm, v: &[String]) -> R<u64> {
    let c = vm.class("[Ljava/lang/String;")?;
    let arr = vm.new_array(c, v.len() as i32)?;
    for (i, s) in v.iter().enumerate() {
        let r = vm.string(s);
        if let Body::Refs(b) = &mut vm.objs[arr as usize].body {
            b[i] = r;
        }
    }
    Ok(arr as u64)
}

/// Pixels in a packed dimension.
fn dimension(v: u32, dens: f32) -> f32 {
    let m = (v & 0xffffff00) as i32 as f32 * [1.0 / 256.0, 1.0 / 32768.0, 1.0 / 8388608.0, 1.0 / 2147483648.0][(v >> 4 & 3) as usize];
    m * match v & 15 {
        0 => 1.0,
        3 => dens * 160.0 / 72.0,
        4 => dens * 160.0,
        5 => dens * 160.0 / 25.4,
        _ => dens,
    }
}

/// Text form of a value for the Java side: a type letter, the resource it
/// comes from if any, a colon, the value.
fn encode(h: &Host, v: &Value) -> String {
    let (from, v) = match v {
        Value::Ref(id) => {
            let file = |v: &Value| matches!(v, Value::Str(p) if h.zip.as_ref().is_some_and(|z| z.has(p)));
            match h.res.get(*id, &h.screen).filter(|v| !file(v)) {
                Some(v) => (id.to_string(), v),
                None => return format!("r:{}", *id as i32),
            }
        }
        v => (String::new(), v.clone()),
    };
    match v {
        Value::Ref(id) => format!("r:{}", id as i32),
        Value::Str(s) => format!("s{from}:{s}"),
        Value::Raw(5, d) => format!("d{from}:{}", dimension(d, h.dens)),
        Value::Raw(4, d) => format!("f{from}:{}", f32::from_bits(d)),
        // Of the thing itself or, 1 more, of what is around it.
        Value::Raw(6, d) => format!("p{from}:{}", fraction(d)),
        Value::Raw(0x12, d) => format!("b{from}:{}", (d != 0) as u8),
        Value::Raw(0x1c..=0x1f, d) => format!("c{from}:{}", d as i32),
        Value::Raw(2, d) => format!("a:{}", d as i32),
        Value::Raw(_, d) => format!("i{from}:{}", d as i32),
    }
}

fn fraction(d: u32) -> f32 {
    let m = (d & 0xffffff00) as i32 as f32 * [1.0 / 256.0, 1.0 / 32768.0, 1.0 / 8388608.0, 1.0 / 2147483648.0][(d >> 4 & 3) as usize];
    m + if d & 15 == 1 { 1000.0 } else { 0.0 }
}

/// Attributes that point into the theme (?attr/name) get their value from
/// there; None if it does not say.
fn themed(h: &Host, theme: usize, v: &Value) -> Option<Value> {
    let mut v = v.clone();
    for _ in 0..16 {
        let Value::Raw(2, id) = v else { return Some(v) };
        v = h.themes.get(theme)?.get(&id)?.clone();
    }
    None
}

/// Name of an attribute: the system's own, or "" for one of the app.
fn attr_name(id: u32) -> &'static str {
    stock::name(id).map_or("", |n| n.1)
}

fn flatten(h: &Host, theme: usize, e: &Element, out: &mut Vec<String>) {
    let mut attrs: Vec<(&str, u32, Value)> = e.attrs.iter().filter_map(|a| Some((a.name.as_str(), a.id, themed(h, theme, &a.value)?))).collect();
    if let Some((_, _, Value::Ref(id))) = attrs.iter().find(|a| a.0 == "style" && a.1 == 0) {
        for (id, v) in &h.res.style(*id, &h.screen) {
            let Some(v) = themed(h, theme, v) else { continue };
            if !attrs.iter().any(|a| a.1 == *id) {
                attrs.push((attr_name(*id), *id, v));
            }
        }
    }
    out.extend(["<".into(), e.name.clone(), attrs.len().to_string()]);
    for (n, id, v) in attrs {
        out.extend([n.to_string(), id.to_string(), encode(h, &v)]);
    }
    e.children.iter().for_each(|c| flatten(h, theme, c, out));
    out.push(">".into());
}

/// Compiled XML resource as a flat token list, null if there is none.
fn xml(vm: &mut Vm, a: usize) -> R<u64> {
    let h = &vm.host;
    let Some(z) = &h.zip else { return Ok(0) };
    let Some((path, _)) = h.res.file(vm.stack[a], &h.screen, z) else { return Ok(0) };
    let b = z.read(&path);
    if !b.as_ref().is_ok_and(|b| b.starts_with(&[3, 0])) {
        return Ok(0);
    }
    match b.and_then(|b| parse_xml(&b)) {
        Ok(e) => {
            let mut v = Vec::new();
            flatten(h, vm.stack[a + 1] as usize, &e, &mut v);
            strings(vm, &v)
        }
        Err(e) => Err(vm.throw("Ljava/lang/RuntimeException;", &format!("{path}: {e}"))),
    }
}

/// A theme with a style on top, or under it: the number of the new one.
fn theme(vm: &mut Vm, a: usize) -> R<u64> {
    let (base, id, force) = (vm.stack[a], vm.stack[a + 1], vm.stack[a + 2] != 0);
    let h = &mut vm.host;
    if h.themes.is_empty() {
        h.themes.push(Style::new());
    }
    if let Some(t) = h.theme_ids.get(&(base, id, force)) {
        return Ok(*t as u64);
    }
    let mut t = h.themes[base as usize].clone();
    for (k, v) in h.res.style(id, &h.screen) {
        if force {
            t.insert(k, v);
        } else {
            t.entry(k).or_insert(v);
        }
    }
    let n = h.themes.len() as u32;
    h.themes.push(t);
    h.theme_ids.insert((base, id, force), n);
    Ok(n as u64)
}

/// What a theme says about an attribute, or null.
fn theme_attr(vm: &mut Vm, a: usize) -> R<u64> {
    let v = themed(&vm.host, vm.stack[a] as usize, &Value::Raw(2, vm.stack[a + 1]));
    match v {
        Some(v) => {
            let s = encode(&vm.host, &v);
            Ok(vm.string(&s) as u64)
        }
        None => Ok(0),
    }
}

/// Name, id and value of everything said by the style that a theme has for
/// an attribute, and by a style given directly. Null if that is nothing.
fn styled(vm: &mut Vm, a: usize) -> R<u64> {
    let (theme, attr, id) = (vm.stack[a] as usize, vm.stack[a + 1], vm.stack[a + 2]);
    let h = &vm.host;
    let mut s = Style::new();
    if let (true, Some(Value::Ref(r))) = (attr != 0, themed(h, theme, &Value::Raw(2, attr))) {
        s = h.res.style(r, &h.screen);
    }
    if s.is_empty() && id != 0 {
        s = h.res.style(id, &h.screen);
    }
    let v: Vec<String> = s
        .iter()
        .filter_map(|(k, v)| Some([attr_name(*k).to_string(), k.to_string(), encode(h, &themed(h, theme, v)?)]))
        .flatten()
        .collect();
    if v.is_empty() { Ok(0) } else { strings(vm, &v) }
}

fn resource(vm: &mut Vm, a: usize) -> R<u64> {
    let h = &vm.host;
    match h.res.get(vm.stack[a], &h.screen) {
        Some(v) => {
            let s = encode(h, &v);
            Ok(vm.string(&s) as u64)
        }
        None => Ok(0),
    }
}

/// The items of an array or of plurals: index (or quantity) and value in turn.
fn array(vm: &mut Vm, a: usize) -> R<u64> {
    let h = &vm.host;
    let Some(b) = h.res.bag(vm.stack[a], &h.screen) else { return Ok(0) };
    let v: Vec<String> = b.items.iter().flat_map(|i| [(i.0 & 0xffffff).to_string(), encode(h, &i.1)]).collect();
    strings(vm, &v)
}

pub fn draw(vm: &mut Vm, op: Op) -> R<u64> {
    if !vm.host.images.plain() {
        crate::images::draw(vm, op);
        return Ok(0);
    }
    let c = Cmd { clip: vm.host.clip, op };
    if !c.bounds().is_empty() {
        vm.host.cmds.push(c);
    }
    Ok(0)
}

fn rect(vm: &mut Vm, a: usize) -> R<u64> {
    let (l, t) = (f(vm, a).round() as i32, f(vm, a + 1).round() as i32);
    let r = Rect::new(l, t, f(vm, a + 2).round() as i32 - l, f(vm, a + 3).round() as i32 - t);
    let (rad, c) = (f(vm, a + 4), vm.stack[a + 5]);
    draw(vm, if rad > 0.0 { Op::RRect { r, rad, c } } else { Op::Rect { r, c } })
}

fn text(vm: &mut Vm, a: usize) -> R<u64> {
    let s = vm.text(vm.stack[a])?;
    let (x, y) = (f(vm, a + 1).round() as i32, f(vm, a + 2).round() as i32);
    let (sz, ft) = (f(vm, a + 3).round().clamp(1.0, 1000.0) as u16, STYLES[vm.stack[a + 4] as usize & 3]);
    let w = font::width(ft, sz, &s).ceil() as i32;
    let c = vm.stack[a + 5];
    draw(vm, Op::Text { x, y, w, f: ft, sz, c, s: s.into() })
}

/// Fills closed outlines: float[] of x, y pairs, int[] of points per outline.
fn fill(vm: &mut Vm, a: usize) -> R<u64> {
    let ints = |vm: &Vm, i: usize| match &vm.objs[vm.stack[a + i] as usize].body {
        Body::Ints(v) => v.clone(),
        _ => vec![],
    };
    let p: Vec<(f32, f32)> = ints(vm, 0).chunks_exact(2).map(|c| (f32::from_bits(c[0]), f32::from_bits(c[1]))).collect();
    if p.is_empty() || p.iter().any(|p| !p.0.is_finite() || !p.1.is_finite()) {
        return Ok(0);
    }
    let ext = |f: fn(&(f32, f32)) -> f32| p.iter().map(f).fold((f32::MAX, f32::MIN), |(a, b), v| (a.min(v), b.max(v)));
    let ((l, r), (t, b)) = (ext(|p| p.0), ext(|p| p.1));
    let (l, t) = (l.floor() as i32, t.floor() as i32);
    let r = Rect::new(l, t, r.ceil() as i32 - l, b.ceil() as i32 - t).intersect(&vm.host.clip);
    if r.is_empty() {
        return Ok(0);
    }
    let mut o = Outline::new(r.w as usize, r.h as usize);
    let at = |p: (f32, f32)| (p.0 - r.x as f32, p.1 - r.y as f32);
    let mut from = 0;
    for n in ints(vm, 1) {
        let part = &p[from.min(p.len())..(from + n as usize).min(p.len())];
        from += n as usize;
        for i in 0..part.len() {
            o.line(at(part[i]), at(part[(i + 1) % part.len()]));
        }
    }
    let c = vm.stack[a + 2];
    draw(vm, Op::Mask { r, cov: o.coverage().into(), c })
}

/// new T(context, attributes) or new T(context).
fn create(vm: &mut Vm, a: usize) -> R<u64> {
    if vm.stack[a] == 0 {
        return Err(vm.throw("Ljava/lang/NullPointerException;", "class"));
    }
    let Body::Class(c) = vm.objs[vm.stack[a] as usize].body else { unreachable!() };
    let args = [vm.stack[a + 1], vm.stack[a + 2]];
    vm.init_class(c)?;
    for (sig, n) in [("(Landroid/content/Context;Landroid/util/AttributeSet;)V", 2), ("(Landroid/content/Context;)V", 1)] {
        let Some(m) = vm.find(c, "<init>", sig).filter(|m| vm.methods[*m as usize].class == c) else { continue };
        let o = vm.new_object(c);
        vm.roots.push(o);
        let r = vm.call(m, &[&[o], &args[..n]].concat());
        vm.roots.pop();
        return r.map(|_| o as u64);
    }
    let n = pretty(&vm.classes[c as usize].name.clone());
    Err(vm.throw("Ljava/lang/NoSuchMethodError;", &format!("{n}.<init>(Context, AttributeSet)")))
}

/// E.values()
fn enum_values(vm: &mut Vm, a: usize) -> R<u64> {
    let Body::Class(c) = vm.objs[vm.stack[a] as usize].body else { unreachable!() };
    let n = vm.classes[c as usize].name.clone();
    vm.call_static(&n, "values", &format!("()[{n}"), &[])
}

fn wrap(vm: &mut Vm, a: usize) -> R<u64> {
    let s = vm.text(vm.stack[a])?;
    let (sz, ft) = (f(vm, a + 1).round().clamp(1.0, 1000.0) as u16, STYLES[vm.stack[a + 2] as usize & 3]);
    let lines = font::wrap(ft, sz, &s, f(vm, a + 3));
    // Byte offsets to UTF-16 offsets.
    let mut at = vec![0u32; s.len() + 1];
    let mut n = 0;
    for (i, c) in s.char_indices() {
        at[i] = n;
        n += c.len_utf16() as u32;
    }
    at[s.len()] = n;
    let v = lines.iter().flat_map(|&(a, b)| [at[a], at[b]]).collect();
    let c = vm.class("[I")?;
    Ok(vm.alloc(c, Body::Ints(v)) as u64)
}

/// Files live in the app's private directory, which is the working directory.
fn file_name(vm: &mut Vm, a: usize) -> R<String> {
    Ok(vm.text(vm.stack[a])?.replace(['/', '\0'], "_"))
}

/// `signature => function;` pairs as a map.
macro_rules! natives {
    ($($key:literal => $f:expr;)*) => {{
        let mut t: HashMap<&'static str, NativeFn> = HashMap::new();
        $( t.insert($key, $f); )*
        t
    }};
}

pub(crate) use natives;

pub fn table() -> HashMap<&'static str, NativeFn> {
    let mut t = own();
    t.extend(crate::net::table());
    t.extend(crate::streams::table());
    t.extend(crate::images::table());
    t.extend(crate::files::table());
    t.extend(crate::reflect::table());
    t.extend(crate::sql::table());
    t
}

fn own() -> HashMap<&'static str, NativeFn> {
    natives! {
        "Ljava/lang/Object;getClass()Ljava/lang/Class;" => |vm, a| { let c = vm.objs[vm.stack[a] as usize].class; Ok(vm.mirror(c) as u64) };
        "Ljava/lang/Object;hashCode()I" => |vm, a| Ok(vm.stack[a] as u64);
        "Ljava/lang/Object;clone()Ljava/lang/Object;" => clone;
        "Ljava/lang/Class;getName()Ljava/lang/String;" => class_name;
        "Ljava/lang/Class;newInstance()Ljava/lang/Object;" => new_instance;
        "Ljava/lang/Class;find(Ljava/lang/String;)Ljava/lang/Class;" => class_for_name;
        "Ljava/lang/Class;isInstance(Ljava/lang/Object;)Z" => |vm, a| {
            let Body::Class(c) = vm.objs[vm.stack[a] as usize].body else { unreachable!() };
            let o = vm.stack[a + 1];
            Ok((o != 0 && vm.assignable(vm.objs[o as usize].class, c)) as u64)
        };
        "Ljava/lang/Class;newArray(I)Ljava/lang/Object;" => |vm, a| {
            let Body::Class(c) = vm.objs[vm.stack[a] as usize].body else { unreachable!() };
            let n = format!("[{}", vm.classes[c as usize].name);
            let c = vm.class(&n)?;
            Ok(vm.new_array(c, vm.stack[a + 1] as i32)? as u64)
        };
        "Ljava/lang/Class;getComponentType()Ljava/lang/Class;" => |vm, a| {
            let Body::Class(c) = vm.objs[vm.stack[a] as usize].body else { unreachable!() };
            Ok(vm.classes[c as usize].elem.map_or(0, |e| vm.mirror(e)) as u64)
        };
        "Ljava/lang/Class;primitive(Ljava/lang/String;)Ljava/lang/Class;" => |vm, a| {
            let n = vm.text(vm.stack[a])?;
            let c = vm.class(&n)?;
            Ok(vm.mirror(c) as u64)
        };
        "Ljava/lang/Class;arrayOf(I)[Ljava/lang/Object;" => |vm, a| {
            // For an array class: a new array of the same type.
            let Body::Class(c) = vm.objs[vm.stack[a] as usize].body else { unreachable!() };
            Ok(vm.new_array(c, vm.stack[a + 1] as i32)? as u64)
        };
        "Ljava/lang/System;arraycopy(Ljava/lang/Object;ILjava/lang/Object;II)V" => arraycopy;
        "Ljava/lang/System;currentTimeMillis()J" => |_, _| {
            let t = std::time::SystemTime::now().duration_since(std::time::UNIX_EPOCH);
            Ok(t.map_or(0, |t| t.as_millis() as u64))
        };
        "Ljava/lang/System;nanoTime()J" => |_, _| {
            let mut t = libc::timespec { tv_sec: 0, tv_nsec: 0 };
            unsafe { libc::clock_gettime(libc::CLOCK_MONOTONIC, &mut t) };
            Ok(t.tv_sec as u64 * 1_000_000_000 + t.tv_nsec as u64)
        };
        "Ljava/lang/System;identityHashCode(Ljava/lang/Object;)I" => |vm, a| Ok(vm.stack[a] as u64);
        "Ljava/lang/System;gc()V" => |vm, _| { vm.collect(); Ok(0) };
        "Ljava/lang/Throwable;stack()Ljava/lang/String;" => |vm, _| { let t = vm.trace(); Ok(vm.string(&t) as u64) };

        "Ljava/lang/String;length()I" => |vm, a| Ok(vm.units(vm.stack[a])?.len() as u64);
        "Ljava/lang/String;charAt(I)C" => |vm, a| {
            let s = vm.units(vm.stack[a])?;
            let i = vm.stack[a + 1];
            match s.get(i as usize) {
                Some(c) => Ok(*c as u64),
                None => {
                    let m = format!("length={}; index={}", s.len(), i as i32);
                    Err(vm.throw("Ljava/lang/StringIndexOutOfBoundsException;", &m))
                }
            }
        };
        "Ljava/lang/String;<init>()V" => |_, _| Ok(0);
        "Ljava/lang/String;<init>(Ljava/lang/String;)V" => |vm, a| { let s = vm.units(vm.stack[a + 1])?; set_str(vm, a, &s) };
        "Ljava/lang/String;<init>([C)V" => |vm, a| { let s = chars(vm, vm.stack[a + 1])?; set_str(vm, a, &s) };
        "Ljava/lang/String;<init>([CII)V" => |vm, a| {
            let s = chars(vm, vm.stack[a + 1])?;
            let (from, n) = (vm.stack[a + 2], vm.stack[a + 3]);
            let (x, y) = range(vm, from, from.wrapping_add(n), s.len())?;
            set_str(vm, a, &s[x..y])
        };
        "Ljava/lang/String;equals(Ljava/lang/Object;)Z" => |vm, a| {
            Ok(match (&vm.objs[vm.stack[a] as usize].body, &vm.objs[vm.stack[a + 1] as usize].body) {
                (Body::Str(x), Body::Str(y)) => (x == y) as u64,
                _ => 0,
            })
        };
        "Ljava/lang/String;hashCode()I" => |vm, a| {
            let s = vm.units(vm.stack[a])?;
            Ok(s.iter().fold(0u32, |h, c| h.wrapping_mul(31).wrapping_add(*c as u32)) as u64)
        };
        "Ljava/lang/String;compareTo(Ljava/lang/String;)I" => |vm, a| {
            let (x, y) = (vm.units(vm.stack[a])?, vm.units(vm.stack[a + 1])?);
            let d = x.iter().zip(y.iter()).find(|(p, q)| p != q).map(|(p, q)| *p as i32 - *q as i32);
            int(d.unwrap_or(x.len() as i32 - y.len() as i32))
        };
        "Ljava/lang/String;indexOf(II)I" => |vm, a| {
            let s = vm.units(vm.stack[a])?;
            let c = vm.stack[a + 1] as u16;
            int(find(&s, &[c], vm.stack[a + 2] as i32))
        };
        "Ljava/lang/String;indexOf(Ljava/lang/String;I)I" => |vm, a| {
            let (s, n) = (vm.units(vm.stack[a])?, vm.units(vm.stack[a + 1])?);
            int(find(&s, &n, vm.stack[a + 2] as i32))
        };
        "Ljava/lang/String;lastIndexOf(Ljava/lang/String;)I" => |vm, a| {
            let (s, n) = (vm.units(vm.stack[a])?, vm.units(vm.stack[a + 1])?);
            int((0..(s.len() + 1).saturating_sub(n.len())).rev().find(|&i| s[i..].starts_with(&n)).map_or(-1, |i| i as i32))
        };
        "Ljava/lang/String;startsWith(Ljava/lang/String;I)Z" => |vm, a| {
            let (s, n) = (vm.units(vm.stack[a])?, vm.units(vm.stack[a + 1])?);
            Ok(s.get(vm.stack[a + 2] as usize..).is_some_and(|s| s.starts_with(&n)) as u64)
        };
        "Ljava/lang/String;substring(II)Ljava/lang/String;" => |vm, a| {
            let s = vm.units(vm.stack[a])?;
            let (x, y) = range(vm, vm.stack[a + 1], vm.stack[a + 2], s.len())?;
            Ok(vm.string16(s[x..y].into()) as u64)
        };
        "Ljava/lang/String;replace(CC)Ljava/lang/String;" => |vm, a| {
            let s = vm.units(vm.stack[a])?;
            let (x, y) = (vm.stack[a + 1] as u16, vm.stack[a + 2] as u16);
            let v: Vec<u16> = s.iter().map(|c| if *c == x { y } else { *c }).collect();
            Ok(vm.string16(v.into()) as u64)
        };
        "Ljava/lang/String;toLowerCase()Ljava/lang/String;" => |vm, a| { let s = vm.text(vm.stack[a])?.to_lowercase(); Ok(vm.string(&s) as u64) };
        "Ljava/lang/String;toUpperCase()Ljava/lang/String;" => |vm, a| { let s = vm.text(vm.stack[a])?.to_uppercase(); Ok(vm.string(&s) as u64) };
        "Ljava/lang/String;toCharArray()[C" => |vm, a| {
            let s = vm.units(vm.stack[a])?.to_vec();
            let c = vm.class("[C")?;
            Ok(vm.alloc(c, Body::Chars(s)) as u64)
        };
        "Ljava/lang/String;intern()Ljava/lang/String;" => |vm, a| { let s = vm.units(vm.stack[a])?; Ok(vm.intern(s) as u64) };

        "Ljava/lang/String;getChars(II[CI)V" => |vm, a| {
            let s = vm.units(vm.stack[a])?;
            let (x, y) = range(vm, vm.stack[a + 1], vm.stack[a + 2], s.len())?;
            let at = vm.stack[a + 4] as i32;
            let len = chars(vm, vm.stack[a + 3])?.len();
            if at < 0 || at as usize + y - x > len {
                return Err(vm.throw("Ljava/lang/ArrayIndexOutOfBoundsException;", &format!("length={len}; index={at}")));
            }
            if let Body::Chars(v) = &mut vm.objs[vm.stack[a + 3] as usize].body {
                v[at as usize..][..y - x].copy_from_slice(&s[x..y]);
            }
            Ok(0)
        };
        "Ljava/lang/System;getenv(Ljava/lang/String;)Ljava/lang/String;" => |vm, a| {
            let n = vm.text(vm.stack[a])?;
            match std::env::var(n) {
                Ok(v) => Ok(vm.string(&v) as u64),
                Err(_) => Ok(0),
            }
        };

        "Ljava/lang/StringBuilder;<init>()V" => |_, _| Ok(0);
        "Ljava/lang/StringBuilder;<init>(I)V" => |_, _| Ok(0);
        "Ljava/lang/StringBuilder;<init>(Ljava/lang/String;)V" => |vm, a| { let s = vm.text(vm.stack[a + 1])?; append(vm, a, &s) };
        "Ljava/lang/StringBuilder;append(Ljava/lang/String;)Ljava/lang/StringBuilder;" => |vm, a| {
            let s = if vm.stack[a + 1] == 0 { "null".encode_utf16().collect::<Vec<_>>().into() } else { vm.units(vm.stack[a + 1])? };
            builder(vm, a).extend_from_slice(&s);
            Ok(vm.stack[a] as u64)
        };
        "Ljava/lang/StringBuilder;append(C)Ljava/lang/StringBuilder;" => |vm, a| { let c = vm.stack[a + 1] as u16; builder(vm, a).push(c); Ok(vm.stack[a] as u64) };
        "Ljava/lang/StringBuilder;append(I)Ljava/lang/StringBuilder;" => |vm, a| { let s = (vm.stack[a + 1] as i32).to_string(); append(vm, a, &s) };
        "Ljava/lang/StringBuilder;append(J)Ljava/lang/StringBuilder;" => |vm, a| { let s = (wide(vm, a + 1) as i64).to_string(); append(vm, a, &s) };
        "Ljava/lang/StringBuilder;length()I" => |vm, a| Ok(builder(vm, a).len() as u64);
        "Ljava/lang/StringBuilder;toString()Ljava/lang/String;" => |vm, a| { let s = builder(vm, a).as_slice().into(); Ok(vm.string16(s) as u64) };
        "Ljava/lang/StringBuilder;charAt(I)C" => |vm, a| {
            let i = vm.stack[a + 1];
            let n = builder(vm, a).len();
            range(vm, i, i.wrapping_add(1), n)?;
            Ok(builder(vm, a)[i as usize] as u64)
        };
        "Ljava/lang/StringBuilder;setCharAt(IC)V" => |vm, a| {
            let (i, c, n) = (vm.stack[a + 1], vm.stack[a + 2] as u16, builder(vm, a).len());
            range(vm, i, i.wrapping_add(1), n)?;
            builder(vm, a)[i as usize] = c;
            Ok(0)
        };
        "Ljava/lang/StringBuilder;replace(IILjava/lang/String;)Ljava/lang/StringBuilder;" => |vm, a| {
            let s = vm.units(vm.stack[a + 3])?;
            let n = builder(vm, a).len();
            let end = (vm.stack[a + 2] as i32).min(n as i32) as u32;
            let (x, y) = range(vm, vm.stack[a + 1], end, n)?;
            builder(vm, a).splice(x..y, s.iter().copied());
            Ok(vm.stack[a] as u64)
        };
        "Ljava/lang/StringBuilder;setLength(I)V" => |vm, a| { let n = vm.stack[a + 1] as usize; builder(vm, a).resize(n, 0); Ok(0) };
        "Ljava/lang/StringBuilder;reverse()Ljava/lang/StringBuilder;" => |vm, a| { builder(vm, a).reverse(); Ok(vm.stack[a] as u64) };

        "Ljava/lang/Integer;parseInt(Ljava/lang/String;)I" => |vm, a| int(parsed(vm, a)?);
        "Ljava/lang/Long;parseLong(Ljava/lang/String;)J" => |vm, a| Ok(parsed::<i64>(vm, a)? as u64);
        "Ljava/lang/Double;parseDouble(Ljava/lang/String;)D" => |vm, a| {
            let s = vm.text(vm.stack[a])?;
            // Java also takes "1.5f"; Rust also takes "inf".
            let t = s.trim();
            let t = if t.len() > 1 { t.strip_suffix(['f', 'F', 'd', 'D']).unwrap_or(t) } else { t };
            let word = t.trim_start_matches(['+', '-']).starts_with(|c: char| c.is_alphabetic());
            match t.parse::<f64>() {
                Ok(v) if !word || t.ends_with("Infinity") || t.ends_with("NaN") => Ok(v.to_bits()),
                _ => Err(vm.throw("Ljava/lang/NumberFormatException;", &format!("For input string: \"{s}\""))),
            }
        };
        "Ljava/lang/Double;toString(D)Ljava/lang/String;" => |vm, a| { let v = d(vm, a); let s = java_number(format!("{v}"), format!("{v:e}"), v); Ok(vm.string(&s) as u64) };
        "Ljava/lang/Double;doubleToRawLongBits(D)J" => |vm, a| Ok(wide(vm, a));
        "Ljava/lang/Double;longBitsToDouble(J)D" => |vm, a| Ok(wide(vm, a));
        "Ljava/lang/Double;fixed(DI)Ljava/lang/String;" => |vm, a| { let s = fixed(d(vm, a), vm.stack[a + 2] as usize & 63); Ok(vm.string(&s) as u64) };
        "Ljava/lang/Float;toString(F)Ljava/lang/String;" => |vm, a| { let v = f(vm, a); let s = java_number(format!("{v}"), format!("{v:e}"), v as f64); Ok(vm.string(&s) as u64) };
        "Ljava/lang/Float;floatToRawIntBits(F)I" => |vm, a| Ok(vm.stack[a] as u64);
        "Ljava/lang/Float;intBitsToFloat(I)F" => |vm, a| Ok(vm.stack[a] as u64);
        "Ljava/lang/Character;isLetter(C)Z" => |vm, a| Ok(char::from_u32(vm.stack[a]).is_some_and(char::is_alphabetic) as u64);
        "Ljava/lang/Character;toUpperCase(C)C" => |vm, a| Ok(char::from_u32(vm.stack[a]).map_or(vm.stack[a], |c| c.to_uppercase().next().unwrap() as u32) as u64);
        "Ljava/lang/Character;toLowerCase(C)C" => |vm, a| Ok(char::from_u32(vm.stack[a]).map_or(vm.stack[a], |c| c.to_lowercase().next().unwrap() as u32) as u64);

        "Ljava/lang/Math;sin(D)D" => |vm, a| Ok(d(vm, a).sin().to_bits());
        "Ljava/lang/Math;cos(D)D" => |vm, a| Ok(d(vm, a).cos().to_bits());
        "Ljava/lang/Math;tan(D)D" => |vm, a| Ok(d(vm, a).tan().to_bits());
        "Ljava/lang/Math;asin(D)D" => |vm, a| Ok(d(vm, a).asin().to_bits());
        "Ljava/lang/Math;acos(D)D" => |vm, a| Ok(d(vm, a).acos().to_bits());
        "Ljava/lang/Math;atan(D)D" => |vm, a| Ok(d(vm, a).atan().to_bits());
        "Ljava/lang/Math;atan2(DD)D" => |vm, a| Ok(d(vm, a).atan2(d(vm, a + 2)).to_bits());
        "Ljava/lang/Math;pow(DD)D" => |vm, a| Ok(d(vm, a).powf(d(vm, a + 2)).to_bits());
        "Ljava/lang/Math;sqrt(D)D" => |vm, a| Ok(d(vm, a).sqrt().to_bits());
        "Ljava/lang/Math;exp(D)D" => |vm, a| Ok(d(vm, a).exp().to_bits());
        "Ljava/lang/Math;log(D)D" => |vm, a| Ok(d(vm, a).ln().to_bits());
        "Ljava/lang/Math;log10(D)D" => |vm, a| Ok(d(vm, a).log10().to_bits());
        "Ljava/lang/Math;floor(D)D" => |vm, a| Ok(d(vm, a).floor().to_bits());
        "Ljava/lang/Math;ceil(D)D" => |vm, a| Ok(d(vm, a).ceil().to_bits());
        "Ljava/lang/Math;rint(D)D" => |vm, a| Ok(d(vm, a).round_ties_even().to_bits());

        "Lopti/Native;log(Ljava/lang/String;)V" => |vm, a| { 
            let s = vm.text(vm.stack[a])?;
            if vm.host.console {
                println!("{s}");
            } else {
                s.lines().for_each(|l| optikit::log!("app: {l}"));
            }
            Ok(0)
        };
        "Lopti/Native;sleepUntil(J)V" => |vm, a| vm.sleep_until(wide(vm, a));
        "Lopti/Native;wait(Ljava/lang/Object;J)V" => |vm, a| vm.object_wait(vm.stack[a], wide(vm, a + 1));
        "Lopti/Native;holdsLock(Ljava/lang/Object;)Z" => |vm, a| Ok(vm.holds(vm.stack[a]) as u64);
        "Lopti/Native;utcOffset()I" => |vm, _| Ok(vm.host.utc_offset as u32 as u64);
        "Lopti/Native;asksFor(Ljava/lang/String;)Z" => |vm, a| { let p = vm.text(vm.stack[a])?; Ok(vm.host.permissions.contains(&p) as u64) };
        "Landroid/os/Process;myPid()I" => |_, _| Ok(std::process::id() as u64);
        "Landroid/os/Process;myUid()I" => |_, _| Ok(unsafe { libc::getuid() } as u64);
        "Lopti/Native;wake()V" => |vm, _| { vm.host.wake = true; Ok(0) };
        "Lopti/Native;crash(Ljava/lang/Throwable;)V" => |vm, a| {
            let s = vm.describe(vm.stack[a]);
            if vm.host.console { println!("{s}") } else { s.lines().for_each(|l| optikit::log!("opti-dex: {l}")) }
            std::process::exit(1)
        };
        "Ljava/lang/Object;notify()V" => |vm, a| { vm.notify(vm.stack[a], false)?; Ok(0) };
        "Ljava/lang/Object;notifyAll()V" => |vm, a| { vm.notify(vm.stack[a], true)?; Ok(0) };
        "Ljava/lang/Thread;current()Ljava/lang/Thread;" => |vm, _| Ok(vm.threads[vm.cur].object as u64);
        "Ljava/lang/Thread;begin(Ljava/lang/Thread;)V" => |vm, a| {
            let c = vm.class("Ljava/lang/Thread;")?;
            let m = vm.find(c, "run0", "()V").unwrap();
            vm.spawn(vm.stack[a], m)?;
            Ok(0)
        };
        "Ljava/lang/Thread;yield()V" => |vm, _| vm.yield_now();
        "Ljava/lang/Thread;interrupted()Z" => |vm, _| Ok(vm.was_interrupted() as u64);
        // The main thread is null here.
        "Ljava/lang/Thread;interrupt(Ljava/lang/Thread;)V" => |vm, a| { vm.interrupt(vm.stack[a]); Ok(0) };
        "Ljava/lang/Thread;isInterrupted(Ljava/lang/Thread;)Z" => |vm, a| Ok(vm.interrupted(vm.stack[a]) as u64);
        "Lopti/Native;enumValues(Ljava/lang/Class;)[Ljava/lang/Object;" => enum_values;
        "Lopti/Native;create(Ljava/lang/Class;Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;" => create;
        // Shown at once; the shell keeps it until it is taken back.
        "Lopti/Native;notify(ILjava/lang/String;Ljava/lang/String;)V" => |vm, a| {
            let (title, text) = (vm.text(vm.stack[a + 1])?, vm.text(vm.stack[a + 2])?);
            vm.host.notices.push(AppMsg::Notify { id: vm.stack[a], at: 0, title, text });
            Ok(0)
        };
        "Lopti/Native;unnotify(I)V" => |vm, a| { vm.host.notices.push(AppMsg::CancelNotify { id: vm.stack[a] }); Ok(0) };
        "Lopti/Native;packageName()Ljava/lang/String;" => |vm, _| { let p = vm.host.package.clone(); Ok(vm.string(&p) as u64) };
        "Lopti/Native;application()Ljava/lang/String;" => |vm, _| match vm.host.application.clone() {
            Some(p) => Ok(vm.string(&p) as u64),
            None => Ok(0),
        };
        "Lopti/Native;density()F" => |vm, _| bits(vm.host.dens);
        "Lopti/Native;dark()Z" => |vm, _| Ok(vm.host.screen.dark as u64);
        "Lopti/Native;language()Ljava/lang/String;" => |vm, _| { let l = vm.host.screen.lang.clone(); Ok(vm.string(&l) as u64) };
        "Lopti/Native;clip(FFFF)V" => |vm, a| {
            let (l, t) = (f(vm, a).round() as i32, f(vm, a + 1).round() as i32);
            vm.host.clip = Rect::new(l, t, f(vm, a + 2).round() as i32 - l, f(vm, a + 3).round() as i32 - t);
            Ok(0)
        };
        "Lopti/Native;rect(FFFFFI)V" => rect;
        "Lopti/Native;line(FFFFFI)V" => |vm, a| {
            let op = Op::Line { x0: f(vm, a), y0: f(vm, a + 1), x1: f(vm, a + 2), y1: f(vm, a + 3), w: f(vm, a + 4), c: vm.stack[a + 5] };
            draw(vm, op)
        };
        "Lopti/Native;arc(FFFFFFI)V" => |vm, a| {
            let op = Op::Arc { cx: f(vm, a), cy: f(vm, a + 1), r: f(vm, a + 2), w: f(vm, a + 3), a0: f(vm, a + 4), a1: f(vm, a + 5), c: vm.stack[a + 6] };
            draw(vm, op)
        };
        "Lopti/Native;array(I)[Ljava/lang/String;" => array;
        "Lopti/Native;fill([F[II)V" => fill;
        "Lopti/Native;text(Ljava/lang/String;FFFII)V" => text;
        "Lopti/Native;textWidth(Ljava/lang/String;FI)F" => |vm, a| {
            let s = vm.text(vm.stack[a])?;
            let sz = f(vm, a + 1).round().clamp(1.0, 1000.0) as u16;
            bits(font::width(STYLES[vm.stack[a + 2] as usize & 3], sz, &s))
        };
        "Lopti/Native;wrap(Ljava/lang/String;FIF)[I" => wrap;
        "Lopti/Native;toast(Ljava/lang/String;)V" => |vm, a| { let s = vm.text(vm.stack[a])?; vm.host.toasts.push(s); Ok(0) };
        "Lopti/Native;finish()V" => |vm, _| { vm.host.finished = true; Ok(0) };
        "Lopti/Native;keyboard(Z)V" => |vm, a| { vm.host.keyboard = vm.stack[a] != 0; Ok(0) };
        "Lopti/Native;resource(I)Ljava/lang/String;" => resource;
        "Lopti/Native;xml(II)[Ljava/lang/String;" => xml;
        "Lopti/Native;theme(IIZ)I" => theme;
        "Lopti/Native;themeAttr(II)Ljava/lang/String;" => theme_attr;
        "Lopti/Native;styled(III)[Ljava/lang/String;" => styled;
        "Lopti/Native;manifest()[Ljava/lang/String;" => |vm, _| {
            let mut v = Vec::new();
            if let Some(m) = &vm.host.manifest {
                flatten(&vm.host, 0, m, &mut v);
            }
            strings(vm, &v)
        };
        "Lopti/Native;resourceName(I)Ljava/lang/String;" => |vm, a| match vm.host.res.name(vm.stack[a]) {
            Some(n) => Ok(vm.string(&n) as u64),
            None => Ok(0),
        };
        "Lopti/Native;resourceId(Ljava/lang/String;Ljava/lang/String;)I" => |vm, a| {
            let (n, t) = (vm.text(vm.stack[a])?, vm.text(vm.stack[a + 1])?);
            Ok(vm.host.res.id(&t, &n).unwrap_or(0) as u64)
        };
        "Lopti/Native;appTheme()I" => |vm, _| Ok(vm.host.theme as u64);
        "Lopti/Native;file(I)Ljava/lang/String;" => |vm, a| {
            let h = &vm.host;
            let f = h.zip.as_ref().and_then(|z| h.res.file(vm.stack[a], &h.screen, z));
            match f {
                Some((p, _)) => Ok(vm.string(&p) as u64),
                None => Ok(0),
            }
        };
        "Lopti/Native;spans(Ljava/lang/String;)[Ljava/lang/String;" => |vm, a| {
            let s = vm.text(vm.stack[a])?;
            let Some(v) = vm.host.res.spans.get(&s) else { return Ok(0) };
            let v: Vec<String> = v.iter().flat_map(|v| [v.0.clone(), v.1.to_string(), (v.2 + 1).to_string()]).collect();
            strings(vm, &v)
        };
        "Lopti/Native;fileDensity(I)I" => |vm, a| {
            let h = &vm.host;
            let f = h.zip.as_ref().and_then(|z| h.res.file(vm.stack[a], &h.screen, z));
            Ok(f.map_or(0, |f| f.1) as u64)
        };
        "Lopti/Native;zipRead(Ljava/lang/String;)[B" => |vm, a| {
            let n = vm.text(vm.stack[a])?;
            let Some(b) = vm.host.zip.as_ref().and_then(|z| z.read(&n).ok()) else { return Ok(0) };
            let c = vm.class("[B")?;
            Ok(vm.alloc(c, Body::Bytes(b.into_iter().map(|v| v as i8).collect())) as u64)
        };
        "Lopti/Native;zipList(Ljava/lang/String;)[Ljava/lang/String;" => |vm, a| {
            let n = vm.text(vm.stack[a])?;
            let v = vm.host.zip.as_ref().map_or(vec![], |z| z.list(&n));
            strings(vm, &v)
        };
        "Lopti/Native;readFile(Ljava/lang/String;)Ljava/lang/String;" => |vm, a| {
            let n = file_name(vm, a)?;
            match std::fs::read_to_string(n) {
                Ok(s) => Ok(vm.string(&s) as u64),
                Err(_) => Ok(0),
            }
        };
        "Lopti/Native;writeFile(Ljava/lang/String;Ljava/lang/String;)Z" => |vm, a| {
            let n = file_name(vm, a)?;
            let s = vm.text(vm.stack[a + 1])?;
            let tmp = format!("{n}.tmp");
            Ok(std::fs::write(&tmp, s).and_then(|_| std::fs::rename(&tmp, &n)).is_ok() as u64)
        };
    }
}

#[cfg(test)]
mod tests {
    use super::*;
    #[test]
    fn java_doubles() {
        let j = |v: f64| java_number(format!("{v}"), format!("{v:e}"), v);
        for (v, s) in [(1.0, "1.0"), (0.1, "0.1"), (1e7, "1.0E7"), (1.5e-5, "1.5E-5"), (-0.0, "-0.0"), (123456.789, "123456.789")] {
            assert_eq!(j(v), s);
        }
    }
    #[test]
    fn fixed_rounds_half_up() {
        for (v, n, s) in [(9876543.215, 2, "9876543.22"), (0.5, 0, "1"), (-9.999, 2, "-10.00"), (2.0, 3, "2.000"), (0.1, 0, "0"), (99.95, 1, "100.0")] {
            assert_eq!(fixed(v, n), s);
        }
    }
    #[test]
    fn packed_dimensions() {
        // 16dp and 1.5sp as aapt encodes them
        assert_eq!(dimension(0x00001001, 2.0), 32.0);
        assert_eq!(dimension(0x0000c012, 2.0), 3.0);
    }
    #[test]
    fn substring_search() {
        let u = |s: &str| s.encode_utf16().collect::<Vec<_>>();
        assert_eq!(find(&u("abcabc"), &u("bc"), 2), 4);
        assert_eq!(find(&u("abc"), &u(""), 9), 3);
        assert_eq!(find(&u("a"), &u("abc"), 0), -1);
    }
}
