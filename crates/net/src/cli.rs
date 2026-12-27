//! Tools for the terminal.

use optikit::net;
use optikit::proto::{NetEvt, NetMsg};
use optikit::sys;
use std::io;
use std::net::UdpSocket;
use std::os::fd::OwnedFd;
use std::time::Duration;

fn ask(m: NetMsg) -> Result<(NetEvt, Option<OwnedFd>), String> {
    match net::call(&m) {
        Ok((NetEvt::Failed { text, .. }, _)) => Err(text),
        Ok(r) => Ok(r),
        Err(e) => Err(format!("opti-net: {e}")),
    }
}

pub fn status() -> Result<(), String> {
    let (NetEvt::Status { state, iface, mac, addr, gateway, dns, proxy, .. }, _) = ask(NetMsg::Watch {})? else { return Ok(()) };
    println!("{iface}: {}", ["off", "no network", "connecting", "connected"][state as usize & 3]);
    for (k, v) in [("mac", mac), ("address", addr), ("gateway", gateway), ("dns", dns), ("proxy", proxy)] {
        if !v.is_empty() {
            println!("  {k:<8} {v}");
        }
    }
    Ok(())
}

pub fn dns(host: &str) -> Result<(), String> {
    if let (NetEvt::Addresses { list }, _) = ask(NetMsg::Resolve { host: host.into() }).map_err(|e| format!("{host}: {e}"))? {
        list.split(' ').for_each(|a| println!("{a}"));
    }
    Ok(())
}

pub fn ping(host: &str) -> Result<(), String> {
    let (NetEvt::Connected { addr }, Some(fd)) = ask(NetMsg::Ping { host: host.into() }).map_err(|e| format!("{host}: {e}"))? else {
        return Err("no socket".into());
    };
    let s: UdpSocket = fd.into();
    let us = || {
        let mut t = libc::timespec { tv_sec: 0, tv_nsec: 0 };
        unsafe { libc::clock_gettime(libc::CLOCK_MONOTONIC, &mut t) };
        t.tv_sec as u64 * 1_000_000 + t.tv_nsec as u64 / 1000
    };
    println!("ping {host} ({addr})");
    let mut got = 0;
    for seq in 1..=4u16 {
        let mut p = [0u8; 40];
        p[0] = 8; // echo request; the kernel fills in the id and the checksum
        p[6..8].copy_from_slice(&seq.to_be_bytes());
        let start = us();
        let end = start + 1_000_000;
        let sent = s.send(&p);
        if let Err(e) = &sent {
            println!("  {seq}: {e}");
        }
        while sent.is_ok() {
            let left = end.saturating_sub(us());
            if left == 0 {
                println!("  {seq}: no answer");
                break;
            }
            let _ = s.set_read_timeout(Some(Duration::from_micros(left)));
            let mut b = [0u8; 256];
            match s.recv(&mut b) {
                Ok(n) if n >= 8 && b[0] == 0 && b[6..8] == seq.to_be_bytes() => {
                    println!("  {seq}: {:.1} ms", (us() - start) as f64 / 1000.0);
                    got += 1;
                    break;
                }
                Ok(_) => {}
                Err(e) if e.kind() == io::ErrorKind::WouldBlock => {}
                Err(e) => {
                    println!("  {seq}: {e}");
                    break;
                }
            }
        }
        if seq < 4 {
            let rest = end.saturating_sub(us()) / 1000;
            sys::poll(&[], Some(rest));
        }
    }
    println!("{got} of 4 answered");
    Ok(())
}
