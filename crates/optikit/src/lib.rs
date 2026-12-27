//! Toolkit shared by the system shell and every app.
//!
//! An app describes each frame as a list of drawing commands (`scene`). The
//! list is compared with the previous one and only the rectangles that differ
//! are rasterised and sent to the shell, so a still screen costs nothing.

pub mod app;
pub mod font;
pub mod geom;
pub mod icons;
pub mod net;
pub mod proto;
pub mod raster;
pub mod scene;
pub mod sys;
pub mod theme;
pub mod ui;

/// Writes one line to the kernel log (stderr). A single write keeps it one
/// record; `eprintln!` would split it at every argument.
#[macro_export]
macro_rules! log {
    ($($a:tt)*) => {{
        use std::io::Write;
        let _ = std::io::stderr().write_all((format!($($a)*) + "\n").as_bytes());
    }};
}

pub use font::Font;
pub use geom::{Rect, R};
pub use icons::Icon;
pub use theme::Theme;
pub use ui::{Input, Key, Phase, Scroll, TextEdit, Ui};
