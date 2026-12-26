//! Display output through the kernel's DRM/KMS interface: one mode set, one
//! buffer, and explicit "this rectangle changed" flushes.

use optikit::geom::Rect;
use optikit::sys::cvt;
use std::io;
use std::os::fd::{AsRawFd, OwnedFd};

#[repr(C)]
#[derive(Clone, Copy, Default)]
struct Mode {
    clock: u32,
    hdisplay: u16,
    h: [u16; 4],
    vdisplay: u16,
    v: [u16; 4],
    vrefresh: u32,
    flags: u32,
    typ: u32,
    name: [u8; 32],
}

#[repr(C)]
#[derive(Default)]
struct Resources {
    fbs: u64,
    crtcs: u64,
    connectors: u64,
    encoders: u64,
    count_fbs: u32,
    count_crtcs: u32,
    count_connectors: u32,
    count_encoders: u32,
    limits: [u32; 4],
}

#[repr(C)]
#[derive(Default)]
struct Connector {
    encoders: u64,
    modes: u64,
    props: u64,
    prop_values: u64,
    count_modes: u32,
    count_props: u32,
    count_encoders: u32,
    encoder_id: u32,
    connector_id: u32,
    connector_type: u32,
    connector_type_id: u32,
    connection: u32,
    mm_width: u32,
    mm_height: u32,
    subpixel: u32,
    pad: u32,
}

#[repr(C)]
#[derive(Default)]
struct Encoder {
    encoder_id: u32,
    encoder_type: u32,
    crtc_id: u32,
    possible_crtcs: u32,
    possible_clones: u32,
}

#[repr(C)]
#[derive(Default)]
struct Crtc {
    connectors: u64,
    count_connectors: u32,
    crtc_id: u32,
    fb_id: u32,
    x: u32,
    y: u32,
    gamma_size: u32,
    mode_valid: u32,
    mode: Mode,
}

#[repr(C)]
#[derive(Default)]
struct CreateDumb {
    height: u32,
    width: u32,
    bpp: u32,
    flags: u32,
    handle: u32,
    pitch: u32,
    size: u64,
}

#[repr(C)]
#[derive(Default)]
struct MapDumb {
    handle: u32,
    pad: u32,
    offset: u64,
}

#[repr(C)]
#[derive(Default)]
struct AddFb {
    fb_id: u32,
    width: u32,
    height: u32,
    pitch: u32,
    bpp: u32,
    depth: u32,
    handle: u32,
}

#[repr(C)]
struct DirtyFb {
    fb_id: u32,
    flags: u32,
    color: u32,
    num_clips: u32,
    clips: u64,
}

fn ioctl<T>(fd: &OwnedFd, nr: u32, arg: &mut T) -> io::Result<()> {
    let req = 3 << 30 | (std::mem::size_of::<T>() as u32) << 16 | 0x64 << 8 | nr;
    loop {
        match cvt(unsafe { libc::ioctl(fd.as_raw_fd(), req as _, arg as *mut T) } as i64) {
            Ok(_) => return Ok(()),
            Err(e) if e.raw_os_error() == Some(libc::EINTR) => {}
            Err(e) => return Err(e),
        }
    }
}

pub struct Display {
    fd: OwnedFd,
    crtc: u32,
    connector: u32,
    mode: Mode,
    fb: u32,
    stride: usize, // in pixels
    map: *mut u32,
    pub w: i32,
    pub h: i32,
}

impl Display {
    pub fn open() -> io::Result<Display> {
        let mut last = io::Error::new(io::ErrorKind::NotFound, "no display device");
        for i in 0..4 {
            match Self::open_card(&format!("/dev/dri/card{i}")) {
                Ok(d) => return Ok(d),
                Err(e) if e.kind() == io::ErrorKind::NotFound => {}
                Err(e) => last = e,
            }
        }
        Err(last)
    }

