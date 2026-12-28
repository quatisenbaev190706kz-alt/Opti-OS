//! System settings.

use crate::size;
use optikit::app::{App, Ctx, Waits};
use optikit::proto::{AppMsg, NetEvt, NetMsg, ShellMsg};
use optikit::sys::Conn;
use optikit::{net, sys, Font, Icon, Scroll, TextEdit, Ui, R};
use std::os::fd::AsRawFd;

#[derive(Clone, Copy, PartialEq, Default)]
enum Page {
    #[default]
    Main,
    Net,
    Screen,
    Time,
    Apps,
    Storage,
    About,
}

struct AppRow {
    id: String,
    name: String,
    removable: bool,
    running: bool,
    /// `-` does not ask for the network, 0 switched off, 1 allowed
    net: char,
}

/// What opti-net says about the connection.
#[derive(Default)]
struct Net {
    state: u8,
    iface: String,
    mac: String,
    addr: String,
    gateway: String,
    dns: String,
    /// `dns` is what the user has entered, not what the network says
    own_dns: bool,
    proxy: String,
}

#[derive(Default)]
pub struct Settings {
    page: Page,
    scroll: Scroll,
    apps: Vec<AppRow>,
    remove: Option<usize>,
    watch: Option<Conn>,
    net: Net,
    /// The setting being typed: its key and the text.
    edit: Option<(&'static str, TextEdit)>,
}

impl Settings {
    fn set(&self, cx: &Ctx, k: &str, v: String) {
        cx.send(AppMsg::Set { key: k.into(), value: v });
    }

    fn main(&mut self, ui: &mut Ui, cx: &Ctx) {
        let w = ui.size.0;
        ui.header(ui.t("Настройки", "Settings"), false);
        let mem = sys::meminfo("MemTotal");
        let (total, free) = sys::disk("/data");
        let rows = [
            (Page::Net, Icon::Net, ui.t("Сеть", "Network"), self.net_state(ui).to_string()),
            (Page::Screen, Icon::Screen, ui.t("Экран и язык", "Display and language"), {
                let t = if ui.th.dark { ui.t("тёмная тема", "dark theme") } else { ui.t("светлая тема", "light theme") };
                format!("{}, {t}", if ui.ru { "Русский" } else { "English" })
            }),
            (Page::Time, Icon::Clock, ui.t("Время", "Time"), zone(cx.utc_offset)),
            (Page::Apps, Icon::Package, ui.t("Приложения", "Apps"), String::new()),
            (Page::Storage, Icon::Storage, ui.t("Память", "Storage"), {
                format!("{} {}", ui.t("свободно", "free:"), size(free, ui.ru)) + &format!(" / {}", size(total, ui.ru))
            }),
            (Page::About, Icon::Info, ui.t("О телефоне", "About phone"), format!("RAM {}", size(mem * 1024, ui.ru))),
        ];
        for (i, (page, icon, title, sub)) in rows.iter().enumerate() {
            if ui.row(R::new(0.0, 64.0 + i as f32 * 68.0, w, 68.0), Some(*icon), title, sub) {
                self.page = *page;
                self.scroll = Scroll::default();
                if *page == Page::Apps {
                    cx.send(AppMsg::ListApps {});
                }
            }
        }
        let y = 64.0 + rows.len() as f32 * 68.0;
        if ui.row(R::new(0.0, y, w, 68.0), Some(Icon::Power), ui.t("Выключение", "Power"), "") {
            cx.send(AppMsg::PowerMenu {});
        }
    }

    fn watch(&mut self) {
        if self.watch.is_none() {
            self.watch = net::start(&NetMsg::Watch {}).ok();
            // The first answer comes at once; wait for it, so the page does
            // not open with a wrong state.
            if self.watch.as_ref().is_some_and(|c| sys::poll(&[c.0.as_raw_fd()], Some(100))[0]) {
                self.news();
            }
        }
    }

