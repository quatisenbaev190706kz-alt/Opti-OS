//! What java.lang.Class, java.lang.reflect and annotations need of the VM.
//! Values travel as two arrays, `bits` for the primitive ones and `refs` for
//! the others; the Java side puts them in and out of their boxes.

use crate::dex::{Note, On, Value};
use crate::native::{natives, NativeFn};
use crate::vm::{pretty, Body, ClassId, Method, MethodId, Ref, Vm, ACC_ABSTRACT, ACC_INTERFACE, ACC_STATIC, R, TAIL};
use std::collections::HashMap;
use std::rc::Rc;

fn class_at(vm: &mut Vm, i: usize) -> R<ClassId> {
    match vm.stack[i] {
        0 => Err(vm.throw("Ljava/lang/NullPointerException;", "class")),
        r => match vm.objs[r as usize].body {
            Body::Class(c) => Ok(c),
            _ => unreachable!(),
        },
    }
}

fn named(vm: &mut Vm, a: usize) -> R<u64> {
    let n = vm.text(vm.stack[a])?;
    let c = vm.class(&n)?;
    Ok(vm.mirror(c) as u64)
}

fn objects(vm: &mut Vm, class: &str, v: Vec<Ref>) -> R<Ref> {
    let c = vm.class(class)?;
    Ok(vm.alloc(c, Body::Refs(v)))
}

fn ints(vm: &mut Vm, v: Vec<u32>) -> R<Ref> {
    let c = vm.class("[I")?;
    Ok(vm.alloc(c, Body::Ints(v)))
}

/// The types in the brackets of a signature.
pub fn parameters(sig: &str) -> Vec<&str> {
    let mut v = Vec::new();
    let mut s = &sig[1..];
    while !s.starts_with(')') && !s.is_empty() {
        let dims = s.len() - s.trim_start_matches('[').len();
        let n = dims + if s[dims..].starts_with('L') { s[dims..].find(';').map_or(s.len() - dims, |i| i + 1) } else { 1 };
        v.push(&s[..n]);
        s = &s[n..];
    }
    v
}

/// Name, signature or type, and [number for the VM, flags] of each member.
/// 0 are fields, 1 methods, 2 constructors.
fn members(vm: &mut Vm, a: usize) -> R<u64> {
    let c = class_at(vm, a)?;
    let kind = vm.stack[a + 1];
    let class = &vm.classes[c as usize];
    let mut l: Vec<(Rc<str>, Rc<str>, u32, u32)> = Vec::new();
    if kind == 0 {
        let own = class.instance.iter().filter(|f| f.class == c);
        l.extend(class.statics.iter().chain(own).map(|f| (f.name.clone(), f.ty.clone(), f.slot as u32, f.flags)));
    } else {
        let mut ids: Vec<MethodId> = class.methods.values().copied().collect();
        ids.sort();
        for i in ids {
            let m = &vm.methods[i as usize];
            if &*m.name != "<clinit>" && (&*m.name == "<init>") == (kind == 2) {
                l.push((m.name.clone(), m.sig.clone(), i, m.flags));
            }
        }
    }
    let mut out = Vec::new();
    for (name, ty, id, flags) in l {
        out.push(vm.string(&name));
        out.push(vm.string(&ty));
        out.push(ints(vm, vec![id, flags])?);
    }
    Ok(objects(vm, "[Ljava/lang/Object;", out)? as u64)
}

/// The class, name, signature and flags of a method.
fn method(vm: &mut Vm, a: usize) -> R<u64> {
    let i = vm.stack[a];
    let m = &vm.methods[i as usize];
    let (c, name, sig, flags) = (m.class, m.name.clone(), m.sig.clone(), m.flags);
    let v = vec![vm.mirror(c), vm.string(&name), vm.string(&sig), ints(vm, vec![i, flags])?];
    Ok(objects(vm, "[Ljava/lang/Object;", v)? as u64)
}

// --- fields: (class, static, slot, object) ---

