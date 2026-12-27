//! Installed APKs. The untrusted file is parsed by `opti-dex inspect` running
//! as a throwaway user; init only sees four validated lines of its output.

use crate::sandbox::{Kind, Spawn};
use crate::{log, MEDIA};
use optikit::sys;
use std::fs;
use std::io::Read;
use std::os::fd::{AsRawFd, FromRawFd};

const LIST: &str = "/data/app/packages.list";
const FIRST_UID: u32 = 10100;
const NOBODY: u32 = 9999;

#[derive(Clone, Debug, PartialEq)]
pub struct Package {
    pub id: String,
    pub uid: u32,
    pub label: String,
    pub activity: String,
    /// `-` does not ask for the network, `0` the user said no, `1` allowed.
    pub net: char,
}

impl Package {
    pub fn apk(&self) -> String {
        format!("/data/app/{}.apk", self.id)
    }
}

pub struct Packages(Vec<Package>);

/// Java package syntax with at least one dot. This name becomes part of file
/// paths handled by root, so nothing else may pass.
pub fn valid_id(s: &str) -> bool {
    let part = |p: &str| {
        p.starts_with(|c: char| c.is_ascii_alphabetic())
            && p.chars().all(|c| c.is_ascii_alphanumeric() || c == '_')
    };
    s.len() <= 128 && s.contains('.') && s.split('.').all(part)
}

fn valid_class(s: &str) -> bool {
    !s.is_empty() && s.len() < 256 && s.chars().all(|c| c.is_ascii_alphanumeric() || "._$".contains(c))
}

fn parse(text: &str) -> Vec<Package> {
    text.lines()
        .filter_map(|l| {
            let mut f = l.split('\t');
            let p = Package {
                id: f.next()?.into(),
                uid: f.next()?.parse().ok()?,
                label: f.next()?.into(),
                activity: f.next()?.into(),
                net: f.next().and_then(|n| n.chars().next()).filter(|c| "01".contains(*c)).unwrap_or('-'),
            };
            (valid_id(&p.id) && p.uid >= FIRST_UID && valid_class(&p.activity)).then_some(p)
        })
        .collect()
}

impl Packages {
    pub fn load() -> Self {
        Packages(parse(&fs::read_to_string(LIST).unwrap_or_default()))
    }

    pub fn get(&self, id: &str) -> Option<&Package> {
        self.0.iter().find(|p| p.id == id)
    }

    /// Package, label and network permission for the shell.
    pub fn listing(&self) -> String {
        self.0.iter().map(|p| format!("{}\t{}\t{}\n", p.id, p.label, p.net)).collect()
    }

    pub fn set_net(&mut self, id: &str, on: bool) {
        let Some(p) = self.0.iter_mut().find(|p| p.id == id && p.net != '-') else { return };
        p.net = if on { '1' } else { '0' };
        if let Err(e) = self.save() {
            log(&format!("package list: {e}"));
        }
    }

    fn save(&self) -> std::io::Result<()> {
        let row = |p: &Package| format!("{}\t{}\t{}\t{}\t{}\n", p.id, p.uid, p.label, p.activity, p.net);
        let s: String = self.0.iter().map(row).collect();
        let tmp = format!("{LIST}.tmp");
        fs::write(&tmp, s)?;
        fs::File::open(&tmp)?.sync_all()?;
        fs::rename(tmp, LIST)
    }

