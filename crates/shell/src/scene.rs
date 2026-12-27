//! What the shell draws: home, recents, status bar, notification shade, lock
//! screen, and the overlays on top.

use crate::{keyboard, AppInfo, Notice, Shell, NB, SB};
use optikit::raster::{mix, with_alpha};
use optikit::scene::{Image, Op};
use optikit::sys::Shm;
use optikit::{Font, Icon, Phase, Ui, R};
use std::rc::Rc;

const WHITE: u32 = 0xffffffff;

const MONTHS_RU: [&str; 12] = [
    "января", "февраля", "марта", "апреля", "мая", "июня", "июля", "августа", "сентября", "октября", "ноября",
    "декабря",
];
const MONTHS_EN: [&str; 12] = [
    "January", "February", "March", "April", "May", "June", "July", "August", "September", "October", "November",
    "December",
];
const DAYS_RU: [&str; 7] = ["Понедельник", "Вторник", "Среда", "Четверг", "Пятница", "Суббота", "Воскресенье"];
const DAYS_EN: [&str; 7] = ["Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday", "Sunday"];

/// Half-size copy of a window for the recents screen. The app has not drawn
/// below `seen`, where the keyboard was; its background continues there.
pub fn thumbnail(s: &Shm, seen: i32) -> Rc<Image> {
    let (w, h) = (s.w / 2, s.h / 2);
    let p = s.pixels();
    let mut px = Vec::with_capacity((w * h) as usize);
    for y in 0..h {
        let a = &p[(2 * y * s.w) as usize..][..s.w as usize];
        let b = &p[((2 * y + 1) * s.w) as usize..][..s.w as usize];
        for x in 0..w as usize {
            let q = [a[2 * x], a[2 * x + 1], b[2 * x], b[2 * x + 1]];
            let rb: u32 = q.iter().map(|c| c & 0xff00ff).sum::<u32>() >> 2 & 0xff00ff;
            let g: u32 = q.iter().map(|c| c & 0x00ff00).sum::<u32>() >> 2 & 0x00ff00;
            px.push(rb | g);
        }
    }
    if let Some(i) = ((seen / 2 - 1) * w).try_into().ok().filter(|_| seen < s.h) {
        let i: usize = i;
        let c = px[i];
        px[i..].fill(c);
    }
    Rc::new(Image { w, h, px, alpha: false })
}

impl Shell {
    pub fn scene(&mut self, ui: &mut Ui) {
        let (w, h) = self.size;
        let covered = self.front.is_some() && self.app_y.at == 0.0;
        let lock_covers = self.locked && self.lock_y.at == 0.0;
        let modal = self.power_menu || self.ask_remove.is_some();
        let shade_open = self.shade.at > 0.0;
        ui.enabled = !modal && !self.locked && !shade_open && (self.front.is_none() || self.app_y.to != 0.0);

        if !lock_covers {
            if !covered {
                ui.image(&self.wallpaper.clone(), 0, 0);
                if self.recents {
                    self.draw_recents(ui);
                } else {
                    self.draw_home(ui);
                }
            }
            if self.front.is_some() {
                self.draw_app(ui);
            }
            self.draw_status(ui, !covered);
            let pill = R::new(w / 2.0 - 54.0, h - NB / 2.0 - 2.0, 108.0, 4.0);
            ui.card(pill, 2.0, if covered { ui.th.dim } else { with_alpha(WHITE, 0.75) });
            if self.keyboard_up() {
                ui.enabled = !modal && !shade_open;
                let r = R::new(0.0, h - NB - keyboard::HEIGHT, w, keyboard::HEIGHT);
                self.draw_keyboard(ui, r);
            }
        }
        if shade_open && !lock_covers {
            ui.enabled = !modal && !self.locked && self.shade.to > 0.0;
            self.draw_shade(ui);
        }
        if self.lock_y.at > -h {
            if self.locked || self.lock_y.at != self.lock_y.to {
                self.draw_lock(ui);
            }
        }
        ui.enabled = !modal;
        self.draw_heads(ui);
        if let Some((s, _)) = self.toast.clone() {
            let tw = (ui.width(Font::Regular, 14.0, &s) + 40.0).min(w - 32.0);
            let base = if self.keyboard_up() { keyboard::HEIGHT } else { 0.0 };
            let r = R::new((w - tw) / 2.0, h - NB - base - 64.0, tw, 44.0);
            ui.card(r, 22.0, ui.th.ink);
            ui.label(r.inset(20.0, 0.0), 0.5, Font::Regular, 14.0, ui.th.bg, &s);
        }
        ui.enabled = true;
        if !modal {
            return; // a menu opened just now must not get the tap that opened it
        }
        if let Some(id) = self.ask_remove.clone() {
            self.draw_remove(ui, &id);
        }
        if self.power_menu {
            self.draw_power(ui);
        }
    }

