//! Name resolution: queries (RFC 1035) and a cache shared by all apps.

use crate::dhcp::random;
use optikit::sys;
use std::collections::HashMap;
use std::io::{self, Read, Write};
use std::net::{Ipv4Addr, SocketAddr, TcpStream, UdpSocket};
use std::sync::Mutex;
use std::time::Duration;

const A: u16 = 1;
const CNAME: u16 = 5;
const TIMEOUT: Duration = Duration::from_millis(2000);
const TRIES: usize = 3;
/// How long to remember that a name does not exist, seconds.
const NEGATIVE: u64 = 10;

#[derive(Debug, PartialEq)]
pub enum Error {
    /// The server says there is no such name.
    NotFound,
    /// No server answered.
    Silent,
}

pub fn valid(host: &str) -> bool {
    let h = host.strip_suffix('.').unwrap_or(host);
    let label = |l: &str| (1..=63).contains(&l.len()) && l.bytes().all(|c| c.is_ascii_alphanumeric() || c == b'-' || c == b'_');
    h.len() <= 253 && h.split('.').all(label)
}

fn query(id: u16, host: &str) -> Vec<u8> {
    let mut p = Vec::with_capacity(host.len() + 18);
    p.extend(id.to_be_bytes());
    p.extend([1, 0, 0, 1, 0, 0, 0, 0, 0, 0]); // recursion wanted, one question
    for l in host.trim_end_matches('.').split('.') {
        p.push(l.len() as u8);
        p.extend(l.as_bytes());
    }
    p.push(0);
    p.extend(A.to_be_bytes());
    p.extend(1u16.to_be_bytes());
    p
}

fn u16_at(p: &[u8], i: usize) -> Option<u16> {
    Some(u16::from_be_bytes([*p.get(i)?, *p.get(i + 1)?]))
}

/// The name at `i`, lower case, and the offset after it.
fn name(p: &[u8], mut i: usize) -> Option<(String, usize)> {
    let mut s = String::new();
    let mut end = None;
    // A name has at most 127 labels, so this many steps mean a loop.
    for _ in 0..255 {
        let n = *p.get(i)? as usize;
        match n {
            0 => return Some((s, end.unwrap_or(i + 1))),
            0xc0..=0xff => {
                end = end.or(Some(i + 2));
                i = (n & 0x3f) << 8 | *p.get(i + 1)? as usize;
            }
            1..=63 => {
                if !s.is_empty() {
                    s.push('.');
                }
                s.extend(p.get(i + 1..i + 1 + n)?.iter().map(|c| c.to_ascii_lowercase() as char));
                i += 1 + n;
            }
            _ => return None,
        }
    }
    None
}

#[derive(Debug, PartialEq)]
enum Answer {
    /// Addresses and the seconds they stay valid.
    Found(Vec<Ipv4Addr>, u64),
    None,
    Truncated,
    /// The server cannot help, another one may.
    Broken,
}

/// `None` if this is not an answer to our question.
fn parse(p: &[u8], id: u16, host: &str) -> Option<Answer> {
    let host = host.trim_end_matches('.').to_ascii_lowercase();
    if u16_at(p, 0)? != id || p.get(2)? & 0x80 == 0 || u16_at(p, 4)? != 1 {
        return None;
    }
    let (q, mut i) = name(p, 12)?;
    if q != host || u16_at(p, i)? != A {
        return None;
    }
    i += 4;
    if p[2] & 2 != 0 {
        return Some(Answer::Truncated);
    }
    match p[3] & 15 {
        0 => {}
        3 => return Some(Answer::None),
        _ => return Some(Answer::Broken),
    }
    let mut records = Vec::new();
    for _ in 0..u16_at(p, 6)? {
        let (owner, j) = name(p, i)?;
        let (kind, ttl) = (u16_at(p, j)?, (u16_at(p, j + 4)? as u64) << 16 | u16_at(p, j + 6)? as u64);
        let (at, n) = (j + 10, u16_at(p, j + 8)? as usize);
        let data = p.get(at..at + n)?;
        records.push((owner, kind, ttl, at, data));
        i = at + n;
    }
    // Follow the aliases from the name we asked for; other records are noise.
    let (mut want, mut ttl) = (host, 86400);
    for _ in 0..16 {
        let mut v = Vec::new();
        for r in records.iter().filter(|r| r.1 == A && r.0 == want) {
            v.push(Ipv4Addr::from(<[u8; 4]>::try_from(r.4).ok()?));
            ttl = ttl.min(r.2);
        }
        if !v.is_empty() {
            return Some(Answer::Found(v, ttl));
        }
        match records.iter().find(|r| r.1 == CNAME && r.0 == want) {
            Some(r) => {
                ttl = ttl.min(r.2);
                want = name(p, r.3)?.0;
            }
            None => break,
        }
    }
    Some(Answer::None)
}

