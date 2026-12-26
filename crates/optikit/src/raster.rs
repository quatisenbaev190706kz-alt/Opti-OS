//! Software rasteriser over a borrowed XRGB8888 buffer.

use crate::geom::Rect;

pub struct Canvas<'a> {
    pub px: &'a mut [u32],
    pub w: i32,
    pub h: i32,
    pub clip: Rect,
}

/// Blends `c` (0xRRGGBB, alpha ignored) over `d` with coverage 0..=255.
#[inline(always)]
pub fn blend(d: u32, c: u32, a: u32) -> u32 {
    let a = a + (a >> 7); // 0..=256
    let ia = 256 - a;
    let rb = ((c & 0xff00ff) * a + (d & 0xff00ff) * ia) >> 8 & 0xff00ff;
    let g = ((c & 0x00ff00) * a + (d & 0x00ff00) * ia) >> 8 & 0x00ff00;
    rb | g
}

#[inline(always)]
fn mul(a: u32, b: u32) -> u32 {
    (a * b + 127) / 255
}

pub fn with_alpha(c: u32, a: f32) -> u32 {
    let base = (c >> 24) as f32;
    (c & 0xffffff) | (((base * a.clamp(0.0, 1.0)) as u32) << 24)
}

/// Mixes two opaque colours, t = 0 gives `a`.
pub fn mix(a: u32, b: u32, t: f32) -> u32 {
    0xff000000 | blend(a & 0xffffff, b, (t.clamp(0.0, 1.0) * 255.0) as u32)
}

impl<'a> Canvas<'a> {
    pub fn new(px: &'a mut [u32], w: i32, h: i32) -> Self {
        assert!(px.len() >= (w * h) as usize);
        Canvas { px, w, h, clip: Rect::new(0, 0, w, h) }
    }

    pub fn set_clip(&mut self, r: Rect) {
        self.clip = r.intersect(&Rect::new(0, 0, self.w, self.h));
    }

    #[inline(always)]
    fn row(&mut self, y: i32, x0: i32, x1: i32) -> &mut [u32] {
        let o = (y * self.w) as usize;
        &mut self.px[o + x0 as usize..o + x1 as usize]
    }

    pub fn rect(&mut self, r: Rect, c: u32) {
        let r = r.intersect(&self.clip);
        let a = c >> 24;
        if r.is_empty() || a == 0 {
            return;
        }
        for y in r.y..r.bottom() {
            let row = self.row(y, r.x, r.right());
            if a == 255 {
                row.fill(c & 0xffffff);
            } else {
                for d in row {
                    *d = blend(*d, c, a);
                }
            }
        }
    }

    /// Fills pixels of `b` whose signed distance `f(x, y)` is negative, with a
    /// one-pixel antialiased edge.
    fn sdf(&mut self, b: Rect, c: u32, f: impl Fn(f32, f32) -> f32) {
        let b = b.intersect(&self.clip);
        let a = c >> 24;
        if b.is_empty() || a == 0 {
            return;
        }
        for y in b.y..b.bottom() {
            let fy = y as f32 + 0.5;
            for (i, d) in self.row(y, b.x, b.right()).iter_mut().enumerate() {
                let cov = 0.5 - f((b.x + i as i32) as f32 + 0.5, fy);
                if cov > 0.0 {
                    *d = blend(*d, c, (cov.min(1.0) * a as f32) as u32);
                }
            }
        }
    }

    pub fn rrect(&mut self, r: Rect, rad: f32, c: u32) {
        let rad = rad.min(r.w as f32 / 2.0).min(r.h as f32 / 2.0);
        let k = rad.ceil() as i32;
        if k <= 0 {
            return self.rect(r, c);
        }
        self.rect(Rect::new(r.x, r.y + k, r.w, r.h - 2 * k), c);
        self.rect(Rect::new(r.x + k, r.y, r.w - 2 * k, k), c);
        self.rect(Rect::new(r.x + k, r.bottom() - k, r.w - 2 * k, k), c);
        let (l, t) = (r.x as f32 + rad, r.y as f32 + rad);
        let (rt, bt) = (r.right() as f32 - rad, r.bottom() as f32 - rad);
        for (bx, by, cx, cy) in [
            (r.x, r.y, l, t),
            (r.right() - k, r.y, rt, t),
            (r.x, r.bottom() - k, l, bt),
            (r.right() - k, r.bottom() - k, rt, bt),
        ] {
            self.sdf(Rect::new(bx, by, k, k), c, |x, y| {
                ((x - cx).powi(2) + (y - cy).powi(2)).sqrt() - rad
            });
        }
    }