    fn date_line(&self) -> String {
        let d = self.local();
        let (wd, mo) = (d.weekday as usize, d.month as usize - 1);
        if self.cfg.ru {
            format!("{}, {} {}", DAYS_RU[wd], d.day, MONTHS_RU[mo])
        } else {
            format!("{}, {} {}", DAYS_EN[wd], MONTHS_EN[mo], d.day)
        }
    }

    fn draw_tile(&self, ui: &mut Ui, r: R, a: &AppInfo) {
        let down = ui.pressed(r.inset(-10.0, -10.0));
        ui.card(r, r.w * 0.3, if down { mix(a.hue, WHITE, 0.25) } else { a.hue });
        match a.icon {
            Some(i) => ui.icon(i, r.cx(), r.cy(), r.w * 0.54, WHITE),
            None => {
                let c: String = self.label(a).chars().next().map(|c| c.to_uppercase().collect()).unwrap_or_default();
                ui.label(r, 0.5, Font::Bold, r.w * 0.46, WHITE, &c);
            }
        }
    }

    fn draw_home(&mut self, ui: &mut Ui) {
        let (w, h) = self.size;
        let d = self.local();
        ui.text(24.0, SB + 92.0, Font::Light, 84.0, WHITE, &format!("{}:{:02}", d.hour, d.min));
        ui.text(28.0, SB + 126.0, Font::Regular, 17.0, WHITE, &self.date_line());
        let frozen = self.tasks.iter().filter(|t| t.frozen).count();
        let mut s = if self.cfg.ru {
            format!("Занято {} из {} МБ", self.memory.0, self.memory.1)
        } else {
            format!("{} of {} MB in use", self.memory.0, self.memory.1)
        };
        if frozen > 0 {
            s += &format!(" · {} {}", ui.t("заморожено", "frozen"), frozen);
        }
        ui.text(28.0, SB + 150.0, Font::Regular, 13.0, with_alpha(WHITE, 0.72), &s);

        const COLS: usize = 4;
        const CELL: f32 = 100.0;
        let rows = self.apps.len().div_ceil(COLS);
        let content = rows as f32 * CELL;
        let top = SB + 176.0;
        let bottom = h - NB - 10.0;
        let area = R::new(0.0, top.max(bottom - content), w, content.min(bottom - top));
        let mut s = std::mem::take(&mut self.home_scroll);
        let off = ui.scroll(&mut s, area, content);
        self.home_scroll = s;
        let (mut open, mut remove) = (None, None);
        ui.clip(area, |ui| {
            for (i, a) in self.apps.iter().enumerate() {
                let cw = (w - 24.0) / COLS as f32;
                let cell = R::new(
                    12.0 + (i % COLS) as f32 * cw,
                    area.y - off + (i / COLS) as f32 * CELL,
                    cw,
                    CELL,
                );
                let tile = R::new(cell.cx() - 29.0, cell.y + 6.0, 58.0, 58.0);
                self.draw_tile(ui, tile, a);
                ui.label(R::new(cell.x + 1.0, cell.y + 68.0, cw - 2.0, 18.0), 0.5, Font::Regular, 12.5, WHITE, &self.label(a));
                if ui.tapped(cell) {
                    open = Some(a.id.clone());
                }
                if a.removable && ui.long_pressed(cell) {
                    remove = Some(a.id.clone());
                }
            }
        });
        if let Some(id) = open {
            self.open_app(&id);
        }
        if remove.is_some() {
            self.ask_remove = remove;
        }
    }

