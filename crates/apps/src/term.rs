//! Terminal with a small built-in shell. Commands run as this app's
//! unprivileged user, so they show the system exactly as an app sees it.

use optikit::app::{App, Ctx, Waits};
use optikit::{font, sys, Font, Icon, Key, Scroll, TextEdit, Ui, R};
use std::fmt::Write;
use std::fs;
use std::io::Read;
use std::os::fd::AsRawFd;
use std::path::{Path, PathBuf};
use std::process::{Child, Stdio};

/// A program that runs while the window stays alive.
struct Job {
    child: Child,
    out: std::io::PipeReader,
    /// Where the output goes instead of the screen.
    file: Option<fs::File>,
}

pub struct Term {
    out: String,
    line: TextEdit,
    cwd: PathBuf,
    history: Vec<String>,
    hist_at: usize,
    scroll: Scroll,
    follow: bool,
    job: Option<Job>,
}

const LIMIT: usize = 64 * 1024;

const HELP: &str = "\
help                 this list
ls [path]  cd path  pwd
cat file   head file   wc file
echo text [> file | >> file]
mkdir, rm [-r], cp a b, mv a b, touch
grep text file
ps  free  df  uptime  uname  id  date
ip                 network state
ping host  dns host
get url [> file]   download
clear
/path/to/program [args]
";

/// Splits a command line; quotes group words.
fn words(s: &str) -> Vec<String> {
    let mut v = Vec::new();
    let (mut cur, mut quote, mut any) = (String::new(), None, false);
    for c in s.chars() {
        match quote {
            Some(q) if c == q => quote = None,
            Some(_) => cur.push(c),
            None if c == '"' || c == '\'' => {
                quote = Some(c);
                any = true;
            }
            None if c.is_whitespace() => {
                if any || !cur.is_empty() {
                    v.push(std::mem::take(&mut cur));
                    any = false;
                }
            }
            None => cur.push(c),
        }
    }
    if any || !cur.is_empty() {
        v.push(cur);
    }
    v
}

fn text(p: &Path) -> Result<String, String> {
    let mut b = Vec::new();
    use std::io::Read;
    let f = fs::File::open(p).map_err(|e| format!("{}: {e}", p.display()))?;
    f.take(LIMIT as u64).read_to_end(&mut b).map_err(|e| format!("{}: {e}", p.display()))?;
    Ok(String::from_utf8_lossy(&b).into_owned())
}

impl Term {
    pub fn new() -> Self {
        Term {
            out: "Opti-OS shell. Type help.\n".into(),
            line: TextEdit::new(""),
            cwd: "/data/media".into(),
            history: vec![],
            hist_at: 0,
            scroll: Scroll::default(),
            follow: true,
            job: None,
        }
    }

    fn start(&mut self, program: &str, args: &[String]) -> Result<(), String> {
        let err = |e: std::io::Error| format!("{program}: {e}");
        let (out, w) = std::io::pipe().map_err(err)?;
        let child = std::process::Command::new(program)
            .args(args)
            .current_dir(&self.cwd)
            .stdin(Stdio::null())
            .stdout(w.try_clone().map_err(err)?)
            .stderr(w)
            .spawn()
            .map_err(err)?;
        self.job = Some(Job { child, out, file: None });
        Ok(())
    }

    /// Takes what the running program has written.
    fn output(&mut self) {
        let Some(j) = &mut self.job else { return };
        let mut b = [0; 16384];
        let n = j.out.read(&mut b).unwrap_or(0);
        if n > 0 {
            match &mut j.file {
                Some(f) => {
                    use std::io::Write;
                    if let Err(e) = f.write_all(&b[..n]) {
                        self.out += &format!("{e}\n");
                        self.stop();
                    }
                }
                None => self.print(&String::from_utf8_lossy(&b[..n])),
            }
            return;
        }
        let r = j.child.wait();
        self.job = None;
        if !self.out.ends_with('\n') {
            self.out.push('\n');
        }
        if let Ok(s) = r {
            if !s.success() {
                self.print(&format!("[{s}]\n"));
            }
        }
    }

