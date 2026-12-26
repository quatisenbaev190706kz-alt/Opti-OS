//! On-screen keyboard and the layouts used for hardware keyboards.

use optikit::raster::mix;
use optikit::{Font, Icon, Key, Phase, Ui, R};

pub const HEIGHT: f32 = 236.0;

const EN: [&str; 3] = ["qwertyuiop", "asdfghjkl", "zxcvbnm"];
const RU: [&str; 3] = ["йцукенгшщзхъ", "фывапролджэ", "ячсмитьбю"];
const SYM: [&str; 3] = ["1234567890", "@#₽_&-+()/", "*\"':;!?="];

pub enum Typed {
    Text(String),
    Key(Key),
    Hide,
}

#[derive(Clone, Copy, PartialEq, Debug)]
enum Cap {
    Char(char),
    Shift,
    Backspace,
    Symbols,
    Language,
    Space,
    Enter,
    Hide,
}

#[derive(Default)]
pub struct Keyboard {
    pub ru: bool,
    shift: bool,
    sym: bool,
    down: Option<Cap>,
    repeat_at: u64,
}

impl Keyboard {
    pub fn new(ru: bool) -> Self {
        Keyboard { ru, ..Default::default() }
    }

    fn rows(&self) -> [Vec<(Cap, f32)>; 4] {
        let set = if self.sym {
            SYM
        } else if self.ru {
            RU
        } else {
            EN
        };
        let row = |s: &str| s.chars().map(|c| (Cap::Char(c), 1.0)).collect::<Vec<_>>();
        let mut third = row(set[2]);
        let edge = if self.ru && !self.sym { 1.3 } else { 1.5 };
        if !self.sym {
            third.insert(0, (Cap::Shift, edge));
        }
        third.push((Cap::Backspace, edge));
        let last = vec![
            (Cap::Symbols, 1.5),
            (Cap::Language, 1.2),
            (Cap::Char(','), 1.0),
            (Cap::Space, 4.2),
            (Cap::Char('.'), 1.0),
            (Cap::Hide, 1.2),
            (Cap::Enter, 1.5),
        ];
        [row(set[0]), row(set[1]), third, last]
    }

    fn press(&mut self, c: Cap, out: &mut Vec<Typed>) {
        match c {
            Cap::Char(c) => {
                let s = if self.shift { c.to_uppercase().collect() } else { c.to_string() };
                self.shift = false;
                out.push(Typed::Text(s));
            }
            Cap::Shift => self.shift = !self.shift,
            Cap::Symbols => self.sym = !self.sym,
            Cap::Language => {
                self.ru = !self.ru;
                self.sym = false;
            }
            Cap::Space => out.push(Typed::Text(" ".into())),
            Cap::Backspace => out.push(Typed::Key(Key::Backspace)),
            Cap::Enter => out.push(Typed::Key(Key::Enter)),
            Cap::Hide => out.push(Typed::Hide),
        }
    }

