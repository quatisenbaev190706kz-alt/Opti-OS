//! Pictures: decoding and encoding files, the pixels behind
//! android.graphics.Bitmap, and everything about drawing that the display
//! list has no command for: gradients, patterns, blend modes, colour
//! filters, blur, clipping to a path, layers, drawing into a bitmap.
//!
//! Colours are ARGB with the colour not multiplied by alpha.

use crate::native::{NativeFn, STYLES};
use crate::vm::{Body, Ref, Vm, R};
use optikit::geom::Rect;
use optikit::raster::{Canvas, Outline};
use optikit::scene::{Cmd, Image, Op};
use std::collections::HashMap;
use std::rc::Rc;

/// No picture may take more than this many pixels.
const MAX: u64 = 1 << 26;

pub struct Bitmap {
    pub w: i32,
    pub h: i32,
    pub px: Vec<u32>,
    /// changes with every change of the pixels
    version: u32,
}

/// Where drawing goes: nothing here means the screen.
struct Layer {
    r: Rect,
    px: Vec<u32>,
    target: Ref,
}

#[derive(Clone)]
enum Source {
    Color,
    /// 0 along x, 1 from the middle, 2 around it; colours at positions
    Gradient(u8, Rc<[(f32, u32)]>, i32),
    Bitmap(Ref, i32, i32),
}

#[derive(Clone)]
struct Shade {
    source: Source,
    /// from the screen to the source
    m: [f32; 6],
    mode: i32,
    filter: Filter,
    blur: f32,
}

#[derive(Clone)]
enum Filter {
    None,
    Blend(i32, u32),
    Matrix(Rc<[f32]>),
}

#[derive(Default)]
pub struct Images {
    pub bitmaps: HashMap<Ref, Bitmap>,
    versions: u32,
    /// The bitmap being drawn into, 0 for the screen or a layer.
    target: Ref,
    layers: Vec<Layer>,
    shade: Option<Shade>,
    /// What a path leaves visible.
    mask: Option<(Rect, Rc<[u8]>)>,
    /// Pictures of the last frames as they were on the screen.
    cache: HashMap<Vec<u32>, (Rc<Image>, bool)>,
}

impl Images {
    /// Before a frame: forgets what the last one did not show.
    pub fn frame(&mut self) {
        self.cache.retain(|_, v| std::mem::replace(&mut v.1, false));
        (self.target, self.shade, self.mask) = (0, None, None);
        self.layers.clear();
    }

    /// Whether a command can go straight to the screen.
    pub fn plain(&self) -> bool {
        self.target == 0 && self.shade.is_none() && self.mask.is_none() && self.layer().is_none()
    }

    /// The layer that is open where drawing goes.
    fn layer(&self) -> Option<usize> {
        self.layers.iter().rposition(|l| l.target == self.target)
    }

    fn put(&mut self, r: Ref, w: i32, h: i32, px: Vec<u32>) {
        self.versions += 1;
        self.bitmaps.insert(r, Bitmap { w, h, px, version: self.versions });
    }
}

// --- colours ---

fn mul(a: u32, b: u32) -> u32 {
    (a * b + 127) / 255
}

fn split(c: u32) -> [f32; 4] {
    [(c >> 24) as f32 / 255.0, (c >> 16 & 255) as f32 / 255.0, (c >> 8 & 255) as f32 / 255.0, (c & 255) as f32 / 255.0]
}

fn join(v: [f32; 4]) -> u32 {
    v.iter().fold(0, |a, v| a << 8 | (v.clamp(0.0, 1.0) * 255.0 + 0.5) as u32)
}

fn over(d: u32, s: u32) -> u32 {
    let (sa, da) = (s >> 24, d >> 24);
    if sa == 255 || da == 0 {
        return s;
    }
    if sa == 0 {
        return d;
    }
    let below = mul(da, 255 - sa);
    let a = sa + below;
    let ch = |i: u32| ((s >> i & 255) * sa + (d >> i & 255) * below + a / 2) / a;
    a << 24 | ch(16) << 16 | ch(8) << 8 | ch(0)
}

/// One of android.graphics.PorterDuff.Mode, by its number there.
fn blend(mode: i32, d: u32, s: u32) -> u32 {
    if mode == 3 {
        return over(d, s);
    }
    let (sc, dc) = (split(s), split(d));
    let (sa, da) = (sc[0], dc[0]);
    // Factors of the source and of what is below, for the simple ones.
    let (fs, fd) = match mode {
        0 => (0.0, 0.0),
        1 => (1.0, 0.0),
        2 => (0.0, 1.0),
        4 => (1.0 - da, 1.0),
        5 => (da, 0.0),
        6 => (0.0, sa),
        7 => (1.0 - da, 0.0),
        8 => (0.0, 1.0 - sa),
        9 => (da, 1.0 - sa),
        10 => (1.0 - da, sa),
        11 => (1.0 - da, 1.0 - sa),
        12 => (1.0, 1.0),
        _ => {
            let a = sa + da - sa * da;
            let mut out = [if mode == 13 { sa * da } else { a }; 4];
            for i in 1..4 {
                let (s, d) = (sc[i] * sa, dc[i] * da);
                let v = match mode {
                    13 => s * d,
                    14 => s + d - s * d,
                    15 if 2.0 * d <= da => 2.0 * s * d + s * (1.0 - da) + d * (1.0 - sa),
                    15 => sa * da - 2.0 * (da - d) * (sa - s) + s * (1.0 - da) + d * (1.0 - sa),
                    16 => s * (1.0 - da) + d * (1.0 - sa) + (s * da).min(d * sa),
                    _ => s * (1.0 - da) + d * (1.0 - sa) + (s * da).max(d * sa),
                };
                out[i] = if out[0] > 0.0 { v / out[0] } else { 0.0 };
            }
            return join(out);
        }
    };
    let a = (sa * fs + da * fd).min(1.0);
    let mut out = [a; 4];
    for i in 1..4 {
        out[i] = if a > 0.0 { (sc[i] * sa * fs + dc[i] * da * fd) / a } else { 0.0 };
    }
    join(out)
}

