//! Live view of processes: memory, CPU, and which apps are frozen.

use crate::size;
use optikit::app::{App, Ctx};
use optikit::proto::{AppMsg, ShellMsg};
use optikit::{sys, Font, Icon, Scroll, Ui, R};
use std::collections::HashMap;
use std::fs;

struct Proc {
    pid: i32,
    name: String,
    /// id of the app, if it is one
    app: Option<String>,
    rss: u64,
    cpu: f32,
    frozen: bool,
}

#[derive(Default)]
pub struct Monitor {
    procs: Vec<Proc>,
    last: HashMap<i32, u64>,
    last_at: u64,
    names: HashMap<String, String>,
    asked: bool,
    load: Vec<f32>,
    total: (u64, u64),
    scroll: Scroll,
}

const PERIOD_MS: u64 = 2000;
const HISTORY: usize = 60;

/// (idle, total) ticks of all cores
fn cpu_ticks(stat: &str) -> (u64, u64) {
    let v: Vec<u64> = stat.lines().next().unwrap_or("").split_whitespace().skip(1).filter_map(|f| f.parse().ok()).collect();
    (v.iter().skip(3).take(2).sum(), v.iter().take(8).sum())
}

/// utime + stime from /proc/pid/stat; the name may contain spaces and brackets.
fn proc_ticks(stat: &str) -> Option<u64> {
    let f: Vec<&str> = stat[stat.rfind(')')? + 1..].split_whitespace().collect();
    Some(f.get(11)?.parse::<u64>().ok()? + f.get(12)?.parse::<u64>().ok()?)
}

impl Monitor {
    fn sample(&mut self, now: u64) {
        let dt = (now - self.last_at).max(1) as f32 / 1000.0;
        let first = self.last_at == 0;
        self.last_at = now;
        let (idle, total) = cpu_ticks(&fs::read_to_string("/proc/stat").unwrap_or_default());
        let (di, d) = (idle - self.total.0.min(idle), total - self.total.1.min(total));
        self.total = (idle, total);
        if !first && d > 0 {
            self.load.push(1.0 - di as f32 / d as f32);
            if self.load.len() > HISTORY {
                self.load.remove(0);
            }
        }
        let mut ticks = HashMap::new();
        self.procs.clear();
        for e in fs::read_dir("/proc").into_iter().flatten().flatten() {
            let Some(pid) = e.file_name().to_str().and_then(|s| s.parse::<i32>().ok()) else { continue };
            let rd = |f: &str| fs::read_to_string(format!("/proc/{pid}/{f}")).unwrap_or_default();
            let cmd = rd("cmdline");
            if cmd.is_empty() {
                continue; // kernel thread
            }
            let args: Vec<&str> = cmd.split('\0').collect();
            let app = match args[0] {
                "/system/bin/opti-apps" => args.get(1).map(|s| s.to_string()),
                "/system/bin/opti-dex" => args.get(2).and_then(|p| {
                    Some(p.strip_prefix("/data/app/")?.strip_suffix(".apk")?.to_string())
                }),
                _ => None,
            };
            let t = proc_ticks(&rd("stat")).unwrap_or(0);
            ticks.insert(pid, t);
            let cpu = self.last.get(&pid).map_or(0.0, |l| t.saturating_sub(*l) as f32 / dt); // 100 ticks = 1 core-second
            let frozen = app
                .as_ref()
                .is_some_and(|a| fs::read_to_string(format!("/sys/fs/cgroup/apps/{a}/cgroup.freeze")).is_ok_and(|s| s.trim() == "1"));
            self.procs.push(Proc {
                pid,
                name: args[0].rsplit('/').next().unwrap_or("").into(),
                app,
                rss: sys::field_kb(&rd("status"), "VmRSS").unwrap_or(0) * 1024,
                cpu,
                frozen,
            });
        }
        self.last = ticks;
        self.procs.sort_by_key(|p| std::cmp::Reverse(p.rss));
    }
}