fn read(vm: &mut Vm, a: usize) -> R<u64> {
    let (c, fixed, slot, o) = (class_at(vm, a)?, vm.stack[a + 1] != 0, vm.stack[a + 2] as usize, vm.stack[a + 3]);
    if fixed {
        vm.init_class(c)?;
        return Ok(vm.classes[c as usize].static_vals[slot]);
    }
    match &vm.objs[o as usize].body {
        Body::Fields(f) => Ok(f[slot]),
        _ => Ok(0),
    }
}

fn write(vm: &mut Vm, a: usize, v: u64) -> R<u64> {
    let (c, fixed, slot, o) = (class_at(vm, a)?, vm.stack[a + 1] != 0, vm.stack[a + 2] as usize, vm.stack[a + 3]);
    if fixed {
        vm.init_class(c)?;
        vm.classes[c as usize].static_vals[slot] = v;
    } else if let Body::Fields(f) = &mut vm.objs[o as usize].body {
        f[slot] = v;
    }
    Ok(0)
}

// --- calls ---

/// (method, this, bits, refs): goes on with that method.
fn invoke(vm: &mut Vm, a: usize) -> R<u64> {
    let (mut id, this, bits, refs) = (vm.stack[a], vm.stack[a + 1], vm.stack[a + 2], vm.stack[a + 3]);
    let m = &vm.methods[id as usize];
    let (c, name, sig, flags) = (m.class, m.name.clone(), m.sig.clone(), m.flags);
    let mut v = Vec::new();
    if flags & ACC_STATIC != 0 {
        vm.init_class(c)?;
    } else {
        v.push(this);
        let of = vm.objs[this as usize].class;
        if vm.classes[c as usize].flags & ACC_INTERFACE != 0 {
            id = vm.dispatch(of, &name, &sig).unwrap_or(id);
        } else if &*name != "<init>" {
            // A private method is in no table.
            let slot = vm.classes[c as usize].vindex.get(&(name, sig.clone())).copied();
            id = slot.filter(|_| flags & 2 == 0).map_or(id, |s| vm.classes[of as usize].vtable[s as usize]);
        }
    }
    let (Body::Longs(bits), Body::Refs(refs)) = (&vm.objs[bits as usize].body, &vm.objs[refs as usize].body) else { unreachable!() };
    for (i, t) in parameters(&sig).into_iter().enumerate() {
        match t.as_bytes()[0] {
            b'L' | b'[' => v.push(refs[i]),
            b'J' | b'D' => v.extend([bits[i] as u32, (bits[i] >> 32) as u32]),
            _ => v.push(bits[i] as u32),
        }
    }
    vm.stack[a..a + v.len()].copy_from_slice(&v);
    vm.tail = id;
    Err(TAIL)
}

/// An object without having run a constructor.
fn allocate(vm: &mut Vm, a: usize) -> R<u64> {
    let c = class_at(vm, a)?;
    vm.init_class(c)?;
    let k = &vm.classes[c as usize];
    if k.flags & (ACC_ABSTRACT | ACC_INTERFACE) != 0 || k.elem.is_some() || k.name.len() == 1 {
        let n = pretty(&k.name.clone());
        return Err(vm.throw("Ljava/lang/InstantiationException;", &format!("Can't instantiate abstract class {n}")));
    }
    Ok(vm.new_object(c) as u64)
}

// --- proxies ---

