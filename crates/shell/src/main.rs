//! System shell: owns the screen and the touch panel, composites app windows,
//! and draws everything that is not an app.

mod drm;
mod input;
mod keyboard;
mod scene;
mod wallpaper;

use input::Ev;
use keyboard::{Keyboard, Typed};
use optikit::app::PAUSE_GRACE_MS;
use optikit::geom::Rect;
use optikit::proto::{self, AppMsg, InitEvt, InitMsg, NetEvt, NetMsg, ShellMsg};
use optikit::raster::Canvas;
use optikit::scene::{self as list, Cmd, Damage, Image, Op};
use optikit::sys::{self, Conn, Shm};
use optikit::{theme, Icon, Input, Key, Phase, Scroll, Ui};
use std::os::fd::AsRawFd;
use std::rc::Rc;

/// Status bar and gesture strip heights, dp.
pub const SB: f32 = 30.0;
pub const NB: f32 = 22.0;
const FRAME_MS: u64 = 16;
const CONFIG: &str = "/data/system/settings";

pub struct AppInfo {
    pub id: String,
    pub ru: String,
    pub en: String,
    pub icon: Option<Icon>,
    pub hue: u32,
    pub removable: bool,
    /// Network permission, as in `InitEvt::Packages`.
    net: char,
}

pub struct Task {
    pub app: String,
    pid: i32,
    conn: Option<Conn>,
    pub shm: Option<Rc<Shm>>,
    /// The window has content drawn since it was last shown.
    pub ready: bool,
    pub thumb: Option<Rc<Image>>,
    keyboard: bool,
    kb_hidden: bool,
    /// Russian or Latin letters; every app keeps its own choice.
    kb_ru: bool,
    shown: bool,
    pub frozen: bool,
    freeze_at: Option<u64>,
    owes_done: bool,
}

#[derive(Clone)]
pub struct Notice {
    pub app: String,
    pub id: u32,
    pub title: String,
    pub text: String,
    pub time: i64,
}

struct Alarm {
    at: u64,
    n: Notice,
}

#[derive(Clone, Copy, PartialEq, Debug)]
enum Grab {
    None,
    Shell,
    App,
    Nav,
    Shade,
    Edge,
    Lock,
}

pub struct Config {
    pub dark: bool,
    pub ru: bool,
    /// minutes east of UTC
    pub tz: i32,
    /// seconds until the screen switches off, 0 = never
    pub timeout: u32,
    pub net: bool,
    /// host:port of an HTTP proxy, or empty
    proxy: String,
    /// name servers instead of those the network offers
    dns: String,
}

/// A position that glides towards its target.
#[derive(Default, Clone, Copy)]
pub struct Glide {
    pub at: f32,
    pub to: f32,
}

impl Glide {
    fn jump(&mut self, v: f32) {
        *self = Glide { at: v, to: v };
    }
    fn step(&mut self, dt: f32) -> bool {
        if self.at == self.to {
            return false;
        }
        self.at += (self.to - self.at) * (1.0 - (-dt / 62.0).exp());
        if (self.at - self.to).abs() < 0.6 {
            self.at = self.to;
        }
        true
    }
}

pub struct Shell {
    display: drm::Display,
    init: Conn,
    /// opti-net, or when to look for it again
    net: Result<Conn, u64>,
    /// as in `NetEvt::Status`
    pub net_state: u8,
    pub dens: f32,
    /// screen size, dp
    pub size: (f32, f32),
    pub cfg: Config,
    pub apps: Vec<AppInfo>,
    /// running apps, most recent last
    pub tasks: Vec<Task>,
    strangers: Vec<(i32, Conn)>,
    pub front: Option<String>,
    pub app_y: Glide,
    pub recents: bool,
    pub rec_x: Glide,
    pub rec_lift: Option<(String, f32)>,
    pub locked: bool,
    pub lock_y: Glide,
    pub shade: Glide,
    pub power_menu: bool,
    pub ask_remove: Option<String>,
    pub toast: Option<(String, u64)>,
    pub heads: Option<(Notice, u64)>,
    pub notices: Vec<Notice>,
    alarms: Vec<Alarm>,
    grab: Grab,
    input: Input,
    kb: Keyboard,
    kb_shift: bool,
    pub home_scroll: Scroll,
    pub shade_scroll: Scroll,
    pub wallpaper: Rc<Image>,
    pub battery: Option<(u32, bool)>,
    pub memory: (u64, u64),
    shadow: Vec<u32>,
    shown: Vec<Cmd>,
    commits: Vec<(Rc<Shm>, Rect)>,
    screen_on: bool,
    dirty: bool,
    full: bool,
    wake: Option<u64>,
    last_frame: u64,
    last_touch: u64,
    installing: bool,
}

fn load_config() -> Config {
    let t = std::fs::read_to_string(CONFIG).unwrap_or_default();
    let get = |k: &str| t.lines().find_map(|l| l.split_once('=').filter(|(a, _)| *a == k)).map(|p| p.1);
    Config {
        dark: get("dark") != Some("0"),
        ru: get("ru") != Some("0"),
        tz: get("tz").and_then(|v| v.parse().ok()).unwrap_or(0),
        timeout: get("timeout").and_then(|v| v.parse().ok()).unwrap_or(60),
        net: get("net") != Some("0"),
        proxy: get("proxy").unwrap_or("").into(),
        dns: get("dns").unwrap_or("").into(),
    }
}