fn over_udp(server: SocketAddr, host: &str) -> io::Result<Answer> {
    let mut id = [0; 2];
    random(&mut id);
    let id = u16::from_be_bytes(id);
    let s = UdpSocket::bind((Ipv4Addr::UNSPECIFIED, 0))?;
    s.connect(server)?; // answers from anybody else are dropped by the kernel
    s.send(&query(id, host))?;
    let end = sys::now_ms() + TIMEOUT.as_millis() as u64;
    let mut b = [0u8; 1500];
    loop {
        let left = end.saturating_sub(sys::now_ms()).max(1);
        s.set_read_timeout(Some(Duration::from_millis(left)))?;
        let n = s.recv(&mut b)?;
        if let Some(a) = parse(&b[..n], id, host) {
            return Ok(a);
        }
    }
}

fn over_tcp(server: SocketAddr, host: &str) -> io::Result<Answer> {
    let mut s = TcpStream::connect_timeout(&server, TIMEOUT)?;
    s.set_read_timeout(Some(TIMEOUT))?;
    s.set_write_timeout(Some(TIMEOUT))?;
    let q = query(1, host);
    s.write_all(&[&(q.len() as u16).to_be_bytes()[..], &q].concat())?;
    let mut n = [0; 2];
    s.read_exact(&mut n)?;
    let mut b = vec![0; u16::from_be_bytes(n) as usize];
    s.read_exact(&mut b)?;
    Ok(parse(&b, 1, host).unwrap_or(Answer::Broken))
}

#[derive(Default)]
pub struct Resolver {
    /// Name to its addresses (none: no such name) and when to forget them, ms.
    cache: Mutex<HashMap<String, (Vec<Ipv4Addr>, u64)>>,
}

impl Resolver {
    pub fn forget(&self) {
        self.cache.lock().unwrap().clear();
    }

    pub fn resolve(&self, host: &str, servers: &[SocketAddr]) -> Result<Vec<Ipv4Addr>, Error> {
        if let Ok(a) = host.parse() {
            return Ok(vec![a]);
        }
        if host.eq_ignore_ascii_case("localhost") {
            return Ok(vec![Ipv4Addr::LOCALHOST]);
        }
        if !valid(host) {
            return Err(Error::NotFound);
        }
        let key = host.trim_end_matches('.').to_ascii_lowercase();
        let now = sys::now_ms();
        if let Some((v, _)) = self.cache.lock().unwrap().get(&key).filter(|e| e.1 > now) {
            return if v.is_empty() { Err(Error::NotFound) } else { Ok(v.clone()) };
        }
        let mut tries = 0;
        let (v, ttl) = 'ask: loop {
            if tries == TRIES || servers.is_empty() {
                return Err(Error::Silent);
            }
            tries += 1;
            for s in servers {
                let a = match over_udp(*s, &key) {
                    Ok(Answer::Truncated) => over_tcp(*s, &key),
                    a => a,
                };
                match a {
                    Ok(Answer::Found(v, ttl)) => break 'ask (v, ttl.clamp(5, 3600)),
                    Ok(Answer::None) => break 'ask (vec![], NEGATIVE),
                    _ => {}
                }
            }
        };
        let mut c = self.cache.lock().unwrap();
        if c.len() >= 512 {
            c.retain(|_, e| e.1 > now);
            if c.len() >= 512 {
                c.clear();
            }
        }
        c.insert(key, (v.clone(), sys::now_ms() + ttl * 1000));
        if v.is_empty() { Err(Error::NotFound) } else { Ok(v) }
    }
}

#[cfg(test)]
mod tests {
    use super::*;

    /// An answer to `host`: (owner, type, ttl, data) records, names spelled out.
    fn answer(host: &str, rcode: u8, records: &[(&str, u16, u32, Vec<u8>)]) -> Vec<u8> {
        let mut p = query(9, host);
        p[2] = 0x81;
        p[3] = 0x80 | rcode;
        p[7] = records.len() as u8;
        for (o, t, ttl, d) in records {
            p.extend(encode(o));
            p.extend(t.to_be_bytes());
            p.extend([0, 1]);
            p.extend(ttl.to_be_bytes());
            p.extend((d.len() as u16).to_be_bytes());
            p.extend(d);
        }
        p
    }
    fn encode(n: &str) -> Vec<u8> {
        let q = query(0, n);
        q[12..q.len() - 4].to_vec()
    }

