//! Runs an APK on a desktop without the system, driven by commands:
//! `tap X Y`, `hold X Y`, `swipe X0 Y0 X1 Y1`, `type TEXT`, `key CODE`, `back`,
//! `wait MS`, `shot FILE.png`. Coordinates are in dp on a 360 x 800 screen.
//! OPTI_FONTS names the font directory, LANG=en switches to English.

use crate::host::{open, AppHost};
use optikit::geom::Rect;
use optikit::raster::Canvas;
use optikit::scene::{self, Cmd, Damage};
use optikit::{Input, Key, Phase, Ui};
use std::time::{Duration, Instant};

const DENS: f32 = 2.0;
const SIZE: (f32, f32) = (360.0, 776.0);

struct Screen {
    app: AppHost,
    input: Input,
    cmds: Vec<Cmd>,
    /// when the app wants to draw again
    wake: Option<Instant>,
    frames: Vec<Duration>,
}

impl Screen {
    fn frame(&mut self) {
        let t = Instant::now();
        let ru = !std::env::var("LANG").is_ok_and(|l| l.starts_with("en"));
        let th = optikit::theme::get(false);
        let mut ui = Ui::new(&mut self.input, th, ru, SIZE, DENS, optikit::sys::now_ms());
        self.app.draw(&mut ui);
        self.wake = ui.again.map(|ms| Instant::now() + Duration::from_millis(ms.max(16)));
        self.cmds = std::mem::take(&mut ui.cmds);
        self.input.settle();
        self.frames.push(t.elapsed());
        for t in self.app.toasts() {
            println!("toast: {t}");
        }
    }

    fn wait(&mut self, ms: u64) {
        let end = Instant::now() + Duration::from_millis(ms);
        loop {
            let now = Instant::now();
            if now >= end {
                return;
            }
            if self.wake.is_some_and(|t| t <= now) {
                self.frame();
                continue;
            }
            let w = self.app.others_wait();
            let left = self.wake.map_or(end, |t| t.min(end)) - now;
            let own = w.at.map(|t| t.saturating_sub(optikit::sys::now_ms()));
            // Rounded up, or the last millisecond would be a busy loop.
            let ms = own.into_iter().chain([left.as_millis() as u64 + 1]).min();
            let happened = optikit::sys::poll_for(&w.fds, ms);
            let due = w.at.is_some_and(|t| t <= optikit::sys::now_ms());
            if (due || happened.contains(&true)) && self.app.run_others() {
                self.wake = Some(Instant::now());
            }
        }
    }

    fn point(&mut self, p: Phase, x: f32, y: f32) {
        self.input.pointer(p, x, y, optikit::sys::now_ms());
        self.frame();
    }

    fn shot(&self, path: &str) -> Result<(), String> {
        let (w, h) = ((SIZE.0 * DENS) as i32, (SIZE.1 * DENS) as i32);
        let mut px = vec![0u32; (w * h) as usize];
        scene::paint(&mut Canvas::new(&mut px, w, h), &self.cmds, &Damage(vec![Rect::new(0, 0, w, h)]));
        let mut raw = Vec::new();
        for row in px.chunks(w as usize) {
            raw.push(0);
            row.iter().for_each(|p| raw.extend_from_slice(&p.to_be_bytes()[1..]));
        }
        let mut png = b"\x89PNG\r\n\x1a\n".to_vec();
        let mut chunk = |name: &[u8], data: &[u8]| {
            png.extend((data.len() as u32).to_be_bytes());
            let body = [name, data].concat();
            png.extend(&body);
            png.extend(crc(&body).to_be_bytes());
        };
        let head = [&(w as u32).to_be_bytes()[..], &(h as u32).to_be_bytes(), &[8, 2, 0, 0, 0]].concat();
        chunk(b"IHDR", &head);
        chunk(b"IDAT", &miniz_oxide::deflate::compress_to_vec_zlib(&raw, 6));
        chunk(b"IEND", &[]);
        std::fs::write(path, png).map_err(|e| format!("{path}: {e}"))
    }
}

fn crc(b: &[u8]) -> u32 {
    !b.iter().fold(!0, |c, b| (0..8).fold(c ^ *b as u32, |c, _| c >> 1 ^ (c & 1) * 0xedb88320))
}

pub fn run(core: &str, apk: &str, script: &[&str]) -> Result<(), String> {
    let rd = |p: &str| std::fs::read(p).map_err(|e| format!("{p}: {e}"));
    let t = Instant::now();
    let apk = rd(apk)?;
    let m = crate::apk::manifest(&crate::apk::Zip::new(apk.clone())?, &Default::default())?;
    let mut vm = open(rd(core)?, apk)?;
    vm.host.console = true;
    let mut s = Screen { app: AppHost::new(vm, &m.activity), input: Input::default(), cmds: vec![], wake: None, frames: vec![] };
    s.frame();
    println!("first frame after {:?}", t.elapsed());
    let mut a = script.iter();
    while let Some(cmd) = a.next() {
        let mut text = || a.next().copied().ok_or(format!("{cmd}: an argument is missing"));
        let num = |s: &str| s.parse::<f32>().map_err(|_| format!("{cmd}: {s} is not a number"));
        match *cmd {
            "tap" | "hold" => {
                let (x, y) = (num(text()?)?, num(text()?)?);
                s.point(Phase::Down, x, y);
                s.wait(if *cmd == "tap" { 40 } else { 700 });
                s.point(Phase::Up, x, y);
                s.wait(50);
            }
            "swipe" => {
                let (x0, y0, x1, y1) = (num(text()?)?, num(text()?)?, num(text()?)?, num(text()?)?);
                s.point(Phase::Down, x0, y0);
                for i in 1..=8 {
                    s.wait(16);
                    let k = i as f32 / 8.0;
                    s.point(Phase::Move, x0 + (x1 - x0) * k, y0 + (y1 - y0) * k);
                }
                s.point(Phase::Up, x1, y1);
            }
            "type" => {
                s.input.text = Some(text()?.into());
                s.frame();
            }
            "key" => {
                s.input.key = Key::from_code(num(text()?)? as u32);
                s.frame();
            }
            "back" => {
                s.app.go_back();
                s.frame();
            }
            "wait" => {
                let ms = num(text()?)?;
                s.wait(ms as u64);
            }
            "shot" => s.shot(text()?)?,
            _ => return Err(format!("unknown command {cmd}")),
        }
    }
    s.frames.sort();
    println!("{} frames, median {:?}, slowest {:?}", s.frames.len(), s.frames[s.frames.len() / 2], s.frames[s.frames.len() - 1]);
    Ok(())
}