/// What every method of a proxy does: hands its arguments to
/// Proxy.opti$…(proxy, method, bits, refs).
fn proxied(vm: &mut Vm, a: usize) -> R<u64> {
    let m = &vm.methods[vm.native as usize];
    let (sig, stands_for) = (m.sig.clone(), m.idx);
    let (mut bits, mut refs, mut at) = (Vec::new(), Vec::new(), a + 1);
    for t in parameters(&sig) {
        let (w, k) = (vm.stack[at] as u64, t.as_bytes()[0]);
        let r = matches!(k, b'L' | b'[');
        let wide = matches!(k, b'J' | b'D');
        bits.push(if r { 0 } else if wide { w | (vm.stack[at + 1] as u64) << 32 } else { w });
        refs.push(if r { w as Ref } else { 0 });
        at += 1 + wide as usize;
    }
    let (name, ret) = match &sig[sig.find(')').unwrap() + 1..] {
        "V" => ("opti$void", "V"),
        "J" | "D" => ("opti$wide", "J"),
        t if t.starts_with(['L', '[']) => ("opti$ref", "Ljava/lang/Object;"),
        _ => ("opti$int", "I"),
    };
    let c = vm.class("[J")?;
    let bits = vm.alloc(c, Body::Longs(bits));
    let refs = objects(vm, "[Ljava/lang/Object;", refs)?;
    let c = vm.class("Ljava/lang/reflect/Proxy;")?;
    vm.tail = vm.find(c, name, &format!("(Ljava/lang/reflect/Proxy;I[J[Ljava/lang/Object;){ret}")).unwrap();
    let args = [vm.stack[a], stands_for, bits, refs];
    vm.stack[a..a + 4].copy_from_slice(&args);
    Err(TAIL)
}

/// (name, interfaces): a class whose methods all end up in `proxied`.
fn proxy(vm: &mut Vm, a: usize) -> R<u64> {
    let name = format!("L{};", vm.text(vm.stack[a])?.replace('.', "/"));
    let Body::Refs(l) = &vm.objs[vm.stack[a + 1] as usize].body else { unreachable!() };
    let ifs: Vec<ClassId> = l.iter().map(|r| if let Body::Class(c) = vm.objs[*r as usize].body { c } else { unreachable!() }).collect();
    let sup = vm.class("Ljava/lang/reflect/Proxy;")?;
    let object = vm.class("Ljava/lang/Object;")?;
    let id = vm.add_class(name.as_str().into(), Some(sup), ifs.clone());
    let mut todo: Vec<MethodId> = [("hashCode", "()I"), ("equals", "(Ljava/lang/Object;)Z"), ("toString", "()Ljava/lang/String;")]
        .iter()
        .filter_map(|(n, s)| vm.find(object, n, s))
        .collect();
    let mut all = ifs;
    let mut i = 0;
    while i < all.len() {
        let c = &vm.classes[all[i] as usize];
        let mut own: Vec<MethodId> = c.methods.values().copied().collect();
        own.sort();
        todo.extend(own);
        let more: Vec<ClassId> = c.interfaces.iter().filter(|c| !all.contains(c)).copied().collect();
        all.extend(more);
        i += 1;
    }
    for of in todo {
        let m = &vm.methods[of as usize];
        let key = (m.name.clone(), m.sig.clone());
        if m.flags & ACC_STATIC != 0 || vm.classes[id as usize].methods.contains_key(&key) {
            continue;
        }
        let new = Method { class: id, name: key.0.clone(), sig: key.1.clone(), flags: 0x11, ins: m.ins, code: None, native: Some(proxied), dex: 0, idx: of };
        let mid = vm.methods.len() as MethodId;
        vm.methods.push(new);
        let c = &mut vm.classes[id as usize];
        c.methods.insert(key.clone(), mid);
        Vm::put_virtual(c, key, mid);
    }
    Ok(vm.mirror(id) as u64)
}

// --- annotations ---

pub fn boxed(vm: &mut Vm, kind: char, bits: u64) -> R<Ref> {
    let name = match kind {
        'Z' => "Boolean",
        'B' => "Byte",
        'C' => "Character",
        'S' => "Short",
        'I' => "Integer",
        'J' => "Long",
        'F' => "Float",
        _ => "Double",
    };
    let c = vm.class(&format!("Ljava/lang/{name};"))?;
    let o = vm.new_object(c);
    vm.set_field(o, "value", bits);
    Ok(o)
}

