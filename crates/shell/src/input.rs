//! Touchscreens, mice with absolute coordinates, and keys, read from evdev.

use optikit::Phase;
use std::fs::File;
use std::os::fd::{AsRawFd, RawFd};
use std::os::unix::fs::OpenOptionsExt;

#[derive(Clone, Copy, Debug, PartialEq)]
pub enum Ev {
    Pointer(Phase, f32, f32),
    /// Linux key code; 0 = up, 1 = down, 2 = repeat
    Key(u16, i32),
}

const EV_SYN: u16 = 0;
const EV_KEY: u16 = 1;
const EV_ABS: u16 = 3;
const ABS_X: u16 = 0x00;
const ABS_Y: u16 = 0x01;
const MT_SLOT: u16 = 0x2f;
const MT_X: u16 = 0x35;
const MT_Y: u16 = 0x36;
const MT_ID: u16 = 0x39;
const BTN_LEFT: u16 = 0x110;
const BTN_TOUCH: u16 = 0x14a;

/// Turns the raw event stream of one device into pointer and key events.
/// Follows the first finger; others are ignored until it lifts.
pub struct Tracker {
    range: [(i32, i32); 2],
    screen: (f32, f32),
    mt: bool,
    slot: i32,
    finger: Option<i32>,
    raw: (i32, i32),
    touching: bool,
    was: bool,
    sent: (i32, i32),
}

impl Tracker {
    pub fn new(range: [(i32, i32); 2], mt: bool, screen: (f32, f32)) -> Self {
        Tracker { range, screen, mt, slot: 0, finger: None, raw: (0, 0), touching: false, was: false, sent: (-1, -1) }
    }

    pub fn feed(&mut self, typ: u16, code: u16, val: i32, out: &mut Vec<Ev>) {
        let mine = self.finger == Some(self.slot);
        match (typ, code) {
            (EV_ABS, MT_SLOT) => self.slot = val,
            (EV_ABS, MT_ID) if val >= 0 && self.finger.is_none() => {
                self.finger = Some(self.slot);
                self.touching = true;
            }
            (EV_ABS, MT_ID) if val < 0 && mine => {
                self.finger = None;
                self.touching = false;
            }
            (EV_ABS, MT_X) if mine => self.raw.0 = val,
            (EV_ABS, MT_Y) if mine => self.raw.1 = val,
            (EV_ABS, ABS_X) if !self.mt => self.raw.0 = val,
            (EV_ABS, ABS_Y) if !self.mt => self.raw.1 = val,
            (EV_KEY, BTN_TOUCH | BTN_LEFT) => {
                if !self.mt {
                    self.touching = val != 0;
                }
            }
            (EV_KEY, c) if c < 0x100 => out.push(Ev::Key(c, val)),
            (EV_SYN, 0) => {
                let phase = match (self.was, self.touching) {
                    (false, true) => Phase::Down,
                    (true, true) if self.raw != self.sent => Phase::Move,
                    (true, false) => Phase::Up,
                    _ => return,
                };
                self.was = self.touching;
                self.sent = self.raw;
                let map = |v: i32, (lo, hi): (i32, i32), s: f32| (v - lo) as f32 / (hi - lo).max(1) as f32 * s;
                let x = map(self.raw.0, self.range[0], self.screen.0);
                let y = map(self.raw.1, self.range[1], self.screen.1);
                out.push(Ev::Pointer(phase, x, y));
            }
            _ => {}
        }
    }
}

pub struct Device {
    file: File,
    track: Tracker,
}

fn absinfo(f: &File, axis: u16) -> Option<(i32, i32)> {
    let mut a = [0i32; 6]; // value, min, max, fuzz, flat, resolution
    let req = 2u32 << 30 | 24 << 16 | 0x45 << 8 | (0x40 + axis as u32);
    let r = unsafe { libc::ioctl(f.as_raw_fd(), req as _, a.as_mut_ptr()) };
    (r >= 0 && a[2] > a[1]).then_some((a[1], a[2]))
}

