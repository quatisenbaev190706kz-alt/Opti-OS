//! PID 1. The only process that stays root: it mounts filesystems, starts the
//! shell and starts, freezes and stops apps on the shell's request.

mod packages;
mod sandbox;

use optikit::proto::{self, InitEvt, InitMsg};
use optikit::sys::{self, Conn};
use sandbox::{Kind, Spawn};
use std::collections::HashMap;
use std::ffi::CString;
use std::fs;
use std::io::Write;
use std::os::fd::{AsRawFd, FromRawFd, OwnedFd};
use std::os::unix::fs::{chown, MetadataExt, PermissionsExt};

pub const SYSTEM: u32 = 1000;
pub const GRAPHICS: u32 = 1003;
pub const INPUT: u32 = 1004;
pub const MEDIA: u32 = 1015;
/// opti-net
pub const NET: u32 = 1073;
/// Members may see other users' processes in /proc.
pub const READPROC: u32 = 3009;

/// Users of the built-in apps start here.
const FIRST_APP: u32 = 10001;

const CG: &str = "/sys/fs/cgroup/apps";

pub fn log(s: &str) {
    if let Ok(mut f) = fs::OpenOptions::new().write(true).open("/dev/kmsg") {
        // One write is one record; writeln! would make several.
        let _ = f.write_all(format!("<6>init: {s}\n").as_bytes());
    }
}

fn mount(src: &str, dst: &str, fs: &str, flags: libc::c_ulong, opts: &str) -> std::io::Result<()> {
    let _ = std::fs::create_dir_all(dst);
    let [s, d, f, o] = [src, dst, fs, opts].map(|s| CString::new(s).unwrap());
    let r = unsafe { libc::mount(s.as_ptr(), d.as_ptr(), f.as_ptr(), flags, o.as_ptr() as *const _) };
    sys::cvt(r as i64).map(|_| ())
}

fn write(path: &str, v: &str) {
    if let Err(e) = fs::write(path, v) {
        log(&format!("write {path}: {e}"));
    }
}

fn dir(path: &str, uid: u32, gid: u32, mode: u32) {
    let _ = fs::create_dir_all(path);
    let _ = chown(path, Some(uid), Some(gid));
    let _ = fs::set_permissions(path, fs::Permissions::from_mode(mode));
}

/// Gives files that came with the disk image to the media group. What apps
/// create belongs to it already and is skipped.
fn adopt_media(dir: &str) {
    for e in fs::read_dir(dir).into_iter().flatten().flatten() {
        let (Ok(m), Some(path)) = (e.metadata(), e.path().to_str().map(String::from)) else { continue };
        if m.gid() == MEDIA || m.is_symlink() {
            continue;
        }
        let r = chown(&path, None, Some(MEDIA))
            .and_then(|_| fs::set_permissions(&path, fs::Permissions::from_mode(if m.is_dir() { 0o2775 } else { 0o664 })));
        if let Err(e) = r {
            log(&format!("{path}: {e}"));
        }
        if m.is_dir() {
            adopt_media(&path);
        }
    }
}