    fn news(&mut self) {
        match self.watch.as_ref().map(net::finish) {
            Some(Ok((NetEvt::Status { state, iface, mac, addr, gateway, dns, own_dns, proxy, .. }, _))) => {
                self.net = Net { state, iface, mac, addr, gateway, dns, own_dns, proxy };
            }
            Some(Ok(_)) | None => {}
            Some(Err(_)) => self.watch = None,
        }
    }

    fn net_state(&self, ui: &Ui) -> &'static str {
        let names = match self.net.state {
            0 => ["Выключена", "Off"],
            1 => ["Нет сети", "No network"],
            2 => ["Подключение…", "Connecting…"],
            _ => ["Подключено", "Connected"],
        };
        names[!ui.ru as usize]
    }

    fn network(&mut self, ui: &mut Ui, cx: &Ctx) {
        let w = ui.size.0;
        ui.enabled = self.edit.is_none();
        let on = self.net.state != 0;
        if ui.switch(R::new(0.0, 64.0, w, 64.0), ui.t("Интернет", "Internet"), Icon::Net, on) {
            self.set(cx, "net", (!on as u8).to_string());
        }
        let count = |f: &str| read(&format!("/sys/class/net/{}/statistics/{f}", self.net.iface)).parse().unwrap_or(0);
        let traffic = format!("↓ {}   ↑ {}", size(count("rx_bytes"), ui.ru), size(count("tx_bytes"), ui.ru));
        let n = &self.net;
        let state = if n.iface.is_empty() { self.net_state(ui).into() } else { format!("{} ({})", self.net_state(ui), n.iface) };
        let rows = [
            (ui.t("Состояние", "State"), state),
            (ui.t("Адрес телефона", "Phone address"), n.addr.clone()),
            (ui.t("Шлюз", "Gateway"), n.gateway.clone()),
            (ui.t("Аппаратный адрес", "Hardware address"), n.mac.clone()),
            (ui.t("Передано с включения", "Traffic since start"), traffic),
        ];
        let mut y = 136.0;
        for (k, v) in rows.iter().filter(|r| !r.1.is_empty()) {
            ui.label(R::new(20.0, y + 6.0, w - 40.0, 20.0), 0.0, Font::Regular, 13.0, ui.th.dim, k);
            ui.label(R::new(20.0, y + 26.0, w - 40.0, 24.0), 0.0, Font::Regular, 16.0, ui.th.ink, v);
            y += 58.0;
        }
        y += 8.0;
        let dns = if n.dns.is_empty() { ui.t("нет", "none").to_string() } else { n.dns.replace(' ', ", ") };
        let proxy = if n.proxy.is_empty() { ui.t("не используется", "not used").to_string() } else { n.proxy.clone() };
        for (key, icon, title, v) in [
            ("dns", Icon::Globe, ui.t("Серверы имён (DNS)", "Name servers (DNS)"), &dns),
            ("proxy", Icon::Next, ui.t("Прокси-сервер", "Proxy server"), &proxy),
        ] {
            if ui.row(R::new(0.0, y, w, 68.0), Some(icon), title, v) {
                let old = if key == "proxy" { &self.net.proxy } else if self.net.own_dns { &self.net.dns } else { "" };
                self.edit = Some((key, TextEdit::new(old)));
            }
            y += 68.0;
        }
        ui.animate(2000); // traffic
        let Some((key, t)) = &mut self.edit else { return };
        let (title, hint) = match *key {
            "dns" => (ui.t("Серверы имён", "Name servers"), ui.t("Пусто — как в сети", "Empty: from the network")),
            _ => (ui.t("Прокси-сервер", "Proxy server"), "host:port"),
        };
        match ui.prompt(title, hint, ui.t("Готово", "Done"), t) {
            Some(true) => {
                let v = t.s.trim();
                let good = match *key {
                    "dns" => v.split([' ', ',']).filter(|s| !s.is_empty()).all(|s| s.parse::<std::net::Ipv4Addr>().is_ok()),
                    _ => v.is_empty() || v.rsplit_once(':').is_some_and(|(h, p)| !h.is_empty() && !h.contains([' ', '/']) && p.parse::<u16>().is_ok_and(|p| p > 0)),
                };
                if !good {
                    let s = if *key == "dns" { ui.t("Нужны IP-адреса через пробел", "IP addresses separated by spaces") } else { ui.t("Нужно имя:порт", "Expected name:port") };
                    return cx.toast(s);
                }
                cx.send(AppMsg::Set { key: key.to_string(), value: v.into() });
                self.edit = None;
            }
            Some(false) => self.edit = None,
            None => {}
        }
    }

