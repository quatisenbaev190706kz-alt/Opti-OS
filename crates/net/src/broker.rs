//! Hands out connections. Apps live in empty network namespaces, so a socket
//! made here for a permitted app is the only way out.

use crate::dns::{self, Resolver};
use crate::iface::Lease;
use optikit::proto::{self, NetEvt, NetMsg};
use optikit::sys::{self, cvt, Conn};
use std::io::{self, Read, Write};
use std::net::{Ipv4Addr, SocketAddr, TcpStream, UdpSocket};
use std::os::fd::{AsRawFd, FromRawFd, OwnedFd};
use std::sync::atomic::{AtomicUsize, Ordering};
use std::sync::{Arc, Mutex};
use std::time::Duration;

const SYSTEM: u32 = 1000;
/// Users of installed apps start here.
const FIRST_APK: u32 = 10100;
const PACKAGES: &str = "/data/app/packages.list";
/// Requests one user may have in progress; the rest are refused.
const JOBS: usize = 32;
const STACK: usize = 96 * 1024;

#[derive(Clone, Default, PartialEq)]
pub struct Config {
    pub on: bool,
    pub proxy: String,
    pub dns: String,
}

#[derive(Clone, Default, PartialEq)]
pub struct Link {
    /// as in `NetEvt::Status`
    pub state: u8,
    pub iface: String,
    pub mac: String,
    pub lease: Option<Lease>,
}

pub struct Client {
    pub conn: Conn,
    uid: u32,
    watching: Mutex<bool>,
}

pub struct Net {
    pub cfg: Mutex<Config>,
    link: Mutex<Link>,
    clients: Mutex<Vec<Arc<Client>>>,
    jobs: Mutex<std::collections::HashMap<u32, usize>>,
    threads: AtomicUsize,
    resolver: Resolver,
    /// built-in apps that may use the network
    builtin: Vec<u32>,
    /// wakes the thread that looks after the link
    wake: OwnedFd,
}

type Fail = (u8, String);

/// What packages.list says about the user: `-` never asked for the network,
/// 0 the user switched it off, 1 allowed.
fn permission(list: &str, uid: u32) -> char {
    let row = list.lines().map(|l| l.split('\t').collect::<Vec<_>>()).find(|f| f.get(1).and_then(|u| u.parse().ok()) == Some(uid));
    row.and_then(|f| f.get(4)?.chars().next()).unwrap_or('-')
}

fn fail(e: io::Error) -> Fail {
    let kind = match e.kind() {
        io::ErrorKind::ConnectionRefused => proto::NET_REFUSED,
        io::ErrorKind::TimedOut | io::ErrorKind::WouldBlock => proto::NET_TIMEOUT,
        io::ErrorKind::NetworkUnreachable | io::ErrorKind::NetworkDown => proto::NET_OFFLINE,
        _ => proto::NET_OTHER,
    };
    (kind, e.to_string())
}

/// Names and addresses a proxy outside cannot know.
fn local(host: &str) -> bool {
    match host.parse::<Ipv4Addr>() {
        Ok(a) => a.is_private() || a.is_loopback() || a.is_link_local(),
        Err(_) => !host.contains('.'),
    }
}

pub fn host_port(s: &str) -> Option<(&str, u16)> {
    let (h, p) = s.trim().rsplit_once(':')?;
    Some((h, p.parse().ok().filter(|p| *p > 0)?)).filter(|p| dns::valid(p.0))
}

/// Asks an HTTP proxy to connect us to the host. The answer is read byte by
/// byte: what follows it belongs to the app.
fn tunnel(s: &mut TcpStream, host: &str, port: u16, end: u64) -> Result<(), Fail> {
    s.write_all(format!("CONNECT {host}:{port} HTTP/1.1\r\nHost: {host}:{port}\r\n\r\n").as_bytes()).map_err(fail)?;
    let mut b = Vec::new();
    while !b.ends_with(b"\r\n\r\n") {
        let left = end.saturating_sub(sys::now_ms());
        if left == 0 {
            return Err((proto::NET_TIMEOUT, "the proxy did not answer in time".into()));
        }
        s.set_read_timeout(Some(Duration::from_millis(left))).map_err(fail)?;
        let mut c = [0];
        if b.len() > 16384 || s.read(&mut c).map_err(fail)? == 0 {
            return Err((proto::NET_REFUSED, "the proxy closed the connection".into()));
        }
        b.push(c[0]);
    }
    let line = String::from_utf8_lossy(&b).lines().next().unwrap_or("").to_string();
    match line.split(' ').nth(1) {
        Some(code) if code.starts_with('2') => Ok(()),
        _ => Err((proto::NET_REFUSED, format!("the proxy refused: {line}"))),
    }
}

