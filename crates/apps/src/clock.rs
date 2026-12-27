//! Clock, stopwatch, countdown timer. The timer is an alarm held by the shell,
//! so it rings even while this process is frozen.

use optikit::app::{App, Ctx};
use optikit::proto::AppMsg;
use optikit::{sys, Font, Icon, Ui, R};
use std::f32::consts::TAU;

const TIMER_ID: u32 = 1;
const STATE: &str = "timer";

#[derive(Default)]
pub struct Clock {
    tab: usize,
    /// Running since (ms), plus what had accumulated before.
    watch_from: Option<u64>,
    watch_acc: u64,
    laps: Vec<u64>,
    set_min: u32,
    /// (rings at, total ms)
    timer: Option<(u64, u64)>,
    paused: Option<(u64, u64)>,
}

/// Time since boot means nothing after a restart, so the boot id is stored too.
fn boot_id() -> String {
    std::fs::read_to_string("/proc/sys/kernel/random/boot_id").unwrap_or_default().trim().into()
}

impl Clock {
    pub fn load() -> Self {
        let mut c = Clock { set_min: 5, ..Default::default() };
        let t = std::fs::read_to_string(STATE).unwrap_or_default();
        let f: Vec<&str> = t.split_whitespace().collect();
        if let [id, at, total] = f[..] {
            if id == boot_id() {
                c.timer = at.parse().ok().zip(total.parse().ok()).filter(|t: &(u64, u64)| t.0 > sys::now_ms());
                c.tab = if c.timer.is_some() { 2 } else { 0 };
            }
        }
        c
    }

    fn start(&mut self, cx: &Ctx, ui: &Ui, left: u64, total: u64) {
        let at = sys::now_ms() + left;
        self.timer = Some((at, total));
        self.paused = None;
        let _ = std::fs::write(STATE, format!("{} {at} {total}", boot_id()));
        let text = format!("{} {}", span(total), ui.t("истекли", "elapsed"));
        cx.send(AppMsg::Notify { id: TIMER_ID, at, title: ui.t("Таймер", "Timer").into(), text });
    }

    fn cancel(&mut self, cx: &Ctx) {
        self.timer = None;
        let _ = std::fs::remove_file(STATE);
        cx.send(AppMsg::CancelNotify { id: TIMER_ID });
    }

    fn face(&self, ui: &mut Ui, cx: &Ctx, area: R) {
        let d = sys::date(cx.local());
        let r = (area.w.min(area.h) / 2.0 - 24.0).min(150.0);
        let (x, y) = (area.cx(), area.y + r + 24.0);
        let th = ui.th;
        ui.arc(x, y, r, 2.0, 0.0, TAU, th.raised);
        for i in 0..60 {
            let a = i as f32 / 60.0 * TAU;
            let big = i % 5 == 0;
            let (s, c) = a.sin_cos();
            let len = if big { 14.0 } else { 6.0 };
            let at = |k: f32| (x + s * k, y - c * k);
            ui.line(at(r - 8.0), at(r - 8.0 - len), if big { 2.4 } else { 1.2 }, if big { th.ink } else { th.dim });
        }
        let mut hand = |turn: f32, len: f32, w: f32, c: u32| {
            let (s, k) = (turn * TAU).sin_cos();
            ui.line((x - s * 14.0, y + k * 14.0), (x + s * len, y - k * len), w, c);
        };
        let m = d.min as f32 + d.sec as f32 / 60.0;
        hand((d.hour % 12) as f32 / 12.0 + m / 720.0, r * 0.5, 6.0, th.ink);
        hand(m / 60.0, r * 0.74, 4.0, th.ink);
        hand(d.sec as f32 / 60.0, r * 0.8, 1.8, th.mark);
        ui.card(R::new(x - 4.0, y - 4.0, 8.0, 8.0), 4.0, th.mark);
        let s = format!("{}:{:02}:{:02}", d.hour, d.min, d.sec);
        ui.label(R::new(area.x, y + r + 16.0, area.w, 56.0), 0.5, Font::Light, 46.0, th.ink, &s);
        let off = cx.utc_offset;
        let sign = if off < 0 { '−' } else { '+' };
        let z = format!("UTC{sign}{}:{:02}", off.abs() / 60, off.abs() % 60);
        ui.label(R::new(area.x, y + r + 72.0, area.w, 20.0), 0.5, Font::Regular, 14.0, th.dim, &z);
        // Wake exactly when the second changes.
        ui.animate(1000 - (now_wall_ms() % 1000));
    }

    fn stopwatch(&mut self, ui: &mut Ui, area: R) {
        let now = sys::now_ms();
        let t = self.watch_acc + self.watch_from.map_or(0, |f| now - f);
        let th = ui.th;
        let p = if ui.ru { ',' } else { '.' };
        let s = format!("{:02}:{:02}{p}{:02}", t / 60000, t / 1000 % 60, t / 10 % 100);
        let c = if self.watch_from.is_some() { th.mark } else { th.ink };
        // Fixed left edge: centring would make changing digits jitter.
        let w = ui.width(Font::Light, 64.0, "00:00,00");
        ui.text(area.cx() - w / 2.0, area.y + 96.0, Font::Light, 64.0, c, &s);
        let b = R::new(area.x + 24.0, area.y + 128.0, area.w - 48.0, 52.0);
        let run = self.watch_from.is_some();
        let (l, r) = (b.cell(2, 1, 0, 0, 12.0), b.cell(2, 1, 1, 0, 12.0));
        if ui.button(l, if run { ui.t("Круг", "Lap") } else { ui.t("Сброс", "Reset") }, false) {
            if run {
                self.laps.push(t);
            } else {
                self.watch_acc = 0;
                self.laps.clear();
            }
        }
        if ui.button(r, if run { ui.t("Стоп", "Stop") } else { ui.t("Старт", "Start") }, true) {
            match self.watch_from.take() {
                Some(_) => self.watch_acc = t,
                None => self.watch_from = Some(now),
            }
        }
        for (i, &l) in self.laps.iter().enumerate().rev().take(((area.h - 200.0) / 40.0).max(0.0) as usize) {
            let row = (self.laps.len() - 1 - i) as f32;
            let r = R::new(area.x + 28.0, area.y + 196.0 + row * 40.0, area.w - 56.0, 40.0);
            let d = l - if i > 0 { self.laps[i - 1] } else { 0 };
            ui.label(r, 0.0, Font::Regular, 15.0, th.dim, &format!("{} {}", ui.t("Круг", "Lap"), i + 1));
            let s = format!("{:02}:{:02}{p}{:02}", d / 60000, d / 1000 % 60, d / 10 % 100);
            ui.label(r, 1.0, Font::Mono, 16.0, th.ink, &s);
        }
        if run {
            ui.animate(33);
        }
    }

