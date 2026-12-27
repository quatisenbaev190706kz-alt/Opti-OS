//! Immediate-mode widgets. An app calls these every frame; each call both
//! draws and answers "was it tapped?". Coordinates are dp.

use crate::font::{self, Font};
use crate::geom::{Rect, R};
use crate::icons::Icon;
use crate::raster::{mix, with_alpha};
use crate::scene::{Cmd, Image, Op};
use crate::theme::Theme;
use std::rc::Rc;

#[derive(Clone, Copy, PartialEq, Debug, Default)]
pub enum Phase {
    #[default]
    None,
    Down,
    Move,
    Up,
    Cancel,
}

#[derive(Clone, Copy, PartialEq, Debug)]
pub enum Key {
    Enter,
    Backspace,
    Delete,
    Left,
    Right,
    Up,
    Down,
    Tab,
    Esc,
}

impl Key {
    pub fn code(self) -> u32 {
        self as u32
    }
    pub fn from_code(c: u32) -> Option<Key> {
        use Key::*;
        [Enter, Backspace, Delete, Left, Right, Up, Down, Tab, Esc].get(c as usize).copied()
    }
}

/// Finger movement below this is still a tap.
const SLOP: f32 = 9.0;
const LONG_PRESS_MS: u64 = 450;

/// Pointer and keyboard state, carried from event to event.
#[derive(Default, Clone)]
pub struct Input {
    pub phase: Phase,
    pub held: bool,
    pub pos: (f32, f32),
    pub start: (f32, f32),
    pub delta: (f32, f32),
    /// dp per ms at release
    pub vel: (f32, f32),
    pub dragged: bool,
    pub down_at: u64,
    pub long_fired: bool,
    pub key: Option<Key>,
    pub text: Option<String>,
    last_t: u64,
}

impl Input {
    pub fn pointer(&mut self, phase: Phase, x: f32, y: f32, t: u64) {
        self.phase = phase;
        match phase {
            Phase::Down => {
                *self = Input {
                    phase,
                    held: true,
                    pos: (x, y),
                    start: (x, y),
                    down_at: t,
                    last_t: t,
                    ..Default::default()
                };
            }
            _ => {
                self.delta = (x - self.pos.0, y - self.pos.1);
                self.pos = (x, y);
                let dt = t.saturating_sub(self.last_t) as f32;
                if phase == Phase::Move && dt > 0.0 {
                    let k = (dt / 40.0).min(1.0);
                    self.vel.0 += (self.delta.0 / dt - self.vel.0) * k;
                    self.vel.1 += (self.delta.1 / dt - self.vel.1) * k;
                    self.last_t = t;
                }
                if phase == Phase::Up && dt > 80.0 {
                    self.vel = (0.0, 0.0); // the finger rested before lifting
                }
                if (x - self.start.0).abs() > SLOP || (y - self.start.1).abs() > SLOP {
                    self.dragged = true;
                }
                self.held = phase == Phase::Move;
            }
        }
    }

    /// Forgets one-shot events after a frame has consumed them.
    pub fn settle(&mut self) {
        self.phase = Phase::None;
        self.delta = (0.0, 0.0);
        self.key = None;
        self.text = None;
    }
}

#[derive(Default, Clone, Debug)]
pub struct Scroll {
    pub off: f32,
    vel: f32,
    last: u64,
    grabbed: bool,
}

pub struct Ui<'a> {
    pub input: &'a mut Input,
    pub th: Theme,
    pub ru: bool,
    pub size: (f32, f32),
    pub dens: f32,
    pub now: u64,
    pub cmds: Vec<Cmd>,
    /// Draw again after this many ms (0 = next frame).
    pub again: Option<u64>,
    /// A text field has focus.
    pub wants_keyboard: bool,
    pub enabled: bool,
    clip: Vec<Rect>,
}

impl<'a> Ui<'a> {
    pub fn new(input: &'a mut Input, th: Theme, ru: bool, size: (f32, f32), dens: f32, now: u64) -> Self {
        let full = Rect::new(0, 0, (size.0 * dens).ceil() as i32, (size.1 * dens).ceil() as i32);
        Ui {
            input,
            th,
            ru,
            size,
            dens,
            now,
            cmds: Vec::with_capacity(128),
            again: None,
            wants_keyboard: false,
            enabled: true,
            clip: vec![full],
        }
    }