fn mounts() {
    use libc::{MS_NODEV, MS_NOEXEC, MS_NOSUID};
    let safe = MS_NODEV | MS_NOEXEC | MS_NOSUID;
    let must = |r: std::io::Result<()>, what: &str| {
        if let Err(e) = r {
            log(&format!("mount {what}: {e}"));
        }
    };
    must(mount("devtmpfs", "/dev", "devtmpfs", MS_NOSUID, "mode=755"), "/dev");
    must(mount("proc", "/proc", "proc", safe, &format!("hidepid=2,gid={READPROC}")), "/proc");
    must(mount("sysfs", "/sys", "sysfs", safe, ""), "/sys");
    must(mount("cgroup2", "/sys/fs/cgroup", "cgroup2", safe, ""), "cgroup2");
    must(mount("tmpfs", "/tmp", "tmpfs", MS_NODEV | MS_NOSUID, "mode=1777,size=16m"), "/tmp");
    // The shell creates its own socket here; sticky, so it cannot touch ours.
    dir("/dev/socket", 0, SYSTEM, 0o1775);

    write("/sys/fs/cgroup/cgroup.subtree_control", "+memory +pids +cpu");
    let _ = fs::create_dir(CG);
    write("/sys/fs/cgroup/apps/cgroup.subtree_control", "+memory +pids +cpu");

    let disk = mount("/dev/vda", "/data", "ext4", libc::MS_NOATIME | MS_NODEV | MS_NOSUID, "");
    if let Err(e) = disk {
        log(&format!("no data disk ({e}); changes will be lost on power off"));
        must(mount("tmpfs", "/data", "tmpfs", MS_NODEV | MS_NOSUID, "mode=755"), "/data");
    }
    dir("/data", 0, 0, 0o755);
    dir("/data/system", SYSTEM, SYSTEM, 0o700);
    dir("/data/app", 0, 0, 0o755);
    dir("/data/data", 0, 0, 0o711);
    // Extra certificate authorities, as PEM files; see README.md.
    dir("/data/misc", 0, 0, 0o755);
    dir("/data/misc/cacerts", 0, 0, 0o755);
    dir("/data/media", 0, MEDIA, 0o2775);
    adopt_media("/data/media");
}

/// Compressed swap in RAM, half the size of memory.
fn zram() -> std::io::Result<()> {
    let size = sys::meminfo("MemTotal") * 1024 / 2 & !4095;
    write("/sys/block/zram0/comp_algorithm", "lz4");
    fs::write("/sys/block/zram0/disksize", size.to_string())?;
    // Swap header, as mkswap writes it: version 1, last page, signature.
    let mut h = vec![0u8; 4096];
    h[1024..1028].copy_from_slice(&1u32.to_ne_bytes());
    h[1028..1032].copy_from_slice(&((size / 4096 - 1) as u32).to_ne_bytes());
    h[4086..4096].copy_from_slice(b"SWAPSPACE2");
    fs::OpenOptions::new().write(true).open("/dev/zram0")?.write_all(&h)?;
    sys::cvt(unsafe { libc::syscall(libc::SYS_swapon, c"/dev/zram0".as_ptr(), 0) } as i64)?;
    write("/proc/sys/vm/swappiness", "100");
    write("/proc/sys/vm/page-cluster", "0");
    Ok(())
}

fn grant(prefix: &str, dirname: &str, gid: u32) {
    for e in fs::read_dir(dirname).into_iter().flatten().flatten() {
        if e.file_name().to_string_lossy().starts_with(prefix) {
            let _ = chown(e.path(), Some(0), Some(gid));
            let _ = fs::set_permissions(e.path(), fs::Permissions::from_mode(0o660));
        }
    }
}

struct Init {
    shell: i32,
    shell_started: u64,
    crashes: u32,
    /// opti-net, and when it started
    net: (i32, u64),
    conn: Option<Conn>,
    apps: HashMap<i32, String>,
    pkgs: packages::Packages,
}

impl Init {
    fn emit(&self, e: InitEvt) {
        if let Some(c) = &self.conn {
            let _ = proto::send(c, &e, None);
        }
    }

    fn start_shell(&mut self) {
        let s = Spawn {
            kind: Kind::Shell,
            argv: vec!["/system/bin/opti-shell".into()],
            uid: SYSTEM,
            groups: vec![GRAPHICS, INPUT, MEDIA, READPROC],
            home: "/data/system".into(),
            cgroup: None,
            stdio: None,
        };
        match s.start() {
            Ok(pid) => {
                self.shell = pid;
                self.shell_started = sys::now_ms();
            }
            Err(e) => log(&format!("shell: {e}")),
        }
    }

    fn start_net(&mut self) {
        // The built-in apps that may use the network.
        let users = proto::BUILTIN.iter().enumerate().filter(|b| *b.1 == "term").map(|b| (FIRST_APP + b.0 as u32).to_string());
        let s = Spawn {
            kind: Kind::Net,
            argv: ["/system/bin/opti-net".to_string(), "serve".into()].into_iter().chain(users).collect(),
            uid: NET,
            groups: vec![SYSTEM], // for its socket in /dev/socket
            home: "/".into(),
            cgroup: None,
            stdio: None,
        };
        match s.start() {
            Ok(pid) => self.net = (pid, sys::now_ms()),
            Err(e) => log(&format!("opti-net: {e}")),
        }
    }

