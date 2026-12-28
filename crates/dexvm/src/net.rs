//! Sockets and TLS for `opti.Net`. Connections come from opti-net; here they
//! are only read and written, never waiting inside a call: a thread that has
//! to wait goes through `Vm::wait_for` and calls again.

use crate::native::{natives, NativeFn};
use crate::threads::Wait;
use crate::vm::{Body, Ref, Vm, R};
use optikit::proto::{self, NetEvt, NetMsg};
use optikit::sys::{self, now_ms, Conn};
use rustls::pki_types::{pem::PemObject, CertificateDer, ServerName};
use rustls::{ClientConfig, ClientConnection, RootCertStore};
use std::collections::HashMap;
use std::io::{self, ErrorKind, Read, Write};
use std::net::TcpStream;
use std::os::fd::AsRawFd;
use std::sync::Arc;

/// Certificates the owner of the phone trusts in addition to the built-in ones.
const OWN_CERTS: &str = "/data/misc/cacerts";
/// Most bytes one call moves.
const PIECE: usize = 16 * 1024;

// What the methods return instead of a number of bytes.
const END: i32 = -1;
const TIMEOUT: i32 = -2;
const FAILED: i32 = -3;
const CLOSED: i32 = -4;

enum Stage {
    /// opti-net has not answered yet.
    Asked(Conn),
    Open(TcpStream),
    /// Reports about the state of the network.
    Watching(Conn),
    Failed,
}

struct Sock {
    stage: Stage,
    tls: Option<Box<ClientConnection>>,
    /// the address, or what went wrong
    text: String,
}

/// Keyed by the Java object they belong to; the garbage collector closes what
/// an app forgot.
#[derive(Default)]
pub struct Net {
    socks: HashMap<Ref, Sock>,
    tls: Option<Arc<ClientConfig>>,
}

impl Net {
    pub fn retain(&mut self, alive: impl Fn(Ref) -> bool) {
        self.socks.retain(|r, _| alive(*r));
    }

    fn config(&mut self) -> Arc<ClientConfig> {
        let make = || {
            let mut roots = RootCertStore { roots: webpki_roots::TLS_SERVER_ROOTS.to_vec() };
            let dir = if cfg!(feature = "preview") { std::env::var("OPTI_CACERTS").ok() } else { None };
            for f in std::fs::read_dir(dir.as_deref().unwrap_or(OWN_CERTS)).into_iter().flatten().flatten() {
                let Ok(b) = std::fs::read(f.path()) else { continue };
                roots.add_parsable_certificates(CertificateDer::pem_slice_iter(&b).flatten());
            }
            // The other providers need a C++ or Go toolchain to build.
            #[allow(deprecated)]
            let provider = rustls::crypto::ring::default_provider();
            let b = ClientConfig::builder_with_provider(Arc::new(provider));
            let b = b.with_safe_default_protocol_versions().expect("ring knows TLS 1.2 and 1.3");
            Arc::new(b.with_root_certificates(roots).with_no_client_auth())
        };
        self.tls.get_or_insert_with(make).clone()
    }
}

/// What to do about a socket that could not go on.
enum Step<T> {
    Done(T),
    /// poll(2) events
    Wait(i16),
}

type Io<T> = Result<Step<T>, String>;

fn blocked(e: &io::Error) -> bool {
    matches!(e.kind(), ErrorKind::WouldBlock | ErrorKind::Interrupted)
}

/// In the words of Android, which apps show to people.
fn words(e: io::Error) -> String {
    match e.kind() {
        ErrorKind::ConnectionReset => "Connection reset".into(),
        ErrorKind::BrokenPipe => "Broken pipe".into(),
        _ => e.to_string(),
    }
}

impl Sock {
    fn stream(&mut self) -> Result<(&mut TcpStream, Option<&mut ClientConnection>), String> {
        match &mut self.stage {
            Stage::Open(s) => Ok((s, self.tls.as_deref_mut())),
            _ => Err("Socket is not connected".into()),
        }
    }