fn filter(f: &Filter, c: u32) -> u32 {
    match f {
        Filter::None => c,
        Filter::Blend(m, k) => blend(*m, c, *k),
        Filter::Matrix(m) => {
            let v = split(c);
            let rgba = [v[1], v[2], v[3], v[0], 1.0 / 255.0];
            let row = |r: usize| (0..5).map(|i| m[r * 5 + i] * rgba[i]).sum::<f32>();
            join([row(3), row(0), row(1), row(2)])
        }
    }
}

fn faded(c: u32, by: u32) -> u32 {
    c & 0xffffff | mul(c >> 24, by) << 24
}

// --- sampling ---

fn tile(v: i32, n: i32, how: i32) -> i32 {
    match how {
        1 => v.rem_euclid(n),
        2 => {
            let m = v.rem_euclid(2 * n);
            if m < n { m } else { 2 * n - 1 - m }
        }
        _ => v.clamp(0, n - 1),
    }
}

fn mix4(c: [u32; 4], fx: u32, fy: u32) -> u32 {
    if c[0] == c[1] && c[0] == c[2] && c[0] == c[3] {
        return c[0];
    }
    // Colours count by how solid they are.
    let w = [(256 - fx) * (256 - fy), fx * (256 - fy), (256 - fx) * fy, fx * fy];
    let mut v = [0u64; 4];
    for (c, w) in c.iter().zip(w) {
        let a = (c >> 24) as u64 * w as u64;
        v[0] += a;
        for i in 1..4 {
            v[i] += (c >> (24 - 8 * i) & 255) as u64 * a;
        }
    }
    if v[0] == 0 {
        return 0;
    }
    let ch = |i: usize| ((v[i] + v[0] / 2) / v[0]) as u32;
    ((v[0] + 32768) >> 16) as u32 * (1 << 24) | ch(1) << 16 | ch(2) << 8 | ch(3)
}

fn sample(b: &Bitmap, x: f32, y: f32, tx: i32, ty: i32) -> u32 {
    let (x, y) = (x - 0.5, y - 0.5);
    let (ix, iy) = (x.floor(), y.floor());
    let (fx, fy) = (((x - ix) * 256.0) as u32, ((y - iy) * 256.0) as u32);
    let at = |dx: i32, dy: i32| b.px[(tile(iy as i32 + dy, b.h, ty) * b.w + tile(ix as i32 + dx, b.w, tx)) as usize];
    if fx == 0 && fy == 0 { at(0, 0) } else { mix4([at(0, 0), at(1, 0), at(0, 1), at(1, 1)], fx, fy) }
}

fn gradient(stops: &[(f32, u32)], t: f32) -> u32 {
    let i = stops.partition_point(|s| s.0 <= t);
    if i == 0 {
        return stops[0].1;
    }
    if i == stops.len() {
        return stops[i - 1].1;
    }
    let ((a, c), (b, d)) = (stops[i - 1], stops[i]);
    let f = (((t - a) / (b - a)) * 256.0) as u32;
    let ch = |i: u32| ((c >> i & 255) * (256 - f) + (d >> i & 255) * f) >> 8;
    ch(24) << 24 | ch(16) << 16 | ch(8) << 8 | ch(0)
}

/// Copies a part of a bitmap to another size: averages when it shrinks.
fn scale(b: &Bitmap, src: [f32; 4], w: i32, h: i32) -> Vec<u32> {
    let (sx, sy) = ((src[2] - src[0]) / w as f32, (src[3] - src[1]) / h as f32);
    let mut out = Vec::with_capacity((w * h) as usize);
    let one = (sx - 1.0).abs() < 1e-3 && (sy - 1.0).abs() < 1e-3 && src[0].fract() == 0.0 && src[1].fract() == 0.0;
    if one && src[0] >= 0.0 && src[1] >= 0.0 && src[0] as i32 + w <= b.w && src[1] as i32 + h <= b.h {
        for y in 0..h {
            let o = ((src[1] as i32 + y) * b.w + src[0] as i32) as usize;
            out.extend_from_slice(&b.px[o..o + w as usize]);
        }
        return out;
    }
    if sx <= 1.5 && sy <= 1.5 {
        for y in 0..h {
            for x in 0..w {
                out.push(sample(b, src[0] + (x as f32 + 0.5) * sx, src[1] + (y as f32 + 0.5) * sy, 0, 0));
            }
        }
        return out;
    }
    for y in 0..h {
        let y0 = ((src[1] + y as f32 * sy) as i32).clamp(0, b.h - 1);
        let y1 = ((src[1] + (y + 1) as f32 * sy).ceil() as i32).clamp(y0 + 1, b.h);
        for x in 0..w {
            let x0 = ((src[0] + x as f32 * sx) as i32).clamp(0, b.w - 1);
            let x1 = ((src[0] + (x + 1) as f32 * sx).ceil() as i32).clamp(x0 + 1, b.w);
            let mut v = [0u64; 4];
            for yy in y0..y1 {
                for c in &b.px[(yy * b.w + x0) as usize..(yy * b.w + x1) as usize] {
                    let a = (c >> 24) as u64;
                    v[0] += a;
                    v[1] += (c >> 16 & 255) as u64 * a;
                    v[2] += (c >> 8 & 255) as u64 * a;
                    v[3] += (c & 255) as u64 * a;
                }
            }
            let n = ((y1 - y0) * (x1 - x0)) as u64;
            out.push(match v[0] {
                0 => 0,
                a => ((a / n) << 24 | (v[1] / a) << 16 | (v[2] / a) << 8 | v[3] / a) as u32,
            });
        }
    }
    out
}