/// The name servers from the settings.
fn own(dns: &str) -> Vec<Ipv4Addr> {
    dns.split([' ', ',']).filter_map(|s| s.parse().ok()).collect()
}

impl Net {
    pub fn new(builtin: Vec<u32>, wake: OwnedFd) -> Net {
        Net {
            cfg: Mutex::default(),
            link: Mutex::default(),
            clients: Mutex::default(),
            jobs: Mutex::default(),
            threads: AtomicUsize::new(0),
            resolver: Resolver::default(),
            builtin,
            wake,
        }
    }

    /// Called by the link thread; tells everybody who is interested.
    pub fn set_link(&self, l: Link) {
        let old = std::mem::replace(&mut *self.link.lock().unwrap(), l.clone());
        if old == l {
            return;
        }
        if old.lease != l.lease {
            self.resolver.forget();
        }
        match (&l.lease, l.state) {
            (Some(a), 3) => optikit::log!("opti-net: {}: {}, renew in {} s", l.iface, a.addr, a.renew),
            (_, s) => optikit::log!("opti-net: {}", ["off", "no network", "connecting", "connected"][s as usize & 3]),
        }
        self.tell_all();
    }

    fn tell_all(&self) {
        for c in self.clients.lock().unwrap().iter().filter(|c| *c.watching.lock().unwrap()) {
            if proto::send(&c.conn, &self.status(c.uid), None).is_err() {
                // A frozen app with a full queue: it will ask again when it finds the end.
                unsafe { libc::shutdown(c.conn.0.as_raw_fd(), libc::SHUT_RDWR) };
            }
        }
    }

    fn status(&self, uid: u32) -> NetEvt {
        let (l, cfg) = (self.link.lock().unwrap().clone(), self.cfg.lock().unwrap().clone());
        let lease = l.lease.as_ref();
        NetEvt::Status {
            state: l.state,
            allowed: self.may(uid).is_ok(),
            iface: l.iface.clone(),
            // A lasting number that would let installed apps recognise the phone.
            mac: if uid < FIRST_APK { l.mac.clone() } else { String::new() },
            addr: lease.map_or(String::new(), |a| format!("{}/{}", a.addr, u32::from(a.mask).count_ones())),
            gateway: lease.and_then(|a| a.gateway).map_or(String::new(), |g| g.to_string()),
            dns: self.servers().iter().map(|s| s.ip().to_string()).collect::<Vec<_>>().join(" "),
            own_dns: !own(&cfg.dns).is_empty(),
            proxy: cfg.proxy,
        }
    }

    fn servers(&self) -> Vec<SocketAddr> {
        let own = own(&self.cfg.lock().unwrap().dns);
        let v = if own.is_empty() { self.link.lock().unwrap().lease.as_ref().map_or(vec![], |l| l.dns.clone()) } else { own };
        v.into_iter().map(|a| SocketAddr::from((a, 53))).collect()
    }

    fn may(&self, uid: u32) -> Result<(), Fail> {
        if uid == 0 || uid == SYSTEM || self.builtin.contains(&uid) {
            return Ok(());
        }
        match permission(&std::fs::read_to_string(PACKAGES).unwrap_or_default(), uid) {
            '1' => Ok(()),
            '0' => Err((proto::NET_OFFLINE, "the network is switched off for this app".into())),
            _ => Err((proto::NET_DENIED, "Permission denied (missing INTERNET permission?)".into())),
        }
    }

    fn resolve(&self, host: &str) -> Result<Vec<Ipv4Addr>, Fail> {
        self.resolver.resolve(host, &self.servers()).map_err(|e| match e {
            dns::Error::NotFound => (proto::NET_UNKNOWN_HOST, "no address associated with hostname".into()),
            dns::Error::Silent => (proto::NET_UNKNOWN_HOST, "the name servers do not answer".into()),
        })
    }