    /// Picks the string for the current language.
    pub fn t<'s>(&self, ru: &'s str, en: &'s str) -> &'s str {
        if self.ru {
            ru
        } else {
            en
        }
    }

    pub fn animate(&mut self, after: u64) {
        self.again = Some(self.again.map_or(after, |a| a.min(after)));
    }

    // --- drawing ---

    pub fn px(&self, r: R) -> Rect {
        let (x, y) = ((r.x * self.dens).round() as i32, (r.y * self.dens).round() as i32);
        let (x1, y1) = ((r.right() * self.dens).round() as i32, (r.bottom() * self.dens).round() as i32);
        Rect::new(x, y, x1 - x, y1 - y)
    }

    pub fn push(&mut self, op: Op) {
        let cmd = Cmd { clip: *self.clip.last().unwrap(), op };
        if !cmd.bounds().is_empty() {
            self.cmds.push(cmd);
        }
    }

    pub fn clip(&mut self, r: R, f: impl FnOnce(&mut Self)) {
        let c = self.px(r).intersect(self.clip.last().unwrap());
        self.clip.push(c);
        f(self);
        self.clip.pop();
    }

    pub fn fill(&mut self, r: R, c: u32) {
        let r = self.px(r);
        self.push(Op::Rect { r, c });
    }

    pub fn card(&mut self, r: R, rad: f32, c: u32) {
        let r = self.px(r);
        let rad = rad * self.dens;
        self.push(Op::RRect { r, rad, c });
    }

    pub fn line(&mut self, a: (f32, f32), b: (f32, f32), w: f32, c: u32) {
        let d = self.dens;
        self.push(Op::Line { x0: a.0 * d, y0: a.1 * d, x1: b.0 * d, y1: b.1 * d, w: w * d, c });
    }

    pub fn arc(&mut self, cx: f32, cy: f32, r: f32, w: f32, a0: f32, a1: f32, c: u32) {
        let d = self.dens;
        self.push(Op::Arc { cx: cx * d, cy: cy * d, r: r * d, w: w * d, a0, a1, c });
    }

    pub fn icon(&mut self, icon: Icon, cx: f32, cy: f32, size: f32, c: u32) {
        let sz = (size * self.dens).round() as u16;
        let x = (cx * self.dens - sz as f32 / 2.0).round() as i32;
        let y = (cy * self.dens - sz as f32 / 2.0).round() as i32;
        self.push(Op::Icon { icon, x, y, sz, c });
    }

    pub fn image(&mut self, img: &Rc<Image>, x: i32, y: i32) {
        self.push(Op::Image { img: img.clone(), x, y });
    }

    fn sz(&self, size: f32) -> u16 {
        (size * self.dens).round() as u16
    }

    pub fn width(&self, f: Font, size: f32, s: &str) -> f32 {
        font::width(f, self.sz(size), s) / self.dens
    }

    /// Text with its baseline at `y`.
    pub fn text(&mut self, x: f32, y: f32, f: Font, size: f32, c: u32, s: &str) {
        let sz = self.sz(size);
        let w = font::width(f, sz, s).ceil() as i32;
        let (x, y) = ((x * self.dens).round() as i32, (y * self.dens).round() as i32);
        self.push(Op::Text { x, y, w, f, sz, c, s: s.into() });
    }

    /// Shortens `s` with an ellipsis so it fits in `max` dp.
    pub fn fit(&self, f: Font, size: f32, s: &str, max: f32) -> String {
        if self.width(f, size, s) <= max {
            return s.into();
        }
        let mut w = self.width(f, size, "…");
        let mut out = String::new();
        for c in s.chars() {
            w += self.width(f, size, c.encode_utf8(&mut [0; 4]));
            if w > max {
                break;
            }
            out.push(c);
        }
        out + "…"
    }

    /// Vertically centred in `r`; `ax` 0 = left, 0.5 = centre, 1 = right.
    pub fn label(&mut self, r: R, ax: f32, f: Font, size: f32, c: u32, s: &str) {
        let s = self.fit(f, size, s, r.w);
        let x = r.x + (r.w - self.width(f, size, &s)) * ax;
        self.text(x, r.cy() + size * 0.35, f, size, c, &s);
    }

