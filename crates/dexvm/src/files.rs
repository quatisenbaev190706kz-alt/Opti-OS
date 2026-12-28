//! Files behind java.io.File and the file streams. What an app can reach is
//! decided by the kernel; paths without a leading / start in its own directory.

use crate::native::{strings, NativeFn};
use crate::vm::{Body, Ref, Vm, R};
use std::collections::HashMap;
use std::fs::{self, File};
use std::io::{ErrorKind, Read, Seek, SeekFrom, Write};

/// Open files by their java.io.FileDescriptor; closed when that is collected.
pub type Files = HashMap<Ref, File>;

fn io(vm: &mut Vm, e: std::io::Error) -> Ref {
    let m = match e.kind() {
        ErrorKind::NotFound => "ENOENT (No such file or directory)".into(),
        ErrorKind::PermissionDenied => "EACCES (Permission denied)".into(),
        ErrorKind::StorageFull => "ENOSPC (No space left on device)".into(),
        ErrorKind::IsADirectory => "EISDIR (Is a directory)".into(),
        _ => e.to_string(),
    };
    vm.throw("Ljava/io/IOException;", &m)
}

fn long(vm: &Vm, i: usize) -> i64 {
    (vm.stack[i] as u64 | (vm.stack[i + 1] as u64) << 32) as i64
}

fn open_file(vm: &mut Vm, a: usize) -> R<Ref> {
    let r = vm.stack[a];
    match vm.host.files.contains_key(&r) {
        true => Ok(r),
        false => Err(vm.throw("Ljava/io/IOException;", "Stream Closed")),
    }
}