    fn stop(&mut self) {
        if let Some(mut j) = self.job.take() {
            let _ = j.child.kill();
            let _ = j.child.wait();
            self.print("[stopped]\n");
        }
    }

    fn print(&mut self, s: &str) {
        self.out += s;
        if self.out.len() > LIMIT {
            let mut cut = self.out.len() - LIMIT;
            while !self.out.is_char_boundary(cut) {
                cut += 1;
            }
            self.out.drain(..cut);
        }
        self.follow = true;
    }

    fn run(&mut self, line: &str) -> Result<String, String> {
        let mut w = words(line);
        // Output redirection.
        let mut to = None;
        if let Some(i) = w.iter().position(|a| a == ">" || a == ">>") {
            let append = w[i] == ">>";
            let f = w.get(i + 1).ok_or("no file name after >")?;
            to = Some((self.cwd.join(f), append));
            w.truncate(i);
        }
        let out = self.command(&w)?;
        let Some((path, append)) = to else { return Ok(out) };
        let mut o = fs::OpenOptions::new();
        o.create(true).write(true).append(append).truncate(!append);
        use std::io::Write;
        let r = o.open(&path).and_then(|mut f| {
            f.write_all(out.as_bytes())?;
            if let Some(j) = &mut self.job {
                j.file = Some(f);
            }
            Ok(())
        });
        if r.is_err() {
            self.stop();
        }
        r.map(|_| String::new()).map_err(|e| format!("{}: {e}", path.display()))
    }