// --- drawing ---

/// What a shape covers of `r`.
fn coverage(op: &Op, r: Rect) -> Vec<u8> {
    let mut px = vec![0u32; (r.w * r.h) as usize];
    let all = Rect::new(0, 0, r.w, r.h);
    Cmd { clip: all, op: op.clone().moved(-r.x, -r.y) }.draw(&mut Canvas::new(&mut px, r.w, r.h), &all);
    px.iter().map(|p| *p as u8).collect()
}

/// Three passes of a sliding average look like the real thing.
fn blur(cov: &mut [u8], w: usize, h: usize, radius: f32) {
    let k = (radius * 0.75).round().max(1.0) as usize;
    let mut line = Vec::new();
    let mut run = |cov: &mut [u8], at: usize, step: usize, n: usize| {
        line.clear();
        line.extend((0..n).map(|i| cov[at + i * step] as u32));
        let mut sum: u32 = line[..k.min(n)].iter().sum();
        for i in 0..n {
            sum += line.get(i + k).copied().unwrap_or(0);
            cov[at + i * step] = (sum / (2 * k as u32 + 1)) as u8;
            if i >= k {
                sum -= line[i - k];
            }
        }
    };
    for _ in 0..3 {
        (0..h).for_each(|y| run(cov, y * w, 1, w));
        (0..w).for_each(|x| run(cov, x, w, h));
    }
}

fn hide(cov: &mut [u8], r: Rect, m: &(Rect, Rc<[u8]>)) {
    for y in 0..r.h {
        for x in 0..r.w {
            let (mx, my) = (x + r.x - m.0.x, y + r.y - m.0.y);
            let inside = mx >= 0 && my >= 0 && mx < m.0.w && my < m.0.h;
            let c = &mut cov[(y * r.w + x) as usize];
            *c = if inside { mul(*c as u32, m.1[(my * m.0.w + mx) as usize] as u32) as u8 } else { 0 };
        }
    }
}

/// Puts colours through a mask onto wherever drawing goes.
fn compose(vm: &mut Vm, r: Rect, mut colors: Vec<u32>, mut cov: Option<Vec<u8>>, mode: i32) {
    let im = &mut vm.host.images;
    if let Some(m) = &im.mask {
        hide(cov.get_or_insert_with(|| vec![255; colors.len()]), r, m);
    }
    let onto = |d: &mut [u32], w: i32, at: Rect| {
        for y in 0..r.h {
            let o = ((r.y - at.y + y) * w + r.x - at.x) as usize;
            for x in 0..r.w as usize {
                let i = (y * r.w) as usize + x;
                let (d, s, c) = (&mut d[o + x], colors[i], cov.as_ref().map_or(255, |c| c[i] as u32));
                match c {
                    0 => {}
                    255 => *d = blend(mode, *d, s),
                    // Only over needs no mixing with what was there.
                    _ if mode == 3 => *d = over(*d, faded(s, c)),
                    _ => *d = mix4([*d, blend(mode, *d, s), 0, 0], c * 256 / 255, 0),
                }
            }
        }
    };
    if let Some(l) = im.layer() {
        let l = &mut im.layers[l];
        onto(&mut l.px, l.r.w, l.r);
    } else if im.target != 0 {
        im.versions += 1;
        let Some(b) = im.bitmaps.get_mut(&im.target) else { return };
        b.version = im.versions;
        onto(&mut b.px, b.w, Rect::new(0, 0, b.w, b.h));
    } else {
        if let Some(c) = &cov {
            colors.iter_mut().zip(c).for_each(|(p, c)| *p = faded(*p, *c as u32));
        }
        show(vm, r, colors);
    }
}

fn show(vm: &mut Vm, r: Rect, px: Vec<u32>) {
    let alpha = px.iter().any(|p| p >> 24 != 255);
    let img = Rc::new(Image { w: r.w, h: r.h, px, alpha });
    vm.host.cmds.push(Cmd { clip: vm.host.clip, op: Op::Image { img, x: r.x, y: r.y } });
}

/// What is left of `r` where drawing goes.
fn visible(vm: &Vm, r: Rect) -> Rect {
    let im = &vm.host.images;
    let r = r.intersect(&vm.host.clip);
    match (im.layer(), im.bitmaps.get(&im.target)) {
        (Some(l), _) => r.intersect(&im.layers[l].r),
        (_, Some(b)) => r.intersect(&Rect::new(0, 0, b.w, b.h)),
        _ => r,
    }
}

