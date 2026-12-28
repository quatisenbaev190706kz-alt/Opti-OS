//! Text: font files are mmapped (one copy in RAM for all processes) and glyphs
//! are rasterised on first use.

use crate::raster::Outline;
use std::cell::RefCell;
use std::collections::HashMap;
use std::rc::Rc;
use ttf_parser::{Face, OutlineBuilder};

#[derive(Clone, Copy, PartialEq, Eq, Hash, Debug)]
pub enum Font {
    Light,
    Regular,
    Bold,
    Mono,
}

const FILES: [&str; 4] = [
    "IBMPlexSans-Light.ttf",
    "IBMPlexSans-Regular.ttf",
    "IBMPlexSans-SemiBold.ttf",
    "IBMPlexMono-Regular.ttf",
];

pub struct Glyph {
    pub w: i32,
    pub h: i32,
    pub left: i32,
    pub top: i32,
    pub adv: f32,
    pub cov: Vec<u8>,
}

struct Fonts {
    faces: [Option<Face<'static>>; 4],
    glyphs: HashMap<(Font, u16, char), Rc<Glyph>>,
}

thread_local! {
    static FONTS: RefCell<Fonts> = RefCell::new(Fonts { faces: [None, None, None, None], glyphs: HashMap::new() });
}

fn dir() -> String {
    std::env::var("OPTI_FONTS").unwrap_or_else(|_| "/system/fonts".into())
}

struct Pen<'a> {
    o: &'a mut Outline,
    /// x' = m0 x + m2 y + m4, y' = m1 x + m3 y + m5
    m: [f32; 6],
    start: (f32, f32),
    cur: (f32, f32),
}

impl Pen<'_> {
    fn map(&self, x: f32, y: f32) -> (f32, f32) {
        let m = &self.m;
        (x * m[0] + y * m[2] + m[4], x * m[1] + y * m[3] + m[5])
    }
    fn to(&mut self, p: (f32, f32)) {
        self.o.line(self.cur, p);
        self.cur = p;
    }
}

impl OutlineBuilder for Pen<'_> {
    fn move_to(&mut self, x: f32, y: f32) {
        self.cur = self.map(x, y);
        self.start = self.cur;
    }
    fn line_to(&mut self, x: f32, y: f32) {
        let p = self.map(x, y);
        self.to(p);
    }
    fn quad_to(&mut self, x1: f32, y1: f32, x: f32, y: f32) {
        let (a, b, c) = (self.cur, self.map(x1, y1), self.map(x, y));
        let bend = (a.0 - 2.0 * b.0 + c.0).abs() + (a.1 - 2.0 * b.1 + c.1).abs();
        let n = (1.0 + (bend * 2.0).sqrt()).min(16.0) as i32;
        for i in 1..=n {
            let t = i as f32 / n as f32;
            let u = 1.0 - t;
            let f = |a: f32, b: f32, c: f32| u * u * a + 2.0 * u * t * b + t * t * c;
            self.to((f(a.0, b.0, c.0), f(a.1, b.1, c.1)));
        }
    }
    fn curve_to(&mut self, x1: f32, y1: f32, x2: f32, y2: f32, x: f32, y: f32) {
        let (a, b, c, d) = (self.cur, self.map(x1, y1), self.map(x2, y2), self.map(x, y));
        for i in 1..=8 {
            let t = i as f32 / 8.0;
            let u = 1.0 - t;
            let f = |a: f32, b: f32, c: f32, d: f32| {
                u * u * u * a + 3.0 * u * u * t * b + 3.0 * u * t * t * c + t * t * t * d
            };
            self.to((f(a.0, b.0, c.0, d.0), f(a.1, b.1, c.1, d.1)));
        }
    }
    fn close(&mut self) {
        let s = self.start;
        self.to(s);
    }
}

