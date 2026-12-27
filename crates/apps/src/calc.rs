//! Calculator with a real expression parser: precedence, brackets, percent.

use optikit::app::{App, Ctx};
use optikit::raster::mix;
use optikit::{Font, Icon, Key, Ui, R};

#[derive(Default)]
pub struct Calc {
    expr: String,
    /// The expression was just evaluated; typing a digit starts over.
    done: bool,
    history: Vec<(String, String)>,
}

struct Parser<'a> {
    s: &'a [char],
    i: usize,
}

impl Parser<'_> {
    fn peek(&self) -> Option<char> {
        self.s.get(self.i).copied()
    }
    fn eat(&mut self, c: char) -> bool {
        let hit = self.peek() == Some(c);
        self.i += hit as usize;
        hit
    }
    fn sum(&mut self) -> Option<f64> {
        let mut v = self.product()?;
        loop {
            let sign = match self.peek() {
                Some('+') => 1.0,
                Some('−') => -1.0,
                _ => return Some(v),
            };
            self.i += 1;
            let start = self.i;
            let r = self.product()?;
            // "200 + 10%" adds ten percent of 200.
            let lone_percent = self.s[self.i - 1] == '%'
                && self.s[start..self.i - 1].iter().all(|c| c.is_ascii_digit() || *c == ',');
            v += sign * if lone_percent { v * r } else { r };
        }
    }
    fn product(&mut self) -> Option<f64> {
        let mut v = self.unary()?;
        loop {
            if self.eat('×') {
                v *= self.unary()?;
            } else if self.eat('÷') {
                v /= self.unary()?;
            } else {
                return Some(v);
            }
        }
    }
    fn unary(&mut self) -> Option<f64> {
        if self.eat('−') {
            return Some(-self.unary()?);
        }
        let mut v = if self.eat('(') {
            let v = self.sum()?;
            self.eat(')'); // a missing bracket at the end is forgiven
            v
        } else {
            let start = self.i;
            while self.peek().is_some_and(|c| c.is_ascii_digit() || c == ',') {
                self.i += 1;
            }
            let t: String = self.s[start..self.i].iter().map(|c| if *c == ',' { '.' } else { *c }).collect();
            t.parse().ok()?
        };
        while self.eat('%') {
            v /= 100.0;
        }
        Some(v)
    }
}

pub fn eval(s: &str) -> Option<f64> {
    let chars: Vec<char> = s.chars().collect();
    let mut p = Parser { s: &chars, i: 0 };
    let v = p.sum()?;
    (p.i == chars.len() && v.is_finite()).then_some(v)
}

/// Up to 12 significant digits, decimal comma, no trailing zeros.
pub fn show(v: f64) -> String {
    let v = if v == 0.0 { 0.0 } else { v };
    let mag = if v == 0.0 { 0 } else { v.abs().log10().floor() as i32 };
    let s = if !(-7..15).contains(&mag) {
        format!("{v:.6e}")
    } else {
        let d = (11 - mag).clamp(0, 15) as usize;
        let t = format!("{v:.d$}");
        if t.contains('.') { t.trim_end_matches('0').trim_end_matches('.').to_string() } else { t }
    };
    s.replace('.', ",").replace('-', "−")
}

/// Expressions use a comma inside; English shows a point.
fn point(ru: bool, s: &str) -> String {
    if ru { s.into() } else { s.replace(',', ".") }
}

impl Calc {
    fn press(&mut self, k: char) {
        let op = matches!(k, '+' | '−' | '×' | '÷');
        if std::mem::take(&mut self.done) && !op && k != '%' && k != '⌫' && k != '=' {
            self.expr.clear();
        }
        let last = self.expr.chars().last();
        match k {
            'C' => self.expr.clear(),
            '⌫' => {
                self.expr.pop();
            }
            '=' => {
                if let Some(v) = eval(&self.expr) {
                    let r = show(v);
                    if r != self.expr {
                        self.history.push((self.expr.clone(), r.clone()));
                        self.expr = r;
                    }
                    self.done = true;
                }
            }
            '(' => {
                // One key for both brackets: opens unless something is open
                // and complete.
                let open = self.expr.matches('(').count() > self.expr.matches(')').count();
                let value = last.is_some_and(|c| c.is_ascii_digit() || c == ')' || c == '%');
                match (open, value) {
                    (true, true) => self.expr.push(')'),
                    (false, true) => self.expr.push_str("×("),
                    _ => self.expr.push('('),
                }
            }
            ',' => {
                let num: String =
                    self.expr.chars().rev().take_while(|c| c.is_ascii_digit() || *c == ',').collect();
                if !num.contains(',') {
                    self.expr.push_str(if num.is_empty() { "0," } else { "," });
                }
            }
            _ if op => {
                if last.is_some_and(|c| "+−×÷".contains(c)) {
                    self.expr.pop();
                }
                if !self.expr.is_empty() || k == '−' {
                    self.expr.push(k);
                }
            }
            '%' if last.is_some_and(|c| c.is_ascii_digit() || c == ')') => self.expr.push('%'),
            c if c.is_ascii_digit() && self.expr.chars().count() < 60 => self.expr.push(c),
            _ => {}
        }
    }
}