    pub fn install(&mut self, path: &str) -> Result<Package, String> {
        let err = |e: std::io::Error| e.to_string();
        let mut file = fs::File::open(path).map_err(err)?;
        // Check what was actually opened: the path came from an app, and root
        // must not be talked into copying somebody else's private file.
        let real = fs::read_link(format!("/proc/self/fd/{}", file.as_raw_fd())).map_err(err)?;
        if !real.starts_with("/data/media") {
            return Err("not in shared storage".into());
        }
        let out = inspect(&file)?;
        let mut l = out.lines();
        let (Some(id), Some(label), Some(activity)) = (l.next(), l.next(), l.next()) else {
            return Err("not a valid APK".into());
        };
        if let Some(e) = id.strip_prefix("error: ") {
            return Err(e.into());
        }
        if !valid_id(id) || !valid_class(activity) {
            return Err("bad package or activity name".into());
        }
        let label: String = label.chars().filter(|c| !c.is_control()).take(40).collect();
        let uid = match self.get(id) {
            Some(p) => p.uid,
            None => self.0.iter().map(|p| p.uid + 1).max().unwrap_or(FIRST_UID),
        };
        // An update does not undo what the user decided.
        let net = match (l.next(), self.get(id).map(|p| p.net)) {
            (Some("1"), Some('0')) => '0',
            (Some("1"), _) => '1',
            _ => '-',
        };
        let p = Package { id: id.into(), uid, label, activity: activity.into(), net };
        let tmp = format!("{}.tmp", p.apk());
        use std::io::Seek;
        file.rewind().map_err(err)?;
        let mut dst = fs::File::create(&tmp).map_err(err)?;
        std::io::copy(&mut file, &mut dst).and_then(|_| dst.sync_all()).map_err(err)?;
        fs::rename(&tmp, p.apk()).map_err(err)?;
        self.0.retain(|q| q.id != p.id);
        self.0.push(p.clone());
        self.save().map_err(err)?;
        log(&format!("installed {} as uid {}", p.id, p.uid));
        Ok(p)
    }

    pub fn uninstall(&mut self, id: &str) {
        let Some(p) = self.get(id).cloned() else { return };
        self.0.retain(|q| q.id != p.id);
        if let Err(e) = self.save() {
            log(&format!("package list: {e}"));
        }
        let _ = fs::remove_file(p.apk());
        let _ = fs::remove_dir_all(format!("/data/data/{}", p.id));
        log(&format!("removed {id}"));
    }
}

fn inspect(apk: &fs::File) -> Result<String, String> {
    let mut p = [0i32; 2];
    if unsafe { libc::pipe2(p.as_mut_ptr(), libc::O_CLOEXEC) } != 0 {
        return Err("pipe".into());
    }
    let (rd, wr) = unsafe { (fs::File::from_raw_fd(p[0]), fs::File::from_raw_fd(p[1])) };
    let s = Spawn {
        kind: Kind::App,
        argv: vec!["/system/bin/opti-dex".into(), "inspect".into()],
        uid: NOBODY,
        groups: vec![MEDIA],
        home: "/".into(),
        cgroup: None,
        stdio: Some((apk.as_raw_fd(), wr.as_raw_fd())),
    };
    let pid = s.start().map_err(|e| e.to_string())?;
    drop(wr);
    let end = sys::now_ms() + 10_000;
    let mut out = Vec::new();
    let mut buf = [0u8; 4096];
    let mut rd = rd;
    loop {
        let left = end.saturating_sub(sys::now_ms());
        if !sys::poll(&[rd.as_raw_fd()], Some(left))[0] || out.len() > 65536 {
            unsafe { libc::kill(pid, libc::SIGKILL) };
            break;
        }
        match rd.read(&mut buf) {
            Ok(n) if n > 0 => out.extend_from_slice(&buf[..n]),
            _ => break,
        }
    }
    unsafe { libc::waitpid(pid, std::ptr::null_mut(), 0) };
    String::from_utf8(out).map_err(|_| "bad inspector output".into())
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn package_names() {
        for ok in ["org.opti.demo", "a.b", "com.x_1.Y2"] {
            assert!(valid_id(ok), "{ok}");
        }
        for bad in ["settings", "../etc", "a..b", ".a.b", "a.b/", "a.b\tc", "1a.b", "a.б", "", "a.b\n"] {
            assert!(!valid_id(bad), "{bad:?}");
        }
    }

    #[test]
    fn list_round_trip_skips_damaged_lines() {
        let t = "org.a.b\t10100\tДемо\torg.a.b.Main\nbroken\norg.c.d\t0\tx\ty\norg.e.f\t10101\tx\ty\t0\n";
        let p = parse(t);
        assert_eq!(p.len(), 2);
        assert_eq!((p[0].label.as_str(), p[0].net, p[1].net), ("Демо", '-', '0'));
    }
}