    fn screen(&mut self, ui: &mut Ui, cx: &Ctx) {
        let w = ui.size.0;
        let sect = |ui: &mut Ui, y: f32, s: &str| {
            ui.label(R::new(20.0, y, w - 40.0, 24.0), 0.0, Font::Bold, 14.0, ui.th.accent, s);
        };
        sect(ui, 72.0, ui.t("Тема", "Theme"));
        let th = [ui.t("Светлая", "Light"), ui.t("Тёмная", "Dark")];
        if let Some(i) = ui.segments(R::new(16.0, 102.0, w - 32.0, 44.0), &th, ui.th.dark as usize) {
            self.set(cx, "dark", i.to_string());
        }
        sect(ui, 170.0, ui.t("Язык", "Language"));
        if let Some(i) = ui.segments(R::new(16.0, 200.0, w - 32.0, 44.0), &["Русский", "English"], !ui.ru as usize) {
            self.set(cx, "ru", (1 - i).to_string());
        }
        sect(ui, 268.0, ui.t("Выключать экран через", "Turn the screen off after"));
        const T: [u32; 4] = [30, 60, 300, 0];
        let names = [
            ui.t("30 с", "30 s"),
            ui.t("1 мин", "1 min"),
            ui.t("5 мин", "5 min"),
            ui.t("Никогда", "Never"),
        ];
        let cur = T.iter().position(|t| *t == cx.screen_timeout).unwrap_or(1);
        if let Some(i) = ui.segments(R::new(16.0, 298.0, w - 32.0, 44.0), &names, cur) {
            self.set(cx, "timeout", T[i].to_string());
        }
    }

    fn time(&mut self, ui: &mut Ui, cx: &Ctx) {
        let w = ui.size.0;
        let d = sys::date(cx.local());
        ui.label(R::new(0.0, 80.0, w, 72.0), 0.5, Font::Light, 60.0, ui.th.ink, &format!("{}:{:02}", d.hour, d.min));
        let s = format!("{:02}.{:02}.{}", d.day, d.month, d.year);
        ui.label(R::new(0.0, 152.0, w, 24.0), 0.5, Font::Regular, 16.0, ui.th.dim, &s);
        let s = ui.t("Часовой пояс", "Time zone");
        ui.label(R::new(20.0, 208.0, w - 40.0, 24.0), 0.0, Font::Bold, 14.0, ui.th.accent, s);
        let r = R::new(16.0, 238.0, w - 32.0, 52.0);
        ui.card(r, 26.0, ui.th.surface);
        ui.label(r, 0.5, Font::Bold, 18.0, ui.th.ink, &zone(cx.utc_offset));
        for (x, icon, step) in [(r.x + 2.0, Icon::Back, -30), (r.right() - 50.0, Icon::Next, 30)] {
            if ui.icon_button(R::new(x, r.y + 2.0, 48.0, 48.0), icon, ui.th.accent) {
                self.set(cx, "tz", (cx.utc_offset + step).to_string());
            }
        }
        ui.animate((60 - sys::epoch().rem_euclid(60) as u64) * 1000);
    }