/// Draws a command that needs more than the display list has.
pub fn draw(vm: &mut Vm, mut op: Op) {
    let shade = vm.host.images.shade.clone();
    let s = shade.unwrap_or(Shade { source: Source::Color, m: [1.0, 0.0, 0.0, 1.0, 0.0, 0.0], mode: 3, filter: Filter::None, blur: 0.0 });
    let wide = (s.blur * 2.5).ceil() as i32;
    let b = Cmd { clip: Rect::new(-20000, -20000, 40000, 40000), op: op.clone() }.bounds();
    let r = visible(vm, Rect::new(b.x - wide, b.y - wide, b.w + 2 * wide, b.h + 2 * wide));
    if r.is_empty() {
        return;
    }
    let Some(c) = op.bleach() else { return };
    let solid = matches!(op, Op::Rect { .. }) && wide == 0;
    let mut cov = if solid { None } else if wide == 0 { Some(coverage(&op, r)) } else { None };
    if wide > 0 {
        // Blurred with the parts around that are not visible themselves.
        let all = Rect::new(r.x - wide, r.y - wide, r.w + 2 * wide, r.h + 2 * wide);
        let mut v = coverage(&op, all);
        blur(&mut v, all.w as usize, all.h as usize, s.blur);
        cov = Some((0..r.h).flat_map(|y| {
            let o = ((y + wide) * all.w + wide) as usize;
            v[o..o + r.w as usize].to_vec()
        }).collect());
    }
    let n = (r.w * r.h) as usize;
    let (m, a) = (s.m, c >> 24);
    let im = &vm.host.images;
    let mut colors = Vec::with_capacity(n);
    let mut each = |f: &dyn Fn(f32, f32) -> u32| {
        for y in 0..r.h {
            for x in 0..r.w {
                let (px, py) = ((r.x + x) as f32 + 0.5, (r.y + y) as f32 + 0.5);
                colors.push(faded(f(m[0] * px + m[2] * py + m[4], m[1] * px + m[3] * py + m[5]), a));
            }
        }
    };
    match &s.source {
        Source::Gradient(kind, stops, how) => each(&|x, y| {
            let t = match kind {
                0 => x,
                1 => (x * x + y * y).sqrt(),
                _ => y.atan2(x).rem_euclid(std::f32::consts::TAU) / std::f32::consts::TAU,
            };
            let t = match how {
                1 => t.rem_euclid(1.0),
                2 => 1.0 - (t.rem_euclid(2.0) - 1.0).abs(),
                _ => t,
            };
            gradient(stops, t)
        }),
        Source::Bitmap(b, tx, ty) if im.bitmaps.contains_key(b) => each(&|x, y| sample(&im.bitmaps[b], x, y, *tx, *ty)),
        _ => colors.resize(n, c),
    }
    if !matches!(s.filter, Filter::None) {
        colors.iter_mut().for_each(|c| *c = filter(&s.filter, *c));
    }
    compose(vm, r, colors, cov, s.mode);
}

/// A part of a bitmap, put on the screen by a matrix.
fn image(vm: &mut Vm, b: Ref, src: [f32; 4], m: [f32; 6], alpha: u32) {
    let im = &mut vm.host.images;
    let Some(bm) = im.bitmaps.get(&b) else { return };
    let (sw, sh) = (src[2] - src[0], src[3] - src[1]);
    if sw <= 0.0 || sh <= 0.0 || alpha == 0 {
        return;
    }
    // Where the corners go.
    let at = |x: f32, y: f32| (m[0] * x + m[2] * y + m[4], m[1] * x + m[3] * y + m[5]);
    let p = [at(src[0], src[1]), at(src[2], src[1]), at(src[0], src[3]), at(src[2], src[3])];
    let (l, r) = p.iter().fold((f32::MAX, f32::MIN), |a, p| (a.0.min(p.0), a.1.max(p.0)));
    let (t, u) = p.iter().fold((f32::MAX, f32::MIN), |a, p| (a.0.min(p.1), a.1.max(p.1)));
    if !(l.is_finite() && r.is_finite() && t.is_finite() && u.is_finite()) || r - l > 20000.0 || u - t > 20000.0 {
        return;
    }
    let version = bm.version;
    let upright = m[1] == 0.0 && m[2] == 0.0 && m[0] > 0.0 && m[3] > 0.0;
    let all = if upright {
        let (x, y) = (l.round() as i32, t.round() as i32);
        Rect::new(x, y, (r.round() as i32 - x).max(1), (u.round() as i32 - y).max(1))
    } else {
        Rect::new(l.floor() as i32, t.floor() as i32, r.ceil() as i32 - l.floor() as i32, u.ceil() as i32 - t.floor() as i32)
    };
    let s = im.shade.clone();
    let v = visible(vm, all);
    if v.is_empty() {
        return;
    }
    let im = &mut vm.host.images;
    let bm = &im.bitmaps[&b];
    let plain = alpha == 255 && s.is_none();
    // Large blow-ups are only made for the part in sight.
    let whole = upright && all.area() <= 4 * v.area() + 65536;
    if whole {
        let mut key = vec![b, version, all.w as u32, all.h as u32];
        key.extend(src.iter().map(|v| v.to_bits()));
        let img = match im.cache.get_mut(&key) {
            Some(c) => {
                c.1 = true;
                c.0.clone()
            }
            None => {
                let px = scale(bm, src, all.w, all.h);
                let alpha = px.iter().any(|p| p >> 24 != 255);
                let i = Rc::new(Image { w: all.w, h: all.h, px, alpha });
                im.cache.insert(key, (i.clone(), true));
                i
            }
        };
        if plain && im.plain() {
            vm.host.cmds.push(Cmd { clip: vm.host.clip, op: Op::Image { img, x: all.x, y: all.y } });
            return;
        }
        let mut px = Vec::with_capacity((v.w * v.h) as usize);
        for y in v.y..v.bottom() {
            let o = ((y - all.y) * all.w + v.x - all.x) as usize;
            px.extend_from_slice(&img.px[o..o + v.w as usize]);
        }
        return finish(vm, v, px, None, alpha, s);
    }
    let det = m[0] * m[3] - m[1] * m[2];
    if det == 0.0 || !det.is_finite() {
        return;
    }
    let shrink = det.abs() < 0.3;
    let small;
    let (mut from, mut k) = (bm, 1.0);
    if shrink {
        // Sampling would skip most pixels: average them first.
        k = det.abs().sqrt();
        let (w, h) = (((bm.w as f32 * k).round() as i32).max(1), ((bm.h as f32 * k).round() as i32).max(1));
        small = Bitmap { w, h, px: scale(bm, [0.0, 0.0, bm.w as f32, bm.h as f32], w, h), version: 0 };
        from = &small;
    }
    let (mut px, mut cov) = (Vec::new(), Vec::new());
    for y in v.y..v.bottom() {
        for x in v.x..v.right() {
            let (dx, dy) = (x as f32 + 0.5 - m[4], y as f32 + 0.5 - m[5]);
            let (sx, sy) = ((m[3] * dx - m[2] * dy) / det, (m[0] * dy - m[1] * dx) / det);
            // Edges fade over a pixel of the screen.
            let soft = det.abs().sqrt();
            let edge = (sx - src[0]).min(src[2] - sx).min(sy - src[1]).min(src[3] - sy) * soft + 0.5;
            cov.push((edge.clamp(0.0, 1.0) * 255.0) as u8);
            px.push(if edge <= 0.0 { 0 } else { sample(from, sx * k, sy * k, 0, 0) });
        }
    }
    let cov = if upright { None } else { Some(cov) };
    finish(vm, v, px, cov, alpha, s);
}

