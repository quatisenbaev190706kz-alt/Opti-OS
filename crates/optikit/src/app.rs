//! Event loop for apps: talks to the shell, keeps the window buffer, repaints
//! only what changed and sleeps whenever nothing does.

use crate::geom::Rect;
use crate::proto::{self, AppMsg, ShellMsg};
use crate::raster::Canvas;
use crate::scene::{self, Cmd, Damage};
use crate::sys::{self, Conn, Shm};
use crate::theme;
use crate::ui::{Input, Key, Phase, Ui};
use std::os::fd::{AsRawFd, RawFd};

pub struct Ctx {
    conn: Conn,
    pub utc_offset: i32,
    pub screen_timeout: u32,
}

impl Ctx {
    pub fn send(&self, m: AppMsg) {
        // A dead shell is noticed by the event loop on the next read.
        let _ = proto::send(&self.conn, &m, None);
    }
    pub fn toast(&self, s: &str) {
        self.send(AppMsg::Toast { text: s.into() });
    }
    /// Local wall-clock time.
    pub fn local(&self) -> i64 {
        sys::epoch() + self.utc_offset as i64 * 60
    }
}

/// What an app waits for besides the shell and its own next frame.
#[derive(Default)]
pub struct Waits {
    /// descriptors and poll(2) events
    pub fds: Vec<(RawFd, i16)>,
    /// ms since boot
    pub at: Option<u64>,
}

pub trait App {
    fn frame(&mut self, ui: &mut Ui, cx: &mut Ctx);
    /// Back gesture; false lets the shell close the window.
    fn back(&mut self, _cx: &mut Ctx) -> bool {
        false
    }
    /// Messages the event loop does not handle itself.
    fn message(&mut self, _m: &ShellMsg, _cx: &mut Ctx) {}
    fn waits(&self) -> Waits {
        Waits::default()
    }
    /// Something it waits for has happened. True asks for a new frame. Must
    /// not take long: the window waits meanwhile.
    fn woken(&mut self, _cx: &mut Ctx) -> bool {
        false
    }
    /// The app left the screen; it will be frozen shortly after.
    fn pause(&mut self) {}
}

/// Longest an app may take to save its state before the shell freezes it.
pub const PAUSE_GRACE_MS: u64 = 400;

pub fn run(app: &mut dyn App) -> std::io::Result<()> {
    let conn = Conn::connect(proto::SHELL_SOCK)?;
    let fd = conn.0.as_raw_fd();
    let mut cx = Ctx { conn, utc_offset: 0, screen_timeout: 60 };
    let mut shm: Option<Shm> = None;
    let (mut dens, mut dark, mut ru, mut inset) = (1.0f32, false, true, 0);
    let mut input = Input::default();
    let mut shown: Vec<Cmd> = Vec::new();
    let mut busy = false; // the shell is reading our buffer
    let mut visible = true;
    let mut dirty = false;
    let mut full = true; // buffer content is undefined, repaint everything
    let mut keyboard = false;
    let mut wake: Option<u64> = None;

    loop {
        let ready = visible && !busy;
        let timeout = match (ready, dirty, wake) {
            (true, true, _) => Some(0),
            (true, false, Some(t)) => Some(t.saturating_sub(sys::now_ms())),
            _ => None,
        };
        let mut w = app.waits();
        w.fds.insert(0, (fd, libc::POLLIN));
        let own = w.at.map(|t| t.saturating_sub(sys::now_ms()));
        let happened = sys::poll_for(&w.fds, timeout.into_iter().chain(own).min());
        if happened[0] {
            let Some((buf, _)) = cx.conn.recv()? else { return Ok(()) };
            let Some(m) = proto::decode::<ShellMsg>(&buf) else { continue };
            let mut event = false;
            match m {
                ShellMsg::Configure { w, h, density, dark: d, russian, utc_offset, timeout } => {
                    dens = density;
                    dark = d;
                    ru = russian;
                    cx.utc_offset = utc_offset;
                    cx.screen_timeout = timeout;
                    if shm.as_ref().is_none_or(|s| (s.w, s.h) != (w, h)) {
                        let s = Shm::create(w, h)?;
                        proto::send(&cx.conn, &AppMsg::Surface { w, h }, Some(s.fd.as_raw_fd()))?;
                        shm = Some(s);
                        full = true;
                    }
                }
                ShellMsg::FrameDone {} => {
                    busy = false;
                    continue;
                }
                ShellMsg::Pointer { phase, x, y, time } => {
                    let p = [Phase::Down, Phase::Move, Phase::Up, Phase::Cancel][phase.min(3) as usize];
                    input.pointer(p, x / dens, y / dens, time);
                    event = true;
                }
                ShellMsg::Key { code } => {
                    input.key = Key::from_code(code);
                    event = true;
                }
                ShellMsg::Text { s } => {
                    input.text = Some(s);
                    event = true;
                }
                ShellMsg::Back {} => {
                    if !app.back(&mut cx) {
                        cx.send(AppMsg::Finish {});
                    }
                }
                ShellMsg::Visible { on } => {
                    visible = on;
                    if !on {
                        app.pause();
                        if let Some(s) = &mut shm {
                            s.release();
                        }
                        crate::font::trim();
                        shown = Vec::new();
                        full = true;
                        busy = false;
                    }
                }
                ShellMsg::Inset { bottom } => inset = bottom,
                ref other => app.message(other, &mut cx),
            }
            dirty = true;
            // Events change state right away; the picture may wait.
            if event {
                if let Some(s) = &shm {
                    let size = (s.w as f32 / dens, (s.h - inset) as f32 / dens);
                    let mut ui = Ui::new(&mut input, theme::get(dark), ru, size, dens, sys::now_ms());
                    app.frame(&mut ui, &mut cx);
                }
                input.settle();
            }
            continue;
        }
        if happened[1..].contains(&true) || w.at.is_some_and(|t| t <= sys::now_ms()) {
            dirty |= app.woken(&mut cx);
        }
        if !ready || (!dirty && wake.is_none_or(|t| t > sys::now_ms())) {
            continue;
        }
        let Some(s) = &mut shm else {
            dirty = false;
            continue;
        };
        let size = (s.w as f32 / dens, (s.h - inset) as f32 / dens);
        let now = sys::now_ms();
        let mut ui = Ui::new(&mut input, theme::get(dark), ru, size, dens, now);
        app.frame(&mut ui, &mut cx);
        wake = ui.again.map(|a| now + a.max(16));
        dirty = false;
        let (cmds, kb) = (std::mem::take(&mut ui.cmds), ui.wants_keyboard);
        if kb != keyboard {
            keyboard = kb;
            cx.send(AppMsg::Keyboard { show: kb });
        }
        let all = Rect::new(0, 0, s.w, s.h);
        let damage = if full { Damage(vec![all]) } else { scene::diff(&shown, &cmds) };
        full = false;
        if !damage.is_empty() {
            let (w, h) = (s.w, s.h);
            scene::paint(&mut Canvas::new(s.pixels_mut(), w, h), &cmds, &damage);
            let u = damage.0.iter().fold(Rect::default(), |a, b| a.union(b)).intersect(&all);
            cx.send(AppMsg::Commit { x: u.x, y: u.y, w: u.w, h: u.h });
            busy = true;
        }
        shown = cmds;
    }
}