    /// Wrapped paragraph; returns its height.
    pub fn para(&mut self, r: R, f: Font, size: f32, c: u32, s: &str) -> f32 {
        let lh = size * 1.42;
        let lines = font::wrap(f, self.sz(size), s, r.w * self.dens);
        for (i, &(a, b)) in lines.iter().enumerate() {
            self.text(r.x, r.y + lh * i as f32 + size * 1.05, f, size, c, s[a..b].trim_end());
        }
        lh * lines.len() as f32
    }

    // --- interaction ---

    fn inside_clip(&self, p: (f32, f32)) -> bool {
        let c = self.clip.last().unwrap();
        let (x, y) = ((p.0 * self.dens) as i32, (p.1 * self.dens) as i32);
        x >= c.x && x < c.right() && y >= c.y && y < c.bottom()
    }

    pub fn pressed(&self, r: R) -> bool {
        let i = &self.input;
        self.enabled && i.held && !i.dragged && !i.long_fired && r.has(i.start) && self.inside_clip(i.start)
    }

    pub fn tapped(&self, r: R) -> bool {
        let i = &self.input;
        self.enabled
            && i.phase == Phase::Up
            && !i.dragged
            && !i.long_fired
            && r.has(i.start)
            && r.has(i.pos)
            && self.inside_clip(i.start)
    }

    /// Closes menus. The end of the long press that opened one does not count.
    pub fn tapped_outside(&self, r: R) -> bool {
        let i = &self.input;
        self.enabled && i.phase == Phase::Up && !i.dragged && !i.long_fired && !r.has(i.start)
    }

    pub fn long_pressed(&mut self, r: R) -> bool {
        if !self.pressed(r) {
            return false;
        }
        let held = self.now.saturating_sub(self.input.down_at);
        if held >= LONG_PRESS_MS {
            self.input.long_fired = true;
            return true;
        }
        self.animate(LONG_PRESS_MS - held);
        false
    }

    /// Scrolls `s` by dragging inside `area`; returns the offset to subtract
    /// from content positions.
    pub fn scroll(&mut self, s: &mut Scroll, area: R, content: f32) -> f32 {
        let max = (content - area.h).max(0.0);
        if self.enabled {
            let i = &self.input;
            match i.phase {
                Phase::Down => {
                    s.grabbed = area.has(i.start);
                    if s.grabbed && s.vel != 0.0 {
                        s.vel = 0.0; // catching a fling is not a tap
                    }
                }
                Phase::Move if s.grabbed && i.dragged => s.off -= i.delta.1,
                Phase::Up if s.grabbed => {
                    s.vel = if i.dragged { -i.vel.1 } else { 0.0 };
                    s.last = self.now;
                    s.grabbed = false;
                }
                Phase::Cancel => s.grabbed = false,
                _ => {}
            }
        }
        if s.vel != 0.0 && !s.grabbed {
            let dt = self.now.saturating_sub(s.last).min(50) as f32;
            s.off += s.vel * dt;
            s.vel *= (-dt / 325.0).exp();
            s.last = self.now;
            if s.vel.abs() < 0.02 || s.off <= 0.0 || s.off >= max {
                s.vel = 0.0;
            } else {
                self.animate(0);
            }
        }
        s.off = s.off.clamp(0.0, max);
        s.off
    }

    // --- widgets ---

    /// Title bar; returns true when the back arrow (if shown) is tapped.
    pub fn header(&mut self, title: &str, back: bool) -> bool {
        let r = R::new(0.0, 0.0, self.size.0, 56.0);
        let mut x = 20.0;
        let mut hit = false;
        if back {
            let b = R::new(4.0, 4.0, 48.0, 48.0);
            if self.pressed(b) {
                self.card(b, 24.0, self.th.raised);
            }
            self.icon(Icon::Back, b.cx(), b.cy(), 24.0, self.th.ink);
            hit = self.tapped(b);
            x = 58.0;
        }
        self.label(R::new(x, 0.0, r.w - x - 64.0, 56.0), 0.0, Font::Bold, 22.0, self.th.ink, title);
        hit
    }

    /// Icon button in the header's right corner, `n` places from the edge.
    pub fn header_icon(&mut self, icon: Icon, n: usize) -> bool {
        let b = R::new(self.size.0 - 52.0 - 48.0 * n as f32, 4.0, 48.0, 48.0);
        self.icon_button(b, icon, self.th.ink)
    }

    pub fn icon_button(&mut self, b: R, icon: Icon, c: u32) -> bool {
        if self.pressed(b) {
            self.card(b, b.w.min(b.h) / 2.0, self.th.raised);
        }
        self.icon(icon, b.cx(), b.cy(), 24.0, c);
        self.tapped(b)
    }

