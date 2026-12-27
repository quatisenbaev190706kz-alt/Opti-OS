//! Thin wrappers over the Linux system calls the OS is built on.

use std::io;
use std::os::fd::{AsRawFd, FromRawFd, OwnedFd, RawFd};

pub fn cvt(r: i64) -> io::Result<i64> {
    if r < 0 {
        Err(io::Error::last_os_error())
    } else {
        Ok(r)
    }
}

/// Milliseconds since boot (monotonic).
pub fn now_ms() -> u64 {
    let mut t = libc::timespec { tv_sec: 0, tv_nsec: 0 };
    unsafe { libc::clock_gettime(libc::CLOCK_MONOTONIC, &mut t) };
    t.tv_sec as u64 * 1000 + t.tv_nsec as u64 / 1_000_000
}

/// Seconds since the epoch, UTC.
pub fn epoch() -> i64 {
    unsafe { libc::time(std::ptr::null_mut()) as i64 }
}

#[derive(Clone, Copy, PartialEq, Eq, Debug)]
pub struct Date {
    pub year: i32,
    pub month: u32,
    pub day: u32,
    /// 0 = Monday
    pub weekday: u32,
    pub hour: u32,
    pub min: u32,
    pub sec: u32,
}

/// Civil date for `t` seconds since the epoch (days-from-civil, inverted).
pub fn date(t: i64) -> Date {
    let days = t.div_euclid(86400);
    let s = t.rem_euclid(86400) as u32;
    let z = days + 719468;
    let era = z.div_euclid(146097);
    let doe = z.rem_euclid(146097);
    let yoe = (doe - doe / 1460 + doe / 36524 - doe / 146096) / 365;
    let doy = doe - (365 * yoe + yoe / 4 - yoe / 100);
    let mp = (5 * doy + 2) / 153;
    let month = if mp < 10 { mp + 3 } else { mp - 9 } as u32;
    Date {
        year: (yoe + era * 400) as i32 + (month <= 2) as i32,
        month,
        day: (doy - (153 * mp + 2) / 5 + 1) as u32,
        weekday: (days + 3).rem_euclid(7) as u32,
        hour: s / 3600,
        min: s / 60 % 60,
        sec: s % 60,
    }
}

/// Maps a file read-only for the life of the process.
pub fn map_file(path: &str) -> io::Result<&'static [u8]> {
    let f = std::fs::File::open(path)?;
    let len = f.metadata()?.len() as usize;
    unsafe {
        let p = libc::mmap(std::ptr::null_mut(), len, libc::PROT_READ, libc::MAP_SHARED, f.as_raw_fd(), 0);
        if p == libc::MAP_FAILED {
            return Err(io::Error::last_os_error());
        }
        Ok(std::slice::from_raw_parts(p as *const u8, len))
    }
}

/// A window buffer shared between an app and the shell.
pub struct Shm {
    ptr: *mut u32,
    pub w: i32,
    pub h: i32,
    pub fd: OwnedFd,
}

impl Shm {
    fn bytes(w: i32, h: i32) -> usize {
        w as usize * h as usize * 4
    }

    pub fn create(w: i32, h: i32) -> io::Result<Shm> {
        unsafe {
            let flags = libc::MFD_CLOEXEC | libc::MFD_ALLOW_SEALING;
            let fd = cvt(libc::memfd_create(c"surface".as_ptr(), flags) as i64)? as RawFd;
            let fd = OwnedFd::from_raw_fd(fd);
            cvt(libc::ftruncate(fd.as_raw_fd(), Self::bytes(w, h) as i64) as i64)?;
            cvt(libc::fcntl(fd.as_raw_fd(), libc::F_ADD_SEALS, libc::F_SEAL_SHRINK | libc::F_SEAL_GROW) as i64)?;
            Self::map(fd, w, h, libc::PROT_READ | libc::PROT_WRITE)
        }
    }

    /// Maps a buffer received from an app. The shrink seal is mandatory:
    /// without it an app could truncate the file and crash the shell.
    pub fn import(fd: OwnedFd, w: i32, h: i32) -> io::Result<Shm> {
        let bad = |m: &str| Err(io::Error::new(io::ErrorKind::InvalidInput, m.to_string()));
        unsafe {
            let seals = libc::fcntl(fd.as_raw_fd(), libc::F_GET_SEALS);
            if seals < 0 || seals & libc::F_SEAL_SHRINK == 0 {
                return bad("surface is not sealed");
            }
            let mut st: libc::stat = std::mem::zeroed();
            cvt(libc::fstat(fd.as_raw_fd(), &mut st) as i64)?;
            if w <= 0 || h <= 0 || w > 8192 || h > 8192 || (st.st_size as usize) < Self::bytes(w, h) {
                return bad("surface size mismatch");
            }
            Self::map(fd, w, h, libc::PROT_READ)
        }
    }

    unsafe fn map(fd: OwnedFd, w: i32, h: i32, prot: i32) -> io::Result<Shm> {
        let p = libc::mmap(std::ptr::null_mut(), Self::bytes(w, h), prot, libc::MAP_SHARED, fd.as_raw_fd(), 0);
        if p == libc::MAP_FAILED {
            return Err(io::Error::last_os_error());
        }
        Ok(Shm { ptr: p as *mut u32, w, h, fd })
    }