    fn dial(&self, host: &str, port: u16, end: u64) -> Result<TcpStream, Fail> {
        let v = self.resolve(host)?;
        let mut last = (proto::NET_TIMEOUT, "connection timed out".to_string());
        for (i, a) in v.iter().enumerate() {
            // Several addresses share the time, so a dead one does not eat it all.
            let left = end.saturating_sub(sys::now_ms()) / (v.len() - i).min(4) as u64;
            if left == 0 {
                break;
            }
            match TcpStream::connect_timeout(&(*a, port).into(), Duration::from_millis(left)) {
                Ok(s) => {
                    let _ = s.set_nodelay(true);
                    return Ok(s);
                }
                Err(e) => last = fail(e),
            }
        }
        Err(last)
    }

    fn connect(&self, host: &str, port: u16, timeout: u32) -> Result<(NetEvt, Option<OwnedFd>), Fail> {
        let end = sys::now_ms() + if timeout == 0 { 30_000 } else { timeout.min(300_000) as u64 };
        let proxy = self.cfg.lock().unwrap().proxy.clone();
        let s = match host_port(&proxy).filter(|_| !local(host)) {
            Some((h, p)) => {
                if !dns::valid(host) {
                    return Err((proto::NET_UNKNOWN_HOST, "not a host name".into()));
                }
                let mut s = self.dial(h, p, end)?;
                tunnel(&mut s, host, port, end)?;
                s.set_read_timeout(None).map_err(fail)?;
                s
            }
            None => self.dial(host, port, end)?,
        };
        let addr = s.peer_addr().map_err(fail)?.ip().to_string();
        Ok((NetEvt::Connected { addr }, Some(s.into())))
    }

    fn work(&self, uid: u32, m: NetMsg) -> Result<(NetEvt, Option<OwnedFd>), Fail> {
        self.may(uid)?;
        if self.link.lock().unwrap().state != 3 {
            return Err((proto::NET_OFFLINE, "Network is unreachable".into()));
        }
        match m {
            NetMsg::Resolve { host } => {
                let v: Vec<String> = self.resolve(&host)?.iter().map(|a| a.to_string()).collect();
                Ok((NetEvt::Addresses { list: v.join(" ") }, None))
            }
            NetMsg::Connect { host, port, timeout } => self.connect(&host, port, timeout),
            NetMsg::Udp { host, port } => {
                let a = self.resolve(&host)?[0];
                let s = UdpSocket::bind((Ipv4Addr::UNSPECIFIED, 0)).map_err(fail)?;
                s.connect((a, port)).map_err(fail)?;
                Ok((NetEvt::Connected { addr: a.to_string() }, Some(s.into())))
            }
            NetMsg::Ping { host } => {
                let a = self.resolve(&host)?[0];
                let t = libc::SOCK_DGRAM | libc::SOCK_CLOEXEC;
                let fd = cvt(unsafe { libc::socket(libc::AF_INET, t, libc::IPPROTO_ICMP) } as i64).map_err(fail)?;
                let s: UdpSocket = unsafe { OwnedFd::from_raw_fd(fd as i32) }.into();
                s.connect((a, 0)).map_err(fail)?;
                Ok((NetEvt::Connected { addr: a.to_string() }, Some(s.into())))
            }
            NetMsg::Watch {} | NetMsg::Config { .. } => unreachable!(),
        }
    }

    fn answer(c: &Client, r: Result<(NetEvt, Option<OwnedFd>), Fail>) {
        let (m, fd) = r.unwrap_or_else(|(kind, text)| (NetEvt::Failed { kind, text }, None));
        let _ = proto::send(&c.conn, &m, fd.as_ref().map(|f| f.as_raw_fd()));
    }

    fn handle(self: &Arc<Self>, c: &Arc<Client>, m: NetMsg) {
        match m {
            NetMsg::Watch {} => {
                *c.watching.lock().unwrap() = true;
                let _ = proto::send(&c.conn, &self.status(c.uid), None);
            }
            NetMsg::Config { on, proxy, dns } if c.uid == SYSTEM => {
                *self.cfg.lock().unwrap() = Config { on, proxy, dns };
                self.resolver.forget();
                unsafe { libc::eventfd_write(self.wake.as_raw_fd(), 1) };
                self.tell_all();
            }
            NetMsg::Config { .. } => optikit::log!("opti-net: user {} may not change settings", c.uid),
            m => {
                let n = *self.jobs.lock().unwrap().entry(c.uid).and_modify(|n| *n += 1).or_insert(1);
                let (net, c2) = (Arc::clone(self), Arc::clone(c));
                let done = |net: &Net, uid: u32| {
                    let mut j = net.jobs.lock().unwrap();
                    j.entry(uid).and_modify(|n| *n -= 1);
                    j.retain(|_, n| *n > 0);
                };
                let busy = || Err((proto::NET_OTHER, "too many requests at once".to_string()));
                if n > JOBS || self.threads.load(Ordering::Relaxed) >= 4 * JOBS {
                    done(self, c.uid);
                    return Net::answer(c, busy());
                }
                self.threads.fetch_add(1, Ordering::Relaxed);
                let job = move || {
                    let r = net.work(c2.uid, m);
                    done(&net, c2.uid);
                    net.threads.fetch_sub(1, Ordering::Relaxed);
                    Net::answer(&c2, r);
                };
                if std::thread::Builder::new().stack_size(STACK).spawn(job).is_err() {
                    done(self, c.uid);
                    self.threads.fetch_sub(1, Ordering::Relaxed);
                    Net::answer(c, busy());
                }
            }
        }
    }