    pub fn show(&mut self, ui: &mut Ui, area: R) -> Vec<Typed> {
        let mut out = Vec::new();
        ui.fill(area, ui.th.raised);
        let inner = area.inset(4.0, 6.0);
        let (phase, start) = (ui.input.phase, ui.input.start);
        if matches!(phase, Phase::Up | Phase::Cancel) {
            self.down = None;
        }
        let rows = self.rows();
        let unit = inner.w / rows[0].len() as f32;
        for (r, keys) in rows.iter().enumerate() {
            let line = inner.cell(1, 4, 0, r, 0.0);
            let total: f32 = keys.iter().map(|k| k.1).sum();
            let u = if r == 3 { inner.w / total } else { unit.min(inner.w / total) };
            let mut x = line.x + (line.w - total * u) / 2.0;
            for &(cap, w) in keys {
                let cell = R::new(x, line.y, w * u, line.h);
                x += w * u;
                if phase == Phase::Down && cell.has(start) && ui.enabled {
                    self.down = Some(cap);
                    self.repeat_at = ui.now + 420;
                    self.press(cap, &mut out);
                }
                let held = self.down == Some(cap);
                let special = !matches!(cap, Cap::Char(_) | Cap::Space);
                let mut bg = if special { mix(ui.th.raised, ui.th.surface, 0.35) } else { ui.th.surface };
                let lit = cap == Cap::Enter || (cap == Cap::Shift && self.shift);
                let fg = if lit { ui.th.on_accent } else { ui.th.ink };
                if lit {
                    bg = ui.th.accent;
                }
                if held {
                    bg = mix(bg, ui.th.mark, 0.55);
                }
                let k = cell.inset(2.5, 3.5);
                ui.card(k, 7.0, bg);
                let icon = match cap {
                    Cap::Shift => Icon::Shift,
                    Cap::Backspace => Icon::Backspace,
                    Cap::Language => Icon::Globe,
                    Cap::Enter => Icon::Enter,
                    Cap::Hide => Icon::Hide,
                    Cap::Char(c) => {
                        let s: String = if self.shift { c.to_uppercase().collect() } else { c.into() };
                        ui.label(k, 0.5, Font::Regular, 21.0, fg, &s);
                        continue;
                    }
                    Cap::Space => {
                        ui.label(k, 0.5, Font::Regular, 13.0, ui.th.dim, if self.ru { "Русский" } else { "English" });
                        continue;
                    }
                    Cap::Symbols => {
                        let s = if !self.sym { "?123" } else if self.ru { "абв" } else { "abc" };
                        ui.label(k, 0.5, Font::Bold, 14.0, fg, s);
                        continue;
                    }
                };
                ui.icon(icon, k.cx(), k.cy(), 22.0, fg);
            }
        }
        if self.down == Some(Cap::Backspace) {
            if ui.now >= self.repeat_at {
                self.press(Cap::Backspace, &mut out);
                self.repeat_at = ui.now + 55;
            }
            ui.animate(self.repeat_at - ui.now);
        }
        out
    }
}

/// Characters on the main block of a PC keyboard, by Linux key code:
/// (first code, lower case, upper case).
const PC_EN: [(u16, &str, &str); 5] = [
    (2, "1234567890-=", "!@#$%^&*()_+"),
    (16, "qwertyuiop[]", "QWERTYUIOP{}"),
    (30, "asdfghjkl;'`", "ASDFGHJKL:\"~"),
    (43, "\\zxcvbnm,./", "|ZXCVBNM<>?"),
    (57, " ", " "),
];
const PC_RU: [(u16, &str, &str); 5] = [
    (2, "1234567890-=", "!\"№;%:?*()_+"),
    (16, "йцукенгшщзхъ", "ЙЦУКЕНГШЩЗХЪ"),
    (30, "фывапролджэё", "ФЫВАПРОЛДЖЭЁ"),
    (43, "\\ячсмитьбю.", "/ЯЧСМИТЬБЮ,"),
    (57, " ", " "),
];

pub fn hardware(code: u16, shift: bool, ru: bool) -> Option<char> {
    let t = if ru { &PC_RU } else { &PC_EN };
    t.iter().find_map(|&(base, lo, up)| {
        code.checked_sub(base).and_then(|i| if shift { up } else { lo }.chars().nth(i as usize))
    })
}

#[cfg(test)]
mod tests {
    use super::*;
    #[test]
    fn hardware_layouts() {
        assert_eq!(hardware(16, false, false), Some('q'));
        assert_eq!(hardware(16, true, true), Some('Й'));
        assert_eq!(hardware(44, false, false), Some('z'));
        assert_eq!(hardware(53, false, false), Some('/'));
        assert_eq!(hardware(57, false, true), Some(' '));
        assert_eq!(hardware(28, false, false), None); // Enter
    }
}
