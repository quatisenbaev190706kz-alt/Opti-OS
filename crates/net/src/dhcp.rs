//! DHCP client (RFC 2131): asks the network for an address and keeps it.

use crate::iface::{self, Lease};
use optikit::sys::{self, cvt};
use std::io;
use std::net::{Ipv4Addr, SocketAddrV4, UdpSocket};
use std::os::fd::{AsRawFd, FromRawFd, OwnedFd};
use std::time::Duration;

const DISCOVER: u8 = 1;
const OFFER: u8 = 2;
const REQUEST: u8 = 3;
const ACK: u8 = 5;
const NAK: u8 = 6;
const MAGIC: [u8; 4] = [99, 130, 83, 99];

pub fn random(b: &mut [u8]) {
    let mut n = 0;
    while n < b.len() {
        let r = unsafe { libc::getrandom(b[n..].as_mut_ptr() as *mut _, b.len() - n, 0) };
        n += r.max(0) as usize;
    }
}

fn build(kind: u8, xid: u32, mac: [u8; 6], ciaddr: Ipv4Addr, want: Option<(Ipv4Addr, Ipv4Addr)>) -> Vec<u8> {
    let mut p = vec![0u8; 236];
    p[..4].copy_from_slice(&[1, 1, 6, 0]); // request, Ethernet, 6-byte addresses
    p[4..8].copy_from_slice(&xid.to_be_bytes());
    if ciaddr.is_unspecified() {
        p[10] = 0x80; // answer by broadcast: we have no address yet
    }
    p[12..16].copy_from_slice(&ciaddr.octets());
    p[28..34].copy_from_slice(&mac);
    p.extend(MAGIC);
    p.extend([53, 1, kind]);
    p.extend([61, 7, 1]);
    p.extend(mac);
    if let Some((addr, server)) = want {
        p.extend([50, 4]);
        p.extend(addr.octets());
        p.extend([54, 4]);
        p.extend(server.octets());
    }
    p.extend([55, 6, 1, 3, 6, 51, 58, 59]);
    p.push(255);
    p.resize(p.len().max(300), 0); // some servers drop anything shorter
    p
}

/// Message type and lease of an answer addressed to us.
fn parse(p: &[u8], xid: u32, mac: [u8; 6]) -> Option<(u8, Lease)> {
    if p.len() < 240 || p[0] != 2 || p[4..8] != xid.to_be_bytes() || p[28..34] != mac || p[236..240] != MAGIC {
        return None;
    }
    let ip = |b: &[u8]| Some(Ipv4Addr::from(<[u8; 4]>::try_from(b.get(..4)?).ok()?));
    let secs = |b: &[u8]| Some(u32::from_be_bytes(b.try_into().ok()?) as u64);
    let mut l = Lease {
        addr: ip(&p[16..])?,
        mask: Ipv4Addr::new(255, 255, 255, 0),
        gateway: None,
        dns: vec![],
        server: Ipv4Addr::UNSPECIFIED,
        renew: 0,
        rebind: 0,
        expire: 3600,
    };
    let (mut kind, mut b) = (0, &p[240..]);
    while let [code, rest @ ..] = b {
        match code {
            0 => b = rest,
            255 => break,
            _ => {
                let (n, rest) = rest.split_first()?;
                let (v, rest) = rest.split_at_checked(*n as usize)?;
                match code {
                    53 => kind = *v.first()?,
                    1 => l.mask = ip(v)?,
                    3 => l.gateway = ip(v).filter(|a| !a.is_unspecified()),
                    6 => l.dns = v.chunks_exact(4).filter_map(ip).collect(),
                    51 => l.expire = secs(v)?,
                    54 => l.server = ip(v)?,
                    58 => l.renew = secs(v)?,
                    59 => l.rebind = secs(v)?,
                    _ => {}
                }
                b = rest;
            }
        }
    }
    l.expire = l.expire.max(60);
    if l.renew == 0 || l.renew >= l.expire {
        l.renew = l.expire / 2;
    }
    if l.rebind <= l.renew || l.rebind >= l.expire {
        l.rebind = l.expire / 8 * 7;
    }
    Some((kind, l))
}

fn socket(name: &str) -> io::Result<UdpSocket> {
    unsafe {
        let t = libc::SOCK_DGRAM | libc::SOCK_CLOEXEC;
        let fd = OwnedFd::from_raw_fd(cvt(libc::socket(libc::AF_INET, t, 0) as i64)? as i32);
        let on = 1i32;
        for o in [libc::SO_REUSEADDR, libc::SO_BROADCAST] {
            cvt(libc::setsockopt(fd.as_raw_fd(), libc::SOL_SOCKET, o, &on as *const _ as *const _, 4) as i64)?;
        }
        let n = name.len() as u32;
        cvt(libc::setsockopt(fd.as_raw_fd(), libc::SOL_SOCKET, libc::SO_BINDTODEVICE, name.as_ptr() as *const _, n) as i64)?;
        let mut a: libc::sockaddr_in = std::mem::zeroed();
        a.sin_family = libc::AF_INET as _;
        a.sin_port = 68u16.to_be();
        cvt(libc::bind(fd.as_raw_fd(), &a as *const _ as *const _, std::mem::size_of_val(&a) as u32) as i64)?;
        Ok(fd.into())
    }
}

pub struct Client {
    sock: UdpSocket,
    mac: [u8; 6],
}