impl Fonts {
    fn face(&mut self, f: Font) -> &Face<'static> {
        self.faces[f as usize].get_or_insert_with(|| {
            let path = format!("{}/{}", dir(), FILES[f as usize]);
            let data = crate::sys::map_file(&path).unwrap_or_else(|e| panic!("font {path}: {e}"));
            Face::parse(data, 0).expect("bad font file")
        })
    }

    fn glyph(&mut self, f: Font, sz: u16, ch: char) -> Rc<Glyph> {
        if let Some(g) = self.glyphs.get(&(f, sz, ch)) {
            return g.clone();
        }
        let face = self.face(f);
        let s = sz as f32 / face.units_per_em() as f32;
        let id = face.glyph_index(ch).unwrap_or_default();
        let adv = face.glyph_hor_advance(id).unwrap_or(0) as f32 * s;
        let mut g = Glyph { w: 0, h: 0, left: 0, top: 0, adv, cov: Vec::new() };
        if let Some(b) = face.glyph_bounding_box(id) {
            g.left = (b.x_min as f32 * s).floor() as i32 - 1;
            g.top = (b.y_max as f32 * s).ceil() as i32 + 1;
            g.w = (b.x_max as f32 * s).ceil() as i32 + 1 - g.left;
            g.h = g.top - (b.y_min as f32 * s).floor() as i32 + 1;
            let mut o = Outline::new(g.w as usize, g.h as usize);
            let mut pen = Pen {
                o: &mut o,
                m: [s, 0.0, 0.0, -s, -g.left as f32, g.top as f32],
                start: (0.0, 0.0),
                cur: (0.0, 0.0),
            };
            face.outline_glyph(id, &mut pen);
            g.cov = o.coverage();
        }
        if self.glyphs.len() > 3000 {
            self.glyphs.clear();
        }
        let g = Rc::new(g);
        self.glyphs.insert((f, sz, ch), g.clone());
        g
    }
}

pub fn glyph(f: Font, sz: u16, ch: char) -> Rc<Glyph> {
    FONTS.with(|t| t.borrow_mut().glyph(f, sz, ch))
}

/// Width of `s` in pixels at pixel size `sz`.
pub fn width(f: Font, sz: u16, s: &str) -> f32 {
    FONTS.with(|t| {
        let mut t = t.borrow_mut();
        s.chars().map(|c| t.glyph(f, sz, c).adv).sum()
    })
}

/// Adds a text to an outline. `m` takes it there from a space where it stands
/// on y = 0 from x = 0 on, with y growing downwards.
pub fn outline(o: &mut Outline, f: Font, sz: f32, s: &str, m: [f32; 6]) {
    FONTS.with(|t| {
        let mut t = t.borrow_mut();
        let face = t.face(f);
        let k = sz / face.units_per_em() as f32;
        let mut x = 0.0;
        for ch in s.chars() {
            let id = face.glyph_index(ch).unwrap_or_default();
            let m = [m[0] * k, m[1] * k, -m[2] * k, -m[3] * k, m[4] + m[0] * x, m[5] + m[1] * x];
            face.outline_glyph(id, &mut Pen { o, m, start: (0.0, 0.0), cur: (0.0, 0.0) });
            x += face.glyph_hor_advance(id).unwrap_or(0) as f32 * k;
        }
    })
}

/// Drops cached glyphs; called when an app goes to the background.
pub fn trim() {
    FONTS.with(|t| {
        let mut t = t.borrow_mut();
        t.glyphs.clear();
        t.glyphs.shrink_to_fit();
    });
}

/// Breaks text into lines no wider than `max` pixels. Returns byte ranges;
/// trailing spaces stay on the line they end.
pub fn wrap(f: Font, sz: u16, s: &str, max: f32) -> Vec<(usize, usize)> {
    let mut out = Vec::new();
    let (mut start, mut w) = (0, 0.0);
    let mut brk: Option<(usize, f32)> = None; // position after the last space, width up to it
    for (i, c) in s.char_indices() {
        if c == '\n' {
            out.push((start, i));
            start = i + 1;
            w = 0.0;
            brk = None;
            continue;
        }
        let a = glyph(f, sz, c).adv;
        if w + a > max && i > start && c != ' ' {
            match brk.take() {
                Some((b, bw)) if b > start => {
                    out.push((start, b));
                    start = b;
                    w -= bw;
                }
                _ => {
                    out.push((start, i));
                    start = i;
                    w = 0.0;
                }
            }
        }
        w += a;
        if c == ' ' {
            brk = Some((i + 1, w));
        }
    }
    out.push((start, s.len()));
    out
}

#[cfg(test)]
mod tests {
    use super::*;
    fn setup() {
        std::env::set_var("OPTI_FONTS", concat!(env!("CARGO_MANIFEST_DIR"), "/../../assets/fonts"));
    }
    #[test]
    fn cyrillic_and_latin_have_ink() {
        setup();
        for c in ['A', 'ж', 'Ы', '9'] {
            let g = glyph(Font::Regular, 32, c);
            assert!(g.cov.iter().any(|v| *v > 200), "{c} is blank");
        }
    }
    #[test]
    fn wrap_covers_text_and_fits() {
        setup();
        let s = "Быстрая система без лишних деталей\nвторая строка оченьдлинноесловобезпробелов";
        let lines = wrap(Font::Regular, 28, s, 200.0);
        for &(a, b) in &lines {
            assert!(width(Font::Regular, 28, s[a..b].trim_end()) <= 200.0, "{}", &s[a..b]);
        }
        let joined: String = lines.iter().map(|&(a, b)| &s[a..b]).collect();
        assert_eq!(joined, s.replace('\n', ""));
    }
}