    pub fn serve(self: &Arc<Self>, sock: OwnedFd) -> ! {
        loop {
            let now: Vec<Arc<Client>> = self.clients.lock().unwrap().clone();
            let mut fds = vec![sock.as_raw_fd()];
            fds.extend(now.iter().map(|c| c.conn.0.as_raw_fd()));
            let ready = sys::poll(&fds, None);
            for (c, _) in now.iter().zip(&ready[1..]).filter(|r| *r.1) {
                match c.conn.recv() {
                    Ok(Some((b, _))) => match proto::decode::<NetMsg>(&b) {
                        Some(m) => self.handle(c, m),
                        None => self.drop_client(c),
                    },
                    Err(e) if e.kind() == io::ErrorKind::WouldBlock => {}
                    _ => self.drop_client(c),
                }
            }
            if !ready[0] {
                continue;
            }
            let Ok(conn) = sys::accept(&sock) else { continue };
            let Ok((_, uid)) = conn.peer() else { continue };
            let mut v = self.clients.lock().unwrap();
            // One app must not use up the descriptors of all the others.
            if v.iter().filter(|c| c.uid == uid).count() < 2 * JOBS {
                v.push(Arc::new(Client { conn, uid, watching: Mutex::new(false) }));
            }
        }
    }

    fn drop_client(&self, c: &Arc<Client>) {
        self.clients.lock().unwrap().retain(|o| !Arc::ptr_eq(o, c));
    }
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn permissions() {
        let l = "a.b\t10100\tДемо\ta.b.M\t1\nc.d\t10101\tX\tc.d.M\t0\ne.f\t10102\tY\te.f.M\t-\nold.app\t10103\tZ\told.app.M\n";
        assert_eq!([10100, 10101, 10102, 10103, 10104, 101].map(|u| permission(l, u)), ['1', '0', '-', '-', '-', '-']);
    }

    #[test]
    fn proxies() {
        assert_eq!(host_port("10.0.2.2:8080"), Some(("10.0.2.2", 8080)));
        for bad in ["", "host", "host:", "host:0", "host:99999", "a b:80", "http://x:80"] {
            assert_eq!(host_port(bad), None, "{bad}");
        }
        assert!(local("192.168.1.1") && local("router") && !local("8.8.8.8") && !local("a.b"));
    }

    /// What the proxy sends right after its answer must reach the app.
    #[test]
    fn tunnels_leave_the_data_alone() {
        let l = std::net::TcpListener::bind("127.0.0.1:0").unwrap();
        let a = l.local_addr().unwrap();
        let t = std::thread::spawn(move || {
            for answer in ["HTTP/1.1 200 OK\r\nX: y\r\n\r\nhello", "HTTP/1.1 403 Forbidden\r\n\r\n"] {
                let (mut s, _) = l.accept().unwrap();
                let mut b = [0; 200];
                let n = s.read(&mut b).unwrap();
                assert!(b[..n].starts_with(b"CONNECT a.b:443 HTTP/1.1\r\nHost: a.b:443\r\n"));
                s.write_all(answer.as_bytes()).unwrap();
            }
        });
        let end = sys::now_ms() + 5000;
        let mut s = TcpStream::connect(a).unwrap();
        tunnel(&mut s, "a.b", 443, end).unwrap();
        let mut b = String::new();
        s.read_to_string(&mut b).unwrap();
        assert_eq!(b, "hello");
        let e = tunnel(&mut TcpStream::connect(a).unwrap(), "a.b", 443, end).unwrap_err();
        assert_eq!(e, (proto::NET_REFUSED, "the proxy refused: HTTP/1.1 403 Forbidden".into()));
        t.join().unwrap();
    }
}
