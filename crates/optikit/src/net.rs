//! Client side of opti-net, for everything that needs the network.

use crate::proto::{self, NetEvt, NetMsg};
use crate::sys::Conn;
use std::io;
use std::os::fd::OwnedFd;

/// Sends a request. The answer makes the connection readable.
pub fn start(m: &NetMsg) -> io::Result<Conn> {
    let c = Conn::connect(proto::NET_SOCK)?;
    proto::send(&c, m, None)?;
    Ok(c)
}

/// Reads one answer.
pub fn finish(c: &Conn) -> io::Result<(NetEvt, Option<OwnedFd>)> {
    let gone = || io::Error::new(io::ErrorKind::ConnectionAborted, "the network service is gone");
    let (b, fd) = c.recv()?.ok_or_else(gone)?;
    Ok((proto::decode(&b).ok_or_else(gone)?, fd))
}

pub fn call(m: &NetMsg) -> io::Result<(NetEvt, Option<OwnedFd>)> {
    finish(&start(m)?)
}