fn value(vm: &mut Vm, d: usize, v: &Value) -> R<Ref> {
    Ok(match v {
        Value::Null => 0,
        Value::Bits(k, b) => boxed(vm, *k, *b)?,
        Value::Str(i) => vm.dex_string(d, *i),
        Value::Type(i) => {
            // The class may be missing here; then its name has to do.
            let n = vm.dexes[d].dex.types[*i as usize].clone();
            match vm.class(&n) {
                Ok(c) => vm.mirror(c),
                Err(_) => vm.string(&n),
            }
        }
        Value::Enum(i) => {
            let (c, s) = vm.field_ref(d, *i, true)?;
            vm.init_class(c)?;
            vm.classes[c as usize].static_vals[s] as Ref
        }
        Value::Method(i) => {
            let m = vm.method_ref(d, *i)?.method;
            let m = &vm.methods[m as usize];
            let s = format!("{}{}", m.name, m.sig);
            vm.string(&s)
        }
        Value::Array(l) => {
            let v = l.iter().map(|x| value(vm, d, x)).collect::<R<Vec<_>>>()?;
            objects(vm, "[Ljava/lang/Object;", v)?
        }
        Value::Note(n) => note(vm, d, n)?,
    })
}

fn note(vm: &mut Vm, d: usize, n: &Note) -> R<Ref> {
    let mut v = Vec::new();
    for (name, x) in &n.values {
        v.push(vm.dex_string(d, *name));
        v.push(value(vm, d, x)?);
    }
    let v = objects(vm, "[Ljava/lang/Object;", v)?;
    let ty = vm.dexes[d].dex.types[n.ty as usize].clone();
    let ty = vm.string(&ty);
    let c = vm.class("Lopti/Note;")?;
    let o = vm.new_object(c);
    vm.set_field(o, "visibility", n.visibility as u64);
    vm.set_field(o, "type", ty as u64);
    vm.set_field(o, "values", v as u64);
    Ok(o)
}

/// (class, kind, number): the annotations on the class (-1) or a member; the
/// kinds are those of `members`, and 3 are those of all parameters.
fn notes(vm: &mut Vm, a: usize) -> R<u64> {
    let (c, kind, id) = (class_at(vm, a)?, vm.stack[a + 1] as i32, vm.stack[a + 2] as usize);
    let class = &vm.classes[c as usize];
    let Some((d, def)) = class.def else { return Ok(objects(vm, "[Lopti/Note;", vec![])? as u64) };
    let dex = &vm.dexes[d].dex;
    let r = match kind {
        -1 => dex.notes(def, On::Class),
        // The same slot may be a static field and one of an object.
        0 | 4 => {
            let f = if kind == 4 { &class.statics } else { &class.instance };
            dex.notes(def, On::Field(f[id].idx))
        }
        3 => {
            let l = dex.parameter_notes(def, vm.methods[id].idx).unwrap_or_default();
            let mut out = Vec::new();
            for p in &l {
                let v = p.iter().map(|n| note(vm, d, n)).collect::<R<Vec<_>>>()?;
                out.push(objects(vm, "[Lopti/Note;", v)?);
            }
            return Ok(objects(vm, "[Ljava/lang/Object;", out)? as u64);
        }
        _ => dex.notes(def, On::Method(vm.methods[id].idx)),
    };
    let v = r.unwrap_or_default().iter().map(|n| note(vm, d, n)).collect::<R<Vec<_>>>()?;
    Ok(objects(vm, "[Lopti/Note;", v)? as u64)
}