fn finish(vm: &mut Vm, r: Rect, mut px: Vec<u32>, cov: Option<Vec<u8>>, alpha: u32, s: Option<Shade>) {
    let mut mode = 3;
    if let Some(s) = s {
        mode = s.mode;
        if !matches!(s.filter, Filter::None) {
            px.iter_mut().for_each(|c| *c = filter(&s.filter, *c));
        }
    }
    if alpha != 255 {
        px.iter_mut().for_each(|c| *c = faded(*c, alpha));
    }
    compose(vm, r, px, cov, mode);
}

// --- files ---

struct Decoded {
    w: u32,
    h: u32,
    px: Vec<u32>,
    /// 1 PNG, 2 JPEG, 3 WebP, 4 GIF
    kind: i32,
    /// padding (l, r, t, b), then where a 9-patch stretches
    nine: Option<([i32; 4], Vec<i32>, Vec<i32>)>,
}

fn rgba(b: &[u8]) -> Vec<u32> {
    b.chunks_exact(4).map(|p| (p[3] as u32) << 24 | (p[0] as u32) << 16 | (p[1] as u32) << 8 | p[2] as u32).collect()
}
fn rgb(b: &[u8]) -> Vec<u32> {
    b.chunks_exact(3).map(|p| 255 << 24 | (p[0] as u32) << 16 | (p[1] as u32) << 8 | p[2] as u32).collect()
}

/// The chunk aapt puts into compiled 9-patches.
fn nine_patch(b: &[u8]) -> Option<([i32; 4], Vec<i32>, Vec<i32>)> {
    let int = |b: &[u8], o: usize| b.get(o..o + 4).map(|v| i32::from_be_bytes(v.try_into().unwrap()));
    let mut o = 8;
    while o + 12 <= b.len() {
        let n = int(b, o)? as usize;
        let d = b.get(o + 8..(o + 8).checked_add(n)?)?;
        match &b[o + 4..o + 8] {
            b"npTc" => {
                let (nx, ny) = (*d.get(1)? as usize, *d.get(2)? as usize);
                let list = |at: usize, n: usize| (0..n).map(|i| int(d, at + 4 * i)).collect::<Option<Vec<_>>>();
                return Some(([int(d, 12)?, int(d, 16)?, int(d, 20)?, int(d, 24)?], list(32, nx)?, list(32 + 4 * nx, ny)?));
            }
            b"IDAT" => return None,
            _ => {}
        }
        o += 12 + n;
    }
    None
}

fn decode(b: &[u8], only_size: bool) -> Option<Decoded> {
    let fits = |w: u32, h: u32| (w > 0 && h > 0 && w as u64 * h as u64 <= MAX).then_some(());
    let mut d = Decoded { w: 0, h: 0, px: vec![], kind: 0, nine: None };
    if b.starts_with(b"\x89PNG") {
        let mut r = png::Decoder::new(std::io::Cursor::new(b));
        r.set_transformations(png::Transformations::normalize_to_color8() | png::Transformations::ALPHA);
        let mut r = r.read_info().ok()?;
        (d.w, d.h, d.kind, d.nine) = (r.info().width, r.info().height, 1, nine_patch(b));
        fits(d.w, d.h)?;
        if !only_size {
            let mut v = vec![0; r.output_buffer_size()?];
            let i = r.next_frame(&mut v).ok()?;
            d.px = match i.color_type {
                png::ColorType::GrayscaleAlpha => v.chunks_exact(2).map(|p| (p[1] as u32) << 24 | p[0] as u32 * 0x10101).collect(),
                _ => rgba(&v),
            };
        }
    } else if b.starts_with(&[0xff, 0xd8]) {
        use zune_jpeg::zune_core::{bytestream::ZCursor, colorspace::ColorSpace, options::DecoderOptions};
        let o = DecoderOptions::default().jpeg_set_out_colorspace(ColorSpace::RGB).set_max_width(1 << 15).set_max_height(1 << 15);
        let mut r = zune_jpeg::JpegDecoder::new_with_options(ZCursor::new(b), o);
        r.decode_headers().ok()?;
        let (w, h) = r.dimensions()?;
        (d.w, d.h, d.kind) = (w as u32, h as u32, 2);
        fits(d.w, d.h)?;
        if !only_size {
            d.px = rgb(&r.decode().ok()?);
        }
    } else if b.starts_with(b"RIFF") {
        let mut r = image_webp::WebPDecoder::new(std::io::Cursor::new(b)).ok()?;
        ((d.w, d.h), d.kind) = (r.dimensions(), 3);
        fits(d.w, d.h)?;
        if !only_size {
            let mut v = vec![0; r.output_buffer_size()?];
            r.read_image(&mut v).ok()?;
            d.px = if r.has_alpha() { rgba(&v) } else { rgb(&v) };
        }
    } else if b.starts_with(b"GIF8") {
        let mut o = gif::DecodeOptions::new();
        o.set_color_output(gif::ColorOutput::RGBA);
        let mut r = o.read_info(b).ok()?;
        (d.w, d.h, d.kind) = (r.width() as u32, r.height() as u32, 4);
        fits(d.w, d.h)?;
        if !only_size {
            let (w, h) = (d.w as usize, d.h as usize);
            d.px = vec![0; w * h];
            let f = r.read_next_frame().ok()??;
            let v = rgba(&f.buffer);
            for y in 0..(f.height as usize).min(h.saturating_sub(f.top as usize)) {
                for x in 0..(f.width as usize).min(w.saturating_sub(f.left as usize)) {
                    d.px[(y + f.top as usize) * w + x + f.left as usize] = v[y * f.width as usize + x];
                }
            }
        }
    } else {
        return None;
    }
    (only_size || d.px.len() == d.w as usize * d.h as usize).then_some(d)
}

