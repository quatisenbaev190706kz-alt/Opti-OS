//! SQLite for android.database.sqlite. Handles are the pointers themselves;
//! the Java side sees to it that they are used only while they are open.

use crate::native::{natives, strings, NativeFn};
use crate::reflect::boxed;
use crate::vm::{Body, Ref, Vm, R};
use libsqlite3_sys as ffi;
use std::collections::HashMap;
use std::ffi::{c_int, c_void, CStr, CString};

type Db = *mut ffi::sqlite3;
type Stmt = *mut ffi::sqlite3_stmt;

fn long(vm: &Vm, i: usize) -> u64 {
    vm.stack[i] as u64 | (vm.stack[i + 1] as u64) << 32
}

fn stmt(vm: &Vm, i: usize) -> Stmt {
    long(vm, i) as usize as Stmt
}

fn fail(vm: &mut Vm, db: Db, while_: &str) -> Ref {
    let (code, msg) = unsafe { (ffi::sqlite3_extended_errcode(db), CStr::from_ptr(ffi::sqlite3_errmsg(db)).to_string_lossy().into_owned()) };
    let kind = match code & 0xff {
        ffi::SQLITE_ABORT => "Abort",
        ffi::SQLITE_PERM | ffi::SQLITE_AUTH => "AccessPerm",
        ffi::SQLITE_RANGE => "BindOrColumnIndexOutOfRange",
        ffi::SQLITE_TOOBIG => "BlobTooBig",
        ffi::SQLITE_CANTOPEN => "CantOpenDatabase",
        ffi::SQLITE_CONSTRAINT => "Constraint",
        ffi::SQLITE_CORRUPT | ffi::SQLITE_NOTADB => "DatabaseCorrupt",
        ffi::SQLITE_BUSY => "DatabaseLocked",
        ffi::SQLITE_MISMATCH => "DatatypeMismatch",
        ffi::SQLITE_IOERR => "DiskIO",
        ffi::SQLITE_FULL => "Full",
        ffi::SQLITE_MISUSE => "Misuse",
        ffi::SQLITE_NOMEM => "OutOfMemory",
        ffi::SQLITE_READONLY => "ReadOnlyDatabase",
        ffi::SQLITE_LOCKED => "TableLocked",
        _ => "",
    };
    vm.throw(&format!("Landroid/database/sqlite/SQLite{kind}Exception;"), &format!("{msg} (code {code}){while_}"))
}

/// For COLLATE LOCALIZED and UNICODE, which Android adds: a and A together.
unsafe extern "C" fn collate(_: *mut c_void, n: c_int, a: *const c_void, m: c_int, b: *const c_void) -> c_int {
    let text = |p: *const c_void, n: c_int| if n <= 0 { "".into() } else { String::from_utf8_lossy(unsafe { std::slice::from_raw_parts(p as *const u8, n as usize) }) };
    let (a, b) = (text(a, n), text(b, m));
    let low = |s: &str| s.chars().flat_map(char::to_lowercase).collect::<Vec<_>>();
    low(&a).cmp(&low(&b)).then_with(|| b.cmp(&a)) as c_int
}

/// (path, read only, create)
fn open(vm: &mut Vm, a: usize) -> R<u64> {
    let path = CString::new(vm.text(vm.stack[a])?).unwrap_or_default();
    let mut flags = if vm.stack[a + 1] != 0 { ffi::SQLITE_OPEN_READONLY } else { ffi::SQLITE_OPEN_READWRITE };
    if vm.stack[a + 2] != 0 {
        flags |= ffi::SQLITE_OPEN_CREATE;
    }
    let mut db: Db = std::ptr::null_mut();
    unsafe {
        let mut r = ffi::sqlite3_open_v2(path.as_ptr(), &mut db, flags, std::ptr::null());
        if r == ffi::SQLITE_OK {
            ffi::sqlite3_busy_timeout(db, 2500);
            for name in [c"LOCALIZED", c"UNICODE"] {
                ffi::sqlite3_create_collation_v2(db, name.as_ptr(), ffi::SQLITE_UTF8, std::ptr::null_mut(), Some(collate), None);
            }
            // Finds out now that a file is no database.
            r = ffi::sqlite3_exec(db, c"SELECT count(*) FROM sqlite_master".as_ptr(), None, std::ptr::null_mut(), std::ptr::null_mut());
        }
        if r != ffi::SQLITE_OK {
            let e = fail(vm, db, ": Could not open database");
            ffi::sqlite3_close(db);
            return Err(e);
        }
    }
    Ok(db as usize as u64)
}

