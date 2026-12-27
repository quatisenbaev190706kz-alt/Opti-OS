//! The network service. It is the only program that touches the interface and
//! the only one with a way out; see broker.rs for how apps get theirs.
//!
//! `opti-net serve <uid>...` runs the service; the users are the built-in apps
//! that may use the network. `status`, `dns <host>` and `ping <host>` are
//! tools that ask it, like any app.

mod broker;
mod cli;
mod dhcp;
mod dns;
mod iface;

use broker::{Link, Net};
use optikit::proto;
use optikit::sys::{self, cvt};
use std::net::Ipv4Addr;
use std::os::fd::{AsRawFd, FromRawFd, OwnedFd};
use std::sync::Arc;

/// Keeps the interface configured for as long as the network is on.
struct Keeper {
    net: Arc<Net>,
    wake: OwnedFd,
    events: OwnedFd,
}

impl Keeper {
    /// Sleeps; true if something changed meanwhile.
    fn sleep(&self, ms: Option<u64>) -> bool {
        let r = sys::poll(&[self.wake.as_raw_fd(), self.events.as_raw_fd()], ms);
        let mut v = 0;
        unsafe { libc::eventfd_read(self.wake.as_raw_fd(), &mut v) };
        iface::drain(&self.events);
        r[0] || r[1]
    }

    fn on(&self) -> bool {
        self.net.cfg.lock().unwrap().on
    }

    fn run(&self) -> ! {
        let mut failures = 0;
        loop {
            let dev = iface::find();
            let mut l = Link { iface: dev.clone().unwrap_or_default(), ..Default::default() };
            if let Some(d) = &dev {
                l.mac = iface::mac(d).map(|b| format!("{b:02x}")).join(":");
            }
            if !self.on() {
                if let Some(d) = &dev {
                    let _ = iface::set_address(d, Ipv4Addr::UNSPECIFIED, Ipv4Addr::UNSPECIFIED);
                    let _ = iface::set_up(d, false);
                }
                self.net.set_link(l);
                self.sleep(None);
                continue;
            }
            l.state = 1;
            let Some(d) = dev else {
                self.net.set_link(l);
                self.sleep(None);
                continue;
            };
            if let Err(e) = iface::set_up(&d, true) {
                optikit::log!("opti-net: {d}: {e}");
            }
            if !iface::carrier(&d) {
                self.net.set_link(l);
                self.sleep(None);
                continue;
            }
            l.state = 2;
            self.net.set_link(l.clone());
            match dhcp::Client::new(&d).and_then(|c| c.acquire()) {
                Ok(Some(lease)) => {
                    failures = 0;
                    self.hold(&d, l, lease);
                }
                r => {
                    if let Err(e) = r {
                        optikit::log!("opti-net: dhcp: {e}");
                    }
                    failures += 1;
                    self.sleep(Some(1000 << failures.min(6)));
                }
            }
        }
    }

    /// Uses the lease until it ends, the link goes or the user says stop.
    fn hold(&self, dev: &str, mut l: Link, mut lease: iface::Lease) {
        'lease: loop {
            let apply = || {
                iface::set_address(dev, lease.addr, lease.mask)?;
                lease.gateway.map_or(Ok(()), |g| iface::set_gateway(dev, g))
            };
            if let Err(e) = apply() {
                optikit::log!("opti-net: {dev}: {e}");
            }
            l.state = 3;
            l.lease = Some(lease.clone());
            self.net.set_link(l.clone());
            let start = sys::now_ms();
            let mut next = lease.renew;
            loop {
                let passed = (sys::now_ms() - start) / 1000;
                if passed >= lease.expire {
                    break 'lease;
                }
                if passed >= next {
                    match dhcp::Client::new(dev).map(|c| c.renew(&lease, passed >= lease.rebind)) {
                        Ok(Ok(Some(new))) => {
                            let same = new.addr == lease.addr && new.mask == lease.mask;
                            // DNS or the gateway may still have moved.
                            lease = iface::Lease { server: if new.server.is_unspecified() { lease.server } else { new.server }, ..new };
                            if !same {
                                let _ = iface::set_address(dev, Ipv4Addr::UNSPECIFIED, Ipv4Addr::UNSPECIFIED);
                            }
                            continue 'lease;
                        }
                        Ok(Err(())) => break 'lease,
                        _ => {
                            // RFC 2131: half of what is left, but at least a minute.
                            let goal = if passed < lease.rebind { lease.rebind } else { lease.expire };
                            next = passed + ((goal - passed) / 2).max(60);
                        }
                    }
                    continue;
                }
                let until = next.min(lease.expire) - passed;
                if self.sleep(Some(until * 1000)) && (!self.on() || !iface::carrier(dev)) {
                    break 'lease;
                }
            }
        }
        let _ = iface::set_address(dev, Ipv4Addr::UNSPECIFIED, Ipv4Addr::UNSPECIFIED);
    }
}

fn serve(users: &[String]) -> std::io::Result<()> {
    let event = || -> std::io::Result<OwnedFd> {
        let fd = cvt(unsafe { libc::eventfd(0, libc::EFD_CLOEXEC | libc::EFD_NONBLOCK) } as i64)?;
        Ok(unsafe { OwnedFd::from_raw_fd(fd as i32) })
    };
    let wake = event()?;
    let net = Arc::new(Net::new(users.iter().filter_map(|u| u.parse().ok()).collect(), wake.try_clone()?));
    let keeper = Keeper { net: Arc::clone(&net), wake, events: iface::link_events()? };
    iface::set_up("lo", true)?;
    let sock = sys::listen(proto::NET_SOCK, 0o666)?;
    std::thread::Builder::new().stack_size(128 * 1024).spawn(move || keeper.run())?;
    net.serve(sock)
}

fn main() {
    let a: Vec<String> = std::env::args().skip(1).collect();
    let r = match a.iter().map(String::as_str).collect::<Vec<_>>()[..] {
        ["serve", ..] => {
            if let Err(e) = serve(&a[1..]) {
                optikit::log!("opti-net: {e}");
                std::process::exit(1);
            }
            Ok(())
        }
        ["status"] => cli::status(),
        ["dns", host] => cli::dns(host),
        ["ping", host] => cli::ping(host),
        _ => Err("usage: opti-net status | dns <host> | ping <host>".into()),
    };
    if let Err(e) = r {
        println!("{e}");
        std::process::exit(1);
    }
}