    fn app_list(&mut self, ui: &mut Ui, cx: &Ctx) {
        let (w, h) = ui.size;
        let area = R::new(0.0, 60.0, w, h - 60.0);
        let asking = self.remove.is_some();
        ui.enabled = !asking;
        let off = ui.scroll(&mut self.scroll, area, self.apps.len() as f32 * 64.0);
        ui.clip(area, |ui| {
            for (i, a) in self.apps.iter().enumerate() {
                let r = R::new(0.0, area.y + i as f32 * 64.0 - off, w, 64.0);
                // What fits next to the three buttons.
                let kind = match a.net {
                    '1' => ui.t("интернет", "internet"),
                    '0' => ui.t("без интернета", "no internet"),
                    _ if a.removable => "APK",
                    _ => ui.t("встроенное", "built in"),
                };
                let run = if a.running { ui.t(" · запущено", " · running") } else { "" };
                ui.row(R::new(0.0, r.y, w - if a.net == '-' { 100.0 } else { 148.0 }, 64.0), Some(Icon::Package), &a.name, &format!("{kind}{run}"));
                if a.net != '-' {
                    let c = if a.net == '1' { ui.th.accent } else { ui.th.dim };
                    if ui.icon_button(R::new(w - 152.0, r.y + 8.0, 48.0, 48.0), Icon::Net, c) {
                        let on = a.net == '0';
                        cx.send(AppMsg::SetNet { app: a.id.clone(), on });
                        cx.toast(if on { ui.t("Интернет разрешён", "Internet allowed") } else { ui.t("Интернет запрещён", "Internet blocked") });
                    }
                }
                if a.running && a.id != "settings" {
                    let b = R::new(w - 104.0, r.y + 8.0, 48.0, 48.0);
                    if ui.icon_button(b, Icon::Close, ui.th.dim) {
                        cx.send(AppMsg::Stop { app: a.id.clone() });
                        ui.animate(300);
                        cx.send(AppMsg::ListApps {});
                    }
                }
                if a.removable && ui.icon_button(R::new(w - 56.0, r.y + 8.0, 48.0, 48.0), Icon::Trash, ui.th.danger) {
                    self.remove = Some(i);
                }
            }
        });
        if !asking {
            return;
        }
        let Some(a) = self.remove.and_then(|i| self.apps.get(i)) else {
            self.remove = None;
            return;
        };
        let title = format!("{} «{}»?", ui.t("Удалить", "Remove"), a.name);
        let text = ui.t("Приложение и его данные будут стёрты.", "The app and its data will be erased.");
        match ui.confirm(&title, text, ui.t("Удалить", "Remove"), true) {
            Some(true) => {
                cx.send(AppMsg::Uninstall { app: a.id.clone() });
                self.remove = None;
            }
            Some(false) => self.remove = None,
            None => {}
        }
    }

    fn facts(&mut self, ui: &mut Ui, rows: &[(&str, String)]) {
        let (w, h) = ui.size;
        let area = R::new(0.0, 60.0, w, h - 60.0);
        let off = ui.scroll(&mut self.scroll, area, rows.len() as f32 * 58.0 + 16.0);
        ui.clip(area, |ui| {
            for (i, (k, v)) in rows.iter().enumerate() {
                let y = area.y + i as f32 * 58.0 - off;
                ui.label(R::new(20.0, y + 6.0, w - 40.0, 20.0), 0.0, Font::Regular, 13.0, ui.th.dim, k);
                ui.label(R::new(20.0, y + 26.0, w - 40.0, 24.0), 0.0, Font::Regular, 16.0, ui.th.ink, v);
            }
        });
    }
}

fn zone(off: i32) -> String {
    let sign = if off < 0 { '−' } else { '+' };
    format!("UTC{sign}{}:{:02}", off.abs() / 60, off.abs() % 60)
}

fn read(p: &str) -> String {
    std::fs::read_to_string(p).unwrap_or_default().trim().into()
}

