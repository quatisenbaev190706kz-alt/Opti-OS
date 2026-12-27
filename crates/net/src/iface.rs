//! The network interface: finding it, bringing it up, giving it an address.

use optikit::sys::cvt;
use std::fs;
use std::io;
use std::net::{Ipv4Addr, UdpSocket};
use std::os::fd::{AsRawFd, FromRawFd, OwnedFd};

/// What the network told us about itself.
#[derive(Clone, Debug, PartialEq)]
pub struct Lease {
    pub addr: Ipv4Addr,
    pub mask: Ipv4Addr,
    pub gateway: Option<Ipv4Addr>,
    pub dns: Vec<Ipv4Addr>,
    pub server: Ipv4Addr,
    /// seconds
    pub renew: u64,
    pub rebind: u64,
    pub expire: u64,
}

fn sysfs(name: &str, file: &str) -> Option<String> {
    Some(fs::read_to_string(format!("/sys/class/net/{name}/{file}")).ok()?.trim().to_string())
}

/// The first interface that belongs to a real or virtual device.
pub fn find() -> Option<String> {
    let mut v: Vec<String> = fs::read_dir("/sys/class/net").ok()?.flatten().map(|e| e.file_name().to_string_lossy().into_owned()).collect();
    v.retain(|n| sysfs(n, "type").as_deref() == Some("1") && fs::metadata(format!("/sys/class/net/{n}/device")).is_ok());
    v.sort();
    v.into_iter().next()
}

pub fn mac(name: &str) -> [u8; 6] {
    let s = sysfs(name, "address").unwrap_or_default();
    let mut m = [0; 6];
    for (d, h) in m.iter_mut().zip(s.split(':')) {
        *d = u8::from_str_radix(h, 16).unwrap_or(0);
    }
    m
}

/// Whether the cable is in. An interface that is down does not know.
pub fn carrier(name: &str) -> bool {
    sysfs(name, "carrier").as_deref() == Some("1")
}

fn request(name: &str) -> libc::ifreq {
    let mut r: libc::ifreq = unsafe { std::mem::zeroed() };
    for (d, s) in r.ifr_name.iter_mut().take(libc::IFNAMSIZ - 1).zip(name.bytes()) {
        *d = s as _;
    }
    r
}

fn sockaddr(a: Ipv4Addr) -> libc::sockaddr {
    let mut s: libc::sockaddr_in = unsafe { std::mem::zeroed() };
    s.sin_family = libc::AF_INET as _;
    s.sin_addr.s_addr = u32::from(a).to_be();
    unsafe { std::mem::transmute(s) }
}

fn ioctl<T>(nr: u32, arg: &mut T) -> io::Result<()> {
    let s = UdpSocket::bind((Ipv4Addr::UNSPECIFIED, 0))?;
    cvt(unsafe { libc::ioctl(s.as_raw_fd(), nr as _, arg as *mut T) } as i64).map(|_| ())
}

pub fn set_up(name: &str, up: bool) -> io::Result<()> {
    let mut r = request(name);
    ioctl(libc::SIOCGIFFLAGS as u32, &mut r)?;
    unsafe {
        let f = r.ifr_ifru.ifru_flags as i32;
        r.ifr_ifru.ifru_flags = if up { f | libc::IFF_UP } else { f & !libc::IFF_UP } as _;
    }
    ioctl(libc::SIOCSIFFLAGS as u32, &mut r)
}

/// Address 0.0.0.0 removes the current one together with its routes.
pub fn set_address(name: &str, addr: Ipv4Addr, mask: Ipv4Addr) -> io::Result<()> {
    let mut r = request(name);
    r.ifr_ifru.ifru_addr = sockaddr(addr);
    ioctl(libc::SIOCSIFADDR as u32, &mut r)?;
    if !addr.is_unspecified() {
        r.ifr_ifru.ifru_netmask = sockaddr(mask);
        ioctl(libc::SIOCSIFNETMASK as u32, &mut r)?;
    }
    Ok(())
}

/// Sends everything that is not local to `gw`.
pub fn set_gateway(name: &str, gw: Ipv4Addr) -> io::Result<()> {
    let mut dev = [0u8; libc::IFNAMSIZ];
    dev[..name.len()].copy_from_slice(name.as_bytes());
    let mut r: libc::rtentry = unsafe { std::mem::zeroed() };
    r.rt_dst = sockaddr(Ipv4Addr::UNSPECIFIED);
    r.rt_genmask = sockaddr(Ipv4Addr::UNSPECIFIED);
    r.rt_gateway = sockaddr(gw);
    r.rt_flags = libc::RTF_UP | libc::RTF_GATEWAY;
    r.rt_dev = dev.as_mut_ptr() as *mut _;
    match ioctl(libc::SIOCADDRT as u32, &mut r) {
        Err(e) if e.raw_os_error() == Some(libc::EEXIST) => Ok(()),
        r => r,
    }
}

/// Readable whenever an interface appears, disappears or changes its link.
pub fn link_events() -> io::Result<OwnedFd> {
    unsafe {
        let t = libc::SOCK_RAW | libc::SOCK_CLOEXEC | libc::SOCK_NONBLOCK;
        let fd = OwnedFd::from_raw_fd(cvt(libc::socket(libc::AF_NETLINK, t, libc::NETLINK_ROUTE) as i64)? as i32);
        let mut a: libc::sockaddr_nl = std::mem::zeroed();
        a.nl_family = libc::AF_NETLINK as _;
        a.nl_groups = libc::RTMGRP_LINK as u32;
        let n = std::mem::size_of_val(&a) as u32;
        cvt(libc::bind(fd.as_raw_fd(), &a as *const _ as *const _, n) as i64)?;
        Ok(fd)
    }
}

pub fn drain(fd: &OwnedFd) {
    let mut b = [0u8; 8192];
    while unsafe { libc::read(fd.as_raw_fd(), b.as_mut_ptr() as *mut _, b.len()) } > 0 {}
}