    pub fn pixels(&self) -> &[u32] {
        unsafe { std::slice::from_raw_parts(self.ptr, (self.w * self.h) as usize) }
    }

    /// Only valid on buffers this process created.
    pub fn pixels_mut(&mut self) -> &mut [u32] {
        unsafe { std::slice::from_raw_parts_mut(self.ptr, (self.w * self.h) as usize) }
    }

    /// Gives the memory back to the kernel; the next read sees zeros.
    pub fn release(&mut self) {
        let mode = libc::FALLOC_FL_PUNCH_HOLE | libc::FALLOC_FL_KEEP_SIZE;
        unsafe { libc::fallocate(self.fd.as_raw_fd(), mode, 0, Self::bytes(self.w, self.h) as i64) };
    }
}

impl Drop for Shm {
    fn drop(&mut self) {
        unsafe { libc::munmap(self.ptr as *mut libc::c_void, Self::bytes(self.w, self.h)) };
    }
}

/// Message-preserving local socket that can carry one file descriptor.
pub struct Conn(pub OwnedFd);

pub const MAX_MSG: usize = 60 * 1024;

fn addr(path: &str) -> (libc::sockaddr_un, u32) {
    let mut a: libc::sockaddr_un = unsafe { std::mem::zeroed() };
    a.sun_family = libc::AF_UNIX as _;
    assert!(path.len() < a.sun_path.len());
    for (d, s) in a.sun_path.iter_mut().zip(path.bytes()) {
        *d = s as _;
    }
    (a, std::mem::size_of::<libc::sockaddr_un>() as u32)
}

fn seqpacket() -> io::Result<OwnedFd> {
    let t = libc::SOCK_SEQPACKET | libc::SOCK_CLOEXEC;
    unsafe { Ok(OwnedFd::from_raw_fd(cvt(libc::socket(libc::AF_UNIX, t, 0) as i64)? as RawFd)) }
}

pub fn listen(path: &str, mode: u32) -> io::Result<OwnedFd> {
    let _ = std::fs::remove_file(path);
    let fd = seqpacket()?;
    let (a, n) = addr(path);
    unsafe {
        cvt(libc::bind(fd.as_raw_fd(), &a as *const _ as *const libc::sockaddr, n) as i64)?;
        use std::os::unix::fs::PermissionsExt;
        std::fs::set_permissions(path, std::fs::Permissions::from_mode(mode))?;
        cvt(libc::listen(fd.as_raw_fd(), 16) as i64)?;
    }
    Ok(fd)
}

pub fn accept(l: &OwnedFd) -> io::Result<Conn> {
    let f = libc::SOCK_CLOEXEC | libc::SOCK_NONBLOCK;
    let null = std::ptr::null_mut();
    let fd = cvt(unsafe { libc::accept4(l.as_raw_fd(), null, std::ptr::null_mut(), f) } as i64)?;
    Ok(Conn(unsafe { OwnedFd::from_raw_fd(fd as RawFd) }))
}

impl Conn {
    pub fn connect(path: &str) -> io::Result<Conn> {
        let fd = seqpacket()?;
        let (a, n) = addr(path);
        cvt(unsafe { libc::connect(fd.as_raw_fd(), &a as *const _ as *const libc::sockaddr, n) } as i64)?;
        Ok(Conn(fd))
    }

    /// (pid, uid) of the other end, vouched for by the kernel.
    pub fn peer(&self) -> io::Result<(i32, u32)> {
        let mut c = libc::ucred { pid: 0, uid: 0, gid: 0 };
        let mut n = std::mem::size_of::<libc::ucred>() as u32;
        let p = &mut c as *mut _ as *mut libc::c_void;
        let r = unsafe { libc::getsockopt(self.0.as_raw_fd(), libc::SOL_SOCKET, libc::SO_PEERCRED, p, &mut n) };
        cvt(r as i64)?;
        Ok((c.pid, c.uid))
    }

    pub fn send(&self, data: &[u8], fd: Option<RawFd>) -> io::Result<()> {
        unsafe {
            let mut iov = libc::iovec { iov_base: data.as_ptr() as *mut _, iov_len: data.len() };
            let mut m: libc::msghdr = std::mem::zeroed();
            m.msg_iov = &mut iov;
            m.msg_iovlen = 1;
            let mut ctl = [0u64; 4];
            if let Some(fd) = fd {
                m.msg_control = ctl.as_mut_ptr() as *mut _;
                m.msg_controllen = libc::CMSG_SPACE(4) as _;
                let c = libc::CMSG_FIRSTHDR(&m);
                (*c).cmsg_level = libc::SOL_SOCKET;
                (*c).cmsg_type = libc::SCM_RIGHTS;
                (*c).cmsg_len = libc::CMSG_LEN(4) as _;
                std::ptr::copy_nonoverlapping(&fd as *const i32 as *const u8, libc::CMSG_DATA(c), 4);
            }
            cvt(libc::sendmsg(self.0.as_raw_fd(), &m, libc::MSG_NOSIGNAL) as i64)?;
        }
        Ok(())
    }