impl App for Monitor {
    fn frame(&mut self, ui: &mut Ui, cx: &mut Ctx) {
        let (w, h) = ui.size;
        let th = ui.th;
        if !std::mem::replace(&mut self.asked, true) {
            cx.send(AppMsg::ListApps {});
        }
        if self.last_at == 0 || ui.now >= self.last_at + PERIOD_MS {
            self.sample(ui.now);
        }
        ui.animate(self.last_at + PERIOD_MS - ui.now);
        ui.fill(R::new(0.0, 0.0, w, h), th.bg);
        ui.header(ui.t("Монитор", "Monitor"), false);

        let g = R::new(16.0, 60.0, w - 32.0, 104.0);
        ui.card(g, 18.0, th.surface);
        let cur = self.load.last().copied().unwrap_or(0.0);
        ui.text(g.x + 16.0, g.y + 28.0, Font::Regular, 14.0, th.dim, "CPU");
        ui.text(g.x + 16.0, g.y + 62.0, Font::Light, 34.0, th.ink, &format!("{:.0}%", cur * 100.0));
        let p = R::new(g.x + 108.0, g.y + 16.0, g.w - 124.0, g.h - 32.0);
        ui.line((p.x, p.bottom()), (p.right(), p.bottom()), 1.0, th.raised);
        let at = |i: usize, v: f32| {
            let x = p.right() - (self.load.len() - 1 - i) as f32 * p.w / (HISTORY - 1) as f32;
            (x, p.bottom() - v * p.h)
        };
        for i in 1..self.load.len() {
            ui.line(at(i - 1, self.load[i - 1]), at(i, self.load[i]), 2.0, th.mark);
        }

        let m = R::new(16.0, 172.0, w - 32.0, 62.0);
        ui.card(m, 18.0, th.surface);
        let (tot, avail) = (sys::meminfo("MemTotal") * 1024, sys::meminfo("MemAvailable") * 1024);
        let used = tot.saturating_sub(avail);
        ui.label(R::new(m.x + 16.0, m.y + 10.0, 100.0, 20.0), 0.0, Font::Regular, 14.0, th.dim, "RAM");
        let s = format!("{} / {}", size(used, ui.ru), size(tot, ui.ru));
        ui.label(R::new(m.x + 16.0, m.y + 10.0, m.w - 32.0, 20.0), 1.0, Font::Bold, 14.0, th.ink, &s);
        let b = R::new(m.x + 16.0, m.y + 40.0, m.w - 32.0, 6.0);
        ui.card(b, 3.0, th.raised);
        ui.card(R::new(b.x, b.y, (b.w * used as f32 / tot.max(1) as f32).max(6.0), 6.0), 3.0, th.accent);

        let area = R::new(0.0, 244.0, w, h - 244.0);
        let off = ui.scroll(&mut self.scroll, area, self.procs.len() as f32 * 60.0 + 12.0);
        let mut stop = None;
        ui.clip(area, |ui| {
            for (i, p) in self.procs.iter().enumerate() {
                let r = R::new(0.0, area.y + i as f32 * 60.0 - off, w, 60.0);
                let name = match &p.app {
                    Some(a) => self.names.get(a).unwrap_or(a),
                    None => &p.name,
                };
                let state = if p.frozen {
                    ui.t("заморожено", "frozen").to_string()
                } else {
                    format!("CPU {:.1}%", p.cpu)
                };
                let icon = if p.app.is_some() { Icon::Package } else { Icon::Settings };
                ui.row(R::new(0.0, r.y, w - 130.0, 60.0), Some(icon), name, &format!("{state} · pid {}", p.pid));
                ui.label(R::new(w - 140.0, r.y, 84.0, 60.0), 1.0, Font::Regular, 15.0, th.ink, &size(p.rss, ui.ru));
                if p.app.as_deref().is_some_and(|a| a != "monitor") {
                    if ui.icon_button(R::new(w - 54.0, r.y + 6.0, 48.0, 48.0), Icon::Close, th.dim) {
                        stop = p.app.clone();
                    }
                }
            }
        });
        if let Some(app) = stop {
            self.procs.retain(|p| p.app.as_ref() != Some(&app));
            cx.send(AppMsg::Stop { app });
        }
    }

    fn message(&mut self, m: &ShellMsg, _cx: &mut Ctx) {
        match m {
            ShellMsg::Apps { list } => {
                self.names = list
                    .lines()
                    .filter_map(|l| {
                        let mut f = l.split('\t');
                        Some((f.next()?.to_string(), f.next()?.to_string()))
                    })
                    .collect();
            }
            ShellMsg::Visible { on: true } => {
                self.last_at = 0;
                self.asked = false;
            }
            _ => {}
        }
    }
}

#[cfg(test)]
mod tests {
    use super::*;
    #[test]
    fn parses_proc() {
        assert_eq!(cpu_ticks("cpu  10 0 5 80 5 0 0 0 0 0\ncpu0 1"), (85, 100));
        let s = "42 (we ird) name) S 1 42 42 0 -1 4194560 1 0 0 0 7 3 0 0 20 0 1 0 100 1 1";
        assert_eq!(proc_ticks(s), Some(10));
    }
}