    /// Sends what TLS has ready; tells whether something is left.
    fn send(s: &mut TcpStream, t: &mut ClientConnection) -> Result<bool, String> {
        while t.wants_write() {
            match t.write_tls(s) {
                Ok(_) => {}
                Err(e) if blocked(&e) => return Ok(true),
                Err(e) => return Err(words(e)),
            }
        }
        Ok(false)
    }

    /// Reads from the network into TLS; false if nothing is there.
    fn receive(s: &mut TcpStream, t: &mut ClientConnection) -> Result<bool, String> {
        match t.read_tls(s) {
            Ok(0) if t.is_handshaking() => return Err("connection closed during the TLS handshake".into()),
            Ok(_) => {}
            Err(e) if blocked(&e) => return Ok(false),
            Err(e) => return Err(words(e)),
        }
        if let Err(e) = t.process_new_packets() {
            // Tells the other side why.
            let _ = Sock::send(s, t);
            return Err(e.to_string());
        }
        Ok(true)
    }

    fn handshake(&mut self) -> Io<()> {
        let (s, Some(t)) = self.stream()? else { return Err("not a TLS connection".into()) };
        loop {
            let more = Sock::send(s, t)?;
            if !t.is_handshaking() && !more {
                return Ok(Step::Done(()));
            }
            if !Sock::receive(s, t)? {
                return Ok(Step::Wait(if more { libc::POLLIN | libc::POLLOUT } else { libc::POLLIN }));
            }
        }
    }

    fn read(&mut self, b: &mut [u8]) -> Io<usize> {
        let (s, t) = self.stream()?;
        let Some(t) = t else {
            return match s.read(b) {
                Ok(n) => Ok(Step::Done(n)),
                Err(e) if blocked(&e) => Ok(Step::Wait(libc::POLLIN)),
                Err(e) => Err(words(e)),
            };
        };
        loop {
            let more = Sock::send(s, t)?;
            match t.reader().read(b) {
                Ok(n) => return Ok(Step::Done(n)),
                Err(e) if blocked(&e) => {}
                // Closed without saying so in TLS. Many servers do that and
                // Android takes it for the end; HTTP counts the bytes itself.
                Err(e) if e.kind() == ErrorKind::UnexpectedEof => return Ok(Step::Done(0)),
                Err(e) => return Err(words(e)),
            }
            if !Sock::receive(s, t)? {
                return Ok(Step::Wait(if more { libc::POLLIN | libc::POLLOUT } else { libc::POLLIN }));
            }
        }
    }

    /// Takes a part of `b`, or none of it if it has to wait.
    fn write(&mut self, b: &[u8]) -> Io<usize> {
        let (s, t) = self.stream()?;
        let r = match t {
            None => s.write(b),
            Some(t) => {
                if Sock::send(s, t)? {
                    return Ok(Step::Wait(libc::POLLOUT));
                }
                let r = t.writer().write(b);
                Sock::send(s, t)?;
                r
            }
        };
        match r {
            Ok(n) => Ok(Step::Done(n)),
            Err(e) if blocked(&e) => Ok(Step::Wait(libc::POLLOUT)),
            Err(e) => Err(words(e)),
        }
    }

    fn flush(&mut self) -> Io<()> {
        let (s, t) = self.stream()?;
        let more = t.map_or(Ok(false), |t| Sock::send(s, t))?;
        Ok(if more { Step::Wait(libc::POLLOUT) } else { Step::Done(()) })
    }

    fn close(&mut self) {
        if let (Stage::Open(s), Some(t)) = (&mut self.stage, &mut self.tls) {
            t.send_close_notify();
            let _ = Sock::send(s, t);
        }
    }
}