    fn launch(&mut self, app: &str) -> std::io::Result<i32> {
        let home = format!("/data/data/{app}");
        let (uid, argv, groups) = if let Some(i) = proto::BUILTIN.iter().position(|b| *b == app) {
            let groups = match app {
                "files" | "notes" | "term" => vec![MEDIA],
                "monitor" => vec![READPROC],
                _ => vec![],
            };
            (FIRST_APP + i as u32, vec!["/system/bin/opti-apps".to_string(), app.into()], groups)
        } else if let Some(p) = self.pkgs.get(app) {
            (p.uid, vec!["/system/bin/opti-dex".into(), "run".into(), p.apk(), p.activity.clone()], vec![])
        } else {
            return Err(std::io::Error::new(std::io::ErrorKind::NotFound, "unknown app"));
        };
        dir(&home, uid, uid, 0o700);
        let cgroup = format!("{CG}/{app}");
        let _ = fs::create_dir(&cgroup);
        write(&format!("{cgroup}/pids.max"), "64");
        let s = Spawn { kind: Kind::App, argv, uid, groups, home, cgroup: Some(cgroup), stdio: None };
        s.start()
    }

    fn freeze(&self, pid: i32, on: bool) {
        if let Some(app) = self.apps.get(&pid) {
            write(&format!("{CG}/{app}/cgroup.freeze"), if on { "1" } else { "0" });
            // Frozen apps are the first to go when memory runs out.
            write(&format!("/proc/{pid}/oom_score_adj"), if on { "900" } else { "0" });
        }
    }

    fn kill_app(&self, pid: i32) {
        if self.apps.contains_key(&pid) {
            unsafe { libc::kill(pid, libc::SIGKILL) };
        }
    }

    fn handle(&mut self, m: InitMsg) {
        match m {
            InitMsg::Launch { app } => {
                if self.apps.values().any(|a| *a == app) {
                    return; // one process per app
                }
                match self.launch(&app) {
                    Ok(pid) => {
                        self.apps.insert(pid, app.clone());
                        self.emit(InitEvt::Launched { app, pid });
                    }
                    Err(e) => log(&format!("launch {app}: {e}")),
                }
            }
            InitMsg::Kill { pid } => self.kill_app(pid),
            InitMsg::Freeze { pid, on } => self.freeze(pid, on),
            InitMsg::Install { path } => {
                let e = match self.pkgs.install(&path) {
                    Ok(p) => InitEvt::Installed { ok: true, app: p.id, text: p.label },
                    Err(e) => InitEvt::Installed { ok: false, app: String::new(), text: e },
                };
                self.emit(e);
                self.emit(InitEvt::Packages { list: self.pkgs.listing() });
            }
            InitMsg::Uninstall { app } => {
                if let Some((&pid, _)) = self.apps.iter().find(|(_, a)| **a == app) {
                    self.kill_app(pid);
                }
                self.pkgs.uninstall(&app);
                self.emit(InitEvt::Packages { list: self.pkgs.listing() });
            }
            InitMsg::SetNet { app, on } => {
                self.pkgs.set_net(&app, on);
                // Connections it already has must not outlive the permission.
                if let Some((&pid, _)) = self.apps.iter().find(|(_, a)| !on && **a == app) {
                    self.kill_app(pid);
                }
                self.emit(InitEvt::Packages { list: self.pkgs.listing() });
            }
            InitMsg::PowerOff {} => self.halt(libc::RB_POWER_OFF),
            InitMsg::Reboot {} => self.halt(libc::RB_AUTOBOOT),
        }
    }

    fn halt(&self, how: i32) -> ! {
        log("shutting down");
        unsafe {
            libc::kill(-1, libc::SIGTERM);
            libc::usleep(200_000);
            libc::kill(-1, libc::SIGKILL);
            while libc::waitpid(-1, std::ptr::null_mut(), 0) > 0 {}
            libc::sync();
            if libc::umount(c"/data".as_ptr()) != 0 {
                log(&format!("umount /data: {}", std::io::Error::last_os_error()));
            }
            libc::reboot(how);
        }
        panic!("reboot failed")
    }