fn prepare(vm: &mut Vm, a: usize) -> R<u64> {
    let (db, sql) = (long(vm, a) as usize as Db, vm.text(vm.stack[a + 2])?);
    let mut s: Stmt = std::ptr::null_mut();
    let r = unsafe { ffi::sqlite3_prepare_v2(db, sql.as_ptr().cast(), sql.len() as c_int, &mut s, std::ptr::null_mut()) };
    if r != ffi::SQLITE_OK {
        return Err(fail(vm, db, &format!(", while compiling: {sql}")));
    }
    Ok(s as usize as u64)
}

/// (statement, index from 1, value)
fn bind(vm: &mut Vm, a: usize) -> R<u64> {
    let (s, i, o) = (stmt(vm, a), vm.stack[a + 2] as c_int, vm.stack[a + 3]);
    let r = unsafe {
        if o == 0 {
            ffi::sqlite3_bind_null(s, i)
        } else if let Body::Bytes(b) = &vm.objs[o as usize].body {
            // Not null even if it is empty: that would bind NULL.
            let p = if b.is_empty() { c"".as_ptr().cast() } else { b.as_ptr().cast() };
            ffi::sqlite3_bind_blob(s, i, p, b.len() as c_int, ffi::SQLITE_TRANSIENT())
        } else if let Body::Fields(_) = &vm.objs[o as usize].body {
            let v = vm.get_field(o, "value");
            match &*vm.classes[vm.objs[o as usize].class as usize].name {
                "Ljava/lang/Double;" => ffi::sqlite3_bind_double(s, i, f64::from_bits(v)),
                _ => ffi::sqlite3_bind_int64(s, i, v as i64),
            }
        } else {
            let t = vm.text(o)?;
            ffi::sqlite3_bind_text(s, i, t.as_ptr().cast(), t.len() as c_int, ffi::SQLITE_TRANSIENT())
        }
    };
    if r != ffi::SQLITE_OK {
        return Err(fail(vm, unsafe { ffi::sqlite3_db_handle(s) }, ""));
    }
    Ok(0)
}

fn advance(vm: &mut Vm, s: Stmt) -> R<bool> {
    // Nothing but a comment has no statement.
    if s.is_null() {
        return Ok(false);
    }
    match unsafe { ffi::sqlite3_step(s) } {
        ffi::SQLITE_ROW => Ok(true),
        ffi::SQLITE_DONE => Ok(false),
        _ => Err(fail(vm, unsafe { ffi::sqlite3_db_handle(s) }, "")),
    }
}

fn value(vm: &mut Vm, s: Stmt, i: c_int) -> R<Ref> {
    unsafe {
        let n = |s| ffi::sqlite3_column_bytes(s, i) as usize;
        Ok(match ffi::sqlite3_column_type(s, i) {
            ffi::SQLITE_NULL => 0,
            ffi::SQLITE_INTEGER => boxed(vm, 'J', ffi::sqlite3_column_int64(s, i) as u64)?,
            ffi::SQLITE_FLOAT => boxed(vm, 'D', ffi::sqlite3_column_double(s, i).to_bits())?,
            ffi::SQLITE_BLOB => {
                let p = ffi::sqlite3_column_blob(s, i) as *const i8;
                let v = if p.is_null() { vec![] } else { std::slice::from_raw_parts(p, n(s)).to_vec() };
                let c = vm.class("[B")?;
                vm.alloc(c, Body::Bytes(v))
            }
            _ => {
                let p = ffi::sqlite3_column_text(s, i);
                let t = String::from_utf8_lossy(std::slice::from_raw_parts(p, n(s))).into_owned();
                vm.string(&t)
            }
        })
    }
}

