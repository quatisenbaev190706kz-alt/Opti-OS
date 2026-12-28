//! `opti-dex inspect` reads an APK from stdin and prints its package, label
//! and launcher activity. `opti-dex run <apk> <activity>` runs it.
//! Built with the feature "preview" there is also:
//! `opti-dex exec <framework.dex> <app.dex> <class>` calls the class's static
//! `test()` and prints what it logs; tools/test-framework.sh uses it.
//! `opti-dex preview <framework.dex> <apk> <command>...` runs an app without
//! the system, see preview.rs.

mod apk;
mod attrs;
mod dex;
mod host;
mod interp;
mod native;
mod threads;
#[cfg(feature = "preview")]
mod preview;
mod vm;

use std::io::Read;

fn inspect() -> Result<(), String> {
    let mut b = Vec::new();
    std::io::stdin().take(512 << 20).read_to_end(&mut b).map_err(|e| e.to_string())?;
    let z = apk::Zip::new(b)?;
    if !z.has("classes.dex") {
        return Err("the APK contains no code".into());
    }
    let m = apk::manifest(&z, "ru")?;
    println!("{}\n{}\n{}", m.package, m.label.replace(['\n', '\t'], " "), m.activity);
    Ok(())
}

#[cfg(feature = "preview")]
fn exec(core: &str, app: &str, class: &str) -> Result<(), String> {
    let rd = |p: &str| std::fs::read(p).map_err(|e| format!("{p}: {e}"));
    let mut vm = vm::load(rd(core)?, vec![rd(app)?])?;
    vm.host.console = true;
    vm.host.lang = "en".into();
    vm.host.dens = 2.0;
    vm.begin();
    let r = vm.call_static(&format!("L{class};"), "test", "()V", &[]);
    eprintln!("{} collections", vm.collections);
    r.map(|_| ()).map_err(|e| vm.describe(e))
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
        ["exec", core, app, class] => exec(core, app, class),
        ["run", apk, activity] => host::run(apk, activity),
        _ => Err("usage: opti-dex inspect | run <apk> <activity>".into()),
    };
    if let Err(e) = r {
        for l in e.lines() {
            optikit::log!("opti-dex: {l}");
        }
        std::process::exit(1);
    }
}