    /// Receives one message. `Ok(None)` when the peer is gone.
    #[allow(clippy::type_complexity)]
    pub fn recv(&self) -> io::Result<Option<(Vec<u8>, Option<OwnedFd>)>> {
        let mut buf = vec![0u8; MAX_MSG];
        unsafe {
            let mut iov = libc::iovec { iov_base: buf.as_mut_ptr() as *mut _, iov_len: buf.len() };
            let mut m: libc::msghdr = std::mem::zeroed();
            let mut ctl = [0u64; 4];
            m.msg_iov = &mut iov;
            m.msg_iovlen = 1;
            m.msg_control = ctl.as_mut_ptr() as *mut _;
            m.msg_controllen = std::mem::size_of_val(&ctl) as _;
            let n = cvt(libc::recvmsg(self.0.as_raw_fd(), &mut m, libc::MSG_CMSG_CLOEXEC) as i64)?;
            let mut fd = None;
            let mut c = libc::CMSG_FIRSTHDR(&m);
            while !c.is_null() {
                if (*c).cmsg_level == libc::SOL_SOCKET && (*c).cmsg_type == libc::SCM_RIGHTS {
                    let cnt = ((*c).cmsg_len as usize - libc::CMSG_LEN(0) as usize) / 4;
                    for i in 0..cnt {
                        let raw = std::ptr::read_unaligned((libc::CMSG_DATA(c) as *const i32).add(i));
                        fd = Some(OwnedFd::from_raw_fd(raw));
                    }
                }
                c = libc::CMSG_NXTHDR(&m, c);
            }
            if n == 0 {
                return Ok(None);
            }
            buf.truncate(n as usize);
            Ok(Some((buf, fd)))
        }
    }

    pub fn set_nonblocking(&self) {
        unsafe {
            let f = libc::fcntl(self.0.as_raw_fd(), libc::F_GETFL);
            libc::fcntl(self.0.as_raw_fd(), libc::F_SETFL, f | libc::O_NONBLOCK);
        }
    }
}

/// Waits for readable descriptors. `timeout` in ms, `None` = forever.
/// Returns one flag per descriptor.
pub fn poll(fds: &[RawFd], timeout: Option<u64>) -> Vec<bool> {
    let v: Vec<_> = fds.iter().map(|&fd| (fd, libc::POLLIN)).collect();
    poll_for(&v, timeout)
}

/// The same with the events to wait for on each descriptor.
pub fn poll_for(fds: &[(RawFd, i16)], timeout: Option<u64>) -> Vec<bool> {
    let mut p: Vec<libc::pollfd> = fds.iter().map(|&(fd, events)| libc::pollfd { fd, events, revents: 0 }).collect();
    let t = timeout.map_or(-1, |t| t.min(i32::MAX as u64) as i32);
    let n = unsafe { libc::poll(p.as_mut_ptr(), p.len() as _, t) };
    p.iter().map(|f| n > 0 && f.revents != 0).collect()
}

/// Value in kB of a `/proc/meminfo`-style field.
pub fn field_kb(text: &str, name: &str) -> Option<u64> {
    let l = text.lines().find(|l| l.starts_with(name) && l[name.len()..].starts_with(':'))?;
    l[name.len() + 1..].split_whitespace().next()?.parse().ok()
}

pub fn meminfo(name: &str) -> u64 {
    std::fs::read_to_string("/proc/meminfo").ok().and_then(|t| field_kb(&t, name)).unwrap_or(0)
}

/// (total, free) bytes of the filesystem holding `path`.
pub fn disk(path: &str) -> (u64, u64) {
    let c = std::ffi::CString::new(path).unwrap_or_default();
    unsafe {
        let mut s: libc::statvfs = std::mem::zeroed();
        if libc::statvfs(c.as_ptr(), &mut s) != 0 {
            return (0, 0);
        }
        (s.f_blocks as u64 * s.f_frsize as u64, s.f_bavail as u64 * s.f_frsize as u64)
    }
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn dates() {
        let d = |y, mo, da, wd| Date { year: y, month: mo, day: da, weekday: wd, hour: 0, min: 0, sec: 0 };
        assert_eq!(date(0), d(1970, 1, 1, 3));
        assert_eq!(date(951782400), d(2000, 2, 29, 1));
        assert_eq!(date(1735689600), d(2025, 1, 1, 2));
        assert_eq!(date(-86400), d(1969, 12, 31, 2));
    }

    #[test]
    fn unsealed_or_short_surfaces_are_refused() {
        let s = Shm::create(4, 4).unwrap();
        assert!(Shm::import(s.fd.try_clone().unwrap(), 4, 4).is_ok());
        assert!(Shm::import(s.fd.try_clone().unwrap(), 4, 5).is_err());
        assert!(Shm::import(s.fd.try_clone().unwrap(), -4, -4).is_err());
        let f = std::fs::File::open("/proc/self/exe").unwrap();
        assert!(Shm::import(f.into(), 1, 1).is_err());
    }
}