    fn draw_app(&mut self, ui: &mut Ui) {
        let (w, h) = self.size;
        let y = self.app_y.at;
        let Some(id) = self.front.clone() else { return };
        ui.fill(R::new(0.0, y, w, h), ui.th.bg);
        match self.task(&id) {
            Some(t) if t.ready && t.shm.is_some() => {
                let shm = t.shm.clone().unwrap();
                let y = self.dp(SB) + self.dp(y);
                ui.push(Op::Surface { shm, x: 0, y });
            }
            // Still starting: show whose window this is going to be.
            _ => {
                if let Some(a) = self.info(&id) {
                    self.draw_tile(ui, R::new(w / 2.0 - 40.0, y + h / 2.0 - 40.0, 80.0, 80.0), a);
                }
            }
        }
    }

    fn draw_status(&self, ui: &mut Ui, over_wallpaper: bool) {
        let w = self.size.0;
        let c = if over_wallpaper { WHITE } else { ui.th.ink };
        let d = self.local();
        let mut x = 20.0;
        if !over_wallpaper {
            let s = format!("{}:{:02}", d.hour, d.min);
            ui.text(x, 20.5, Font::Bold, 14.0, c, &s);
            x += ui.width(Font::Bold, 14.0, &s) + 10.0;
        }
        if !self.notices.is_empty() {
            ui.icon(Icon::Bell, x + 7.0, SB / 2.0, 15.0, if over_wallpaper { WHITE } else { ui.th.mark });
        }
        let mut right = w - 20.0;
        if let Some((pct, charging)) = self.battery {
            let s = format!("{pct}%");
            let r = R::new(w - 44.0, SB / 2.0 - 5.5, 24.0, 11.0);
            ui.card(r, 3.0, with_alpha(c, 0.35));
            let fill = R::new(r.x, r.y, (r.w * pct as f32 / 100.0).max(4.0), r.h);
            let low = pct <= 15 && !charging;
            ui.card(fill, 3.0, if low { ui.th.danger } else { c });
            let tw = ui.width(Font::Bold, 13.0, &s);
            ui.text(r.x - 6.0 - tw, 20.0, Font::Bold, 13.0, c, &s);
            right = r.x - 16.0 - tw;
        }
        if self.net_state == 3 {
            ui.icon(Icon::Net, right - 7.0, SB / 2.0, 15.0, c);
        }
    }