fn encode(b: &Bitmap, kind: i32, quality: i32) -> Option<Vec<u8>> {
    let mut out = Vec::new();
    let bytes = |alpha: bool| -> Vec<u8> {
        b.px.iter().flat_map(|c| [(c >> 16) as u8, (c >> 8) as u8, *c as u8, (c >> 24) as u8].into_iter().take(if alpha { 4 } else { 3 })).collect()
    };
    match kind {
        0 => {
            let e = jpeg_encoder::Encoder::new(&mut out, quality.clamp(1, 100) as u8);
            e.encode(&bytes(false), b.w.try_into().ok()?, b.h.try_into().ok()?, jpeg_encoder::ColorType::Rgb).ok()?;
        }
        1 => {
            let mut e = png::Encoder::new(&mut out, b.w as u32, b.h as u32);
            e.set_color(png::ColorType::Rgba);
            e.write_header().ok()?.write_image_data(&bytes(true)).ok()?;
        }
        _ => image_webp::WebPEncoder::new(&mut out).encode(&bytes(true), b.w as u32, b.h as u32, image_webp::ColorType::Rgba8).ok()?,
    }
    Some(out)
}

// --- natives ---

fn floats(vm: &Vm, r: Ref) -> Vec<f32> {
    match &vm.objs[r as usize].body {
        Body::Ints(v) => v.iter().map(|v| f32::from_bits(*v)).collect(),
        _ => vec![],
    }
}

fn affine(vm: &Vm, r: Ref) -> [f32; 6] {
    floats(vm, r).try_into().unwrap_or([1.0, 0.0, 0.0, 1.0, 0.0, 0.0])
}

fn f(vm: &Vm, i: usize) -> f32 {
    f32::from_bits(vm.stack[i])
}

/// Whether x, y, w, h lie in the bitmap and the array has room for them.
fn part(vm: &mut Vm, a: usize) -> R<(Ref, usize, usize, Rect)> {
    let (b, arr) = (vm.stack[a], vm.stack[a + 1]);
    let i = |k: usize| vm.stack[a + k] as i32;
    let (off, stride, r) = (i(2), i(3), Rect::new(i(4), i(5), i(6), i(7)));
    let len = match &vm.objs[arr as usize].body {
        Body::Ints(v) => v.len() as i64,
        _ => 0,
    };
    let ok = vm.host.images.bitmaps.get(&b).is_some_and(|m| r.x >= 0 && r.y >= 0 && r.w >= 0 && r.h >= 0 && r.x + r.w <= m.w && r.y + r.h <= m.h);
    if !ok || off < 0 || stride < r.w || r.h > 0 && off as i64 + stride as i64 * (r.h as i64 - 1) + r.w as i64 > len {
        return Err(vm.throw("Ljava/lang/IllegalArgumentException;", "outside of the bitmap"));
    }
    Ok((b, off as usize, stride as usize, r))
}