    #[test]
    fn names() {
        for ok in ["example.com", "a", "xn--e1afmkfd.xn--p1ai", "_x.b-c.d.", "1.2.3"] {
            assert!(valid(ok), "{ok}");
        }
        let long = "a.".repeat(127) + "a";
        for bad in ["", "a..b", ".a", "a b", "a/b", "пример.рф", &"a".repeat(64), &long, "a\0b"] {
            assert!(!valid(bad), "{bad}");
        }
    }

    #[test]
    fn answers() {
        let a = |b: [u8; 4]| b.to_vec();
        let p = answer("Example.com", 0, &[("example.COM", A, 60, a([1, 2, 3, 4])), ("example.com", A, 30, a([5, 6, 7, 8]))]);
        assert_eq!(parse(&p, 9, "example.com"), Some(Answer::Found(vec![[1, 2, 3, 4].into(), [5, 6, 7, 8].into()], 30)));
        assert_eq!(parse(&p, 8, "example.com"), None, "another query");
        assert_eq!(parse(&p, 9, "example.org"), None, "another name");
        // Aliases, in any order; a record nobody asked for is not used.
        let p = answer("w.a", 0, &[("x.cdn", A, 9, a([1, 1, 1, 1])), ("evil.a", A, 9, a([6, 6, 6, 6])), ("w.a", CNAME, 99, encode("x.cdn"))]);
        assert_eq!(parse(&p, 9, "w.a"), Some(Answer::Found(vec![[1, 1, 1, 1].into()], 9)));
        assert_eq!(parse(&answer("a.b", 3, &[]), 9, "a.b"), Some(Answer::None));
        assert_eq!(parse(&answer("a.b", 0, &[]), 9, "a.b"), Some(Answer::None));
        assert_eq!(parse(&answer("a.b", 2, &[]), 9, "a.b"), Some(Answer::Broken));
    }

    #[test]
    fn hostile_packets_do_no_harm() {
        let p = answer("a.b", 0, &[("a.b", CNAME, 9, encode("a.b")), ("a.b", 16, 9, vec![1, 2])]);
        assert_eq!(parse(&p, 9, "a.b"), Some(Answer::None), "alias of itself");
        for n in 0..p.len() {
            let _ = parse(&p[..n], 9, "a.b");
        }
        // A compressed name that points at itself.
        let mut p = answer("a.b", 0, &[("a.b", A, 9, vec![1, 2, 3, 4])]);
        let at = 12 + encode("a.b").len() + 4;
        p.splice(at..at + encode("a.b").len(), [0xc0, at as u8]);
        assert_eq!(parse(&p, 9, "a.b"), None);
        assert_eq!(name(&[0xc0, 0], 0), None);
    }

    /// The whole path against a server on this machine, with TCP fallback.
    #[test]
    fn asks_and_remembers() {
        let udp = UdpSocket::bind("127.0.0.1:0").unwrap();
        let addr = udp.local_addr().unwrap();
        let tcp = std::net::TcpListener::bind(addr).unwrap();
        let reply = |q: &[u8]| {
            let mut p = answer("big.example", 0, &[("big.example", A, 60, vec![9, 9, 9, 9])]);
            p[..2].copy_from_slice(&q[..2]);
            p
        };
        std::thread::spawn(move || {
            let mut b = [0; 512];
            let (_, from) = udp.recv_from(&mut b).unwrap();
            udp.send_to(b"junk", from).unwrap();
            let mut p = reply(&b);
            p[2] |= 2;
            udp.send_to(&p, from).unwrap();
            let (mut s, _) = tcp.accept().unwrap();
            let n = s.read(&mut b).unwrap();
            let p = reply(&b[2..n]);
            s.write_all(&[&(p.len() as u16).to_be_bytes()[..], &p].concat()).unwrap();
            // Served once: the second time must come from the cache.
        });
        let r = Resolver::default();
        for h in ["big.example", "BIG.example."] {
            assert_eq!(r.resolve(h, &[addr]), Ok(vec![Ipv4Addr::new(9, 9, 9, 9)]));
        }
        assert_eq!(r.resolve("10.0.2.2", &[]), Ok(vec![Ipv4Addr::new(10, 0, 2, 2)]));
        assert_eq!(r.resolve("nobody.example", &[]), Err(Error::Silent));
    }
}
