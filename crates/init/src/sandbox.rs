//! Starting processes with exactly the rights they need.

use optikit::sys::cvt;
use std::ffi::CString;
use std::io;

#[derive(Clone, Copy, PartialEq)]
pub enum Kind {
    Shell,
    /// opti-net: the real network and the right to configure it.
    Net,
    App,
}

pub struct Spawn {
    pub kind: Kind,
    pub argv: Vec<String>,
    pub uid: u32,
    pub groups: Vec<u32>,
    pub home: String,
    pub cgroup: Option<String>,
    /// (stdin, stdout); /dev/null otherwise. stderr goes to the kernel log.
    pub stdio: Option<(i32, i32)>,
}

/// System calls no app has a use for; each has been a way out of a sandbox.
const DENIED: [libc::c_long; 25] = [
    libc::SYS_mount,
    libc::SYS_umount2,
    libc::SYS_pivot_root,
    libc::SYS_chroot,
    libc::SYS_unshare,
    libc::SYS_setns,
    libc::SYS_ptrace,
    libc::SYS_process_vm_readv,
    libc::SYS_process_vm_writev,
    libc::SYS_bpf,
    libc::SYS_perf_event_open,
    libc::SYS_userfaultfd,
    libc::SYS_keyctl,
    libc::SYS_add_key,
    libc::SYS_request_key,
    libc::SYS_init_module,
    libc::SYS_finit_module,
    libc::SYS_delete_module,
    libc::SYS_kexec_load,
    libc::SYS_reboot,
    libc::SYS_swapon,
    libc::SYS_swapoff,
    libc::SYS_open_by_handle_at,
    libc::SYS_io_uring_setup,
    libc::SYS_personality,
];

#[cfg(target_arch = "aarch64")]
const AUDIT_ARCH: u32 = 0xc00000b7;
#[cfg(target_arch = "x86_64")]
const AUDIT_ARCH: u32 = 0xc000003e;

pub fn filter() -> Vec<libc::sock_filter> {
    let op = |code: u32, jt, jf, k| libc::sock_filter { code: code as u16, jt, jf, k };
    let (ld, jeq, ret) = (
        libc::BPF_LD | libc::BPF_W | libc::BPF_ABS,
        libc::BPF_JMP | libc::BPF_JEQ | libc::BPF_K,
        libc::BPF_RET | libc::BPF_K,
    );
    // seccomp_data: nr at offset 0, arch at offset 4
    let mut p = vec![op(ld, 0, 0, 4), op(jeq, 1, 0, AUDIT_ARCH), op(ret, 0, 0, libc::SECCOMP_RET_KILL_PROCESS), op(ld, 0, 0, 0)];
    for (i, nr) in DENIED.iter().enumerate() {
        p.push(op(jeq, (DENIED.len() - i) as u8, 0, *nr as u32));
    }
    p.push(op(ret, 0, 0, libc::SECCOMP_RET_ALLOW));
    p.push(op(ret, 0, 0, libc::SECCOMP_RET_ERRNO | libc::EPERM as u32));
    p
}

const CAP_NET_BIND_SERVICE: u32 = 10;
const CAP_NET_ADMIN: u32 = 12;

/// Drops every capability except the listed ones, which survive execve.
fn keep_capabilities(caps: &[u32]) -> io::Result<()> {
    let mask = caps.iter().fold(0u32, |m, c| m | 1 << c);
    // capget(2): version 3, this process; effective, permitted, inheritable, twice.
    let header = [0x2008_0522u32, 0];
    let data = [mask, mask, mask, 0, 0, 0];
    cvt(unsafe { libc::syscall(libc::SYS_capset, header.as_ptr(), data.as_ptr()) } as i64)?;
    for c in caps {
        cvt(unsafe { libc::prctl(libc::PR_CAP_AMBIENT, libc::PR_CAP_AMBIENT_RAISE, *c as libc::c_ulong, 0, 0) } as i64)?;
    }
    Ok(())
}

impl Spawn {
    pub fn start(&self) -> io::Result<i32> {
        let argv: Vec<CString> = self.argv.iter().map(|a| CString::new(a.as_str())).collect::<Result<_, _>>()?;
        let mut ptrs: Vec<_> = argv.iter().map(|a| a.as_ptr()).collect();
        ptrs.push(std::ptr::null());
        // init has a single thread, so ordinary code is safe after fork.
        match cvt(unsafe { libc::fork() } as i64)? {
            0 => {
                let e = self.child(&ptrs);
                crate::log(&format!("{}: {}", self.argv.join(" "), e));
                unsafe { libc::_exit(127) }
            }
            pid => Ok(pid as i32),
        }
    }