pub fn table() -> HashMap<&'static str, NativeFn> {
    let mut t: HashMap<&'static str, NativeFn> = HashMap::new();
    t.insert("Lopti/Native;bitmapNew(Ljava/lang/Object;III)V", |vm, a| {
        let (w, h) = (vm.stack[a + 1] as i32, vm.stack[a + 2] as i32);
        if w <= 0 || h <= 0 || w as u64 * h as u64 > MAX {
            return Err(vm.throw("Ljava/lang/IllegalArgumentException;", "width and height must be > 0 and reasonable"));
        }
        let (b, c) = (vm.stack[a], vm.stack[a + 3]);
        vm.allocated += (w * h * 4) as usize;
        vm.host.images.put(b, w, h, vec![c; (w * h) as usize]);
        Ok(0)
    });
    // Size, kind and what a 9-patch says; null if it is not a picture.
    t.insert("Lopti/Native;bitmapDecode(Ljava/lang/Object;[BIII)[I", |vm, a| {
        let (o, len, sample) = (vm.stack[a + 2] as usize, vm.stack[a + 3] as usize, vm.stack[a + 4].max(1) as i32);
        let b: Vec<u8> = match &vm.objs[vm.stack[a + 1] as usize].body {
            Body::Bytes(v) => v.get(o..o + len).unwrap_or(&[]).iter().map(|b| *b as u8).collect(),
            _ => vec![],
        };
        let b0 = vm.stack[a];
        let Some(mut d) = decode(&b, b0 == 0) else { return Ok(0) };
        let (w, h) = ((d.w as i32 / sample).max(1), (d.h as i32 / sample).max(1));
        if b0 != 0 {
            if sample > 1 {
                let full = Bitmap { w: d.w as i32, h: d.h as i32, px: d.px, version: 0 };
                d.px = scale(&full, [0.0, 0.0, full.w as f32, full.h as f32], w, h);
            }
            vm.allocated += d.px.len() * 4;
            vm.host.images.put(b0, w, h, d.px);
        }
        let mut v = vec![w, h, d.kind];
        if let Some((pad, x, y)) = d.nine {
            v.extend(pad);
            v.push(x.len() as i32);
            v.extend(x.iter().chain(&y));
        }
        let c = vm.class("[I")?;
        Ok(vm.alloc(c, Body::Ints(v.into_iter().map(|v| v as u32).collect())) as u64)
    });
    t.insert("Lopti/Native;bitmapEncode(Ljava/lang/Object;II)[B", |vm, a| {
        let Some(v) = vm.host.images.bitmaps.get(&vm.stack[a]).and_then(|b| encode(b, vm.stack[a + 1] as i32, vm.stack[a + 2] as i32)) else { return Ok(0) };
        let c = vm.class("[B")?;
        Ok(vm.alloc(c, Body::Bytes(v.into_iter().map(|v| v as i8).collect())) as u64)
    });
    t.insert("Lopti/Native;bitmapGet(Ljava/lang/Object;[IIIIIII)V", |vm, a| {
        let (b, off, stride, r) = part(vm, a)?;
        let m = &vm.host.images.bitmaps[&b];
        let Body::Ints(out) = &mut vm.objs[vm.stack[a + 1] as usize].body else { return Ok(0) };
        for y in 0..r.h as usize {
            let o = ((r.y + y as i32) * m.w + r.x) as usize;
            out[off + y * stride..][..r.w as usize].copy_from_slice(&m.px[o..o + r.w as usize]);
        }
        Ok(0)
    });
    t.insert("Lopti/Native;bitmapSet(Ljava/lang/Object;[IIIIIII)V", |vm, a| {
        let (b, off, stride, r) = part(vm, a)?;
        let im = &mut vm.host.images;
        im.versions += 1;
        let m = im.bitmaps.get_mut(&b).unwrap();
        m.version = im.versions;
        let Body::Ints(src) = &vm.objs[vm.stack[a + 1] as usize].body else { return Ok(0) };
        for y in 0..r.h as usize {
            let o = ((r.y + y as i32) * m.w + r.x) as usize;
            m.px[o..o + r.w as usize].copy_from_slice(&src[off + y * stride..][..r.w as usize]);
        }
        Ok(0)
    });
    t.insert("Lopti/Native;bitmapErase(Ljava/lang/Object;I)V", |vm, a| {
        let im = &mut vm.host.images;
        im.versions += 1;
        if let Some(b) = im.bitmaps.get_mut(&vm.stack[a]) {
            b.version = im.versions;
            b.px.fill(vm.stack[a + 1]);
        }
        Ok(0)
    });
    t.insert("Lopti/Native;bitmapFree(Ljava/lang/Object;)V", |vm, a| {
        vm.host.images.bitmaps.remove(&vm.stack[a]);
        Ok(0)
    });
    t.insert("Lopti/Native;target(Ljava/lang/Object;)V", |vm, a| {
        vm.host.images.target = vm.stack[a];
        Ok(0)
    });
    t.insert("Lopti/Native;image(Ljava/lang/Object;FFFF[FI)V", |vm, a| {
        let m = affine(vm, vm.stack[a + 5]);
        image(vm, vm.stack[a], [f(vm, a + 1), f(vm, a + 2), f(vm, a + 3), f(vm, a + 4)], m, vm.stack[a + 6]);
        Ok(0)
    });
    // kind: 0 colour, 1 linear, 2 radial, 3 sweep, 4 bitmap
    t.insert("Lopti/Native;shade(I[F[I[FLjava/lang/Object;IIIII[FF)V", |vm, a| {
        let s = |i: usize| vm.stack[a + i];
        let colors: Vec<u32> = match &vm.objs[s(2) as usize].body {
            Body::Ints(v) => v.clone(),
            _ => vec![],
        };
        let at = floats(vm, s(3));
        let last = (colors.len().max(2) - 1) as f32;
        let stops: Vec<(f32, u32)> = colors.iter().enumerate().map(|(i, c)| (at.get(i).copied().unwrap_or(i as f32 / last), *c)).collect();
        let source = match s(0) {
            k @ 1..=3 if !stops.is_empty() => Source::Gradient(k as u8 - 1, stops.into(), s(5) as i32),
            4 => Source::Bitmap(s(4), s(5) as i32, s(6) as i32),
            _ => Source::Color,
        };
        let filter = match (floats(vm, s(10)), s(8) as i32) {
            (m, _) if m.len() == 20 => Filter::Matrix(m.into()),
            (_, m) if m >= 0 => Filter::Blend(m, s(9)),
            _ => Filter::None,
        };
        vm.host.images.shade = Some(Shade { source, m: affine(vm, s(1)), mode: s(7) as i32, filter, blur: f(vm, a + 11) });
        Ok(0)
    });
    t.insert("Lopti/Native;plain()V", |vm, _| {
        vm.host.images.shade = None;
        Ok(0)
    });
    // Closed outlines, as for fill; null for no limit but the rectangle.
    t.insert("Lopti/Native;clipPath([F[I)V", |vm, a| {
        if vm.stack[a] == 0 {
            vm.host.images.mask = None;
            return Ok(0);
        }
        let r = visible(vm, vm.host.clip);
        let mut o = Outline::new(r.w.max(1) as usize, r.h.max(1) as usize);
        let p: Vec<(f32, f32)> = floats(vm, vm.stack[a]).chunks_exact(2).map(|p| (p[0] - r.x as f32, p[1] - r.y as f32)).collect();
        if let Body::Ints(counts) = &vm.objs[vm.stack[a + 1] as usize].body {
            let mut from = 0;
            for n in counts {
                let q = &p[from..(from + *n as usize).min(p.len())];
                from += *n as usize;
                (0..q.len()).for_each(|i| o.line(q[i], q[(i + 1) % q.len()]));
            }
        }
        vm.host.images.mask = Some((r, o.coverage().into()));
        Ok(0)
    });
    // Everything until unlayer goes to a picture of its own.
    t.insert("Lopti/Native;layer()V", |vm, _| {
        let r = visible(vm, vm.host.clip);
        let r = if r.is_empty() { Rect::new(r.x, r.y, 1, 1) } else { r };
        let im = &mut vm.host.images;
        let l = Layer { r, px: vec![0; (r.w * r.h) as usize], target: im.target };
        im.layers.push(l);
        Ok(0)
    });
    t.insert("Lopti/Native;unlayer(I)V", |vm, a| {
        let im = &mut vm.host.images;
        let Some(l) = im.layer() else { return Ok(0) };
        let l = im.layers.remove(l);
        let (s, r) = (im.shade.clone(), visible(vm, l.r));
        if r.is_empty() {
            return Ok(0);
        }
        let mut px = Vec::with_capacity((r.w * r.h) as usize);
        for y in r.y - l.r.y..r.bottom() - l.r.y {
            let o = (y * l.r.w + r.x - l.r.x) as usize;
            px.extend_from_slice(&l.px[o..o + r.w as usize]);
        }
        finish(vm, r, px, None, vm.stack[a], s);
        Ok(0)
    });
    // Text that is turned or stretched: from its own space to the screen.
    t.insert("Lopti/Native;turnedText(Ljava/lang/String;[FFII)V", |vm, a| {
        let s = vm.text(vm.stack[a])?;
        let (m, sz, ft) = (affine(vm, vm.stack[a + 1]), f(vm, a + 2).clamp(0.1, 4000.0), STYLES[vm.stack[a + 3] as usize & 3]);
        let w = optikit::font::width(ft, 100, &s) * sz / 100.0;
        let at = |x: f32, y: f32| (m[0] * x + m[2] * y + m[4], m[1] * x + m[3] * y + m[5]);
        let p = [at(-sz / 4.0, -1.2 * sz), at(w + sz / 4.0, -1.2 * sz), at(-sz / 4.0, 0.4 * sz), at(w + sz / 4.0, 0.4 * sz)];
        let (l, r) = p.iter().fold((f32::MAX, f32::MIN), |a, p| (a.0.min(p.0), a.1.max(p.0)));
        let (t, u) = p.iter().fold((f32::MAX, f32::MIN), |a, p| (a.0.min(p.1), a.1.max(p.1)));
        let r = visible(vm, Rect::new(l.floor() as i32, t.floor() as i32, (r - l).ceil() as i32 + 1, (u - t).ceil() as i32 + 1));
        if r.is_empty() {
            return Ok(0);
        }
        let mut o = Outline::new(r.w as usize, r.h as usize);
        optikit::font::outline(&mut o, ft, sz, &s, [m[0], m[1], m[2], m[3], m[4] - r.x as f32, m[5] - r.y as f32]);
        crate::native::draw(vm, Op::Mask { r, cov: o.coverage().into(), c: vm.stack[a + 4] })
    });
    t.insert("Lopti/Native;advances(Ljava/lang/String;FI)[F", |vm, a| {
        let s = vm.text(vm.stack[a])?;
        let (sz, ft) = (f(vm, a + 1).round().clamp(1.0, 1000.0) as u16, STYLES[vm.stack[a + 2] as usize & 3]);
        let mut v = Vec::new();
        for c in s.chars() {
            v.push(optikit::font::glyph(ft, sz, c).adv.to_bits());
            // The second half of a pair adds nothing.
            v.extend(std::iter::repeat_n(0, c.len_utf16() - 1));
        }
        let c = vm.class("[F")?;
        Ok(vm.alloc(c, Body::Ints(v)) as u64)
    });
    t
}