pub fn open_all(screen: (f32, f32)) -> Vec<Device> {
    let mut v = Vec::new();
    for e in std::fs::read_dir("/dev/input").into_iter().flatten().flatten() {
        if !e.file_name().to_string_lossy().starts_with("event") {
            continue;
        }
        let Ok(file) = std::fs::OpenOptions::new().read(true).custom_flags(libc::O_NONBLOCK).open(e.path()) else {
            continue;
        };
        let mt = absinfo(&file, MT_X).zip(absinfo(&file, MT_Y));
        let range = mt.or_else(|| absinfo(&file, ABS_X).zip(absinfo(&file, ABS_Y))).unwrap_or(((0, 1), (0, 1)));
        v.push(Device { file, track: Tracker::new([range.0, range.1], mt.is_some(), screen) });
    }
    v
}

impl Device {
    pub fn fd(&self) -> RawFd {
        self.file.as_raw_fd()
    }

    /// Drains pending events. Runs of moves collapse into the last one.
    pub fn read(&mut self, out: &mut Vec<Ev>) {
        let mut b = [0u8; 24 * 64];
        loop {
            let n = unsafe { libc::read(self.fd(), b.as_mut_ptr() as *mut _, b.len()) };
            if n <= 0 {
                break;
            }
            for e in b[..n as usize].chunks_exact(24) {
                let typ = u16::from_ne_bytes([e[16], e[17]]);
                let code = u16::from_ne_bytes([e[18], e[19]]);
                let val = i32::from_ne_bytes([e[20], e[21], e[22], e[23]]);
                self.track.feed(typ, code, val, out);
            }
        }
        let mut i = 0;
        while i + 1 < out.len() {
            if let (Ev::Pointer(Phase::Move, ..), Ev::Pointer(Phase::Move, ..)) = (out[i], out[i + 1]) {
                out.remove(i);
            } else {
                i += 1;
            }
        }
    }
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn first_finger_wins() {
        let mut t = Tracker::new([(0, 100), (0, 100)], true, (200.0, 400.0));
        let mut o = Vec::new();
        for (a, b, c) in [(3, MT_SLOT, 0), (3, MT_ID, 5), (3, MT_X, 50), (3, MT_Y, 25), (0, 0, 0)] {
            t.feed(a, b, c, &mut o);
        }
        // second finger
        for (a, b, c) in [(3, MT_SLOT, 1), (3, MT_ID, 6), (3, MT_X, 90), (3, MT_Y, 90), (0, 0, 0)] {
            t.feed(a, b, c, &mut o);
        }
        for (a, b, c) in [(3, MT_SLOT, 0), (3, MT_ID, -1), (0, 0, 0)] {
            t.feed(a, b, c, &mut o);
        }
        assert_eq!(o, vec![Ev::Pointer(Phase::Down, 100.0, 100.0), Ev::Pointer(Phase::Up, 100.0, 100.0)]);
    }

    #[test]
    fn mouse_moves_only_count_while_pressed() {
        let mut t = Tracker::new([(0, 32767), (0, 32767)], false, (720.0, 1600.0));
        let mut o = Vec::new();
        t.feed(3, ABS_X, 100, &mut o);
        t.feed(0, 0, 0, &mut o);
        assert!(o.is_empty());
        t.feed(1, BTN_LEFT, 1, &mut o);
        t.feed(0, 0, 0, &mut o);
        t.feed(3, ABS_X, 200, &mut o);
        t.feed(0, 0, 0, &mut o);
        t.feed(1, BTN_LEFT, 0, &mut o);
        t.feed(0, 0, 0, &mut o);
        let phases: Vec<_> = o.iter().map(|e| if let Ev::Pointer(p, ..) = e { *p } else { Phase::None }).collect();
        assert_eq!(phases, [Phase::Down, Phase::Move, Phase::Up]);
    }
}