    pub fn button(&mut self, r: R, s: &str, primary: bool) -> bool {
        let (mut bg, fg) = if primary { (self.th.accent, self.th.on_accent) } else { (self.th.raised, self.th.ink) };
        if self.pressed(r) {
            bg = mix(bg, fg, 0.18);
        }
        self.card(r, r.h.min(48.0) / 2.0, bg);
        // A narrow button gives the room to its text.
        self.label(r.inset((r.w / 12.0).min(12.0), 0.0), 0.5, Font::Bold, 15.0, fg, s);
        self.tapped(r)
    }

    /// Row with a leading icon, title and optional second line.
    pub fn row(&mut self, r: R, icon: Option<Icon>, title: &str, sub: &str) -> bool {
        if self.pressed(r) {
            self.fill(r, self.th.raised);
        }
        let mut x = r.x + 20.0;
        if let Some(i) = icon {
            self.icon(i, x + 12.0, r.cy(), 24.0, self.th.accent);
            x += 40.0;
        }
        let w = r.right() - x - 20.0;
        if sub.is_empty() {
            self.label(R::new(x, r.y, w, r.h), 0.0, Font::Regular, 16.0, self.th.ink, title);
        } else {
            self.label(R::new(x, r.cy() - 21.0, w, 22.0), 0.0, Font::Regular, 16.0, self.th.ink, title);
            self.label(R::new(x, r.cy() + 1.0, w, 18.0), 0.0, Font::Regular, 13.0, self.th.dim, sub);
        }
        self.tapped(r)
    }

    pub fn switch(&mut self, r: R, title: &str, icon: Icon, on: bool) -> bool {
        let hit = self.row(r, Some(icon), title, "");
        let s = R::new(r.right() - 20.0 - 48.0, r.cy() - 14.0, 48.0, 28.0);
        self.card(s, 14.0, if on { self.th.accent } else { self.th.raised });
        let kx = if on { s.right() - 25.0 } else { s.x + 3.0 };
        self.card(R::new(kx, s.y + 3.0, 22.0, 22.0), 11.0, if on { self.th.on_accent } else { self.th.dim });
        hit
    }

    /// Row of mutually exclusive choices; returns the one tapped.
    pub fn segments(&mut self, r: R, items: &[&str], cur: usize) -> Option<usize> {
        self.card(r, r.h / 2.0, self.th.raised);
        let mut hit = None;
        for (i, s) in items.iter().enumerate() {
            let c = r.cell(items.len(), 1, i, 0, 0.0);
            let on = i == cur;
            if on {
                self.card(c.inset(3.0, 3.0), r.h / 2.0 - 3.0, self.th.accent);
            }
            let col = if on { self.th.on_accent } else { self.th.ink };
            self.label(c.inset(6.0, 0.0), 0.5, Font::Bold, 14.0, col, s);
            if self.tapped(c) {
                hit = Some(i);
            }
        }
        hit
    }

    /// Dims the whole window behind a dialog.
    pub fn scrim(&mut self, k: f32) {
        self.fill(R::new(0.0, 0.0, self.size.0, self.size.1), with_alpha(0xff000000, k));
    }

    /// Modal question with a line of text. `Some(true)` = done, `Some(false)` = dismissed.
    pub fn prompt(&mut self, title: &str, hint: &str, yes: &str, t: &mut TextEdit) -> Option<bool> {
        let en = std::mem::replace(&mut self.enabled, true);
        t.typing(self.input, false);
        self.scrim(0.45);
        let r = R::new(24.0, (self.size.1 - 196.0) / 2.0, self.size.0 - 48.0, 196.0);
        self.card(r, 24.0, self.th.surface);
        self.label(R::new(r.x + 24.0, r.y + 18.0, r.w - 48.0, 30.0), 0.0, Font::Bold, 19.0, self.th.ink, title);
        let f = R::new(r.x + 20.0, r.y + 62.0, r.w - 40.0, 48.0);
        self.card(f, 14.0, self.th.bg);
        t.show(self, f.inset(14.0, 11.0), Font::Regular, 17.0, hint);
        let b = R::new(r.x + 20.0, r.bottom() - 64.0, r.w - 40.0, 44.0);
        let cancel = self.button(b.cell(2, 1, 0, 0, 10.0), self.t("Отмена", "Cancel"), false);
        let enter = self.input.key == Some(Key::Enter);
        let ok = self.button(b.cell(2, 1, 1, 0, 10.0), yes, true) || enter;
        self.enabled = en;
        (ok || cancel).then_some(ok)
    }