    pub fn line(&mut self, x0: f32, y0: f32, x1: f32, y1: f32, w: f32, c: u32) {
        let b = line_bounds(x0, y0, x1, y1, w);
        self.sdf(b, c, |x, y| seg_dist(x, y, x0, y0, x1, y1) - w / 2.0);
    }

    /// Arc centred on (cx, cy); angles in radians, clockwise from 12 o'clock.
    #[allow(clippy::too_many_arguments)]
    pub fn arc(&mut self, cx: f32, cy: f32, r: f32, w: f32, a0: f32, a1: f32, c: u32) {
        let e = r + w / 2.0 + 1.0;
        let b = Rect::new(
            (cx - e).floor() as i32,
            (cy - e).floor() as i32,
            (2.0 * e).ceil() as i32 + 1,
            (2.0 * e).ceil() as i32 + 1,
        );
        self.sdf(b, c, |x, y| arc_dist(x - cx, y - cy, r, a0, a1) - w / 2.0);
    }

    /// Paints `c` through an 8-bit coverage mask.
    pub fn mask(&mut self, x: i32, y: i32, mw: i32, mh: i32, m: &[u8], c: u32) {
        let b = Rect::new(x, y, mw, mh).intersect(&self.clip);
        let a = c >> 24;
        if b.is_empty() || a == 0 {
            return;
        }
        for yy in b.y..b.bottom() {
            let o = ((yy - y) * mw + (b.x - x)) as usize;
            let src = &m[o..o + b.w as usize];
            for (d, &s) in self.row(yy, b.x, b.right()).iter_mut().zip(src) {
                if s != 0 {
                    *d = blend(*d, c, mul(s as u32, a));
                }
            }
        }
    }

    /// Copies an image 1:1; `alpha` selects per-pixel blending.
    pub fn image(&mut self, x: i32, y: i32, iw: i32, ih: i32, src: &[u32], alpha: bool) {
        let b = Rect::new(x, y, iw, ih).intersect(&self.clip);
        for yy in b.y..b.bottom() {
            let o = ((yy - y) * iw + (b.x - x)) as usize;
            let s = &src[o..o + b.w as usize];
            let d = self.row(yy, b.x, b.right());
            if alpha {
                for (d, &s) in d.iter_mut().zip(s) {
                    *d = blend(*d, s, s >> 24);
                }
            } else {
                d.copy_from_slice(s);
            }
        }
    }
}

pub fn line_bounds(x0: f32, y0: f32, x1: f32, y1: f32, w: f32) -> Rect {
    let e = w / 2.0 + 1.0;
    let l = (x0.min(x1) - e).floor() as i32;
    let t = (y0.min(y1) - e).floor() as i32;
    Rect::new(l, t, (x0.max(x1) + e).ceil() as i32 - l, (y0.max(y1) + e).ceil() as i32 - t)
}

pub fn seg_dist(x: f32, y: f32, x0: f32, y0: f32, x1: f32, y1: f32) -> f32 {
    let (dx, dy) = (x1 - x0, y1 - y0);
    let l = dx * dx + dy * dy;
    let t = if l == 0.0 { 0.0 } else { (((x - x0) * dx + (y - y0) * dy) / l).clamp(0.0, 1.0) };
    ((x - x0 - t * dx).powi(2) + (y - y0 - t * dy).powi(2)).sqrt()
}

pub fn arc_dist(x: f32, y: f32, r: f32, a0: f32, a1: f32) -> f32 {
    use std::f32::consts::TAU;
    if a1 - a0 >= TAU - 1e-3 {
        return ((x * x + y * y).sqrt() - r).abs();
    }
    let a = (x.atan2(-y) - a0).rem_euclid(TAU);
    if a <= a1 - a0 {
        ((x * x + y * y).sqrt() - r).abs()
    } else {
        let end = |t: f32| ((x - r * t.sin()).powi(2) + (y + r * t.cos()).powi(2)).sqrt();
        end(a0).min(end(a1))
    }
}

/// Signed-area accumulation rasteriser for filled outlines (glyphs).
pub struct Outline {
    w: usize,
    h: usize,
    a: Vec<f32>,
}

impl Outline {
    pub fn new(w: usize, h: usize) -> Self {
        Outline { w, h, a: vec![0.0; (w + 2) * h] }
    }

