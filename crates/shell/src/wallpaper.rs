//! The wallpaper is a contour map, computed at start-up instead of being
//! stored: fractal noise as terrain, a thin line at each height step and a
//! stronger one at every fifth, the way printed topographic maps do it.

use optikit::raster::mix;
use optikit::scene::Image;
use std::rc::Rc;

fn hash(x: i32, y: i32) -> f32 {
    let mut h = (x.wrapping_mul(374761393)).wrapping_add(y.wrapping_mul(668265263)) as u32 ^ 0x5bd1e995;
    h = (h ^ (h >> 13)).wrapping_mul(1274126177);
    ((h ^ (h >> 16)) & 0xffff) as f32 / 65535.0
}

fn noise(x: f32, y: f32) -> f32 {
    let (ix, iy) = (x.floor(), y.floor());
    let s = |t: f32| t * t * t * (t * (t * 6.0 - 15.0) + 10.0);
    let (u, v) = (s(x - ix), s(y - iy));
    let (i, j) = (ix as i32, iy as i32);
    let a = hash(i, j) + (hash(i + 1, j) - hash(i, j)) * u;
    let b = hash(i, j + 1) + (hash(i + 1, j + 1) - hash(i, j + 1)) * u;
    a + (b - a) * v
}

pub fn render(w: i32, h: i32, dens: f32, dark: bool) -> Rc<Image> {
    const G: i32 = 8; // terrain is sampled every G pixels, then interpolated
    let (gw, gh) = (w / G + 2, h / G + 2);
    let k = G as f32 / dens / 210.0;
    let mut grid = Vec::with_capacity((gw * gh) as usize);
    for y in 0..gh {
        for x in 0..gw {
            let (fx, fy) = (x as f32 * k + 3.4, y as f32 * k + 7.1);
            grid.push((noise(fx, fy) + 0.32 * noise(fx * 2.3, fy * 2.3) + 0.1 * noise(fx * 5.0, fy * 5.0)) * 15.0);
        }
    }
    let (low, high, ink) =
        if dark { (0xff071215, 0xff12333a, 0xff5fa3a8) } else { (0xff0f4a55, 0xff2f7f86, 0xffbfe3df) };
    let mut px = Vec::with_capacity((w * h) as usize);
    let step = 1.0 / G as f32;
    for y in 0..h {
        let (gy, fy) = (y / G, (y % G) as f32 * step);
        for x in 0..w {
            let (gx, fx) = (x / G, (x % G) as f32 * step);
            let o = (gy * gw + gx) as usize;
            let (a, b, c, d) = (grid[o], grid[o + 1], grid[o + gw as usize], grid[o + gw as usize + 1]);
            let top = a + (b - a) * fx;
            let bot = c + (d - c) * fx;
            let v = top + (bot - top) * fy;
            let dx = ((b - a) * (1.0 - fy) + (d - c) * fy) * step;
            let dy = (bot - top) * step;
            let grad = (dx * dx + dy * dy).sqrt().max(1e-4);
            let near = v.round();
            let dist = (v - near).abs() / grad / dens * 2.0;
            let index = near as i32 % 5 == 0;
            let line = (if index { 1.7 } else { 1.0 } - dist).clamp(0.0, 1.0) * if index { 0.42 } else { 0.2 };
            let base = mix(low, high, v.floor() / 21.0);
            px.push(if line > 0.0 { mix(base, ink, line) } else { base } & 0xffffff);
        }
    }
    Rc::new(Image { w, h, px, alpha: false })
}