fn builtin() -> Vec<AppInfo> {
    let a = |id: &str, ru: &str, en: &str, icon, hue| AppInfo {
        id: id.into(),
        ru: ru.into(),
        en: en.into(),
        icon: Some(icon),
        hue,
        removable: false,
        net: '-',
    };
    vec![
        a("clock", "Часы", "Clock", Icon::Clock, 0xff1b3f8f),
        a("notes", "Заметки", "Notes", Icon::Notes, 0xffb0622a),
        a("files", "Файлы", "Files", Icon::Folder, 0xffb8860f),
        a("calc", "Калькулятор", "Calculator", Icon::Calc, 0xff2f7a52),
        a("term", "Терминал", "Terminal", Icon::Term, 0xff161f22),
        a("monitor", "Монитор", "Monitor", Icon::Monitor, 0xff8a2f45),
        a("settings", "Настройки", "Settings", Icon::Settings, 0xff4a5d66),
    ]
}

impl Shell {
    fn new() -> std::io::Result<Shell> {
        let display = drm::Display::open()?;
        let init = Conn::connect(proto::INIT_SOCK)?;
        init.set_nonblocking();
        let (w, h) = (display.w, display.h);
        // 360 dp across, like most phones.
        let dens = (w as f32 / 360.0 * 4.0).round() / 4.0;
        let cfg = load_config();
        let kb = Keyboard::new(cfg.ru);
        Ok(Shell {
            wallpaper: wallpaper::render(w, h, dens, cfg.dark),
            size: (w as f32 / dens, h as f32 / dens),
            shadow: vec![0; (w * h) as usize],
            display,
            init,
            net: Err(0),
            net_state: 0,
            dens,
            cfg,
            apps: builtin(),
            tasks: vec![],
            strangers: vec![],
            front: None,
            app_y: Glide::default(),
            recents: false,
            rec_x: Glide::default(),
            rec_lift: None,
            locked: true,
            lock_y: Glide::default(),
            shade: Glide::default(),
            power_menu: false,
            ask_remove: None,
            toast: None,
            heads: None,
            notices: vec![],
            alarms: vec![],
            grab: Grab::None,
            input: Input::default(),
            kb,
            kb_shift: false,
            home_scroll: Scroll::default(),
            shade_scroll: Scroll::default(),
            battery: None,
            memory: (0, 0),
            shown: vec![],
            commits: vec![],
            screen_on: false,
            dirty: true,
            full: true,
            wake: None,
            last_frame: 0,
            last_touch: sys::now_ms(),
            installing: false,
        })
    }

    pub fn local(&self) -> sys::Date {
        sys::date(sys::epoch() + self.cfg.tz as i64 * 60)
    }