pub fn table() -> HashMap<&'static str, NativeFn> {
    natives! {
        // By its descriptor: "I", "[Ljava/lang/String;"
        "Ljava/lang/Class;of(Ljava/lang/String;)Ljava/lang/Class;" => named;
        "Lopti/Mirror;type(Ljava/lang/String;)Ljava/lang/Class;" => named;
        "Ljava/lang/Class;descriptor()Ljava/lang/String;" => |vm, a| {
            let c = class_at(vm, a)?;
            let n = vm.classes[c as usize].name.clone();
            Ok(vm.string(&n) as u64)
        };
        "Ljava/lang/Class;initialize()V" => |vm, a| {
            let c = class_at(vm, a)?;
            vm.init_class(c)?;
            Ok(0)
        };
        "Ljava/lang/Class;flags()I" => |vm, a| { let c = class_at(vm, a)?; Ok(vm.classes[c as usize].flags as u64) };
        // 0 of the framework, 1 of the app, 2 made here
        "Ljava/lang/Class;origin()I" => |vm, a| {
            let c = class_at(vm, a)?;
            Ok(vm.classes[c as usize].def.map_or(2, |d| (d.0 > 0) as u64))
        };
        "Ljava/lang/Class;getSuperclass()Ljava/lang/Class;" => |vm, a| {
            let c = class_at(vm, a)?;
            let c = &vm.classes[c as usize];
            let s = c.superclass.filter(|_| c.flags & ACC_INTERFACE == 0);
            Ok(s.map_or(0, |s| vm.mirror(s)) as u64)
        };
        "Ljava/lang/Class;getInterfaces()[Ljava/lang/Class;" => |vm, a| {
            let c = class_at(vm, a)?;
            let v = vm.classes[c as usize].interfaces.clone().into_iter().map(|i| vm.mirror(i)).collect();
            Ok(objects(vm, "[Ljava/lang/Class;", v)? as u64)
        };
        "Ljava/lang/Class;isAssignableFrom(Ljava/lang/Class;)Z" => |vm, a| {
            let (to, from) = (class_at(vm, a)?, class_at(vm, a + 1)?);
            Ok(vm.assignable(from, to) as u64)
        };
        "Ljava/lang/ref/ReferenceQueue;cleared()Ljava/lang/ref/Reference;" => |vm, _| Ok(vm.cleared.pop().unwrap_or(0) as u64);
        "Lopti/Mirror;members(Ljava/lang/Class;I)[Ljava/lang/Object;" => members;
        "Lopti/Mirror;method(ILjava/lang/Object;)[Ljava/lang/Object;" => method;
        "Lopti/Mirror;notes(Ljava/lang/Class;IILjava/lang/Object;)[Ljava/lang/Object;" => notes;
        "Lopti/Mirror;allocate(Ljava/lang/Class;)Ljava/lang/Object;" => allocate;
        "Lopti/Mirror;proxy(Ljava/lang/String;[Ljava/lang/Class;)Ljava/lang/Class;" => proxy;
        "Lopti/Mirror;bits(Ljava/lang/Class;ZILjava/lang/Object;)J" => read;
        "Lopti/Mirror;ref(Ljava/lang/Class;ZILjava/lang/Object;)Ljava/lang/Object;" => read;
        "Lopti/Mirror;setBits(Ljava/lang/Class;ZILjava/lang/Object;J)V" => |vm, a| {
            let v = vm.stack[a + 4] as u64 | (vm.stack[a + 5] as u64) << 32;
            write(vm, a, v)
        };
        "Lopti/Mirror;setRef(Ljava/lang/Class;ZILjava/lang/Object;Ljava/lang/Object;)V" => |vm, a| { let v = vm.stack[a + 4] as u64; write(vm, a, v) };
        "Lopti/Mirror;callVoid(ILjava/lang/Object;[J[Ljava/lang/Object;)V" => invoke;
        "Lopti/Mirror;callInt(ILjava/lang/Object;[J[Ljava/lang/Object;)I" => invoke;
        "Lopti/Mirror;callWide(ILjava/lang/Object;[J[Ljava/lang/Object;)J" => invoke;
        "Lopti/Mirror;callRef(ILjava/lang/Object;[J[Ljava/lang/Object;)Ljava/lang/Object;" => invoke;
    }
}

#[cfg(test)]
mod tests {
    #[test]
    fn splits_parameters() {
        assert_eq!(super::parameters("(I[[JLa/b;[Lc;D)V"), ["I", "[[J", "La/b;", "[Lc;", "D"]);
        assert!(super::parameters("()V").is_empty());
    }
}