    fn reap(&mut self) {
        loop {
            let mut st = 0;
            let pid = unsafe { libc::waitpid(-1, &mut st, libc::WNOHANG) };
            if pid <= 0 {
                return;
            }
            if let Some(app) = self.apps.remove(&pid) {
                let _ = fs::remove_dir(format!("{CG}/{app}"));
                log(&format!("{app} (pid {pid}) exited, status {st:#x}"));
                self.emit(InitEvt::Exited { pid, status: st });
            } else if pid == self.net.0 {
                log(&format!("opti-net exited, status {st:#x}; restarting"));
                if sys::now_ms() - self.net.1 < 5000 {
                    std::thread::sleep(std::time::Duration::from_millis(500));
                }
                self.start_net();
            } else if pid == self.shell {
                log(&format!("shell exited, status {st:#x}; restarting"));
                self.conn = None;
                self.apps.keys().for_each(|&p| {
                    unsafe { libc::kill(p, libc::SIGKILL) };
                });
                let quick = sys::now_ms() - self.shell_started < 5000;
                self.crashes = if quick { self.crashes + 1 } else { 0 };
                std::thread::sleep(std::time::Duration::from_millis(200 << self.crashes.min(6)));
                self.start_shell();
            }
        }
    }
}

fn main() {
    if std::process::id() != 1 {
        eprintln!("init must run as PID 1");
        std::process::exit(1);
    }
    unsafe { libc::umask(0o022) };
    mounts();
    if let Err(e) = zram() {
        log(&format!("zram: {e}"));
    }
    grant("card", "/dev/dri", GRAPHICS);
    grant("event", "/dev/input", INPUT);

    let sigs = unsafe {
        let mut set: libc::sigset_t = std::mem::zeroed();
        libc::sigemptyset(&mut set);
        libc::sigaddset(&mut set, libc::SIGCHLD);
        libc::sigprocmask(libc::SIG_BLOCK, &set, std::ptr::null_mut());
        OwnedFd::from_raw_fd(libc::signalfd(-1, &set, libc::SFD_CLOEXEC | libc::SFD_NONBLOCK))
    };
    let sock = sys::listen(proto::INIT_SOCK, 0o660).expect("init socket");
    let _ = chown(proto::INIT_SOCK, Some(0), Some(SYSTEM));

    let mut init = Init {
        shell: 0,
        shell_started: 0,
        crashes: 0,
        net: (0, 0),
        conn: None,
        apps: HashMap::new(),
        pkgs: packages::Packages::load(),
    };
    // Only opti-net may send pings; it hands out ready sockets.
    write("/proc/sys/net/ipv4/ping_group_range", &format!("{NET} {NET}"));
    init.start_net();
    init.start_shell();

    loop {
        let mut fds = vec![sigs.as_raw_fd(), sock.as_raw_fd()];
        fds.extend(init.conn.as_ref().map(|c| c.0.as_raw_fd()));
        let ready = sys::poll(&fds, None);
        if ready[0] {
            let mut b = [0u8; 128];
            while unsafe { libc::read(sigs.as_raw_fd(), b.as_mut_ptr() as *mut _, 128) } > 0 {}
            init.reap();
        }
        if ready[1] {
            if let Ok(c) = sys::accept(&sock) {
                match c.peer() {
                    Ok((pid, SYSTEM)) if pid == init.shell => {
                        init.conn = Some(c);
                        init.emit(InitEvt::Packages { list: init.pkgs.listing() });
                    }
                    p => log(&format!("refused control connection from {p:?}")),
                }
            }
        }
        if ready.get(2) == Some(&true) {
            let msg = init.conn.as_ref().and_then(|c| c.recv().ok().flatten());
            match msg {
                Some((b, _)) => match proto::decode::<InitMsg>(&b) {
                    Some(m) => init.handle(m),
                    None => log("malformed request from the shell"),
                },
                None => init.conn = None,
            }
        }
    }
}