    pub fn say(&self, ru: &'static str, en: &'static str) -> &'static str {
        if self.cfg.ru {
            ru
        } else {
            en
        }
    }

    fn to_init(&self, m: InitMsg) {
        if let Err(e) = proto::send(&self.init, &m, None) {
            optikit::log!("shell: init: {e}");
        }
    }

    pub fn info(&self, id: &str) -> Option<&AppInfo> {
        self.apps.iter().find(|a| a.id == id)
    }

    pub fn label(&self, a: &AppInfo) -> String {
        if self.cfg.ru { &a.ru } else { &a.en }.clone()
    }

    pub fn task(&self, app: &str) -> Option<&Task> {
        self.tasks.iter().find(|t| t.app == app)
    }

    fn task_mut(&mut self, app: &str) -> Option<&mut Task> {
        self.tasks.iter_mut().find(|t| t.app == app)
    }

    fn tell(&self, app: &str, m: ShellMsg) {
        if let Some(c) = self.task(app).and_then(|t| t.conn.as_ref()) {
            let _ = proto::send(c, &m, None);
        }
    }

    fn tell_front(&self, m: ShellMsg) {
        if let Some(f) = &self.front {
            self.tell(f, m);
        }
    }

    fn configure(&self) -> ShellMsg {
        ShellMsg::Configure {
            w: self.display.w,
            h: self.display.h - self.dp(SB) - self.dp(NB),
            density: self.dens,
            dark: self.cfg.dark,
            russian: self.cfg.ru,
            utc_offset: self.cfg.tz,
            timeout: self.cfg.timeout,
        }
    }

    pub fn dp(&self, v: f32) -> i32 {
        (v * self.dens).round() as i32
    }

    fn save_config(&self) {
        let c = &self.cfg;
        let s = format!(
            "dark={}\nru={}\ntz={}\ntimeout={}\nnet={}\nproxy={}\ndns={}\n",
            c.dark as u8, c.ru as u8, c.tz, c.timeout, c.net as u8, c.proxy, c.dns
        );
        let tmp = format!("{CONFIG}.tmp");
        if let Err(e) = std::fs::write(&tmp, s).and_then(|_| std::fs::rename(&tmp, CONFIG)) {
            optikit::log!("shell: settings: {e}");
        }
    }

    pub fn set(&mut self, key: &str, value: &str) {
        match key {
            "dark" => {
                self.cfg.dark = value == "1";
                self.wallpaper = wallpaper::render(self.display.w, self.display.h, self.dens, self.cfg.dark);
            }
            "ru" => {
                self.cfg.ru = value == "1";
                self.kb.ru = self.cfg.ru;
            }
            "tz" => self.cfg.tz = value.parse().unwrap_or(0).clamp(-720, 840),
            "timeout" => self.cfg.timeout = value.parse().unwrap_or(60),
            "net" | "proxy" | "dns" => {
                let v: String = value.chars().filter(|c| !c.is_control()).take(200).collect();
                match key {
                    "net" => self.cfg.net = v == "1",
                    "proxy" => self.cfg.proxy = v.trim().into(),
                    _ => self.cfg.dns = v.trim().into(),
                }
                self.save_config();
                self.configure_net();
                self.dirty = true;
                return;
            }
            _ => return,
        }
        self.save_config();
        let m = self.configure();
        for t in &self.tasks {
            self.tell(&t.app, m.clone());
        }
        self.dirty = true;
    }

    // --- app life cycle ---

    pub fn open_app(&mut self, id: &str) {
        if self.front.as_deref() == Some(id) && self.app_y.to == 0.0 {
            self.shade.to = 0.0;
            return;
        }
        if let Some(f) = self.front.take() {
            self.hide_task(&f);
        }
        self.recents = false;
        self.shade.to = 0.0;
        if let Some(i) = self.tasks.iter().position(|t| t.app == id) {
            let t = self.tasks.remove(i);
            self.tasks.push(t);
            self.show_task(id);
        } else {
            self.tasks.push(Task {
                app: id.into(),
                pid: 0,
                conn: None,
                shm: None,
                ready: false,
                thumb: None,
                keyboard: false,
                kb_hidden: false,
                // Commands are in Latin letters.
                kb_ru: self.cfg.ru && id != "term",
                shown: true,
                frozen: false,
                freeze_at: None,
                owes_done: false,
            });
            self.to_init(InitMsg::Launch { app: id.into() });
        }
        self.front = Some(id.into());
        if let Some(t) = self.task(id) {
            self.kb.ru = t.kb_ru;
        }
        self.app_y = Glide { at: self.size.1 * 0.3, to: 0.0 };
        self.dirty = true;
    }

    fn show_task(&mut self, app: &str) {
        let Some(t) = self.task_mut(app) else { return };
        t.freeze_at = None;
        if t.shown {
            return;
        }
        t.shown = true;
        t.ready = false;
        let (pid, frozen) = (t.pid, std::mem::take(&mut t.frozen));
        if frozen {
            self.to_init(InitMsg::Freeze { pid, on: false });
        }
        self.tell(app, ShellMsg::Visible { on: true });
    }

    fn hide_task(&mut self, app: &str) {
        let ru = self.kb.ru;
        self.tell(app, ShellMsg::Visible { on: false });
        if let Some(t) = self.task_mut(app) {
            t.shown = false;
            t.ready = false;
            t.owes_done = false;
            t.kb_ru = ru;
            t.freeze_at = Some(sys::now_ms() + PAUSE_GRACE_MS);
        }
    }

    /// Sends the front app to the background; `up` = by the home gesture.
    fn leave_app(&mut self, up: bool, recents: bool) {
        let Some(f) = self.front.clone() else {
            self.recents = recents;
            return;
        };
        let keys = if self.keyboard_up() { self.dp(keyboard::HEIGHT) } else { 0 };
        if let Some(t) = self.task_mut(&f) {
            if let (true, Some(s)) = (t.ready, &t.shm) {
                t.thumb = Some(scene::thumbnail(s, s.h - keys));
            }
        }
        self.recents = recents;
        self.rec_x.jump(0.0);
        self.app_y.to = if up { -self.size.1 } else { self.size.1 };
        self.dirty = true;
    }

    pub fn stop_app(&mut self, app: &str) {
        if let Some(t) = self.task(app) {
            self.to_init(InitMsg::Kill { pid: t.pid });
        }
    }

    fn forget_task(&mut self, pid: i32, status: i32) {
        let Some(i) = self.tasks.iter().position(|t| t.pid == pid) else { return };
        let t = self.tasks.remove(i);
        if self.front.as_deref() == Some(&t.app) {
            self.front = None;
            // Exit code, or a signal other than our own SIGKILL.
            if status != 0 && status & 0x7f != libc::SIGKILL {
                let name = self.info(&t.app).map(|a| self.label(a)).unwrap_or_default();
                self.show_toast(format!("{name}: {}", self.say("приложение остановлено", "app stopped")));
            }
        }
        self.dirty = true;
    }

    pub fn show_toast(&mut self, s: String) {
        self.toast = Some((s, sys::now_ms() + 2400));
        self.dirty = true;
    }

    pub fn lock(&mut self) {
        self.locked = true;
        self.lock_y.jump(0.0);
        self.shade.jump(0.0);
        self.power_menu = false;
        self.recents = false;
        if let Some(f) = self.front.clone() {
            self.hide_task(&f);
        }
        self.dirty = true;
    }

    fn unlock(&mut self) {
        self.locked = false;
        self.lock_y.to = -self.size.1;
        if let Some(f) = self.front.clone() {
            self.show_task(&f);
        }
        self.dirty = true;
    }

    fn set_screen(&mut self, on: bool) {
        if on == self.screen_on {
            return;
        }
        if !on {
            self.lock();
            self.grab = Grab::None;
        }
        if let Err(e) = self.display.power(on) {
            optikit::log!("shell: display power: {e}");
        }
        self.screen_on = on;
        self.full = true;
        self.dirty = true;
        self.last_touch = sys::now_ms();
    }

    pub fn power_off(&mut self, reboot: bool) {
        self.to_init(if reboot { InitMsg::Reboot {} } else { InitMsg::PowerOff {} });
    }

    pub fn uninstall(&mut self, id: &str) {
        if self.info(id).is_some_and(|a| a.removable) {
            self.notices.retain(|n| n.app != id);
            self.alarms.retain(|a| a.n.app != id);
            self.to_init(InitMsg::Uninstall { app: id.into() });
        }
    }

    // --- keyboard ---

    pub fn keyboard_up(&self) -> bool {
        let t = self.front.as_ref().and_then(|f| self.task(f));
        t.is_some_and(|t| t.keyboard && !t.kb_hidden && t.ready) && self.app_y.to == 0.0 && !self.locked
    }

    fn update_inset(&mut self) {
        let bottom = if self.keyboard_up() { self.dp(keyboard::HEIGHT) } else { 0 };
        self.tell_front(ShellMsg::Inset { bottom });
        self.dirty = true;
    }

    fn hide_keyboard(&mut self, hidden: bool) {
        let Some(f) = self.front.clone() else { return };
        if let Some(t) = self.task_mut(&f) {
            if t.kb_hidden == hidden {
                return;
            }
            t.kb_hidden = hidden;
        }
        self.update_inset();
    }

    fn typed(&mut self, k: Typed) {
        match k {
            Typed::Text(s) => self.tell_front(ShellMsg::Text { s }),
            Typed::Key(k) => self.tell_front(ShellMsg::Key { code: k.code() }),
            Typed::Hide => self.hide_keyboard(true),
        }
    }

    // --- events ---

    fn on_event(&mut self, e: Ev) {
        let now = sys::now_ms();
        self.last_touch = now;
        match e {
            Ev::Key(code, val) => self.on_key(code, val),
            Ev::Pointer(Phase::Down, ..) if !self.screen_on => self.set_screen(true),
            Ev::Pointer(phase, px, py) => {
                if self.screen_on && (phase == Phase::Down || self.grab != Grab::None) {
                    self.on_pointer(phase, px, py, now);
                }
            }
        }
    }

    fn on_key(&mut self, code: u16, val: i32) {
        const ESC: u16 = 1;
        const LSHIFT: u16 = 42;
        const RSHIFT: u16 = 54;
        const LALT: u16 = 56;
        const HOME: u16 = 102;
        const POWER: u16 = 116;
        const LMETA: u16 = 125;
        const BACK: u16 = 158;
        if code == LSHIFT || code == RSHIFT {
            self.kb_shift = val != 0;
            return;
        }
        if val == 0 {
            return;
        }
        if code == POWER {
            self.set_screen(!self.screen_on);
            return;
        }
        if !self.screen_on {
            self.set_screen(true);
            return;
        }
        if self.locked {
            return;
        }
        let key = match code {
            28 | 96 => Some(Key::Enter),
            14 => Some(Key::Backspace),
            111 => Some(Key::Delete),
            105 => Some(Key::Left),
            106 => Some(Key::Right),
            103 => Some(Key::Up),
            108 => Some(Key::Down),
            15 => Some(Key::Tab),
            _ => None,
        };
        match code {
            ESC | BACK => self.back(),
            HOME | LMETA => self.leave_app(true, false),
            LALT if self.kb_shift => {
                self.kb.ru = !self.kb.ru;
                self.dirty = true;
            }
            _ if key.is_some() => self.tell_front(ShellMsg::Key { code: key.unwrap().code() }),
            _ => {
                if let Some(c) = keyboard::hardware(code, self.kb_shift, self.kb.ru) {
                    self.tell_front(ShellMsg::Text { s: c.into() });
                }
            }
        }
    }

    fn back(&mut self) {
        if self.power_menu {
            self.power_menu = false;
        } else if self.ask_remove.take().is_some() {
        } else if self.shade.to > 0.0 {
            self.shade.to = 0.0;
        } else if self.recents {
            self.recents = false;
        } else if self.keyboard_up() {
            self.hide_keyboard(true);
        } else {
            self.tell_front(ShellMsg::Back {});
        }
        self.dirty = true;
    }

    fn pick_grab(&self, x: f32, y: f32) -> Grab {
        let (w, h) = self.size;
        let on_heads = self.heads.is_some() && y > SB && y < SB + 80.0;
        if self.power_menu || self.ask_remove.is_some() {
            Grab::Shell
        } else if self.locked {
            Grab::Lock
        } else if self.shade.to > 0.0 || on_heads {
            Grab::Shell
        } else if y < SB {
            Grab::Shade
        } else if y > h - NB - 2.0 {
            Grab::Nav
        } else if self.front.is_none() || self.app_y.to != 0.0 {
            Grab::Shell
        } else if self.keyboard_up() && y > h - NB - keyboard::HEIGHT {
            Grab::Shell
        } else if !(14.0..=w - 14.0).contains(&x) {
            Grab::Edge
        } else {
            Grab::App
        }
    }

    fn on_pointer(&mut self, phase: Phase, px: f32, py: f32, now: u64) {
        let (x, y) = (px / self.dens, py / self.dens);
        if phase == Phase::Down {
            self.grab = self.pick_grab(x, y);
        }
        self.input.pointer(phase, x, y, now);
        let (sx, sy) = self.input.start;
        let (dx, dy, vy) = (x - sx, y - sy, self.input.vel.1);
        let up = phase == Phase::Up;
        match self.grab {
            Grab::App => {
                if up && !self.input.dragged {
                    self.hide_keyboard(false);
                }
                let p = match phase {
                    Phase::Down => 0,
                    Phase::Move => 1,
                    Phase::Up => 2,
                    _ => 3,
                };
                let y = py - self.dp(SB) as f32;
                self.tell_front(ShellMsg::Pointer { phase: p, x: px, y, time: now });
            }
            Grab::Nav => {
                if self.front.is_some() {
                    self.app_y.at = dy.min(0.0);
                }
                if up {
                    let slow = vy.abs() < 0.35;
                    if dy > -36.0 && slow {
                        self.app_y.to = 0.0;
                    } else if self.front.is_none() && !self.recents {
                        self.recents = !self.tasks.is_empty();
                    } else {
                        let far = dy < -self.size.1 * 0.25;
                        self.leave_app(true, far && slow);
                    }
                }
                self.dirty = true;
            }
            Grab::Shade => {
                self.shade.jump(y.min(self.size.1));
                if up {
                    let open = vy > 0.3 || (vy > -0.3 && dy > self.size.1 * 0.3);
                    self.shade.to = if open { self.size.1 } else { 0.0 };
                }
                self.dirty = true;
            }
            Grab::Edge => {
                if up && dx.abs() > 36.0 && dx.abs() > dy.abs() {
                    self.back();
                }
            }
            Grab::Lock => {
                self.lock_y.jump(dy.min(0.0));
                if up {
                    self.lock_y.to = 0.0;
                    if vy < -0.4 || dy < -self.size.1 * 0.28 {
                        self.unlock();
                    }
                }
                self.dirty = true;
            }
            Grab::Shell => {
                // The sheet closes by being pushed up.
                if self.shade.to > 0.0 && up && dy < -60.0 && vy < -0.3 && self.shade_scroll.off == 0.0 {
                    self.shade.to = 0.0;
                }
                self.run_scene(now);
                self.input.settle();
                self.dirty = true;
            }
            Grab::None => {}
        }
        if up || phase == Phase::Cancel {
            self.input.settle();
            self.input.held = false;
            self.grab = Grab::None;
        }
    }

    /// Runs the shell's own widgets: applies pending input and returns the
    /// picture.
    fn run_scene(&mut self, now: u64) -> Vec<Cmd> {
        let mut input = std::mem::take(&mut self.input);
        let mut ui = Ui::new(&mut input, theme::get(self.cfg.dark), self.cfg.ru, self.size, self.dens, now);
        self.scene(&mut ui);
        let (cmds, again) = (std::mem::take(&mut ui.cmds), ui.again);
        self.input = input;
        self.wake = again.map(|a| now + a.max(FRAME_MS));
        cmds
    }

    fn draw_keyboard(&mut self, ui: &mut Ui, area: optikit::R) {
        for k in self.kb.show(ui, area) {
            self.typed(k);
        }
    }

    // --- network ---

    fn configure_net(&self) {
        if let Ok(c) = &self.net {
            let m = NetMsg::Config { on: self.cfg.net, proxy: self.cfg.proxy.clone(), dns: self.cfg.dns.clone() };
            let _ = proto::send(c, &m, None);
        }
    }

    fn find_net(&mut self, now: u64) {
        let c = Conn::connect(proto::NET_SOCK).and_then(|c| proto::send(&c, &NetMsg::Watch {}, None).map(|_| c));
        // It starts at the same time as the shell, or again after a crash.
        self.net = c.map_err(|_| now + 300);
        self.configure_net();
    }

    fn on_net(&mut self, r: std::io::Result<Option<Vec<u8>>>) {
        let state = match r {
            Ok(Some(b)) => match proto::decode(&b) {
                Some(NetEvt::Status { state, .. }) => state,
                _ => return,
            },
            _ => {
                self.net = Err(sys::now_ms() + 300);
                0
            }
        };
        self.dirty |= std::mem::replace(&mut self.net_state, state) != state;
    }

    // --- messages ---

    fn on_init(&mut self, e: InitEvt) {
        match e {
            InitEvt::Launched { app, pid } => {
                if let Some(t) = self.task_mut(&app) {
                    t.pid = pid;
                }
                if let Some(i) = self.strangers.iter().position(|s| s.0 == pid) {
                    let c = self.strangers.remove(i).1;
                    self.adopt(pid, c);
                }
            }
            InitEvt::Exited { pid, status } => {
                self.forget_task(pid, status);
                self.send_apps("settings");
            }
            InitEvt::Packages { list } => {
                self.apps.retain(|a| !a.removable);
                const HUES: [u32; 6] = [0xff6b4aa0, 0xff1d7f8c, 0xffa8472f, 0xff3c6e1f, 0xff2b5fb0, 0xff8f3a78];
                for l in list.lines() {
                    let [id, label, net] = l.split('\t').collect::<Vec<_>>()[..] else { continue };
                    let h = id.bytes().fold(7usize, |a, b| a.wrapping_mul(31).wrapping_add(b as usize));
                    self.apps.push(AppInfo {
                        id: id.into(),
                        ru: label.into(),
                        en: label.into(),
                        icon: None,
                        hue: HUES[h % HUES.len()],
                        removable: true,
                        net: net.chars().next().unwrap_or('-'),
                    });
                }
                self.send_apps("settings");
                self.dirty = true;
            }
            InitEvt::Installed { ok, app: _, text } => {
                self.installing = false;
                let s = if ok {
                    format!("{text}: {}", self.say("установлено", "installed"))
                } else {
                    format!("{}: {text}", self.say("Не установлено", "Not installed"))
                };
                self.show_toast(s.clone());
                self.tell("files", ShellMsg::Installed { ok, text: s });
            }
        }
    }

    fn adopt(&mut self, pid: i32, c: Conn) {
        let m = self.configure();
        if let Some(t) = self.tasks.iter_mut().find(|t| t.pid == pid && t.conn.is_none()) {
            let _ = proto::send(&c, &m, None);
            t.conn = Some(c);
        }
    }

    fn send_apps(&self, to: &str) {
        let list = self
            .apps
            .iter()
            .map(|a| {
                let run = self.task(&a.id).is_some();
                format!("{}\t{}\t{}\t{}\t{}\n", a.id, self.label(a), a.removable as u8, run as u8, a.net)
            })
            .collect();
        self.tell(to, ShellMsg::Apps { list });
    }

    fn notify(&mut self, n: Notice) {
        self.set_screen(true);
        self.notices.retain(|m| !(m.app == n.app && m.id == n.id));
        self.notices.insert(0, n.clone());
        self.notices.truncate(30);
        // The lock screen lists notifications itself.
        if !self.locked {
            self.heads = Some((n, sys::now_ms() + 5000));
        }
        self.dirty = true;
    }

    fn on_app(&mut self, app: &str, m: AppMsg, fd: Option<std::os::fd::OwnedFd>) {
        let may = |who: &[&str]| who.contains(&app);
        match m {
            AppMsg::Surface { w, h } => {
                let Some(fd) = fd else { return };
                match Shm::import(fd, w, h) {
                    Ok(s) => {
                        if let Some(t) = self.task_mut(app) {
                            t.shm = Some(Rc::new(s));
                            t.ready = false;
                        }
                    }
                    Err(e) => {
                        optikit::log!("shell: {app}: {e}");
                        self.stop_app(app);
                    }
                }
            }
            AppMsg::Commit { x, y, w, h } => {
                let r = Rect::new(x, y, w, h);
                let Some(t) = self.task_mut(app) else { return };
                let Some(shm) = t.shm.clone().filter(|_| t.shown) else { return };
                t.owes_done = true;
                let first = !std::mem::replace(&mut t.ready, true);
                self.commits.push((shm, r));
                if first {
                    self.update_inset();
                }
                self.dirty = true;
            }
            AppMsg::Keyboard { show } => {
                if let Some(t) = self.task_mut(app) {
                    t.keyboard = show;
                    t.kb_hidden = false;
                }
                if self.front.as_deref() == Some(app) {
                    self.update_inset();
                }
            }
            AppMsg::Toast { text } => {
                if self.front.as_deref() == Some(app) {
                    self.show_toast(text.chars().take(200).collect());
                }
            }
            AppMsg::Notify { id, at, title, text } => {
                let n = Notice { app: app.into(), id, title, text, time: 0 };
                self.alarms.retain(|a| !(a.n.app == app && a.n.id == id));
                if self.alarms.iter().filter(|a| a.n.app == app).count() < 64 {
                    self.alarms.push(Alarm { at, n });
                }
            }
            AppMsg::CancelNotify { id } => {
                self.alarms.retain(|a| !(a.n.app == app && a.n.id == id));
                self.notices.retain(|n| !(n.app == app && n.id == id));
                self.dirty = true;
            }
            AppMsg::Finish {} => {
                if self.front.as_deref() == Some(app) {
                    self.leave_app(false, false);
                }
            }
            AppMsg::Set { key, value } if may(&["settings"]) => self.set(&key, &value),
            AppMsg::Install { path } if may(&["files"]) => {
                if !std::mem::replace(&mut self.installing, true) {
                    self.show_toast(self.say("Установка…", "Installing…").into());
                    self.to_init(InitMsg::Install { path });
                }
            }
            AppMsg::Uninstall { app } if may(&["settings"]) => self.uninstall(&app),
            AppMsg::Stop { app } if may(&["settings", "monitor"]) => self.stop_app(&app),
            AppMsg::SetNet { app, on } if may(&["settings"]) => self.to_init(InitMsg::SetNet { app, on }),
            AppMsg::PowerMenu {} if may(&["settings"]) => {
                self.power_menu = true;
                self.dirty = true;
            }
            AppMsg::ListApps {} if may(&["settings", "monitor"]) => self.send_apps(app),
            other => optikit::log!("shell: {app} is not allowed to send {other:?}"),
        }
    }

    // --- time ---

    /// Runs everything that is due and returns when to wake up next.
    fn tick(&mut self, now: u64) -> Option<u64> {
        let mut next: Option<u64> = None;
        let mut at = |t: u64| next = Some(next.map_or(t, |n| n.min(t)));

        while let Some(i) = self.alarms.iter().position(|a| a.at <= now) {
            let mut n = self.alarms.remove(i).n;
            n.time = sys::epoch() + self.cfg.tz as i64 * 60;
            self.notify(n);
        }
        self.alarms.iter().for_each(|a| at(a.at));

        for i in 0..self.tasks.len() {
            match self.tasks[i].freeze_at {
                Some(t) if t <= now => {
                    self.tasks[i].freeze_at = None;
                    self.tasks[i].frozen = true;
                    self.to_init(InitMsg::Freeze { pid: self.tasks[i].pid, on: true });
                }
                Some(t) => at(t),
                None => {}
            }
        }
        if let Err(t) = self.net {
            if t <= now {
                self.find_net(now);
            }
        }
        self.net.as_ref().err().iter().for_each(|t| at(**t));
        if !self.screen_on {
            return next;
        }
        if self.toast.as_ref().is_some_and(|t| t.1 <= now) {
            self.toast = None;
            self.dirty = true;
        }
        if self.heads.as_ref().is_some_and(|t| t.1 <= now) {
            self.heads = None;
            self.dirty = true;
        }
        self.toast.iter().for_each(|t| at(t.1));
        self.heads.iter().for_each(|t| at(t.1));

        if self.cfg.timeout > 0 && self.grab == Grab::None {
            let off = self.last_touch + self.cfg.timeout as u64 * 1000;
            if off <= now {
                self.set_screen(false);
                return next;
            }
            at(off);
        }
        // The clock changes on the minute.
        at(now + (60 - sys::epoch().rem_euclid(60) as u64) * 1000);
        if let Some(t) = self.wake {
            if t <= now {
                self.wake = None;
                self.dirty = true;
            } else {
                at(t);
            }
        }
        next
    }

    fn animate(&mut self, now: u64) {
        let dt = now.saturating_sub(self.last_frame).clamp(1, 50) as f32;
        let dt = if self.last_frame == 0 { 16.0 } else { dt };
        self.last_frame = now;
        let drag = |g: Grab| self.grab == g;
        let mut moving = false;
        if !drag(Grab::Nav) && self.app_y.step(dt) {
            moving = true;
            if self.app_y.at == self.app_y.to && self.app_y.to != 0.0 {
                self.app_y.jump(0.0);
                if let Some(f) = self.front.take() {
                    self.hide_task(&f);
                }
                self.refresh_stats();
            }
        }
        if self.grab != Grab::Shade {
            moving |= self.shade.step(dt);
        }
        if self.grab != Grab::Lock {
            moving |= self.lock_y.step(dt);
        }
        moving |= self.rec_x.step(dt);
        if moving {
            self.dirty = true;
        }
    }

    fn moving(&self) -> bool {
        [self.app_y, self.shade, self.lock_y, self.rec_x].iter().any(|g| g.at != g.to)
    }

    fn refresh_stats(&mut self) {
        let t = std::fs::read_to_string("/proc/meminfo").unwrap_or_default();
        let g = |n| sys::field_kb(&t, n).unwrap_or(0) / 1024;
        self.memory = (g("MemTotal").saturating_sub(g("MemAvailable")), g("MemTotal"));
        self.battery = std::fs::read_dir("/sys/class/power_supply").into_iter().flatten().flatten().find_map(|e| {
            let rd = |n: &str| std::fs::read_to_string(e.path().join(n)).ok();
            let cap = rd("capacity")?.trim().parse().ok()?;
            Some((cap, rd("status").is_some_and(|s| s.trim() == "Charging")))
        });
    }

    fn render(&mut self, now: u64) {
        self.dirty = false;
        self.animate(now);
        let cmds = self.run_scene(now);
        self.dirty = false;
        let (w, h) = (self.display.w, self.display.h);
        let mut damage = if std::mem::take(&mut self.full) {
            Damage(vec![Rect::new(0, 0, w, h)])
        } else {
            list::diff(&self.shown, &cmds)
        };
        for (shm, r) in self.commits.drain(..) {
            for c in &cmds {
                if let Op::Surface { shm: s, x, y } = &c.op {
                    if Rc::ptr_eq(s, &shm) {
                        damage.add(Rect::new(r.x + x, r.y + y, r.w, r.h).intersect(&c.bounds()));
                    }
                }
            }
        }
        list::paint(&mut Canvas::new(&mut self.shadow, w, h), &cmds, &damage);
        self.display.flush(&self.shadow, &damage.0);
        self.shown = cmds;
    }

    fn finish_frames(&mut self) {
        self.commits.clear();
        for t in &mut self.tasks {
            if std::mem::take(&mut t.owes_done) {
                if let Some(c) = &t.conn {
                    let _ = proto::send(c, &ShellMsg::FrameDone {}, None);
                }
            }
        }
    }

    fn run(&mut self) -> std::io::Result<()> {
        let mut devices = input::open_all((self.display.w as f32, self.display.h as f32));
        let listen = sys::listen(proto::SHELL_SOCK, 0o666)?;
        self.refresh_stats();
        self.set_screen(true);
        let mut minute = -1;
        let mut frames = 0u64;
        let mut events = Vec::new();
        loop {
            let now = sys::now_ms();
            let next = self.tick(now);
            let m = sys::epoch() / 60;
            if m != minute && self.screen_on {
                minute = m;
                self.refresh_stats();
                self.dirty = true;
            }
            let frame_at = if frames == 0 { 0 } else { self.last_frame + FRAME_MS };
            if self.screen_on && self.dirty && now >= frame_at {
                self.render(now);
                self.finish_frames();
                self.dirty |= self.moving();
                if frames == 0 {
                    optikit::log!("shell: first frame {now} ms after boot");
                }
                frames += 1;
                continue;
            }
            if !self.screen_on {
                self.finish_frames();
            }
            let deadline = match (self.screen_on && self.dirty, next) {
                (true, _) => Some(frame_at),
                (false, n) => n,
            };

            let mut fds = vec![self.init.0.as_raw_fd(), listen.as_raw_fd()];
            fds.extend(devices.iter().map(|d| d.fd()));
            let net_at = fds.len();
            // poll(2) ignores a negative descriptor.
            fds.push(self.net.as_ref().map_or(-1, |c| c.0.as_raw_fd()));
            let first_app = fds.len();
            let order: Vec<String> = self.tasks.iter().filter(|t| t.conn.is_some()).map(|t| t.app.clone()).collect();
            fds.extend(self.tasks.iter().filter_map(|t| t.conn.as_ref()).map(|c| c.0.as_raw_fd()));
            let ready = sys::poll(&fds, deadline.map(|d| d.saturating_sub(sys::now_ms())));

            if ready[0] {
                match self.init.recv() {
                    Ok(Some((b, _))) => {
                        if let Some(e) = proto::decode(&b) {
                            self.on_init(e);
                        }
                    }
                    _ => return Err(std::io::Error::other("lost init")),
                }
            }
            if ready[1] {
                if let Ok(c) = sys::accept(&listen) {
                    // The kernel vouches for the pid, so an app cannot pose
                    // as another one.
                    if let Ok((pid, _)) = c.peer() {
                        if self.tasks.iter().any(|t| t.pid == pid) {
                            self.adopt(pid, c);
                        } else {
                            // May be faster than init's word that it started.
                            self.strangers.truncate(7);
                            self.strangers.insert(0, (pid, c));
                        }
                    }
                }
            }
            if ready[net_at] {
                if let Ok(c) = &self.net {
                    let r = c.recv();
                    self.on_net(r.map(|m| m.map(|m| m.0)));
                }
            }
            for (i, d) in devices.iter_mut().enumerate() {
                if ready[2 + i] {
                    d.read(&mut events);
                }
            }
            for e in std::mem::take(&mut events) {
                self.on_event(e);
            }
            for (app, _) in order.iter().zip(&ready[first_app..]).filter(|p| *p.1) {
                // A burst is bounded so one app cannot starve the rest.
                for _ in 0..16 {
                    let r = self.task(app).and_then(|t| t.conn.as_ref()).map(|c| c.recv());
                    match r {
                        Some(Ok(Some((b, fd)))) => match proto::decode(&b) {
                            Some(m) => self.on_app(app, m, fd),
                            None => optikit::log!("shell: {app}: malformed message"),
                        },
                        Some(Err(e)) if e.kind() == std::io::ErrorKind::WouldBlock => break,
                        Some(_) => {
                            // Closed its connection: it has no way back.
                            self.stop_app(app);
                            if let Some(t) = self.task_mut(app) {
                                t.conn = None;
                            }
                            break;
                        }
                        None => break,
                    }
                }
            }
        }
    }
}

fn main() {
    if let Err(e) = Shell::new().and_then(|mut s| s.run()) {
        optikit::log!("shell: {e}");
        std::process::exit(1);
    }
}