impl App for Calc {
    fn frame(&mut self, ui: &mut Ui, _cx: &mut Ctx) {
        let (w, h) = ui.size;
        let th = ui.th;
        ui.fill(R::new(0.0, 0.0, w, h), th.bg);

        if let Some(t) = ui.input.text.clone() {
            for c in t.chars() {
                let k = match c {
                    '*' => '×',
                    '/' => '÷',
                    '-' => '−',
                    '.' => ',',
                    ')' => '(',
                    c => c,
                };
                self.press(k);
            }
        }
        match ui.input.key {
            Some(Key::Enter) => self.press('='),
            Some(Key::Backspace) => self.press('⌫'),
            _ => {}
        }

        let pad_h = (h * 0.62).min(440.0);
        let (top, pad) = R::new(0.0, 0.0, w, h).bot(pad_h);
        let e = if self.expr.is_empty() { "0" } else { &self.expr };
        let mut sz = 60.0;
        while sz > 26.0 && ui.width(Font::Light, sz, e) > w - 48.0 {
            sz -= 2.0;
        }
        let base = top.bottom() - 58.0;
        // Long input keeps its tail visible.
        let mut e: String = e.into();
        while ui.width(Font::Light, sz, &e) > w - 48.0 {
            e.remove(0);
        }
        let e = point(ui.ru, &e);
        ui.text(w - 24.0 - ui.width(Font::Light, sz, &e), base, Font::Light, sz, th.ink, &e);
        let live = eval(&self.expr).map(show).filter(|r| !self.done && *r != self.expr);
        if let Some(r) = live {
            let s = point(ui.ru, &format!("= {r}"));
            ui.text(w - 24.0 - ui.width(Font::Regular, 22.0, &s), base + 36.0, Font::Regular, 22.0, th.mark, &s);
        }
        let room = ((base - sz - 24.0) / 26.0).max(0.0) as usize;
        for (i, (a, b)) in self.history.iter().rev().take(room).enumerate() {
            let r = R::new(24.0, base - sz - 34.0 - i as f32 * 26.0, w - 48.0, 24.0);
            ui.label(r, 1.0, Font::Regular, 15.0, th.dim, &point(ui.ru, &format!("{a} = {b}")));
        }

        const KEYS: [char; 20] =
            ['C', '(', '%', '÷', '7', '8', '9', '×', '4', '5', '6', '−', '1', '2', '3', '+', '0', ',', '⌫', '='];
        let grid = pad.inset(14.0, 10.0);
        for (i, k) in KEYS.into_iter().enumerate() {
            let r = grid.cell(4, 5, i % 4, i / 4, 8.0);
            let (mut bg, fg) = match k {
                '=' => (th.accent, th.on_accent),
                '0'..='9' | ',' | '⌫' => (th.surface, th.ink),
                _ => (th.raised, if k == 'C' { th.danger } else { th.accent }),
            };
            if ui.pressed(r) {
                bg = mix(bg, fg, 0.2);
            }
            ui.card(r, 20.0, bg);
            if k == '⌫' {
                ui.icon(Icon::Backspace, r.cx(), r.cy(), 26.0, fg);
            } else {
                let s = if k == '(' { "( )".to_string() } else { point(ui.ru, &k.to_string()) };
                ui.label(r, 0.5, Font::Regular, 26.0, fg, &s);
            }
            if ui.tapped(r) {
                self.press(k);
            }
        }
    }
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn arithmetic() {
        for (e, r) in [
            ("2+2×2", "6"),
            ("(2+2)×2", "8"),
            ("0,1+0,2", "0,3"),
            ("−5+3", "−2"),
            ("10÷4", "2,5"),
            ("200+10%", "220"),
            ("200−10%", "180"),
            ("50×10%", "5"),
            ("2×(3+4", "14"),
            ("1÷3", "0,333333333333"),
            ("7−−2", "9"),
            ("100+5×10%", "100,5"),
        ] {
            assert_eq!(eval(e).map(show).as_deref(), Some(r), "{e}");
        }
        for bad in ["", "2+", "1÷0", "1,2,3", ")("] {
            assert_eq!(eval(bad), None, "{bad}");
        }
    }

    #[test]
    fn keys() {
        let mut c = Calc::default();
        "12+×3=".chars().for_each(|k| c.press(k));
        assert_eq!(c.expr, "36");
        c.press('+');
        c.press('4');
        c.press('=');
        assert_eq!(c.expr, "40");
        c.press('5');
        assert_eq!(c.expr, "5");
        "(2".chars().for_each(|k| c.press(k));
        assert_eq!(c.expr, "5×(2");
        c.press('(');
        assert_eq!(c.expr, "5×(2)");
    }
}