    pub fn line(&mut self, p0: (f32, f32), p1: (f32, f32)) {
        if p0.1 == p1.1 {
            return;
        }
        let (dir, p0, p1) = if p0.1 < p1.1 { (1.0, p0, p1) } else { (-1.0, p1, p0) };
        let dxdy = (p1.0 - p0.0) / (p1.1 - p0.1);
        let mut x = p0.0;
        if p0.1 < 0.0 {
            x -= p0.1 * dxdy;
        }
        let stride = self.w + 2;
        for y in p0.1.max(0.0) as usize..self.h.min(p1.1.ceil().max(0.0) as usize) {
            let row = &mut self.a[y * stride..(y + 1) * stride];
            let dy = ((y + 1) as f32).min(p1.1) - (y as f32).max(p0.1);
            let xn = x + dxdy * dy;
            let d = dy * dir;
            let lim = self.w as f32;
            let (x0, x1) = (x.min(xn).clamp(0.0, lim), x.max(xn).clamp(0.0, lim));
            let x0f = x0.floor();
            let x0i = x0f as usize;
            let x1c = x1.ceil();
            let x1i = x1c as usize;
            if x1i <= x0i + 1 {
                let xm = 0.5 * (x0 + x1) - x0f;
                row[x0i] += d - d * xm;
                row[x0i + 1] += d * xm;
            } else {
                let s = (x1 - x0).recip();
                let fx = x0 - x0f;
                let a0 = 0.5 * s * (1.0 - fx) * (1.0 - fx);
                let x1f = x1 - x1c + 1.0;
                let am = 0.5 * s * x1f * x1f;
                row[x0i] += d * a0;
                if x1i == x0i + 2 {
                    row[x0i + 1] += d * (1.0 - a0 - am);
                } else {
                    let a1 = s * (1.5 - fx);
                    row[x0i + 1] += d * (a1 - a0);
                    for v in &mut row[x0i + 2..x1i - 1] {
                        *v += d * s;
                    }
                    let a2 = a1 + (x1i - x0i - 3) as f32 * s;
                    row[x1i - 1] += d * (1.0 - a2 - am);
                }
                row[x1i] += d * am;
            }
            x = xn;
        }
    }

    pub fn coverage(&self) -> Vec<u8> {
        let mut out = Vec::with_capacity(self.w * self.h);
        for row in self.a.chunks(self.w + 2) {
            let mut acc = 0.0f32;
            for v in &row[..self.w] {
                acc += v;
                out.push((acc.abs().min(1.0) * 255.0) as u8);
            }
        }
        out
    }
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn blend_ends_are_exact() {
        assert_eq!(blend(0x123456, 0xabcdef, 255), 0xabcdef);
        assert_eq!(blend(0x123456, 0xabcdef, 0), 0x123456);
    }

    #[test]
    fn rect_respects_clip_and_edges() {
        let mut px = vec![0u32; 100];
        let mut c = Canvas::new(&mut px, 10, 10);
        c.set_clip(Rect::new(2, 2, 3, 3));
        c.rect(Rect::new(-5, -5, 100, 100), 0xffffffff);
        assert_eq!(px.iter().filter(|p| **p != 0).count(), 9);
    }

    #[test]
    fn shapes_off_screen_do_not_panic() {
        let mut px = vec![0u32; 100];
        let mut c = Canvas::new(&mut px, 10, 10);
        c.rrect(Rect::new(-4, 7, 30, 30), 6.0, 0xffff0000);
        c.line(-20.0, 3.0, 40.0, 3.0, 2.0, 0xff00ff00);
        c.arc(0.0, 0.0, 30.0, 3.0, 0.0, 2.0, 0xff0000ff);
        c.mask(-3, -3, 6, 6, &[255; 36], 0xffffffff);
        c.image(8, 8, 6, 6, &[1; 36], false);
        assert_eq!(px[0], 0xffffff);
    }

    #[test]
    fn outline_fills_a_square_exactly() {
        let mut o = Outline::new(4, 4);
        let p = [(1.0, 1.0), (3.0, 1.0), (3.0, 3.0), (1.0, 3.0)];
        for i in 0..4 {
            o.line(p[i], p[(i + 1) % 4]);
        }
        let c = o.coverage();
        assert_eq!(c.iter().filter(|v| **v == 255).count(), 4);
        assert_eq!(c.iter().filter(|v| **v == 0).count(), 12);
    }
}