    fn draw_recents(&mut self, ui: &mut Ui) {
        let (w, h) = self.size;
        if self.tasks.is_empty() {
            self.recents = false;
            return;
        }
        let (cw, ch) = (w / 2.0, (h - SB - NB) / 2.0);
        let step = cw + 18.0;
        let top = (h - ch) / 2.0 - 12.0;
        let n = self.tasks.len();
        if ui.enabled {
            let i = ui.input.clone();
            let (dx, dy) = (i.pos.0 - i.start.0, i.pos.1 - i.start.1);
            if i.phase == Phase::Move && i.dragged {
                if self.rec_lift.is_none() && dx.abs() >= dy.abs() {
                    let max = (n - 1) as f32 * step;
                    self.rec_x.at = (self.rec_x.at - i.delta.0).clamp(0.0, max);
                    self.rec_x.to = self.rec_x.at;
                } else {
                    let k = ((i.start.0 + self.rec_x.at - w / 4.0) / step).floor().max(0.0) as usize;
                    if let Some(t) = self.tasks.iter().rev().nth(k) {
                        self.rec_lift = Some((t.app.clone(), dy.min(0.0)));
                    }
                }
            }
            if i.phase == Phase::Up {
                if let Some((app, lift)) = self.rec_lift.take() {
                    if lift < -90.0 {
                        self.stop_app(&app);
                    }
                }
                self.rec_x.to = (self.rec_x.at / step - i.vel.0 * 0.4).round().clamp(0.0, (n - 1) as f32) * step;
            }
        }
        let mut open = None;
        for (i, t) in self.tasks.iter().rev().enumerate() {
            let lift = self.rec_lift.as_ref().filter(|l| l.0 == t.app).map_or(0.0, |l| l.1);
            let r = R::new(w / 4.0 + i as f32 * step - self.rec_x.at, top + lift, cw, ch);
            if r.x > w || r.right() < 0.0 {
                continue;
            }
            if let Some(a) = self.info(&t.app) {
                self.draw_tile(ui, R::new(r.x + 2.0, r.y - 42.0, 32.0, 32.0), a);
                let l = R::new(r.x + 44.0, r.y - 42.0, cw - 48.0, 32.0);
                ui.label(l, 0.0, Font::Bold, 15.0, WHITE, &self.label(a));
            }
            match &t.thumb {
                Some(img) => ui.image(img, self.dp(r.x), self.dp(r.y)),
                None => ui.fill(r, ui.th.bg),
            }
            let note = if t.frozen { ui.t("заморожено, 0% CPU", "frozen, 0% CPU") } else { ui.t("работает", "running") };
            ui.label(R::new(r.x + 4.0, r.bottom() + 6.0, cw, 20.0), 0.0, Font::Regular, 12.5, with_alpha(WHITE, 0.75), note);
            if ui.tapped(r) {
                open = Some(t.app.clone());
            }
        }
        let b = R::new(w / 2.0 - 80.0, h - NB - 72.0, 160.0, 44.0);
        ui.card(b, 22.0, with_alpha(WHITE, if ui.pressed(b) { 0.35 } else { 0.18 }));
        ui.label(b, 0.5, Font::Bold, 15.0, WHITE, ui.t("Закрыть все", "Close all"));
        if ui.tapped(b) {
            let all: Vec<_> = self.tasks.iter().map(|t| t.app.clone()).collect();
            all.iter().for_each(|a| self.stop_app(a));
            self.recents = false;
        } else if let Some(id) = open {
            self.open_app(&id);
        } else if ui.tapped(R::new(0.0, SB, w, h)) {
            self.recents = false;
        }
    }

    fn draw_notice(&self, ui: &mut Ui, r: R, n: &Notice, bg: u32) {
        ui.card(r, 18.0, bg);
        if let Some(a) = self.info(&n.app) {
            self.draw_tile(ui, R::new(r.x + 14.0, r.cy() - 18.0, 36.0, 36.0), a);
        }
        let x = r.x + 62.0;
        ui.label(R::new(x, r.cy() - 21.0, r.w - 116.0, 20.0), 0.0, Font::Bold, 15.0, ui.th.ink, &n.title);
        ui.label(R::new(x, r.cy() + 1.0, r.w - 116.0, 18.0), 0.0, Font::Regular, 13.0, ui.th.dim, &n.text);
    }

    fn draw_heads(&mut self, ui: &mut Ui) {
        let Some((n, _)) = self.heads.clone() else { return };
        if self.shade.at > 0.0 {
            return;
        }
        let r = R::new(10.0, SB + 6.0, self.size.0 - 20.0, 68.0);
        let edge = if ui.th.dark { ui.th.raised } else { mix(ui.th.raised, ui.th.dim, 0.4) };
        ui.card(r.inset(-1.0, -1.0), 19.0, edge);
        self.draw_notice(ui, r, &n, ui.th.surface);
        if ui.tapped(r) {
            self.heads = None;
            if !self.locked {
                self.notices.retain(|m| !(m.app == n.app && m.id == n.id));
                self.open_app(&n.app);
            }
        }
    }

