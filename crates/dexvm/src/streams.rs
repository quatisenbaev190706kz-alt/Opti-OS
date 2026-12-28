//! Text encodings, inflate and CRC-32 for the java.io and java.util.zip
//! classes.

use crate::native::{natives, NativeFn};
use crate::vm::{Body, Ref, Vm, R};
use miniz_oxide::inflate::stream::{inflate, InflateState};
use miniz_oxide::{DataFormat, MZError, MZFlush, MZStatus};
use std::collections::HashMap;

pub struct Inflater {
    state: Box<InflateState>,
    input: Vec<u8>,
    read: usize,
    done: bool,
    total: (u64, u64),
}

// As in java.nio.charset.Charset.
const UTF_8: u32 = 0;
const ASCII: u32 = 1;
const LATIN_1: u32 = 2;
const UTF_16BE: u32 = 3;
const UTF_16LE: u32 = 4;
const WINDOWS_1251: u32 = 5;

/// 0x80 to 0xbf of windows-1251; the rest of the upper half is А to я.
const CYRILLIC: &str = "ЂЃ‚ѓ„…†‡€‰Љ‹ЊЌЋЏђ‘’“”•–—\u{fffd}™љ›њќћџ\u{a0}ЎўЈ¤Ґ¦§Ё©Є«¬\u{ad}®Ї°±Ііґµ¶·ё№є»јЅѕї";

fn decode(b: &[u8], charset: u32) -> Vec<u16> {
    let pairs = |f: fn([u8; 2]) -> u16| {
        let mut v: Vec<u16> = b.chunks_exact(2).map(|c| f([c[0], c[1]])).collect();
        if b.len() % 2 == 1 {
            v.push(0xfffd);
        }
        v
    };
    match charset {
        UTF_8 => String::from_utf8_lossy(b).encode_utf16().collect(),
        ASCII => b.iter().map(|c| if *c < 128 { *c as u16 } else { 0xfffd }).collect(),
        UTF_16BE => pairs(u16::from_be_bytes),
        UTF_16LE => pairs(u16::from_le_bytes),
        WINDOWS_1251 => {
            let upper: Vec<u16> = CYRILLIC.encode_utf16().collect();
            let one = |c: u8| match c {
                0..=0x7f => c as u16,
                0x80..=0xbf => upper[c as usize - 0x80],
                _ => 0x410 + (c as u16 - 0xc0),
            };
            b.iter().map(|c| one(*c)).collect()
        }
        _ => b.iter().map(|c| *c as u16).collect(),
    }
}

fn encode(s: &[u16], charset: u32) -> Vec<u8> {
    // One question mark for what does not fit, also for a pair of surrogates.
    let single = |f: &dyn Fn(char) -> Option<u8>| -> Vec<u8> {
        char::decode_utf16(s.iter().copied()).map(|c| c.ok().and_then(f).unwrap_or(b'?')).collect()
    };
    match charset {
        UTF_8 => {
            let mut v = Vec::with_capacity(s.len());
            for c in char::decode_utf16(s.iter().copied()) {
                match c {
                    Ok(c) => v.extend_from_slice(c.encode_utf8(&mut [0; 4]).as_bytes()),
                    Err(_) => v.push(b'?'),
                }
            }
            v
        }
        ASCII => single(&|c| c.is_ascii().then_some(c as u8)),
        LATIN_1 => single(&|c| u8::try_from(c as u32).ok()),
        UTF_16BE => s.iter().flat_map(|c| c.to_be_bytes()).collect(),
        UTF_16LE => s.iter().flat_map(|c| c.to_le_bytes()).collect(),
        _ => single(&|c| match c {
            '\0'..='\x7f' => Some(c as u8),
            'А'..='я' => Some((c as u32 - 0x410 + 0xc0) as u8),
            _ => CYRILLIC.chars().position(|x| x == c && c != '\u{fffd}').map(|i| i as u8 + 0x80),
        }),
    }
}

/// Bytes of the byte[] in register `a`, limited by offset and count behind it.
fn bytes(vm: &mut Vm, a: usize) -> R<Vec<u8>> {
    let (from, n) = (vm.stack[a + 1] as i32, vm.stack[a + 2] as i32);
    let Body::Bytes(v) = &vm.objs[vm.stack[a] as usize].body else {
        return Err(vm.throw("Ljava/lang/NullPointerException;", "byte array is null"));
    };
    if from < 0 || n < 0 || from as usize + n as usize > v.len() {
        let m = format!("length={}; regionStart={from}; regionLength={n}", v.len());
        return Err(vm.throw("Ljava/lang/ArrayIndexOutOfBoundsException;", &m));
    }
    Ok(v[from as usize..][..n as usize].iter().map(|b| *b as u8).collect())
}

fn crc32(mut c: u32, b: &[u8]) -> u32 {
    // Four bits at a time: a small table, fast enough for a download.
    const T: [u32; 16] = {
        let mut t = [0; 16];
        let mut i = 0;
        while i < 16 {
            let (mut c, mut k) = (i as u32, 0);
            while k < 4 {
                c = c >> 1 ^ (c & 1) * 0xedb88320;
                k += 1;
            }
            t[i] = c;
            i += 1;
        }
        t
    };
    c = !c;
    for b in b {
        c ^= *b as u32;
        c = c >> 4 ^ T[c as usize & 15];
        c = c >> 4 ^ T[c as usize & 15];
    }
    !c
}

