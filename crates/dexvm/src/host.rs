//! Runs an activity: feeds the Java side (`opti.Host`) with frames, touches
//! and keys, and hands what it draws to the window.

use crate::apk::{manifest, Zip};
use crate::res::{Resources, Screen};
use crate::vm::{load, Vm, R};
use optikit::app::{App, Ctx, Waits};
use optikit::geom::Rect;
use optikit::proto::ShellMsg;
use optikit::{Phase, Ui};

const HOST: &str = "Lopti/Host;";
/// How long the other threads run before the window looks for events, ms.
const BACKGROUND: u64 = 5;
pub const CORE: &str = "/system/framework/core.dex";

pub struct AppHost {
    vm: Vm,
    activity: String,
    started: bool,
}

pub fn open(core: Vec<u8>, apk: Vec<u8>) -> Result<Vm, String> {
    let zip = Zip::new(apk)?;
    let mut dex = vec![zip.read("classes.dex")?];
    for i in 2.. {
        let n = format!("classes{i}.dex");
        if !zip.has(&n) {
            break;
        }
        dex.push(zip.read(&n)?);
    }
    let mut vm = load(core, dex)?;
    if zip.has("resources.arsc") {
        vm.host.res = Resources::parse(&zip.read("resources.arsc")?)?;
    }
    let m = manifest(&zip, &Screen::default())?;
    vm.host.package = m.package;
    vm.host.application = m.application;
    vm.host.theme = m.theme;
    vm.host.permissions = m.permissions;
    vm.host.manifest = Some(m.xml);
    vm.host.zip = Some(zip);
    Ok(vm)
}

pub fn run(apk: &str, activity: &str) -> Result<(), String> {
    let rd = |p: &str| std::fs::read(p).map_err(|e| format!("{p}: {e}"));
    let vm = open(rd(CORE)?, rd(apk)?)?;
    let mut h = AppHost::new(vm, activity);
    optikit::app::run(&mut h).map_err(|e| e.to_string())
}

impl AppHost {
    pub fn new(vm: Vm, activity: &str) -> Self {
        AppHost { vm, activity: activity.into(), started: false }
    }

    /// Calls into Java. An exception nobody caught ends the app, as on Android.
    fn call(&mut self, name: &str, sig: &str, args: &[u32]) -> u64 {
        self.vm.begin();
        let r: R<u64> = self.vm.call_static(HOST, name, sig, args);
        match r {
            Ok(v) => v,
            Err(e) => {
                let text = self.vm.describe(e);
                text.lines().for_each(|l| optikit::log!("opti-dex: {l}"));
                std::process::exit(1);
            }
        }
    }

    fn string(&mut self, s: &str) -> u32 {
        let r = self.vm.string(s);
        // Alive until the call that takes it has copied it to the stack.
        self.vm.roots.push(r);
        r
    }
}

impl AppHost {
    pub fn toasts(&mut self) -> Vec<String> {
        std::mem::take(&mut self.vm.host.toasts)
    }

    pub fn go_back(&mut self) {
        if self.started {
            self.call("back", "()V", &[]);
        }
    }

    /// What the other threads wait for.
    pub fn others_wait(&self) -> Waits {
        self.vm.waits()
    }

    /// Lets the other threads run a little; true if the window needs a frame.
    pub fn run_others(&mut self) -> bool {
        self.vm.run_others(optikit::sys::now_ms() + BACKGROUND);
        self.vm.host.wake
    }

    pub fn draw(&mut self, ui: &mut Ui) {
        let h = &mut self.vm.host;
        h.dens = ui.dens;
        h.screen = Screen {
            lang: if ui.ru { "ru" } else { "en" }.into(),
            dark: ui.th.dark,
            dpi: (ui.dens * 160.0).round() as u16,
            w: ui.size.0 as u16,
            h: ui.size.1 as u16,
        };
        let (w, hh) = ((ui.size.0 * ui.dens).round() as i32, (ui.size.1 * ui.dens).round() as i32);
        if !std::mem::replace(&mut self.started, true) {
            let a = self.activity.clone();
            let s = self.string(&a);
            self.call("launch", "(Ljava/lang/String;II)V", &[s, w as u32, hh as u32]);
        }
        let i = ui.input.clone();
        let action = match i.phase {
            Phase::None => None,
            Phase::Down => Some(0),
            Phase::Up => Some(1),
            Phase::Move => Some(2),
            Phase::Cancel => Some(3),
        };
        if let Some(a) = action {
            let (x, y) = (i.pos.0 * ui.dens, i.pos.1 * ui.dens);
            self.call("touch", "(IFF)V", &[a, x.to_bits(), y.to_bits()]);
        }
        if let Some(t) = &i.text {
            let s = self.string(t);
            self.call("text", "(Ljava/lang/String;)V", &[s]);
        }
        if let Some(k) = i.key {
            self.call("key", "(I)V", &[k.code()]);
        }
        self.vm.roots.clear();
        self.vm.host.cmds.clear();
        self.vm.host.images.frame();
        self.vm.host.clip = Rect::new(0, 0, w, hh);
        self.vm.host.wake = false;
        // Runs due messages, lays out, draws; answers when to come back.
        let next = self.call("frame", "(II)I", &[w as u32, hh as u32]) as i32;
        if next >= 0 {
            ui.animate(next as u64);
        }
        ui.cmds.append(&mut self.vm.host.cmds);
        ui.wants_keyboard = self.vm.host.keyboard;
    }
}

impl App for AppHost {
    fn frame(&mut self, ui: &mut Ui, cx: &mut Ctx) {
        self.vm.host.utc_offset = cx.utc_offset;
        self.draw(ui);
        for t in self.toasts() {
            cx.toast(&t);
        }
        self.vm.host.notices.drain(..).for_each(|n| cx.send(n));
        if std::mem::take(&mut self.vm.host.finished) {
            cx.send(optikit::proto::AppMsg::Finish {});
        }
    }

    fn waits(&self) -> Waits {
        self.others_wait()
    }

    fn woken(&mut self, _cx: &mut Ctx) -> bool {
        self.run_others()
    }

    fn back(&mut self, _cx: &mut Ctx) -> bool {
        self.go_back();
        true
    }

    fn message(&mut self, m: &ShellMsg, _cx: &mut Ctx) {
        if let (ShellMsg::Visible { on: true }, true) = (m, self.started) {
            self.call("resume", "()V", &[]);
        }
    }

    fn pause(&mut self) {
        if self.started {
            self.call("pause", "()V", &[]);
        }
        self.vm.collect();
    }
}
