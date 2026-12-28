//! Messages between apps, the shell and init, and their wire format.
//! One message per SOCK_SEQPACKET datagram: a tag byte, then the fields.

use crate::sys::Conn;
use std::os::fd::RawFd;

pub const SHELL_SOCK: &str = "/dev/socket/shell";
pub const INIT_SOCK: &str = "/dev/socket/init";
pub const NET_SOCK: &str = "/dev/socket/net";

/// Apps that ship with the system. The index fixes each app's user id, so only
/// ever append to this list.
pub const BUILTIN: [&str; 7] = ["settings", "files", "notes", "calc", "clock", "term", "monitor"];

pub trait Wire: Sized {
    fn put(&self, b: &mut Vec<u8>);
    fn get(b: &mut &[u8]) -> Option<Self>;
}

macro_rules! num {
    ($($t:ty),*) => { $(impl Wire for $t {
        fn put(&self, b: &mut Vec<u8>) { b.extend_from_slice(&self.to_le_bytes()); }
        fn get(b: &mut &[u8]) -> Option<Self> {
            let (h, t) = b.split_at_checked(std::mem::size_of::<$t>())?;
            *b = t;
            Some(<$t>::from_le_bytes(h.try_into().ok()?))
        }
    })* };
}
num!(u8, u16, u32, i32, u64, i64, f32);

impl Wire for bool {
    fn put(&self, b: &mut Vec<u8>) {
        b.push(*self as u8);
    }
    fn get(b: &mut &[u8]) -> Option<Self> {
        Some(u8::get(b)? != 0)
    }
}

impl Wire for String {
    fn put(&self, b: &mut Vec<u8>) {
        (self.len() as u32).put(b);
        b.extend_from_slice(self.as_bytes());
    }
    fn get(b: &mut &[u8]) -> Option<Self> {
        let n = u32::get(b)? as usize;
        let (h, t) = b.split_at_checked(n)?;
        *b = t;
        String::from_utf8(h.to_vec()).ok()
    }
}