    fn command(&mut self, w: &[String]) -> Result<String, String> {
        let Some(cmd) = w.first() else { return Ok(String::new()) };
        let args = &w[1..];
        let path = |i: usize| -> Result<PathBuf, String> {
            args.get(i).map(|a| self.cwd.join(a)).ok_or_else(|| format!("{cmd}: missing argument"))
        };
        let io = |p: &Path, r: std::io::Result<()>| r.map(|_| String::new()).map_err(|e| format!("{}: {e}", p.display()));
        let mut o = String::new();
        match cmd.as_str() {
            "help" => o = HELP.into(),
            "clear" => self.out.clear(),
            "pwd" => o = self.cwd.display().to_string(),
            "echo" => o = args.join(" ") + "\n",
            "cd" => {
                let p = if args.is_empty() { "/data/media".into() } else { path(0)? };
                let p = p.canonicalize().map_err(|e| format!("{}: {e}", p.display()))?;
                fs::read_dir(&p).map_err(|e| format!("{}: {e}", p.display()))?;
                self.cwd = p;
            }
            "ls" => {
                let p = if args.is_empty() { self.cwd.clone() } else { path(0)? };
                let d = fs::read_dir(&p).map_err(|e| format!("{}: {e}", p.display()))?;
                let mut v: Vec<_> = d.flatten().map(|e| (e.file_name().to_string_lossy().to_string(), e.metadata())).collect();
                v.sort_by(|a, b| a.0.cmp(&b.0));
                for (n, m) in v {
                    match m {
                        Ok(m) if m.is_dir() => writeln!(o, "{:>9}  {n}/", "").unwrap(),
                        Ok(m) => writeln!(o, "{:>9}  {n}", m.len()).unwrap(),
                        Err(_) => writeln!(o, "{:>9}  {n}", "?").unwrap(),
                    }
                }
            }
            "cat" => o = text(&path(0)?)?,
            "head" => o = text(&path(0)?)?.lines().take(10).map(|l| format!("{l}\n")).collect(),
            "wc" => {
                let t = text(&path(0)?)?;
                o = format!("{} lines, {} words, {} bytes", t.lines().count(), t.split_whitespace().count(), t.len());
            }
            "grep" => {
                let n = args.first().ok_or("grep: missing text")?;
                o = text(&path(1)?)?.lines().filter(|l| l.contains(n.as_str())).map(|l| format!("{l}\n")).collect();
            }
            "mkdir" => return io(&path(0)?, fs::create_dir(path(0)?)),
            "touch" => {
                let p = path(0)?;
                return io(&p, fs::OpenOptions::new().create(true).append(true).open(&p).map(|_| ()));
            }
            "rm" if args.first().is_some_and(|a| a == "-r") => return io(&path(1)?, fs::remove_dir_all(path(1)?)),
            "rm" => return io(&path(0)?, fs::remove_file(path(0)?)),
            "cp" => return io(&path(0)?, fs::copy(path(0)?, path(1)?).map(|_| ())),
            "mv" => return io(&path(0)?, fs::rename(path(0)?, path(1)?)),
            "free" => {
                for (n, k) in [("total", "MemTotal"), ("available", "MemAvailable"), ("swap", "SwapTotal"), ("swap free", "SwapFree")] {
                    writeln!(o, "{n:<10}{:>8} MB", sys::meminfo(k) / 1024).unwrap();
                }
            }
            "df" => {
                let (t, f) = sys::disk("/data");
                o = format!("/data  {} MB total, {} MB free", t >> 20, f >> 20);
            }
            "uptime" => o = text(Path::new("/proc/uptime"))?.split(' ').next().unwrap_or("").to_string() + " s",
            "uname" => {
                let rd = |f: &str| fs::read_to_string(format!("/proc/sys/kernel/{f}")).unwrap_or_default().trim().to_string();
                o = format!("{} {} {}", rd("ostype"), rd("osrelease"), std::env::consts::ARCH);
            }
            "id" => {
                let (u, g) = unsafe { (libc::getuid(), libc::getgid()) };
                o = format!("uid={u} gid={g}");
            }
            "date" => {
                let d = sys::date(sys::epoch());
                o = format!("{}-{:02}-{:02} {:02}:{:02}:{:02} UTC", d.year, d.month, d.day, d.hour, d.min, d.sec);
            }
            "ps" => {
                for e in fs::read_dir("/proc").map_err(|e| e.to_string())?.flatten() {
                    let n = e.file_name().to_string_lossy().to_string();
                    if n.parse::<u32>().is_err() {
                        continue;
                    }
                    let c = fs::read_to_string(e.path().join("cmdline")).unwrap_or_default().replace('\0', " ");
                    writeln!(o, "{n:>6}  {c}").unwrap();
                }
            }
            "ip" => self.start("/system/bin/opti-net", &["status".into()])?,
            "ping" | "dns" => self.start("/system/bin/opti-net", w)?,
            "get" => self.start("/system/bin/opti-dex", w)?,
            p if p.contains('/') => {
                let p = self.cwd.join(p).display().to_string();
                self.start(&p, args)?
            }
            c => return Err(format!("{c}: no such command, try help")),
        }
        Ok(o)
    }

    fn prompt(&self) -> String {
        format!("{} $ ", self.cwd.display())
    }

    fn enter(&mut self) {
        let l = std::mem::take(&mut self.line.s);
        self.line.cur = 0;
        self.out += &format!("{}{l}\n", self.prompt());
        if !l.trim().is_empty() {
            self.history.push(l.clone());
        }
        self.hist_at = self.history.len();
        let mut r = self.run(&l).unwrap_or_else(|e| e);
        if !r.is_empty() && !r.ends_with('\n') {
            r.push('\n');
        }
        self.print(&r);
    }

    fn recall(&mut self, step: isize) {
        let i = (self.hist_at as isize + step).clamp(0, self.history.len() as isize) as usize;
        self.hist_at = i;
        self.line = TextEdit::new(self.history.get(i).map_or("", |s| s));
    }
}

impl App for Term {
    fn waits(&self) -> Waits {
        Waits { fds: self.job.iter().map(|j| (j.out.as_raw_fd(), libc::POLLIN)).collect(), at: None }
    }

    fn woken(&mut self, _cx: &mut Ctx) -> bool {
        self.output();
        true
    }