impl App for Settings {
    fn frame(&mut self, ui: &mut Ui, cx: &mut Ctx) {
        self.watch();
        ui.fill(R::new(0.0, 0.0, ui.size.0, ui.size.1), ui.th.bg);
        if self.page == Page::Main {
            return self.main(ui, cx);
        }
        let title = match self.page {
            Page::Net => ui.t("Сеть", "Network"),
            Page::Screen => ui.t("Экран и язык", "Display and language"),
            Page::Time => ui.t("Время", "Time"),
            Page::Apps => ui.t("Приложения", "Apps"),
            Page::Storage => ui.t("Память", "Storage"),
            _ => ui.t("О телефоне", "About phone"),
        };
        ui.enabled = self.remove.is_none() && self.edit.is_none();
        if ui.header(title, true) {
            self.page = Page::Main;
            return;
        }
        match self.page {
            Page::Net => self.network(ui, cx),
            Page::Screen => self.screen(ui, cx),
            Page::Time => self.time(ui, cx),
            Page::Apps => self.app_list(ui, cx),
            Page::Storage => {
                let (total, free) = sys::disk("/data");
                let swap = (sys::meminfo("SwapTotal"), sys::meminfo("SwapFree"));
                let rows = [
                    (ui.t("Всего", "Total"), size(total, ui.ru)),
                    (ui.t("Свободно", "Free"), size(free, ui.ru)),
                    (ui.t("Оперативная память", "RAM"), size(sys::meminfo("MemTotal") * 1024, ui.ru)),
                    (ui.t("Доступно приложениям", "Available to apps"), size(sys::meminfo("MemAvailable") * 1024, ui.ru)),
                    (
                        ui.t("Сжатая память (zram)", "Compressed memory (zram)"),
                        format!("{} / {}", size((swap.0 - swap.1) * 1024, ui.ru), size(swap.0 * 1024, ui.ru)),
                    ),
                ];
                self.facts(ui, &rows);
            }
            _ => {
                let up: f64 = read("/proc/uptime").split(' ').next().and_then(|s| s.parse().ok()).unwrap_or(0.0);
                let cpus = read("/proc/cpuinfo").lines().filter(|l| l.starts_with("processor")).count();
                let rows = [
                    (ui.t("Система", "System"), format!("Opti-OS {}", env!("CARGO_PKG_VERSION"))),
                    (ui.t("Ядро", "Kernel"), format!("Linux {}", read("/proc/sys/kernel/osrelease"))),
                    (ui.t("Процессор", "Processor"), format!("{} × {}", cpus, std::env::consts::ARCH)),
                    (ui.t("Оперативная память", "RAM"), size(sys::meminfo("MemTotal") * 1024, ui.ru)),
                    (
                        ui.t("Работает", "Uptime"),
                        format!("{} {} {} {}", up as u64 / 3600, ui.t("ч", "h"), up as u64 / 60 % 60, ui.t("мин", "min")),
                    ),
                    (ui.t("Приложения Android", "Android apps"), ui.t("APK, ранняя поддержка", "APK, early support").into()),
                ];
                self.facts(ui, &rows);
            }
        }
    }

    fn waits(&self) -> Waits {
        Waits { fds: self.watch.iter().map(|c| (c.0.as_raw_fd(), libc::POLLIN)).collect(), at: None }
    }

    fn woken(&mut self, _cx: &mut Ctx) -> bool {
        self.news();
        true
    }

    fn back(&mut self, _cx: &mut Ctx) -> bool {
        if self.remove.take().is_some() || self.edit.take().is_some() {
            return true;
        }
        let was = self.page != Page::Main;
        self.page = Page::Main;
        was
    }

    fn message(&mut self, m: &ShellMsg, cx: &mut Ctx) {
        match m {
            ShellMsg::Apps { list } => {
                self.apps = list
                    .lines()
                    .filter_map(|l| {
                        let f: Vec<&str> = l.split('\t').collect();
                        let [id, name, rem, run, net] = f[..] else { return None };
                        let net = net.chars().next().unwrap_or('-');
                        Some(AppRow { id: id.into(), name: name.into(), removable: rem == "1", running: run == "1", net })
                    })
                    .collect();
            }
            ShellMsg::Visible { on: true } if self.page == Page::Apps => cx.send(AppMsg::ListApps {}),
            _ => {}
        }
    }
}