macro_rules! messages {
    ($(#[$m:meta])* $name:ident { $($(#[$vm:meta])* $var:ident { $($f:ident : $t:ty),* $(,)? }),* $(,)? }) => {
        $(#[$m])*
        #[derive(Clone, Debug, PartialEq)]
        pub enum $name { $($(#[$vm])* $var { $($f: $t),* }),* }
        impl Wire for $name {
            fn put(&self, b: &mut Vec<u8>) {
                let mut tag = 0u8;
                $( if let $name::$var { $($f),* } = self { b.push(tag); $($f.put(b);)* return; } tag += 1; )*
                let _ = tag;
            }
            #[allow(unused_assignments)]
            fn get(b: &mut &[u8]) -> Option<Self> {
                let t = u8::get(b)?;
                let mut tag = 0u8;
                $( if t == tag { return Some($name::$var { $($f: <$t>::get(b)?),* }); } tag += 1; )*
                None
            }
        }
    };
}

messages! {
    /// App to shell.
    AppMsg {
        /// Carries the window buffer's descriptor.
        Surface { w: i32, h: i32 },
        /// The listed part of the buffer changed. Until `FrameDone` the app
        /// must not touch the buffer.
        Commit { x: i32, y: i32, w: i32, h: i32 },
        Keyboard { show: bool },
        Toast { text: String },
        /// Fires a notification at `at` (ms since boot), even if the app is
        /// frozen by then. `at` = 0 means now.
        Notify { id: u32, at: u64, title: String, text: String },
        CancelNotify { id: u32 },
        Finish {},
        // Privileged: accepted only from the apps named in the shell.
        Set { key: String, value: String },
        Install { path: String },
        Uninstall { app: String },
        Stop { app: String },
        SetNet { app: String, on: bool },
        PowerMenu {},
        ListApps {},
    }
}

messages! {
    /// Shell to app.
    ShellMsg {
        Configure { w: i32, h: i32, density: f32, dark: bool, russian: bool, utc_offset: i32, timeout: u32 },
        FrameDone {},
        /// phase: 0 down, 1 move, 2 up, 3 cancel. Pixels.
        Pointer { phase: u8, x: f32, y: f32, time: u64 },
        Key { code: u32 },
        Text { s: String },
        Back {},
        Visible { on: bool },
        /// Height of the keyboard covering the window, pixels.
        Inset { bottom: i32 },
        /// One line per app: id, label, 1 if it can be removed, 1 if running,
        /// network as in `InitEvt::Packages`.
        Apps { list: String },
        Installed { ok: bool, text: String },
    }
}

messages! {
    /// Shell to init. Init accepts these only from the shell's user.
    InitMsg {
        Launch { app: String },
        Kill { pid: i32 },
        Freeze { pid: i32, on: bool },
        Install { path: String },
        Uninstall { app: String },
        /// Lets an APK use the network, or stops that.
        SetNet { app: String, on: bool },
        PowerOff {},
        Reboot {},
    }
}

messages! {
    /// Init to shell.
    InitEvt {
        Launched { app: String, pid: i32 },
        Exited { pid: i32, status: i32 },
        /// For every installed APK a line: package, label, network (`-` not
        /// asked for, 0 switched off, 1 allowed).
        Packages { list: String },
        Installed { ok: bool, app: String, text: String },
    }
}

messages! {
    /// To opti-net. Anyone may connect; what a caller gets depends on its
    /// user id, which the kernel vouches for.
    NetMsg {
        /// Answered with `Addresses`.
        Resolve { host: String },
        /// TCP. Answered with `Connected` carrying the socket. ms, 0 = default.
        Connect { host: String, port: u16, timeout: u32 },
        /// A datagram socket that talks to one peer.
        Udp { host: String, port: u16 },
        /// A socket for ICMP echo requests to one host.
        Ping { host: String },
        /// `Status` now and after every change.
        Watch {},
        /// Only from the shell. `proxy` is host:port of an HTTP proxy, `dns`
        /// a list of servers to use instead of those the network offers.
        Config { on: bool, proxy: String, dns: String },
    }
}

messages! {
    /// From opti-net.
    NetEvt {
        Connected { addr: String },
        /// Separated by spaces.
        Addresses { list: String },
        /// kind: one of the `NET_*` constants.
        Failed { kind: u8, text: String },
        /// state: 0 off, 1 no network, 2 connecting, 3 connected.
        /// `allowed`: whether the asking app may use the network.
        Status { state: u8, allowed: bool, iface: String, mac: String, addr: String, gateway: String, dns: String, own_dns: bool, proxy: String },
    }
}

/// The app's manifest does not ask for the network.
pub const NET_DENIED: u8 = 0;
/// No network, or the user switched it off for this app.
pub const NET_OFFLINE: u8 = 1;
pub const NET_UNKNOWN_HOST: u8 = 2;
pub const NET_REFUSED: u8 = 3;
pub const NET_TIMEOUT: u8 = 4;
pub const NET_OTHER: u8 = 5;

pub fn send<T: Wire>(c: &Conn, m: &T, fd: Option<RawFd>) -> std::io::Result<()> {
    let mut b = Vec::with_capacity(64);
    m.put(&mut b);
    c.send(&b, fd)
}

pub fn decode<T: Wire>(mut b: &[u8]) -> Option<T> {
    let m = T::get(&mut b)?;
    b.is_empty().then_some(m)
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn round_trip() {
        let m = AppMsg::Notify { id: 7, at: 1 << 40, title: "Таймер".into(), text: String::new() };
        let mut b = Vec::new();
        m.put(&mut b);
        assert_eq!(decode::<AppMsg>(&b), Some(m));
    }

    #[test]
    fn malformed_messages_are_rejected() {
        let mut b = Vec::new();
        AppMsg::Toast { text: "hello".into() }.put(&mut b);
        for n in 0..b.len() {
            assert_eq!(decode::<AppMsg>(&b[..n]), None);
        }
        b.push(0);
        assert_eq!(decode::<AppMsg>(&b), None);
        assert_eq!(decode::<AppMsg>(&[200, 1, 2]), None);
        // A length field far beyond the datagram must not allocate or panic.
        assert_eq!(decode::<AppMsg>(&[3, 255, 255, 255, 255, 1]), None);
    }
}