/// Asks opti-net; without it (on a desktop) connects directly.
fn ask(m: &NetMsg) -> Sock {
    let new = |stage, text: String| Sock { stage, tls: None, text };
    match optikit::net::start(m) {
        Ok(c) if matches!(m, NetMsg::Watch {}) => new(Stage::Watching(c), String::new()),
        Ok(c) => new(Stage::Asked(c), String::new()),
        #[cfg(feature = "preview")]
        Err(_) => match m {
            NetMsg::Connect { host, port, .. } => match TcpStream::connect((host.as_str(), *port)) {
                Ok(s) => {
                    let _ = s.set_nonblocking(true);
                    let a = s.peer_addr().map_or(String::new(), |a| a.ip().to_string());
                    new(Stage::Open(s), a)
                }
                Err(e) if e.kind() == ErrorKind::ConnectionRefused => new(Stage::Failed, format!("{}\t{e}", proto::NET_REFUSED)),
                Err(e) => new(Stage::Failed, format!("{}\t{e}", proto::NET_UNKNOWN_HOST)),
            },
            _ => new(Stage::Failed, format!("{}\tno network", proto::NET_OFFLINE)),
        },
        #[cfg(not(feature = "preview"))]
        Err(e) => new(Stage::Failed, format!("{}\t{e}", proto::NET_OFFLINE)),
    }
}

/// The socket of the object in register `a`; None if it has been closed.
fn sock(vm: &mut Vm, a: usize) -> Option<&mut Sock> {
    let me = vm.stack[a];
    vm.host.net.socks.get_mut(&me)
}

fn wide(vm: &Vm, a: usize) -> u64 {
    vm.stack[a] as u64 | (vm.stack[a + 1] as u64) << 32
}

fn int(v: i32) -> R<u64> {
    Ok(v as u32 as u64)
}

/// Turns the result of a step into the result of the native method.
fn finish(vm: &mut Vm, a: usize, r: Io<i32>, end: u64) -> R<u64> {
    match r {
        Ok(Step::Done(n)) => int(n),
        Ok(Step::Wait(_)) if end != 0 && now_ms() >= end => int(TIMEOUT),
        Ok(Step::Wait(ev)) => {
            let fd = match sock(vm, a).map(|s| &s.stage) {
                Some(Stage::Open(s)) => s.as_raw_fd(),
                Some(Stage::Asked(c) | Stage::Watching(c)) => c.0.as_raw_fd(),
                _ => return int(CLOSED),
            };
            vm.wait_for(Wait::Fd(fd, ev, end))
        }
        Err(e) => {
            if let Some(s) = sock(vm, a) {
                s.text = e;
            }
            int(FAILED)
        }
    }
}

/// The range of a byte[] in registers a + 1 to a + 3.
fn piece(vm: &mut Vm, a: usize) -> R<(Ref, usize, usize)> {
    let (b, off, n) = (vm.stack[a + 1], vm.stack[a + 2] as i32, vm.stack[a + 3] as i32);
    let Body::Bytes(v) = &vm.objs[b as usize].body else {
        return Err(vm.throw("Ljava/lang/NullPointerException;", "buffer is null"));
    };
    let len = v.len();
    if off < 0 || n < 0 || off as usize + n as usize > len {
        let m = format!("length={len}; regionStart={off}; regionLength={n}");
        return Err(vm.throw("Ljava/lang/ArrayIndexOutOfBoundsException;", &m));
    }
    Ok((b, off as usize, (n as usize).min(PIECE)))
}

fn open(vm: &mut Vm, a: usize) -> R<u64> {
    let host = vm.text(vm.stack[a + 1])?;
    let (port, kind, timeout) = (vm.stack[a + 2] as u16, vm.stack[a + 3], vm.stack[a + 4]);
    let m = match kind {
        0 => NetMsg::Connect { host, port, timeout },
        1 => NetMsg::Udp { host, port },
        2 => NetMsg::Resolve { host },
        _ => NetMsg::Watch {},
    };
    vm.host.net.socks.insert(vm.stack[a], ask(&m));
    Ok(0)
}