    /// Modal question. `Some(true)` = confirmed, `Some(false)` = dismissed.
    pub fn confirm(&mut self, title: &str, text: &str, yes: &str, danger: bool) -> Option<bool> {
        let en = std::mem::replace(&mut self.enabled, true);
        self.scrim(0.45);
        let w = (self.size.0 - 48.0).min(360.0);
        let lines = font::wrap(Font::Regular, self.sz(15.0), text, (w - 48.0) * self.dens).len();
        let h = 72.0 + lines as f32 * 21.3 + 76.0;
        let r = R::new((self.size.0 - w) / 2.0, (self.size.1 - h) / 2.0, w, h);
        self.card(r, 24.0, self.th.surface);
        self.label(R::new(r.x + 24.0, r.y + 20.0, w - 48.0, 30.0), 0.0, Font::Bold, 19.0, self.th.ink, title);
        self.para(R::new(r.x + 24.0, r.y + 58.0, w - 48.0, 0.0), Font::Regular, 15.0, self.th.dim, text);
        let b = R::new(r.x + 20.0, r.bottom() - 64.0, w - 40.0, 44.0);
        let mut out = None;
        if self.button(b.cell(2, 1, 0, 0, 10.0), self.t("Отмена", "Cancel"), false) {
            out = Some(false);
        }
        let keep = self.th;
        if danger {
            self.th.accent = keep.danger;
        }
        if self.button(b.cell(2, 1, 1, 0, 10.0), yes, true) {
            out = Some(true);
        }
        self.th = keep;
        if self.tapped_outside(r) {
            out = Some(false);
        }
        self.enabled = en;
        out
    }
}

/// Editable text, single- or multi-line.
#[derive(Default, Clone)]
pub struct TextEdit {
    pub s: String,
    pub cur: usize,
    pub focus: bool,
}

impl TextEdit {
    pub fn new(s: &str) -> Self {
        TextEdit { s: s.into(), cur: s.len(), focus: true }
    }

    fn prev(&self) -> usize {
        self.s[..self.cur].char_indices().next_back().map_or(0, |(i, _)| i)
    }
    fn next(&self) -> usize {
        self.s[self.cur..].chars().next().map_or(self.cur, |c| self.cur + c.len_utf8())
    }

    pub fn insert(&mut self, t: &str) {
        self.s.insert_str(self.cur, t);
        self.cur += t.len();
    }

    /// Applies this frame's typing. Returns true if the text changed.
    pub fn typing(&mut self, i: &Input, multiline: bool) -> bool {
        if !self.focus {
            return false;
        }
        let before = self.s.len();
        if let Some(t) = &i.text {
            self.insert(t);
            return true;
        }
        match i.key {
            Some(Key::Backspace) if self.cur > 0 => {
                let p = self.prev();
                self.s.drain(p..self.cur);
                self.cur = p;
            }
            Some(Key::Delete) if self.cur < self.s.len() => {
                let n = self.next();
                self.s.drain(self.cur..n);
            }
            Some(Key::Enter) if multiline => self.insert("\n"),
            Some(Key::Left) => self.cur = self.prev(),
            Some(Key::Right) => self.cur = self.next(),
            _ => {}
        }
        self.s.len() != before
    }