    fn draw_shade(&mut self, ui: &mut Ui) {
        let (w, h) = self.size;
        let y0 = self.shade.at - h;
        let d = self.local();
        let th = ui.th;
        ui.fill(R::new(0.0, y0, w, h), th.bg);
        ui.text(20.0, y0 + 70.0, Font::Light, 48.0, th.ink, &format!("{}:{:02}", d.hour, d.min));
        ui.text(22.0, y0 + 96.0, Font::Regular, 14.0, th.dim, &self.date_line());

        let grid = R::new(14.0, y0 + 116.0, w - 28.0, 196.0);
        let (dark, ru) = (self.cfg.dark, self.cfg.ru);
        let net = match self.net_state {
            2 => ui.t("Подключение…", "Connecting…"),
            1 => ui.t("Нет сети", "No network"),
            _ => ui.t("Интернет", "Internet"),
        };
        let tiles = [
            (Icon::Net, net, self.cfg.net),
            (if dark { Icon::Moon } else { Icon::Sun }, ui.t("Тёмная тема", "Dark theme"), dark),
            (Icon::Globe, if ru { "Русский" } else { "English" }, false),
            (Icon::Settings, ui.t("Настройки", "Settings"), false),
            (Icon::Lock, ui.t("Блокировка", "Lock"), false),
            (Icon::Power, ui.t("Питание", "Power"), false),
        ];
        for (i, (icon, name, on)) in tiles.into_iter().enumerate() {
            let r = grid.cell(2, 3, i % 2, i / 2, 8.0);
            let (mut bg, fg) = if on { (th.accent, th.on_accent) } else { (th.surface, th.ink) };
            if ui.pressed(r) {
                bg = mix(bg, fg, 0.15);
            }
            ui.card(r, 20.0, bg);
            ui.icon(icon, r.x + 28.0, r.cy(), 24.0, if on { fg } else { th.accent });
            ui.label(R::new(r.x + 50.0, r.y, r.w - 60.0, r.h), 0.0, Font::Bold, 14.0, fg, name);
            if ui.tapped(r) {
                match i {
                    0 => self.set("net", if self.cfg.net { "0" } else { "1" }),
                    1 => self.set("dark", if dark { "0" } else { "1" }),
                    2 => self.set("ru", if ru { "0" } else { "1" }),
                    3 => {
                        self.shade.to = 0.0;
                        self.open_app("settings");
                    }
                    4 => self.lock(),
                    _ => self.power_menu = true,
                }
            }
        }

        let ly = y0 + 330.0;
        let head = R::new(20.0, ly, w - 40.0, 32.0);
        if self.notices.is_empty() {
            ui.label(head, 0.0, Font::Regular, 14.0, th.dim, ui.t("Уведомлений нет", "No notifications"));
        } else {
            ui.label(head, 0.0, Font::Bold, 14.0, th.dim, ui.t("Уведомления", "Notifications"));
            let b = R::new(w - 130.0, ly, 116.0, 32.0);
            ui.label(b, 1.0, Font::Bold, 14.0, th.accent, ui.t("Очистить", "Clear all"));
            if ui.tapped(b) {
                self.notices.clear();
            }
        }
        let area = R::new(0.0, ly + 38.0, w, y0 + h - 40.0 - (ly + 38.0));
        let mut s = std::mem::take(&mut self.shade_scroll);
        let off = ui.scroll(&mut s, area, self.notices.len() as f32 * 76.0);
        self.shade_scroll = s;
        let (mut open, mut drop) = (None, None);
        ui.clip(area, |ui| {
            for (i, n) in self.notices.iter().enumerate() {
                let r = R::new(14.0, area.y + i as f32 * 76.0 - off, w - 28.0, 68.0);
                self.draw_notice(ui, r, n, th.surface);
                let x = R::new(r.right() - 48.0, r.y + 10.0, 48.0, 48.0);
                if ui.icon_button(x, Icon::Close, th.dim) {
                    drop = Some(i);
                } else if ui.tapped(r) {
                    open = Some(i);
                }
            }
        });
        if let Some(i) = drop {
            self.notices.remove(i);
        }
        if let Some(i) = open {
            let n = self.notices.remove(i);
            self.open_app(&n.app);
        }
        ui.card(R::new(w / 2.0 - 54.0, y0 + h - NB / 2.0 - 2.0, 108.0, 4.0), 2.0, th.dim);
        if ui.tapped(R::new(0.0, y0 + h - 36.0, w, 36.0)) {
            self.shade.to = 0.0;
        }
    }

