//! Display list: what a frame looks like, how two frames differ, and painting
//! only the difference.

use crate::font::{self, Font};
use crate::geom::Rect;
use crate::icons::{self, Icon};
use crate::raster::{line_bounds, Canvas};
use crate::sys::Shm;
use std::rc::Rc;

pub struct Image {
    pub w: i32,
    pub h: i32,
    pub px: Vec<u32>,
    pub alpha: bool,
}

impl Image {
    fn same(&self, o: &Image) -> bool {
        self.w == o.w && self.h == o.h && self.alpha == o.alpha && self.px == o.px
    }
}

#[derive(Clone)]
pub enum Op {
    Rect { r: Rect, c: u32 },
    RRect { r: Rect, rad: f32, c: u32 },
    Text { x: i32, y: i32, w: i32, f: Font, sz: u16, c: u32, s: Rc<str> },
    Line { x0: f32, y0: f32, x1: f32, y1: f32, w: f32, c: u32 },
    Arc { cx: f32, cy: f32, r: f32, w: f32, a0: f32, a1: f32, c: u32 },
    Icon { icon: Icon, x: i32, y: i32, sz: u16, c: u32 },
    Image { img: Rc<Image>, x: i32, y: i32 },
    /// A shape given by its 8-bit coverage.
    Mask { r: Rect, cov: Rc<[u8]>, c: u32 },
    /// A client's window. Its content changes are reported separately, so two
    /// commands are equal when they show the same window at the same place.
    Surface { shm: Rc<Shm>, x: i32, y: i32 },
}

impl PartialEq for Op {
    fn eq(&self, o: &Op) -> bool {
        use Op::*;
        match (self, o) {
            (Rect { r: a, c: b }, Rect { r: x, c: y }) => a == x && b == y,
            (RRect { r: a, rad: b, c }, RRect { r: x, rad: y, c: z }) => a == x && b == y && c == z,
            (Text { x, y, w, f, sz, c, s }, Text { x: x2, y: y2, w: w2, f: f2, sz: sz2, c: c2, s: s2 }) => {
                (x, y, w, f, sz, c) == (x2, y2, w2, f2, sz2, c2) && s == s2
            }
            (Line { x0, y0, x1, y1, w, c }, Line { x0: a, y0: b, x1: d, y1: e, w: g, c: h }) => {
                (x0, y0, x1, y1, w, c) == (a, b, d, e, g, h)
            }
            (
                Arc { cx, cy, r, w, a0, a1, c },
                Arc { cx: a, cy: b, r: d, w: e, a0: g, a1: h, c: i },
            ) => (cx, cy, r, w, a0, a1, c) == (a, b, d, e, g, h, i),
            (Icon { icon, x, y, sz, c }, Icon { icon: a, x: b, y: d, sz: e, c: g }) => {
                (icon, x, y, sz, c) == (a, b, d, e, g)
            }
            (Mask { r, cov, c }, Mask { r: a, cov: b, c: d }) => r == a && c == d && cov == b,
            (Image { img, x, y }, Image { img: a, x: b, y: d }) => x == b && y == d && (Rc::ptr_eq(img, a) || img.same(a)),
            (Surface { shm, x, y }, Surface { shm: a, x: b, y: d }) => Rc::ptr_eq(shm, a) && x == b && y == d,
            _ => false,
        }
    }
}

#[derive(Clone, PartialEq)]
pub struct Cmd {
    pub clip: Rect,
    pub op: Op,
}

impl Cmd {
    pub fn bounds(&self) -> Rect {
        let b = match &self.op {
            Op::Rect { r, .. } | Op::RRect { r, .. } => *r,
            Op::Text { x, y, w, sz, .. } => {
                let s = *sz as i32;
                Rect::new(x - s / 4 - 1, y - s - s / 4, w + s / 2 + 2, s * 7 / 4)
            }
            Op::Line { x0, y0, x1, y1, w, .. } => line_bounds(*x0, *y0, *x1, *y1, *w),
            Op::Arc { cx, cy, r, w, .. } => line_bounds(*cx, *cy, *cx, *cy, 2.0 * r + w),
            Op::Icon { x, y, sz, .. } => Rect::new(*x, *y, *sz as i32, *sz as i32),
            Op::Mask { r, .. } => *r,
            Op::Image { img, x, y } => Rect::new(*x, *y, img.w, img.h),
            Op::Surface { shm, x, y } => Rect::new(*x, *y, shm.w, shm.h),
        };
        b.intersect(&self.clip)
    }