#[cfg(test)]
mod tests {
    use super::*;

    fn picture() -> Bitmap {
        let px = (0..16 * 12).map(|i| 0xff000000 | (i % 16 * 16) << 16 | (i / 16 * 20) << 8 | 40).collect();
        Bitmap { w: 16, h: 12, px, version: 0 }
    }

    #[test]
    fn files_come_back_as_they_were() {
        let p = picture();
        for (kind, name) in [(1, 1), (2, 3)] {
            let d = decode(&encode(&p, kind, 100).unwrap(), false).unwrap();
            assert_eq!((d.w, d.h, d.kind), (16, 12, name));
            assert!(d.px == p.px);
        }
        let d = decode(&encode(&p, 0, 95).unwrap(), false).unwrap();
        let far = d.px.iter().zip(&p.px).map(|(a, b)| (0..3).map(|i| (a >> (8 * i) & 255).abs_diff(b >> (8 * i) & 255)).max().unwrap()).max();
        assert!(far.unwrap() < 24, "{far:?}");
        assert!(decode(b"not a picture", false).is_none());
    }

    #[test]
    fn blending() {
        let (red, half) = (0xffff0000, 0x800000ff);
        assert_eq!(over(red, half) >> 24, 255);
        assert_eq!(blend(0, red, half), 0);
        assert_eq!(blend(5, 0, red), 0);
        assert_eq!(blend(5, 0xff00ff00, red), red);
        assert_eq!(blend(7, red, half), 0);
        assert_eq!(blend(13, 0xffffffff, red), red);
        assert_eq!(over(0, half), half);
    }

    #[test]
    fn shrinking_keeps_the_average() {
        let px = (0..64).map(|i| if (i + i / 8) % 2 == 0 { 0xffffffff } else { 0xff000000 }).collect();
        let b = Bitmap { w: 8, h: 8, px, version: 0 };
        for p in scale(&b, [0.0, 0.0, 8.0, 8.0], 2, 2) {
            assert!((120..136).contains(&(p & 255)), "{p:x}");
        }
    }
}