fn inflater(vm: &mut Vm, a: usize) -> R<&mut Inflater> {
    let me: Ref = vm.stack[a];
    if !vm.host.inflaters.contains_key(&me) {
        return Err(vm.throw("Ljava/lang/NullPointerException;", "Inflater has been closed"));
    }
    Ok(vm.host.inflaters.get_mut(&me).unwrap())
}

/// Fills the byte[] in registers a + 1 to a + 3; -1 for damaged data.
fn step(vm: &mut Vm, a: usize) -> R<u64> {
    let (b, off) = (vm.stack[a + 1] as usize, vm.stack[a + 2] as usize);
    let mut out = bytes(vm, a + 1)?;
    let f = inflater(vm, a)?;
    if f.done || out.is_empty() {
        return Ok(0);
    }
    let r = inflate(&mut f.state, &f.input[f.read..], &mut out, MZFlush::None);
    f.read += r.bytes_consumed;
    f.total.0 += r.bytes_consumed as u64;
    f.total.1 += r.bytes_written as u64;
    match r.status {
        Ok(MZStatus::StreamEnd) => f.done = true,
        Ok(MZStatus::Ok) | Err(MZError::Buf) => {}
        _ => return Ok(u32::MAX as u64),
    }
    if let Body::Bytes(v) = &mut vm.objs[b].body {
        v[off..][..r.bytes_written].iter_mut().zip(&out).for_each(|(d, s)| *d = *s as i8);
    }
    Ok(r.bytes_written as u64)
}

pub fn table() -> HashMap<&'static str, NativeFn> {
    natives! {
        "Lopti/Native;decode([BIII)Ljava/lang/String;" => |vm, a| {
            let v = decode(&bytes(vm, a)?, vm.stack[a + 3]);
            Ok(vm.string16(v.into()) as u64)
        };
        "Lopti/Native;encode(Ljava/lang/String;I)[B" => |vm, a| {
            let v = encode(&vm.units(vm.stack[a])?.clone(), vm.stack[a + 1]);
            let c = vm.class("[B")?;
            Ok(vm.alloc(c, Body::Bytes(v.into_iter().map(|b| b as i8).collect())) as u64)
        };
        "Lopti/Native;crc32(I[BII)I" => |vm, a| Ok(crc32(vm.stack[a], &bytes(vm, a + 1)?) as u64);
        "Lopti/Native;write([BII)V" => |vm, a| {
            use std::io::Write;
            // A reader that has gone away ends the program, as usual.
            if std::io::stdout().write_all(&bytes(vm, a)?).and_then(|_| std::io::stdout().flush()).is_err() {
                std::process::exit(1);
            }
            Ok(0)
        };
        "Ljava/util/zip/Inflater;begin(Z)V" => |vm, a| {
            let f = if vm.stack[a + 1] != 0 { DataFormat::Raw } else { DataFormat::Zlib };
            let i = Inflater { state: InflateState::new_boxed(f), input: vec![], read: 0, done: false, total: (0, 0) };
            vm.host.inflaters.insert(vm.stack[a], i);
            Ok(0)
        };
        "Ljava/util/zip/Inflater;setInput([BII)V" => |vm, a| {
            let b = bytes(vm, a + 1)?;
            let f = inflater(vm, a)?;
            (f.input, f.read) = (b, 0);
            Ok(0)
        };
        "Ljava/util/zip/Inflater;step([BII)I" => step;
        "Ljava/util/zip/Inflater;getRemaining()I" => |vm, a| { let f = inflater(vm, a)?; Ok((f.input.len() - f.read) as u64) };
        "Ljava/util/zip/Inflater;finished()Z" => |vm, a| Ok(inflater(vm, a)?.done as u64);
        "Ljava/util/zip/Inflater;getBytesRead()J" => |vm, a| Ok(inflater(vm, a)?.total.0);
        "Ljava/util/zip/Inflater;getBytesWritten()J" => |vm, a| Ok(inflater(vm, a)?.total.1);
        "Ljava/util/zip/Inflater;end()V" => |vm, a| { let me = vm.stack[a]; vm.host.inflaters.remove(&me); Ok(0) };
    }
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn encodings() {
        let s = "Привет, ґ€ é 😀";
        let u: Vec<u16> = s.encode_utf16().collect();
        for c in [UTF_8, UTF_16BE, UTF_16LE] {
            assert_eq!(decode(&encode(&u, c), c), u);
        }
        let w = encode(&u, WINDOWS_1251);
        assert_eq!(w, b"\xcf\xf0\xe8\xe2\xe5\xf2, \xb4\x88 ? ?");
        assert_eq!(String::from_utf16_lossy(&decode(&w, WINDOWS_1251)), "Привет, ґ€ ? ?");
        assert_eq!(encode(&u, LATIN_1), b"??????, ?? \xe9 ?");
        assert_eq!(encode(&u, ASCII), b"??????, ?? ? ?");
        assert_eq!(CYRILLIC.chars().count(), 64);
    }

    #[test]
    fn checksum() {
        assert_eq!(crc32(0, b"123456789"), 0xcbf43926);
        assert_eq!(crc32(crc32(0, b"1234"), b"56789"), 0xcbf43926);
    }
}