    fn opaque_over(&self, r: &Rect) -> bool {
        let solid = match &self.op {
            Op::Rect { c, .. } => c >> 24 == 255,
            Op::Image { img, .. } => !img.alpha,
            Op::Surface { .. } => true,
            _ => false,
        };
        solid && self.bounds().covers(r)
    }

    pub fn draw(&self, c: &mut Canvas, r: &Rect) {
        c.set_clip(self.clip.intersect(r));
        match &self.op {
            Op::Rect { r, c: col } => c.rect(*r, *col),
            Op::RRect { r, rad, c: col } => c.rrect(*r, *rad, *col),
            Op::Text { x, y, f, sz, c: col, s, .. } => {
                let mut pen = *x as f32;
                for ch in s.chars() {
                    let g = font::glyph(*f, *sz, ch);
                    c.mask(pen.round() as i32 + g.left, y - g.top, g.w, g.h, &g.cov, *col);
                    pen += g.adv;
                }
            }
            Op::Line { x0, y0, x1, y1, w, c: col } => c.line(*x0, *y0, *x1, *y1, *w, *col),
            Op::Arc { cx, cy, r, w, a0, a1, c: col } => c.arc(*cx, *cy, *r, *w, *a0, *a1, *col),
            Op::Mask { r, cov, c: col } => c.mask(r.x, r.y, r.w, r.h, cov, *col),
            Op::Icon { icon, x, y, sz, c: col } => {
                c.mask(*x, *y, *sz as i32, *sz as i32, &icons::mask(*icon, *sz), *col)
            }
            Op::Image { img, x, y } => c.image(*x, *y, img.w, img.h, &img.px, img.alpha),
            Op::Surface { shm, x, y } => c.image(*x, *y, shm.w, shm.h, shm.pixels(), false),
        }
    }
}

impl Op {
    /// The same thing somewhere else.
    pub fn moved(mut self, dx: i32, dy: i32) -> Op {
        let (fx, fy) = (dx as f32, dy as f32);
        match &mut self {
            Op::Rect { r, .. } | Op::RRect { r, .. } | Op::Mask { r, .. } => (r.x, r.y) = (r.x + dx, r.y + dy),
            Op::Text { x, y, .. } | Op::Icon { x, y, .. } | Op::Image { x, y, .. } | Op::Surface { x, y, .. } => (*x, *y) = (*x + dx, *y + dy),
            Op::Line { x0, y0, x1, y1, .. } => (*x0, *y0, *x1, *y1) = (*x0 + fx, *y0 + fy, *x1 + fx, *y1 + fy),
            Op::Arc { cx, cy, .. } => (*cx, *cy) = (*cx + fx, *cy + fy),
        }
        self
    }

    /// Takes the colour of a shape, leaving it white; None for pictures.
    pub fn bleach(&mut self) -> Option<u32> {
        match self {
            Op::Rect { c, .. } | Op::RRect { c, .. } | Op::Text { c, .. } | Op::Line { c, .. } | Op::Arc { c, .. } | Op::Icon { c, .. } | Op::Mask { c, .. } => {
                Some(std::mem::replace(c, u32::MAX))
            }
            Op::Image { .. } | Op::Surface { .. } => None,
        }
    }
}

/// A few disjoint dirty rectangles.
#[derive(Default, Clone, Debug)]
pub struct Damage(pub Vec<Rect>);

const MAX_RECTS: usize = 8;

impl Damage {
    pub fn add(&mut self, r: Rect) {
        if r.is_empty() {
            return;
        }
        let mut r = r;
        // Merge with anything it overlaps, until it stands alone.
        while let Some(i) = self.0.iter().position(|o| !o.intersect(&r).is_empty()) {
            r = r.union(&self.0.swap_remove(i));
        }
        self.0.push(r);
        while self.0.len() > MAX_RECTS {
            // Join the pair that wastes the least area.
            let mut best = (i64::MAX, 0, 1);
            for i in 0..self.0.len() {
                for j in i + 1..self.0.len() {
                    let (a, b) = (self.0[i], self.0[j]);
                    let waste = a.union(&b).area() - a.area() - b.area();
                    if waste < best.0 {
                        best = (waste, i, j);
                    }
                }
            }
            let b = self.0.swap_remove(best.2);
            let a = self.0.swap_remove(best.1);
            self.add(a.union(&b));
        }
    }
    pub fn is_empty(&self) -> bool {
        self.0.is_empty()
    }
}