/// Waits for the answer: 0, or FAILED and the reason in `text`.
fn answer(vm: &mut Vm, a: usize) -> R<u64> {
    let Some(s) = sock(vm, a) else { return int(CLOSED) };
    let Stage::Asked(c) = &s.stage else { return int(if matches!(s.stage, Stage::Failed) { FAILED } else { 0 }) };
    if !sys::poll_for(&[(c.0.as_raw_fd(), libc::POLLIN)], Some(0))[0] {
        return finish(vm, a, Ok(Step::Wait(libc::POLLIN)), 0);
    }
    (s.stage, s.text) = match optikit::net::finish(c) {
        Ok((NetEvt::Connected { addr }, Some(fd))) => {
            let t = TcpStream::from(fd);
            let _ = t.set_nonblocking(true);
            (Stage::Open(t), addr)
        }
        Ok((NetEvt::Addresses { list }, _)) => (Stage::Failed, list),
        Ok((NetEvt::Failed { kind, text }, _)) => (Stage::Failed, format!("{kind}\t{text}")),
        Ok(_) => (Stage::Failed, format!("{}\tunexpected answer", proto::NET_OTHER)),
        Err(e) => (Stage::Failed, format!("{}\t{e}", proto::NET_OTHER)),
    };
    int(if matches!(s.stage, Stage::Failed) { FAILED } else { 0 })
}

/// The next report about the network, null when the time is up, "" when the
/// service is gone.
fn report(vm: &mut Vm, a: usize) -> R<u64> {
    let end = wide(vm, a + 1);
    // On a desktop there is no opti-net: online, and nothing ever changes.
    #[cfg(feature = "preview")]
    if let Some(s @ Sock { stage: Stage::Failed, .. }) = sock(vm, a) {
        if !std::mem::take(&mut s.text).is_empty() {
            return Ok(vm.string("3\t1\teth0\t10.0.2.15/24\t10.0.2.2\t10.0.2.3\t") as u64);
        }
        let end = if end == 0 { now_ms() + 3_600_000 } else { end };
        return if now_ms() < end { vm.wait_for(Wait::Until(end)) } else { Ok(0) };
    }
    let Some(Sock { stage: Stage::Watching(c), .. }) = sock(vm, a) else { return Ok(vm.string("") as u64) };
    if !sys::poll_for(&[(c.0.as_raw_fd(), libc::POLLIN)], Some(0))[0] {
        if end != 0 && now_ms() >= end {
            return Ok(0);
        }
        return finish(vm, a, Ok(Step::Wait(libc::POLLIN)), end);
    }
    let s = match optikit::net::finish(c) {
        Ok((NetEvt::Status { state, allowed, iface, addr, gateway, dns, proxy, .. }, _)) => {
            [&*state.to_string(), if allowed { "1" } else { "0" }, &iface, &addr, &gateway, &dns, &proxy].join("\t")
        }
        _ => String::new(),
    };
    Ok(vm.string(&s) as u64)
}

