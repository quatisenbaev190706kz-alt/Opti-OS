//! Built-in apps. One binary, so all of them share the same code pages in RAM;
//! each still runs as its own process under its own user.

mod calc;
mod clock;
mod files;
mod monitor;
mod notes;
mod settings;
mod term;

/// Root of the storage shared between apps.
pub const MEDIA: &str = "/data/media";

pub fn size(b: u64, ru: bool) -> String {
    let u = if ru { ["Б", "КБ", "МБ", "ГБ"] } else { ["B", "KB", "MB", "GB"] };
    let (mut v, mut i) = (b as f64, 0);
    while v >= 1000.0 && i < 3 {
        v /= 1024.0;
        i += 1;
    }
    if i == 0 || v >= 100.0 {
        format!("{v:.0} {}", u[i])
    } else {
        format!("{v:.1} {}", u[i])
    }
}

fn main() {
    let name = std::env::args().nth(1).unwrap_or_default();
    let mut app: Box<dyn optikit::app::App> = match name.as_str() {
        "calc" => Box::new(calc::Calc::default()),
        "clock" => Box::new(clock::Clock::load()),
        "files" => Box::new(files::Files::new()),
        "monitor" => Box::new(monitor::Monitor::default()),
        "notes" => Box::new(notes::Notes::new()),
        "settings" => Box::new(settings::Settings::default()),
        "term" => Box::new(term::Term::new()),
        _ => {
            optikit::log!("opti-apps: no app named '{name}'");
            std::process::exit(2);
        }
    };
    if let Err(e) = optikit::app::run(app.as_mut()) {
        optikit::log!("opti-apps: {name}: {e}");
        std::process::exit(1);
    }
}

#[cfg(test)]
mod tests {
    #[test]
    fn sizes() {
        assert_eq!(super::size(512, false), "512 B");
        assert_eq!(super::size(1536, false), "1.5 KB");
        assert_eq!(super::size(1023, false), "1.0 KB");
        assert_eq!(super::size(300 << 20, true), "300 МБ");
    }
}