    fn open_card(path: &str) -> io::Result<Display> {
        let fd: OwnedFd = std::fs::OpenOptions::new().read(true).write(true).open(path)?.into();
        let mut n = Resources::default();
        ioctl(&fd, 0xa0, &mut n)?;
        let mut crtcs = vec![0u32; n.count_crtcs as usize];
        let mut conns = vec![0u32; n.count_connectors as usize];
        let mut res = Resources {
            crtcs: crtcs.as_mut_ptr() as u64,
            connectors: conns.as_mut_ptr() as u64,
            count_crtcs: n.count_crtcs,
            count_connectors: n.count_connectors,
            ..Default::default()
        };
        ioctl(&fd, 0xa0, &mut res)?;

        for id in conns {
            let mut n = Connector { connector_id: id, ..Default::default() };
            ioctl(&fd, 0xa7, &mut n)?;
            if n.connection != 1 || n.count_modes == 0 {
                continue;
            }
            let mut modes = vec![Mode::default(); n.count_modes as usize];
            let mut encs = vec![0u32; n.count_encoders as usize];
            let mut c = Connector {
                connector_id: id,
                modes: modes.as_mut_ptr() as u64,
                encoders: encs.as_mut_ptr() as u64,
                count_modes: n.count_modes,
                count_encoders: n.count_encoders,
                ..Default::default()
            };
            ioctl(&fd, 0xa7, &mut c)?;
            const PREFERRED: u32 = 8;
            let mode = *modes.iter().find(|m| m.typ & PREFERRED != 0).unwrap_or(&modes[0]);
            let mut e = Encoder { encoder_id: *encs.first().unwrap_or(&0), ..Default::default() };
            ioctl(&fd, 0xa6, &mut e)?;
            let Some(&crtc) = crtcs.iter().enumerate().find(|(i, _)| e.possible_crtcs >> i & 1 == 1).map(|c| c.1)
            else {
                continue;
            };

            let (w, h) = (mode.hdisplay as u32, mode.vdisplay as u32);
            let mut d = CreateDumb { width: w, height: h, bpp: 32, ..Default::default() };
            ioctl(&fd, 0xb2, &mut d)?;
            let mut f = AddFb { width: w, height: h, pitch: d.pitch, bpp: 32, depth: 24, handle: d.handle, fb_id: 0 };
            ioctl(&fd, 0xae, &mut f)?;
            let mut m = MapDumb { handle: d.handle, ..Default::default() };
            ioctl(&fd, 0xb3, &mut m)?;
            let prot = libc::PROT_READ | libc::PROT_WRITE;
            let map = unsafe {
                libc::mmap(std::ptr::null_mut(), d.size as usize, prot, libc::MAP_SHARED, fd.as_raw_fd(), m.offset as _)
            };
            if map == libc::MAP_FAILED {
                return Err(io::Error::last_os_error());
            }
            return Ok(Display {
                fd,
                crtc,
                connector: id,
                mode,
                fb: f.fb_id,
                stride: d.pitch as usize / 4,
                map: map as *mut u32,
                w: w as i32,
                h: h as i32,
            });
        }
        Err(io::Error::new(io::ErrorKind::NotFound, "no connected display"))
    }

    /// Lights the panel up or switches it off.
    pub fn power(&self, on: bool) -> io::Result<()> {
        let mut conn = [self.connector];
        let mut c = Crtc { crtc_id: self.crtc, ..Default::default() };
        if on {
            c.connectors = conn.as_mut_ptr() as u64;
            c.count_connectors = 1;
            c.fb_id = self.fb;
            c.mode_valid = 1;
            c.mode = self.mode;
        }
        ioctl(&self.fd, 0xa2, &mut c)
    }

    /// Copies the given rectangles of `src` to the panel.
    pub fn flush(&self, src: &[u32], rects: &[Rect]) {
        let full = Rect::new(0, 0, self.w, self.h);
        let mut clips: Vec<[u16; 4]> = Vec::with_capacity(rects.len());
        for r in rects.iter().map(|r| r.intersect(&full)).filter(|r| !r.is_empty()) {
            for y in r.y..r.bottom() {
                let s = &src[(y * self.w + r.x) as usize..][..r.w as usize];
                unsafe {
                    let d = self.map.add(y as usize * self.stride + r.x as usize);
                    std::ptr::copy_nonoverlapping(s.as_ptr(), d, s.len());
                }
            }
            clips.push([r.x as u16, r.y as u16, r.right() as u16, r.bottom() as u16]);
        }
        if clips.is_empty() {
            return;
        }
        let mut d = DirtyFb {
            fb_id: self.fb,
            flags: 0,
            color: 0,
            num_clips: clips.len() as u32,
            clips: clips.as_mut_ptr() as u64,
        };
        // Panels that scan out continuously do not need (or support) this.
        let _ = ioctl(&self.fd, 0xb1, &mut d);
    }
}

#[cfg(test)]
mod tests {
    use super::*;
    use std::mem::size_of;
    #[test]
    fn struct_sizes_match_the_kernel_abi() {
        assert_eq!(size_of::<Mode>(), 68);
        assert_eq!(size_of::<Resources>(), 64);
        assert_eq!(size_of::<Connector>(), 80);
        assert_eq!(size_of::<Crtc>(), 104);
        assert_eq!(size_of::<CreateDumb>(), 32);
        assert_eq!(size_of::<AddFb>(), 28);
        assert_eq!(size_of::<DirtyFb>(), 24);
    }
}