pub fn table() -> HashMap<&'static str, NativeFn> {
    natives! {
        "Lopti/Net;open(Ljava/lang/String;III)V" => open;
        "Lopti/Net;answer()I" => answer;
        "Lopti/Net;report(J)Ljava/lang/String;" => report;
        "Lopti/Net;text()Ljava/lang/String;" => |vm, a| {
            let t = sock(vm, a).map_or("Socket closed".into(), |s| s.text.clone());
            Ok(vm.string(&t) as u64)
        };
        "Lopti/Net;secure(Ljava/lang/String;)Z" => |vm, a| {
            let host = vm.text(vm.stack[a + 1])?;
            let Ok(name) = ServerName::try_from(host) else { return Ok(0) };
            let c = vm.host.net.config();
            let (Some(s), Ok(t)) = (sock(vm, a), ClientConnection::new(c, name)) else { return Ok(0) };
            s.tls = Some(Box::new(t));
            Ok(1)
        };
        "Lopti/Net;handshake(J)I" => |vm, a| {
            let end = wide(vm, a + 1);
            let Some(s) = sock(vm, a) else { return int(CLOSED) };
            let r = s.handshake().map(|s| match s {
                Step::Done(()) => Step::Done(0),
                Step::Wait(e) => Step::Wait(e),
            });
            finish(vm, a, r, end)
        };
        "Lopti/Net;protocol()Ljava/lang/String;" => |vm, a| {
            let v = sock(vm, a).and_then(|s| s.tls.as_ref()?.protocol_version());
            let v = match v {
                Some(rustls::ProtocolVersion::TLSv1_3) => "TLSv1.3",
                Some(rustls::ProtocolVersion::TLSv1_2) => "TLSv1.2",
                _ => "NONE",
            };
            Ok(vm.string(v) as u64)
        };
        "Lopti/Net;read([BIIJ)I" => |vm, a| {
            let (b, off, n) = piece(vm, a)?;
            let end = wide(vm, a + 4);
            if n == 0 {
                return int(0);
            }
            let mut buf = [0; PIECE];
            let Some(s) = sock(vm, a) else { return int(CLOSED) };
            let r = s.read(&mut buf[..n]).map(|s| match s {
                Step::Done(0) => Step::Done(END),
                Step::Done(n) => Step::Done(n as i32),
                Step::Wait(e) => Step::Wait(e),
            });
            if let (Ok(Step::Done(n @ 1..)), Body::Bytes(v)) = (&r, &mut vm.objs[b as usize].body) {
                let n = *n as usize;
                v[off..off + n].iter_mut().zip(&buf).for_each(|(d, s)| *d = *s as i8);
            }
            finish(vm, a, r, end)
        };
        "Lopti/Net;write([BII)I" => |vm, a| {
            let (b, off, n) = piece(vm, a)?;
            if n == 0 {
                return int(0);
            }
            let mut buf = [0; PIECE];
            if let Body::Bytes(v) = &vm.objs[b as usize].body {
                buf.iter_mut().zip(&v[off..off + n]).for_each(|(d, s)| *d = *s as u8);
            }
            let Some(s) = sock(vm, a) else { return int(CLOSED) };
            let r = s.write(&buf[..n]).map(|s| match s {
                Step::Done(n) => Step::Done(n as i32),
                Step::Wait(e) => Step::Wait(e),
            });
            finish(vm, a, r, 0)
        };
        "Lopti/Net;flush()I" => |vm, a| {
            let Some(s) = sock(vm, a) else { return int(CLOSED) };
            let r = s.flush().map(|s| match s {
                Step::Done(()) => Step::Done(0),
                Step::Wait(e) => Step::Wait(e),
            });
            finish(vm, a, r, 0)
        };
        // Whether bytes or the end of the stream wait to be read.
        "Lopti/Net;ready()Z" => |vm, a| {
            let Some(s) = sock(vm, a) else { return Ok(0) };
            let Ok((s, t)) = s.stream() else { return Ok(0) };
            let inside = t.is_some_and(|t| t.process_new_packets().is_ok_and(|s| s.plaintext_bytes_to_read() > 0));
            Ok((inside || sys::poll_for(&[(s.as_raw_fd(), libc::POLLIN)], Some(0))[0]) as u64)
        };
        // Tells the other side that nothing more will come.
        "Lopti/Net;endOutput()V" => |vm, a| {
            if let Some(s) = sock(vm, a) {
                s.close();
                if let (Stage::Open(c), None) = (&s.stage, &s.tls) {
                    let _ = c.shutdown(std::net::Shutdown::Write);
                }
            }
            Ok(0)
        };
        "Lopti/Net;close()V" => |vm, a| {
            let me = vm.stack[a];
            if let Some(mut s) = vm.host.net.socks.remove(&me) {
                s.close();
                match &s.stage {
                    Stage::Open(c) => vm.wake_fd(c.as_raw_fd()),
                    Stage::Asked(c) | Stage::Watching(c) => vm.wake_fd(c.0.as_raw_fd()),
                    Stage::Failed => {}
                }
            }
            Ok(0)
        };
    }
}