/// Rectangles that must be repainted to turn frame `old` into frame `new`.
pub fn diff(old: &[Cmd], new: &[Cmd]) -> Damage {
    let mut d = Damage::default();
    let pre = old.iter().zip(new).take_while(|(a, b)| a == b).count();
    let (old, new) = (&old[pre..], &new[pre..]);
    let suf = old.iter().rev().zip(new.iter().rev()).take_while(|(a, b)| a == b).count();
    let (old, new) = (&old[..old.len() - suf], &new[..new.len() - suf]);
    if old.len() == new.len() {
        for (a, b) in old.iter().zip(new) {
            if a != b {
                d.add(a.bounds());
                d.add(b.bounds());
            }
        }
    } else {
        old.iter().chain(new).for_each(|c| d.add(c.bounds()));
    }
    d
}

/// Repaints `damage` of the frame described by `cmds`.
pub fn paint(c: &mut Canvas, cmds: &[Cmd], damage: &Damage) {
    for r in &damage.0 {
        // Nothing below the topmost opaque cover is visible: start there.
        let from = cmds.iter().rposition(|k| k.opaque_over(r)).unwrap_or(0);
        for k in &cmds[from..] {
            if !k.bounds().intersect(r).is_empty() {
                k.draw(c, r);
            }
        }
    }
}

#[cfg(test)]
mod tests {
    use super::*;

    fn boxed(x: i32, c: u32) -> Cmd {
        Cmd { clip: Rect::new(0, 0, 100, 100), op: Op::Rect { r: Rect::new(x, 10, 10, 10), c } }
    }

    #[test]
    fn identical_frames_cost_nothing() {
        let a = vec![boxed(0, 0xff112233), boxed(30, 0xff445566)];
        assert!(diff(&a, &a.clone()).is_empty());
    }

    #[test]
    fn only_the_changed_box_is_damaged() {
        let a = vec![boxed(0, 0xff000001), boxed(30, 0xff000002), boxed(60, 0xff000003)];
        let mut b = a.clone();
        b[1] = boxed(30, 0xffffffff);
        assert_eq!(diff(&a, &b).0, vec![Rect::new(30, 10, 10, 10)]);
    }

    #[test]
    fn inserted_command_damages_only_itself() {
        let a = vec![boxed(0, 0xff000001), boxed(60, 0xff000003)];
        let b = vec![boxed(0, 0xff000001), boxed(30, 0xff000002), boxed(60, 0xff000003)];
        assert_eq!(diff(&a, &b).0, vec![Rect::new(30, 10, 10, 10)]);
    }

    #[test]
    fn partial_repaint_equals_full_repaint() {
        // Pseudo-random scenes: repainting the damage must give the same
        // pixels as painting the new frame from scratch.
        let mut seed = 7u32;
        let mut rnd = |n: i32| {
            seed = seed.wrapping_mul(1664525).wrapping_add(1013904223);
            (seed >> 8) as i32 % n
        };
        let full = Rect::new(0, 0, 100, 100);
        let mut scene = |n: usize| -> Vec<Cmd> {
            let mut v = vec![Cmd { clip: full, op: Op::Rect { r: full, c: 0xff203040 } }];
            for _ in 0..n {
                let r = Rect::new(rnd(110) - 10, rnd(110) - 10, rnd(50) + 1, rnd(50) + 1);
                let c = ((rnd(256) as u32) << 24) | rnd(0xffffff) as u32;
                let op = match rnd(3) {
                    0 => Op::Rect { r, c },
                    1 => Op::RRect { r, rad: rnd(12) as f32, c },
                    _ => Op::Line { x0: r.x as f32, y0: r.y as f32, x1: r.w as f32, y1: r.h as f32, w: 3.0, c },
                };
                v.push(Cmd { clip: full, op });
            }
            v
        };
        for _ in 0..200 {
            let a = scene(6);
            let mut b = a.clone();
            let extra = scene(2);
            b[3] = extra[1].clone();
            b.insert(5, extra[2].clone());
            let all = Damage(vec![full]);
            let (mut p, mut q) = (vec![0u32; 10000], vec![0u32; 10000]);
            paint(&mut Canvas::new(&mut p, 100, 100), &a, &all);
            paint(&mut Canvas::new(&mut p, 100, 100), &b, &diff(&a, &b));
            paint(&mut Canvas::new(&mut q, 100, 100), &b, &all);
            assert!(p == q);
        }
    }
}