    /// Draws the text in `r` and handles taps; returns the content height and
    /// the caret's y so the caller can keep it in view.
    pub fn show(&mut self, ui: &mut Ui, r: R, f: Font, size: f32, hint: &str) -> (f32, f32) {
        let sz = ui.sz(size);
        let lh = size * 1.45;
        let lines = font::wrap(f, sz, &self.s, r.w * ui.dens);
        if ui.tapped(r) {
            self.focus = true;
            let row = (((ui.input.pos.1 - r.y) / lh).max(0.0) as usize).min(lines.len() - 1);
            let (a, b) = lines[row];
            let mut x = r.x;
            self.cur = b;
            for (i, c) in self.s[a..b].char_indices() {
                let w = font::glyph(f, sz, c).adv / ui.dens;
                if ui.input.pos.0 < x + w / 2.0 {
                    self.cur = a + i;
                    break;
                }
                x += w;
            }
        }
        if self.s.is_empty() {
            ui.text(r.x, r.y + size * 1.08, f, size, ui.th.dim, hint);
        }
        let row = lines.iter().rposition(|&(a, _)| a <= self.cur).unwrap_or(0);
        for (i, &(a, b)) in lines.iter().enumerate() {
            let y = r.y + lh * i as f32;
            if a != b {
                ui.text(r.x, y + size * 1.08, f, size, ui.th.ink, self.s[a..b].trim_end_matches('\n'));
            }
            if i == row && self.focus {
                let x = r.x + ui.width(f, size, &self.s[a..self.cur.min(b)]);
                ui.fill(R::new(x, y + 1.0, 2.0, size * 1.35), ui.th.mark);
            }
        }
        if self.focus {
            ui.wants_keyboard = true;
        }
        (lh * lines.len() as f32, lh * row as f32)
    }
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn editing_respects_utf8() {
        let mut e = TextEdit::new("Приве");
        let mut i = Input { text: Some("т".into()), ..Default::default() };
        assert!(e.typing(&i, false));
        assert_eq!(e.s, "Привет");
        i.text = None;
        i.key = Some(Key::Left);
        e.typing(&i, false);
        i.key = Some(Key::Backspace);
        assert!(e.typing(&i, false));
        assert_eq!(e.s, "Привт");
        i.key = Some(Key::Delete);
        e.typing(&i, false);
        assert_eq!(e.s, "Прив");
        i.key = Some(Key::Delete);
        assert!(!e.typing(&i, false));
    }

    #[test]
    fn tap_versus_drag() {
        let mut i = Input::default();
        i.pointer(Phase::Down, 50.0, 50.0, 0);
        i.pointer(Phase::Move, 52.0, 51.0, 10);
        i.pointer(Phase::Up, 52.0, 51.0, 20);
        let r = R::new(0.0, 0.0, 100.0, 100.0);
        let ui = Ui::new(&mut i, crate::theme::LIGHT, true, (360.0, 640.0), 1.0, 20);
        assert!(ui.tapped(r));
        i.pointer(Phase::Down, 50.0, 50.0, 30);
        i.pointer(Phase::Move, 50.0, 80.0, 40);
        i.pointer(Phase::Up, 50.0, 80.0, 50);
        let ui = Ui::new(&mut i, crate::theme::LIGHT, true, (360.0, 640.0), 1.0, 50);
        assert!(!ui.tapped(r));
    }

    #[test]
    fn long_press_opens_a_menu_and_letting_go_keeps_it() {
        let mut i = Input::default();
        let (icon, menu) = (R::new(0.0, 0.0, 100.0, 100.0), R::new(0.0, 300.0, 300.0, 100.0));
        i.pointer(Phase::Down, 50.0, 50.0, 0);
        let mut ui = Ui::new(&mut i, crate::theme::LIGHT, true, (360.0, 640.0), 1.0, 500);
        assert!(ui.long_pressed(icon));
        i.pointer(Phase::Up, 50.0, 50.0, 800);
        let ui = Ui::new(&mut i, crate::theme::LIGHT, true, (360.0, 640.0), 1.0, 800);
        assert!(!ui.tapped_outside(menu) && !ui.tapped(icon));
        i.pointer(Phase::Down, 50.0, 50.0, 900);
        i.pointer(Phase::Up, 50.0, 50.0, 950);
        let ui = Ui::new(&mut i, crate::theme::LIGHT, true, (360.0, 640.0), 1.0, 950);
        assert!(ui.tapped_outside(menu));
    }

    #[test]
    fn scroll_stays_in_range() {
        let mut i = Input::default();
        let mut s = Scroll::default();
        let area = R::new(0.0, 0.0, 100.0, 100.0);
        i.pointer(Phase::Down, 50.0, 90.0, 0);
        let mut go = |i: &mut Input, t| Ui::new(i, crate::theme::LIGHT, true, (100.0, 100.0), 1.0, t).scroll(&mut s, area, 150.0);
        go(&mut i, 0);
        i.pointer(Phase::Move, 50.0, 10.0, 16);
        assert_eq!(go(&mut i, 16), 50.0);
        i.pointer(Phase::Move, 50.0, 500.0, 32);
        assert_eq!(go(&mut i, 32), 0.0);
    }
}