pub fn table() -> HashMap<&'static str, NativeFn> {
    let mut t: HashMap<&'static str, NativeFn> = HashMap::new();
    // The app's own directory.
    t.insert("Lopti/Files;home()Ljava/lang/String;", |vm, _| {
        let d = std::env::current_dir().map_or("/".into(), |d| d.to_string_lossy().into_owned());
        Ok(vm.string(&d) as u64)
    });
    // 1 file, 2 directory, 3 something else; bytes; ms since 1970; 1 read + 2 write + 4 execute
    t.insert("Lopti/Files;stat(Ljava/lang/String;)[J", |vm, a| {
        let p = vm.text(vm.stack[a])?;
        let Ok(m) = fs::metadata(&p) else { return Ok(0) };
        let kind = if m.is_file() { 1 } else if m.is_dir() { 2 } else { 3 };
        let when = m.modified().ok().and_then(|t| t.duration_since(std::time::UNIX_EPOCH).ok()).map_or(0, |d| d.as_millis() as u64);
        let c = std::ffi::CString::new(p).unwrap_or_default();
        let may = [(libc::R_OK, 1), (libc::W_OK, 2), (libc::X_OK, 4)].iter().filter(|m| unsafe { libc::access(c.as_ptr(), m.0) } == 0).map(|m| m.1).sum();
        let l = vm.class("[J")?;
        Ok(vm.alloc(l, Body::Longs(vec![kind, m.len(), when, may])) as u64)
    });
    t.insert("Lopti/Files;list(Ljava/lang/String;)[Ljava/lang/String;", |vm, a| {
        let Ok(d) = fs::read_dir(vm.text(vm.stack[a])?) else { return Ok(0) };
        let v: Vec<String> = d.flatten().map(|e| e.file_name().to_string_lossy().into_owned()).collect();
        strings(vm, &v)
    });
    // An absolute path without links and dots; null if it does not exist.
    t.insert("Lopti/Files;real(Ljava/lang/String;)Ljava/lang/String;", |vm, a| match fs::canonicalize(vm.text(vm.stack[a])?) {
        Ok(p) => Ok(vm.string(&p.to_string_lossy()) as u64),
        Err(_) => Ok(0),
    });
    // op: 0 new file, 1 directory, 2 delete, 3 rename to, 4 read-only, 5 writable
    t.insert("Lopti/Files;change(ILjava/lang/String;Ljava/lang/String;)Z", |vm, a| {
        let p = vm.text(vm.stack[a + 1])?;
        let r = match vm.stack[a] {
            0 => match File::options().write(true).create_new(true).open(&p) {
                Err(e) if e.kind() != ErrorKind::AlreadyExists => return Err(io(vm, e)),
                r => r.map(|_| ()),
            },
            1 => fs::create_dir(p),
            2 if fs::symlink_metadata(&p).is_ok_and(|m| m.is_dir()) => fs::remove_dir(p),
            2 => fs::remove_file(p),
            3 => fs::rename(p, vm.text(vm.stack[a + 2])?),
            on => fs::metadata(&p).and_then(|m| {
                let mut v = m.permissions();
                v.set_readonly(on == 4);
                fs::set_permissions(p, v)
            }),
        };
        Ok(r.is_ok() as u64)
    });
    t.insert("Lopti/Files;touch(Ljava/lang/String;J)Z", |vm, a| {
        let t = std::time::UNIX_EPOCH + std::time::Duration::from_millis(long(vm, a + 1).max(0) as u64);
        let p = vm.text(vm.stack[a])?;
        Ok(File::options().append(true).open(p).and_then(|f| f.set_modified(t)).is_ok() as u64)
    });
    // Free and all bytes of the disk a path is on.
    t.insert("Lopti/Files;space(Ljava/lang/String;)[J", |vm, a| {
        let c = std::ffi::CString::new(vm.text(vm.stack[a])?).unwrap_or_default();
        let mut s: libc::statvfs = unsafe { std::mem::zeroed() };
        let v = if unsafe { libc::statvfs(c.as_ptr(), &mut s) } == 0 { vec![s.f_bavail as u64 * s.f_frsize as u64, s.f_blocks as u64 * s.f_frsize as u64] } else { vec![0, 0] };
        let l = vm.class("[J")?;
        Ok(vm.alloc(l, Body::Longs(v)) as u64)
    });
    // how: 0 read, 1 write from the start, 2 append, 3 read and write
    t.insert("Lopti/Files;open(Ljava/io/FileDescriptor;Ljava/lang/String;I)V", |vm, a| {
        let p = vm.text(vm.stack[a + 1])?;
        let mut o = File::options();
        match vm.stack[a + 2] {
            0 => o.read(true),
            1 => o.write(true).create(true).truncate(true),
            2 => o.append(true).create(true),
            _ => o.read(true).write(true).create(true),
        };
        let f = o.open(p).and_then(|f| match f.metadata()?.is_dir() {
            true => Err(ErrorKind::IsADirectory.into()),
            false => Ok(f),
        });
        match f {
            Ok(f) => {
                let r = vm.stack[a];
                vm.host.files.insert(r, f);
                Ok(0)
            }
            Err(e) => Err(io(vm, e)),
        }
    });
    t.insert("Lopti/Files;close(Ljava/io/FileDescriptor;)V", |vm, a| {
        vm.host.files.remove(&vm.stack[a]);
        Ok(0)
    });
    t.insert("Lopti/Files;isOpen(Ljava/io/FileDescriptor;)Z", |vm, a| Ok(vm.host.files.contains_key(&vm.stack[a]) as u64));
    // -1 at the end. The caller has checked the range.
    t.insert("Lopti/Files;read(Ljava/io/FileDescriptor;[BII)I", |vm, a| {
        let r = open_file(vm, a)?;
        let (off, n) = (vm.stack[a + 2] as usize, vm.stack[a + 3] as usize);
        let Body::Bytes(b) = &mut vm.objs[vm.stack[a + 1] as usize].body else { return Ok(0) };
        // i8 and u8 look the same in memory.
        let b = unsafe { std::slice::from_raw_parts_mut(b[off..off + n].as_mut_ptr() as *mut u8, n) };
        match vm.host.files.get_mut(&r).unwrap().read(b) {
            Ok(0) if n > 0 => Ok(u32::MAX as u64),
            Ok(n) => Ok(n as u64),
            Err(e) => Err(io(vm, e)),
        }
    });
    t.insert("Lopti/Files;write(Ljava/io/FileDescriptor;[BII)V", |vm, a| {
        let r = open_file(vm, a)?;
        let (off, n) = (vm.stack[a + 2] as usize, vm.stack[a + 3] as usize);
        let Body::Bytes(b) = &vm.objs[vm.stack[a + 1] as usize].body else { return Ok(0) };
        let b = unsafe { std::slice::from_raw_parts(b[off..off + n].as_ptr() as *const u8, n) };
        match vm.host.files.get_mut(&r).unwrap().write_all(b) {
            Ok(()) => Ok(0),
            Err(e) => Err(io(vm, e)),
        }
    });
    // Moves to a place, or with -1 only tells where it is.
    t.insert("Lopti/Files;seek(Ljava/io/FileDescriptor;J)J", |vm, a| {
        let r = open_file(vm, a)?;
        let to = long(vm, a + 1);
        let f = vm.host.files.get_mut(&r).unwrap();
        match f.seek(if to < 0 { SeekFrom::Current(0) } else { SeekFrom::Start(to as u64) }) {
            Ok(p) => Ok(p),
            Err(e) => Err(io(vm, e)),
        }
    });
    // Its length, after setting it unless that is negative.
    t.insert("Lopti/Files;length(Ljava/io/FileDescriptor;J)J", |vm, a| {
        let r = open_file(vm, a)?;
        let to = long(vm, a + 1);
        let f = vm.host.files.get_mut(&r).unwrap();
        match if to < 0 { Ok(()) } else { f.set_len(to as u64) }.and_then(|_| f.metadata()) {
            Ok(m) => Ok(m.len()),
            Err(e) => Err(io(vm, e)),
        }
    });
    t.insert("Lopti/Files;sync(Ljava/io/FileDescriptor;)V", |vm, a| {
        let r = open_file(vm, a)?;
        match vm.host.files[&r].sync_all() {
            Ok(()) => Ok(0),
            Err(e) => Err(io(vm, e)),
        }
    });
    t
}
