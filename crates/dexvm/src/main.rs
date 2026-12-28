//! `opti-dex inspect` reads an APK from stdin and prints its package, label,
//! launcher activity and whether it asks for the network (1 or -).
//! `opti-dex run <apk> <activity>` runs it. `opti-dex get <url>` writes what
//! is there to standard output, with the framework's own HTTP client.
//! Built with the feature "preview" there is also:
//! `opti-dex exec <framework.dex> <app.dex> <class>` calls the class's static
//! `test()` and prints what it logs; tools/test-framework.sh uses it.
//! `opti-dex preview <framework.dex> <apk> <command>...` runs an app without
//! the system, see preview.rs. `opti-dex check <framework.dex> <apk>` lists
//! what the app would miss, see check.rs.

mod apk;
#[cfg(feature = "preview")]
mod check;
mod dex;
mod files;
mod host;
mod images;
mod interp;
mod native;
mod net;
mod streams;
mod threads;
#[cfg(feature = "preview")]
mod preview;
mod reflect;
mod res;
mod sql;
mod stock;
mod vm;

use std::io::Read;

fn inspect() -> Result<(), String> {
    let mut b = Vec::new();
    std::io::stdin().take(512 << 20).read_to_end(&mut b).map_err(|e| e.to_string())?;
    let z = apk::Zip::new(b)?;
    if !z.has("classes.dex") {
        return Err("the APK contains no code".into());
    }
    let m = apk::manifest(&z, &res::Screen::default())?;
    let net = m.permissions.iter().any(|p| p == "android.permission.INTERNET");
    println!("{}\n{}\n{}\n{}", m.package, m.label.replace(['\n', '\t'], " "), m.activity, if net { "1" } else { "-" });
    Ok(())
}

#[cfg(feature = "preview")]
fn exec(core: &str, app: &str, class: &str) -> Result<(), String> {
    let rd = |p: &str| std::fs::read(p).map_err(|e| format!("{p}: {e}"));
    let mut vm = vm::load(rd(core)?, vec![rd(app)?])?;
    vm.host.console = true;
    vm.host.screen.lang = "en".into();
    vm.host.dens = 2.0;
    vm.begin();
    let r = vm.call_static(&format!("L{class};"), "test", "()V", &[]);
    eprintln!("{} collections", vm.collections);
    r.map(|_| ()).map_err(|e| vm.describe(e))
}

/// Runs opti.Get in the framework.
fn get(url: &str) -> Result<(), String> {
    let core = std::env::var("OPTI_CORE").unwrap_or(host::CORE.into());
    let mut vm = vm::load(std::fs::read(&core).map_err(|e| format!("{core}: {e}"))?, vec![])?;
    vm.host.console = true;
    vm.begin();
    let u = vm.string(url);
    match vm.call_static("Lopti/Get;", "main", "(Ljava/lang/String;)Z", &[u]) {
        Ok(1) => Ok(()),
        // It has said why.
        Ok(_) => std::process::exit(1),
        Err(e) => Err(vm.describe(e)),
    }
}

fn main() {
    let a: Vec<String> = std::env::args().skip(1).collect();
    let r = match a.iter().map(String::as_str).collect::<Vec<_>>()[..] {
        ["inspect"] => {
            if let Err(e) = inspect() {
                println!("error: {e}");
            }
            Ok(())
        }
        #[cfg(feature = "preview")]
        ["preview", core, apk, ref script @ ..] => preview::run(core, apk, script),
        #[cfg(feature = "preview")]
        ["check", core, apk] => check::run(core, apk, None),
        #[cfg(feature = "preview")]
        ["check", core, apk, package] => check::run(core, apk, Some(package)),
        #[cfg(feature = "preview")]
        ["exec", core, app, class] => exec(core, app, class),
        ["get", url] => get(url),
        ["run", apk, activity] => host::run(apk, activity),
        _ => Err("usage: opti-dex inspect | run <apk> <activity> | get <url>".into()),
    };
    if let Err(e) = r {
        for l in e.lines() {
            optikit::log!("opti-dex: {l}");
        }
        std::process::exit(1);
    }
}