/// (statement, first row, how many at most, count all): the values, then the
/// number of rows.
fn rows(vm: &mut Vm, a: usize) -> R<u64> {
    let (s, from, most, all) = (stmt(vm, a), vm.stack[a + 2] as u64, vm.stack[a + 3] as u64, vm.stack[a + 4] != 0);
    let columns = unsafe { ffi::sqlite3_column_count(s) };
    let (mut out, mut n) = (Vec::new(), 0u64);
    while advance(vm, s)? {
        if n >= from && n < from + most {
            for i in 0..columns {
                out.push(value(vm, s, i)?);
            }
        }
        n += 1;
        if !all && n >= from + most {
            break;
        }
    }
    out.push(boxed(vm, 'J', n)?);
    let c = vm.class("[Ljava/lang/Object;")?;
    Ok(vm.alloc(c, Body::Refs(out)) as u64)
}

pub fn table() -> HashMap<&'static str, NativeFn> {
    natives! {
        "Lopti/Native;sqlOpen(Ljava/lang/String;ZZ)J" => open;
        "Lopti/Native;sqlClose(J)V" => |vm, a| { unsafe { ffi::sqlite3_close(long(vm, a) as usize as Db) }; Ok(0) };
        "Lopti/Native;sqlPrepare(JLjava/lang/String;)J" => prepare;
        "Lopti/Native;sqlParameters(J)I" => |vm, a| Ok(unsafe { ffi::sqlite3_bind_parameter_count(stmt(vm, a)) } as u64);
        "Lopti/Native;sqlReset(J)V" => |vm, a| { unsafe { ffi::sqlite3_reset(stmt(vm, a)) }; Ok(0) };
        "Lopti/Native;sqlBind(JILjava/lang/Object;)V" => bind;
        "Lopti/Native;sqlStep(J)Z" => |vm, a| { let s = stmt(vm, a); Ok(advance(vm, s)? as u64) };
        "Lopti/Native;sqlValue(JI)Ljava/lang/Object;" => |vm, a| { let (s, i) = (stmt(vm, a), vm.stack[a + 2]); Ok(value(vm, s, i as c_int)? as u64) };
        "Lopti/Native;sqlReadOnly(J)Z" => |vm, a| Ok(unsafe { ffi::sqlite3_stmt_readonly(stmt(vm, a)) != 0 } as u64);
        "Lopti/Native;sqlFinalize(J)V" => |vm, a| { unsafe { ffi::sqlite3_finalize(stmt(vm, a)) }; Ok(0) };
        "Lopti/Native;sqlChanges(J)I" => |vm, a| Ok(unsafe { ffi::sqlite3_changes(long(vm, a) as usize as Db) } as u64);
        "Lopti/Native;sqlLastId(J)J" => |vm, a| Ok(unsafe { ffi::sqlite3_last_insert_rowid(long(vm, a) as usize as Db) } as u64);
        "Lopti/Native;sqlRows(JIIZ)[Ljava/lang/Object;" => rows;
        "Lopti/Native;sqlColumns(J)[Ljava/lang/String;" => |vm, a| {
            let s = stmt(vm, a);
            let v: Vec<String> = unsafe {
                (0..ffi::sqlite3_column_count(s)).map(|i| CStr::from_ptr(ffi::sqlite3_column_name(s, i)).to_string_lossy().into_owned()).collect()
            };
            strings(vm, &v)
        };
    }
}