    fn frame(&mut self, ui: &mut Ui, _cx: &mut Ctx) {
        const SZ: f32 = 13.0;
        const LH: f32 = SZ * 1.42;
        let (w, h) = ui.size;
        // A terminal is dark in both themes.
        ui.th = optikit::theme::DARK;
        ui.fill(R::new(0.0, 0.0, w, h), 0xff0a1214);
        match ui.input.key {
            Some(Key::Esc) if self.job.is_some() => self.stop(),
            // What is typed while a program runs waits for its end.
            Some(Key::Enter) if self.job.is_some() => {}
            Some(Key::Enter) => self.enter(),
            Some(Key::Up) => self.recall(-1),
            Some(Key::Down) => self.recall(1),
            _ => {
                if self.line.typing(ui.input, false) {
                    self.follow = true;
                }
            }
        }
        let px = (SZ * ui.dens).round() as u16;
        let pr = if self.job.is_some() { String::new() } else { self.prompt() };
        let all = format!("{}{pr}{}", self.out, self.line.s);
        let lines = font::wrap(Font::Mono, px, &all, (w - 24.0) * ui.dens);
        let area = R::new(0.0, 0.0, w, h);
        let content = lines.len() as f32 * LH + 20.0;
        if self.follow {
            self.scroll.off = content; // clamped by scroll()
            self.follow = false;
        }
        let off = ui.scroll(&mut self.scroll, area, content);
        let first = ((off - 10.0) / LH).max(0.0) as usize;
        let caret = self.out.len() + pr.len() + self.line.cur;
        for (i, &(a, b)) in lines.iter().enumerate().skip(first).take((h / LH) as usize + 2) {
            let y = 10.0 + i as f32 * LH - off;
            ui.text(12.0, y + SZ, Font::Mono, SZ, ui.th.ink, &all[a..b]);
            if caret >= a && (caret < b || (caret == b && lines.get(i + 1).is_none_or(|n| n.0 != b))) {
                let x = 12.0 + ui.width(Font::Mono, SZ, &all[a..caret]);
                ui.fill(R::new(x, y, 7.0, LH), optikit::raster::with_alpha(ui.th.mark, 0.8));
            }
        }
        if self.job.is_some() {
            let b = R::new(w - 60.0, h - 60.0, 48.0, 48.0);
            ui.card(b, 24.0, ui.th.surface);
            if ui.icon_button(b, Icon::Close, ui.th.danger) {
                self.stop();
            }
        }
        ui.wants_keyboard = true;
    }
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn splitting() {
        assert_eq!(words("echo  'a b' c\"d e\" ''"), ["echo", "a b", "cd e", ""]);
        assert!(words("   ").is_empty());
    }

    #[test]
    fn files_and_redirection() {
        let d = std::env::temp_dir().join(format!("term-{}", std::process::id()));
        fs::create_dir_all(&d).unwrap();
        let mut t = Term::new();
        t.cwd = d.clone();
        assert_eq!(t.run("echo привет > a").unwrap(), "");
        t.run("echo мир >> a").unwrap();
        assert_eq!(t.run("cat a").unwrap(), "привет\nмир\n");
        assert_eq!(t.run("grep мир a").unwrap(), "мир\n");
        t.run("mkdir x").unwrap();
        t.run("mv a x/b").unwrap();
        assert!(t.run("ls x").unwrap().ends_with("  b\n"));
        assert!(t.run("cat a").is_err());
        assert!(t.run("nope").unwrap_err().contains("no such command"));
        t.run("rm -r x").unwrap();
        // Programs run beside the window.
        t.run("/bin/echo one two > e").unwrap();
        while t.job.is_some() {
            t.output();
        }
        assert_eq!(t.run("cat e").unwrap(), "one two\n");
        t.run("/bin/ls nothing-here").unwrap();
        while t.job.is_some() {
            t.output();
        }
        assert!(t.out.contains("nothing-here") && t.out.contains("exit status: 2"), "{}", t.out);
        t.run("/bin/sleep 60").unwrap();
        t.stop();
        assert!(t.job.is_none());
        t.run("rm e").unwrap();
        fs::remove_dir(&d).unwrap();
    }
}