    fn draw_lock(&mut self, ui: &mut Ui) {
        let (w, h) = self.size;
        let y = self.lock_y.at;
        let d = self.local();
        ui.image(&self.wallpaper.clone(), 0, self.dp(y));
        // Hours over minutes, set tight like a numbered map sheet.
        ui.text(18.0, y + 178.0, Font::Light, 168.0, WHITE, &format!("{:02}", d.hour));
        ui.text(18.0, y + 318.0, Font::Light, 168.0, 0xfff2b632, &format!("{:02}", d.min));
        ui.text(28.0, y + 360.0, Font::Regular, 18.0, WHITE, &self.date_line());
        if let Some((pct, ch)) = self.battery {
            let s = if ch { ui.t("заряжается", "charging") } else { ui.t("заряда", "battery") };
            ui.text(28.0, y + 386.0, Font::Regular, 14.0, with_alpha(WHITE, 0.72), &format!("{pct}% {s}"));
        }
        for (i, n) in self.notices.iter().take(3).enumerate() {
            self.draw_notice(ui, R::new(14.0, y + 414.0 + i as f32 * 76.0, w - 28.0, 68.0), n, ui.th.surface);
        }
        ui.icon(Icon::Up, w / 2.0, y + h - 72.0, 22.0, with_alpha(WHITE, 0.8));
        let hint = ui.t("Проведите вверх", "Swipe up to unlock");
        ui.label(R::new(0.0, y + h - 60.0, w, 24.0), 0.5, Font::Regular, 14.0, with_alpha(WHITE, 0.8), hint);
    }

    fn draw_remove(&mut self, ui: &mut Ui, id: &str) {
        let name = self.info(id).map(|a| self.label(a)).unwrap_or_default();
        let title = format!("{} «{name}»?", ui.t("Удалить", "Remove"));
        let text = ui.t("Приложение и его данные будут стёрты.", "The app and its data will be erased.");
        match ui.confirm(&title, text, ui.t("Удалить", "Remove"), true) {
            Some(true) => {
                self.uninstall(id);
                self.ask_remove = None;
            }
            Some(false) => self.ask_remove = None,
            None => {}
        }
    }

    fn draw_power(&mut self, ui: &mut Ui) {
        let (w, h) = self.size;
        ui.scrim(0.6);
        let card = R::new(24.0, h / 2.0 - 96.0, w - 48.0, 192.0);
        ui.card(card, 24.0, ui.th.surface);
        let items = [
            (Icon::Power, ui.t("Выключить", "Power off")),
            (Icon::Restart, ui.t("Перезагрузить", "Restart")),
            (Icon::Lock, ui.t("Блокировка", "Lock")),
        ];
        for (i, (icon, s)) in items.into_iter().enumerate() {
            let r = R::new(card.x, card.y + 12.0 + i as f32 * 56.0, card.w, 56.0);
            if ui.row(r, Some(icon), s, "") {
                self.power_menu = false;
                match i {
                    0 => self.power_off(false),
                    1 => self.power_off(true),
                    _ => self.lock(),
                }
            }
        }
        if ui.tapped_outside(card) {
            self.power_menu = false;
        }
    }
}