    fn countdown(&mut self, ui: &mut Ui, cx: &Ctx, area: R) {
        let now = sys::now_ms();
        if self.timer.is_some_and(|t| t.0 <= now) {
            self.timer = None;
            let _ = std::fs::remove_file(STATE);
        }
        let th = ui.th;
        let r = (area.w / 2.0 - 60.0).min(130.0);
        let (x, y) = (area.cx(), area.y + r + 26.0);
        let b = R::new(area.x + 24.0, y + r + 32.0, area.w - 48.0, 52.0);
        let (bl, br) = (b.cell(2, 1, 0, 0, 12.0), b.cell(2, 1, 1, 0, 12.0));
        let active = self.timer.map(|(at, total)| (at - now, total)).or(self.paused);
        if let Some((left, total)) = active {
            let live = self.timer.is_some();
            ui.arc(x, y, r, 8.0, 0.0, TAU, th.raised);
            let c = if live { th.mark } else { th.dim };
            // Whole seconds, so the ring changes once a second as the text does.
            let secs = left.div_ceil(1000);
            ui.arc(x, y, r, 8.0, 0.0, (secs * 1000) as f32 / total as f32 * TAU, c);
            ui.label(R::new(x - r, y - 34.0, 2.0 * r, 68.0), 0.5, Font::Light, 56.0, th.ink, &span(secs * 1000));
            if ui.button(bl, ui.t("Отмена", "Cancel"), false) {
                self.cancel(cx);
                self.paused = None;
            } else if ui.button(br, if live { ui.t("Пауза", "Pause") } else { ui.t("Дальше", "Resume") }, true) {
                if live {
                    self.cancel(cx);
                    self.paused = Some((left, total));
                } else {
                    self.start(cx, ui, left, total);
                }
            }
            if live {
                ui.animate((left % 1000).max(16));
            }
            return;
        }
        ui.arc(x, y, r, 8.0, 0.0, TAU, th.raised);
        ui.label(R::new(x - r, y - 44.0, 2.0 * r, 64.0), 0.5, Font::Light, 60.0, th.ink, &self.set_min.to_string());
        ui.label(R::new(x - r, y + 22.0, 2.0 * r, 22.0), 0.5, Font::Regular, 15.0, th.dim, ui.t("минут", "minutes"));
        let minus = R::new(area.x + 6.0, y - 26.0, 52.0, 52.0);
        if ui.icon_button(minus, Icon::Back, th.accent) {
            self.set_min = self.set_min.saturating_sub(1).max(1);
        }
        if ui.icon_button(R::new(area.right() - 58.0, y - 26.0, 52.0, 52.0), Icon::Next, th.accent) {
            self.set_min = (self.set_min + 1).min(180);
        }
        if ui.button(b, ui.t("Старт", "Start"), true) {
            let t = self.set_min as u64 * 60_000;
            self.start(cx, ui, t, t);
        }
        for (i, m) in [1u32, 3, 10, 25].into_iter().enumerate() {
            let r = R::new(b.x, b.bottom() + 16.0, b.w, 40.0).cell(4, 1, i, 0, 8.0);
            if ui.button(r, &format!("{m} {}", ui.t("мин", "min")), false) {
                self.set_min = m;
            }
        }
    }
}

fn now_wall_ms() -> u64 {
    std::time::SystemTime::now().duration_since(std::time::UNIX_EPOCH).map_or(0, |d| d.as_millis() as u64)
}

fn span(ms: u64) -> String {
    let s = ms / 1000;
    if s >= 3600 {
        format!("{}:{:02}:{:02}", s / 3600, s / 60 % 60, s % 60)
    } else {
        format!("{}:{:02}", s / 60, s % 60)
    }
}

impl App for Clock {
    fn frame(&mut self, ui: &mut Ui, cx: &mut Ctx) {
        let (w, h) = ui.size;
        ui.fill(R::new(0.0, 0.0, w, h), ui.th.bg);
        let tabs = [ui.t("Часы", "Clock"), ui.t("Секундомер", "Stopwatch"), ui.t("Таймер", "Timer")];
        if let Some(t) = ui.segments(R::new(16.0, 12.0, w - 32.0, 44.0), &tabs, self.tab) {
            self.tab = t;
        }
        let area = R::new(0.0, 68.0, w, h - 68.0);
        match self.tab {
            0 => self.face(ui, cx, area),
            1 => self.stopwatch(ui, area),
            _ => self.countdown(ui, cx, area),
        }
    }
}

#[cfg(test)]
mod tests {
    #[test]
    fn spans() {
        assert_eq!(super::span(65_000), "1:05");
        assert_eq!(super::span(3_600_000), "1:00:00");
        assert_eq!(super::span(0), "0:00");
    }
}