impl Client {
    pub fn new(name: &str) -> io::Result<Client> {
        Ok(Client { sock: socket(name)?, mac: iface::mac(name) })
    }

    /// Sends `p` and waits up to a second for an answer of one of the kinds.
    fn ask(&self, p: &[u8], to: Ipv4Addr, xid: u32, kinds: &[u8]) -> io::Result<Option<(u8, Lease)>> {
        self.sock.send_to(p, SocketAddrV4::new(to, 67))?;
        let end = sys::now_ms() + 1000;
        let mut b = [0u8; 1500];
        loop {
            let left = end.saturating_sub(sys::now_ms());
            if left == 0 {
                return Ok(None);
            }
            self.sock.set_read_timeout(Some(Duration::from_millis(left)))?;
            let n = match self.sock.recv(&mut b) {
                Ok(n) => n,
                Err(e) if e.kind() == io::ErrorKind::WouldBlock => return Ok(None),
                Err(e) => return Err(e),
            };
            if let Some(a) = parse(&b[..n], xid, self.mac).filter(|a| kinds.contains(&a.0)) {
                return Ok(Some(a));
            }
        }
    }

    /// One attempt to get an address from any server.
    pub fn acquire(&self) -> io::Result<Option<Lease>> {
        let mut id = [0; 4];
        random(&mut id);
        let xid = u32::from_be_bytes(id);
        let none = Ipv4Addr::UNSPECIFIED;
        let p = build(DISCOVER, xid, self.mac, none, None);
        let Some((_, o)) = self.ask(&p, Ipv4Addr::BROADCAST, xid, &[OFFER])? else { return Ok(None) };
        let p = build(REQUEST, xid, self.mac, none, Some((o.addr, o.server)));
        let a = self.ask(&p, Ipv4Addr::BROADCAST, xid, &[ACK, NAK])?;
        Ok(a.filter(|a| a.0 == ACK).map(|a| a.1))
    }

    /// Extends a lease: with its server first, with any server later.
    /// `Err` when a server says that the address is not ours any more.
    pub fn renew(&self, l: &Lease, any: bool) -> Result<Option<Lease>, ()> {
        let mut id = [0; 4];
        random(&mut id);
        let xid = u32::from_be_bytes(id);
        let p = build(REQUEST, xid, self.mac, l.addr, None);
        let to = if any { Ipv4Addr::BROADCAST } else { l.server };
        match self.ask(&p, to, xid, &[ACK, NAK]) {
            Ok(Some((NAK, _))) => Err(()),
            Ok(a) => Ok(a.map(|a| a.1)),
            Err(_) => Ok(None),
        }
    }
}

#[cfg(test)]
mod tests {
    use super::*;
    const MAC: [u8; 6] = [0x52, 0x54, 0, 0x12, 0x34, 0x56];

    fn answer(opts: &[u8]) -> Vec<u8> {
        let mut p = build(DISCOVER, 7, MAC, Ipv4Addr::UNSPECIFIED, None);
        p.truncate(240);
        p[0] = 2;
        p[16..20].copy_from_slice(&[10, 0, 2, 15]);
        p.extend(opts);
        p
    }

    #[test]
    fn leases() {
        let ack = [53, 1, ACK, 1, 4, 255, 255, 0, 0, 3, 4, 10, 0, 2, 2, 6, 8, 10, 0, 2, 3, 1, 1, 1, 1, 0, 51, 4, 0, 1, 0x51, 0x80, 54, 4, 10, 0, 2, 2, 255];
        let (k, l) = parse(&answer(&ack), 7, MAC).unwrap();
        assert_eq!(k, ACK);
        assert_eq!((l.addr, l.mask), (Ipv4Addr::new(10, 0, 2, 15), Ipv4Addr::new(255, 255, 0, 0)));
        assert_eq!(l.gateway, Some(Ipv4Addr::new(10, 0, 2, 2)));
        assert_eq!(l.dns, [Ipv4Addr::new(10, 0, 2, 3), Ipv4Addr::new(1, 1, 1, 1)]);
        assert_eq!((l.renew, l.rebind, l.expire), (43200, 75600, 86400));
    }

    #[test]
    fn foreign_and_damaged_answers_are_ignored() {
        let p = answer(&[53, 1, OFFER, 255]);
        assert!(parse(&p, 7, MAC).is_some());
        assert!(parse(&p, 8, MAC).is_none(), "another transaction");
        assert!(parse(&p, 7, [1; 6]).is_none(), "another client");
        assert!(parse(&p[..239], 7, MAC).is_none());
        for opts in [&[53u8][..], &[53, 1], &[51, 2, 0, 1, 255], &[1, 200, 0], &[54, 0, 255]] {
            assert!(parse(&answer(opts), 7, MAC).is_none(), "{opts:?}");
        }
    }

    #[test]
    fn requests() {
        let a = Ipv4Addr::new(10, 0, 2, 15);
        let p = build(REQUEST, 1, MAC, Ipv4Addr::UNSPECIFIED, Some((a, Ipv4Addr::new(10, 0, 2, 2))));
        assert!(p.len() >= 300);
        assert_eq!(p[10], 0x80);
        assert!(p.windows(6).any(|w| w == [50, 4, 10, 0, 2, 15]));
        // Renewing: the address is in use, so it goes to its field and the answer comes to it.
        let p = build(REQUEST, 1, MAC, a, None);
        assert_eq!((p[10], &p[12..16]), (0, &[10, 0, 2, 15][..]));
    }
}