    fn child(&self, argv: &[*const libc::c_char]) -> io::Error {
        match self.confine() {
            Ok(()) => {
                let env = [c"PATH=/system/bin".as_ptr(), std::ptr::null()];
                unsafe { libc::execve(argv[0], argv.as_ptr(), env.as_ptr()) };
                io::Error::last_os_error()
            }
            Err(e) => e,
        }
    }

    fn confine(&self) -> io::Result<()> {
        let c = |r: i32| cvt(r as i64);
        unsafe {
            libc::setsid();
            let null = c(libc::open(c"/dev/null".as_ptr(), libc::O_RDWR))? as i32;
            let kmsg = c(libc::open(c"/dev/kmsg".as_ptr(), libc::O_WRONLY))? as i32;
            let (i, o) = self.stdio.unwrap_or((null, null));
            c(libc::dup2(i, 0))?;
            c(libc::dup2(o, 1))?;
            c(libc::dup2(kmsg, 2))?;
            cvt(libc::syscall(libc::SYS_close_range, 3u32, u32::MAX, 0u32) as i64)?;

            let adj = if self.kind == Kind::App { "0" } else { "-800" };
            std::fs::write("/proc/self/oom_score_adj", adj)?;
            if let Some(g) = &self.cgroup {
                std::fs::write(format!("{g}/cgroup.freeze"), "0")?;
                std::fs::write(format!("{g}/cgroup.procs"), "0")?;
            }
            if self.kind == Kind::App {
                // An empty network namespace: the only way out is a socket
                // that opti-net gives to apps with the permission.
                c(libc::unshare(libc::CLONE_NEWNET | libc::CLONE_NEWIPC | libc::CLONE_NEWUTS))?;
            }
            let core = libc::rlimit { rlim_cur: 0, rlim_max: 0 };
            c(libc::setrlimit(libc::RLIMIT_CORE, &core))?;
            let n = if self.kind == Kind::Net { 1024 } else { 256 };
            let files = libc::rlimit { rlim_cur: n, rlim_max: n };
            c(libc::setrlimit(libc::RLIMIT_NOFILE, &files))?;

            c(libc::setgroups(self.groups.len() as _, self.groups.as_ptr()))?;
            c(libc::setresgid(self.uid, self.uid, self.uid))?;
            if self.kind == Kind::Net {
                c(libc::prctl(libc::PR_SET_KEEPCAPS, 1, 0, 0, 0))?;
            }
            c(libc::setresuid(self.uid, self.uid, self.uid))?;
            if self.kind == Kind::Net {
                keep_capabilities(&[CAP_NET_BIND_SERVICE, CAP_NET_ADMIN])?;
            }
            // Files land in shared storage readable and writable by the group.
            libc::umask(0o002);
            let home = CString::new(self.home.as_str())?;
            c(libc::chdir(home.as_ptr()))?;
            c(libc::prctl(libc::PR_SET_NO_NEW_PRIVS, 1, 0, 0, 0))?;
            if self.kind != Kind::Shell {
                let mut f = filter();
                let prog = libc::sock_fprog { len: f.len() as u16, filter: f.as_mut_ptr() };
                c(libc::prctl(libc::PR_SET_SECCOMP, libc::SECCOMP_MODE_FILTER, &prog as *const _))?;
            }
            let mut none: libc::sigset_t = std::mem::zeroed();
            libc::sigemptyset(&mut none);
            libc::sigprocmask(libc::SIG_SETMASK, &none, std::ptr::null_mut());
        }
        Ok(())
    }
}

#[cfg(test)]
mod tests {
    use super::*;

    /// Runs the BPF program on one system call and returns the verdict.
    fn verdict(p: &[libc::sock_filter], arch: u32, nr: u32) -> u32 {
        let (mut pc, mut acc) = (0usize, 0u32);
        loop {
            let i = &p[pc];
            pc += 1;
            match i.code as u32 & 7 {
                libc::BPF_LD => acc = if i.k == 4 { arch } else { nr },
                libc::BPF_JMP => pc += if acc == i.k { i.jt } else { i.jf } as usize,
                libc::BPF_RET => return i.k,
                c => panic!("class {c}"),
            }
        }
    }

    #[test]
    fn filter_blocks_exactly_the_listed_calls() {
        let p = filter();
        for nr in 0..600 {
            let want = if DENIED.contains(&nr) {
                libc::SECCOMP_RET_ERRNO | libc::EPERM as u32
            } else {
                libc::SECCOMP_RET_ALLOW
            };
            assert_eq!(verdict(&p, AUDIT_ARCH, nr as u32), want, "syscall {nr}");
        }
        assert_eq!(verdict(&p, 0x4000_0003, 1), libc::SECCOMP_RET_KILL_PROCESS);
    }
}
