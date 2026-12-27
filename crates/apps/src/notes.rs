//! Notes: one plain text file each in shared storage, saved as you type.

use crate::MEDIA;
use optikit::app::{App, Ctx};
use optikit::{Font, Icon, Phase, Scroll, TextEdit, Ui, R};
use std::fs;
use std::time::SystemTime;

/// A pause in typing this long writes the note to disk.
const SAVE_AFTER_MS: u64 = 800;

struct Note {
    file: String,
    title: String,
    rest: String,
}

pub struct Notes {
    dir: String,
    list: Vec<Note>,
    scroll: Scroll,
    open: Option<(String, TextEdit, Scroll)>,
    dirty: bool,
    edited: u64,
    asking: bool,
    /// The last attempt to save did not work; the next one comes with the next event.
    failed: bool,
}

impl Notes {
    pub fn new() -> Self {
        Self::at(&format!("{MEDIA}/Notes"))
    }

    fn at(dir: &str) -> Self {
        let _ = fs::create_dir_all(dir);
        let mut n = Notes {
            dir: dir.into(),
            list: vec![],
            scroll: Scroll::default(),
            open: None,
            dirty: false,
            edited: 0,
            asking: false,
            failed: false,
        };
        n.reload();
        n
    }

    fn reload(&mut self) {
        let mut v: Vec<(SystemTime, Note)> = fs::read_dir(&self.dir)
            .into_iter()
            .flatten()
            .flatten()
            .filter_map(|e| {
                let file = e.file_name().into_string().ok().filter(|n| n.ends_with(".txt"))?;
                let text = fs::read_to_string(e.path()).ok()?;
                let mut l = text.lines().map(str::trim).filter(|l| !l.is_empty());
                let note = Note { file, title: l.next().unwrap_or("").into(), rest: l.next().unwrap_or("").into() };
                Some((e.metadata().ok()?.modified().ok()?, note))
            })
            .collect();
        v.sort_by_key(|n| std::cmp::Reverse(n.0));
        self.list = v.into_iter().map(|n| n.1).collect();
    }

    /// Writes the open note. The old text survives a power cut mid-write.
    fn save(&mut self) {
        if !std::mem::take(&mut self.dirty) {
            return;
        }
        let Some((file, e, _)) = &self.open else { return };
        let path = format!("{}/{file}", self.dir);
        let r = if e.s.trim().is_empty() {
            fs::remove_file(&path)
        } else {
            let tmp = format!("{path}.tmp");
            fs::write(&tmp, &e.s).and_then(|_| fs::rename(&tmp, &path))
        };
        if let Err(e) = r.or_else(|e| if e.kind() == std::io::ErrorKind::NotFound { Ok(()) } else { Err(e) }) {
            optikit::log!("notes: {path}: {e}");
            self.dirty = true;
        }
        self.failed = self.dirty;
    }

    fn close(&mut self) {
        self.save();
        self.open = None;
        self.reload();
    }

    fn create(&mut self) {
        let t = SystemTime::now().duration_since(SystemTime::UNIX_EPOCH).map_or(0, |d| d.as_millis());
        self.open = Some((format!("{t}.txt"), TextEdit::new(""), Scroll::default()));
    }

    fn editor(&mut self, ui: &mut Ui) {
        let (w, h) = ui.size;
        let asking = self.asking;
        ui.enabled = !asking;
        if ui.header(ui.t("Заметка", "Note"), true) {
            self.close();
            return;
        }
        if ui.header_icon(Icon::Trash, 0) {
            self.asking = true;
        }
        let Some((file, e, sc)) = &mut self.open else { return };
        let area = R::new(0.0, 56.0, w, h - 56.0);
        if !asking && e.typing(ui.input, true) {
            self.dirty = true;
            self.edited = ui.now;
        }
        let key = ui.input.key.is_some() || ui.input.text.is_some();
        let lines = optikit::font::wrap(Font::Regular, (17.0 * ui.dens).round() as u16, &e.s, (w - 44.0) * ui.dens);
        let content = lines.len() as f32 * 17.0 * 1.45 + 48.0;
        let off = ui.scroll(sc, area, content);
        let mut caret = 0.0;
        ui.clip(area, |ui| {
            let r = R::new(22.0, area.y + 8.0 - off, w - 44.0, content.max(area.h + off));
            let hint = ui.t("Начните писать", "Start writing");
            caret = e.show(ui, r, Font::Regular, 17.0, hint).1;
        });
        if key {
            // Keep the caret in view while typing.
            sc.off = sc.off.clamp((caret + 48.0 - area.h).max(0.0), caret.max(0.0));
        }
        if asking {
            let text = ui.t("Восстановить её не получится.", "It cannot be recovered.");
            match ui.confirm(ui.t("Удалить заметку?", "Delete this note?"), text, ui.t("Удалить", "Delete"), true) {
                Some(true) => {
                    let _ = fs::remove_file(format!("{}/{file}", self.dir));
                    self.asking = false;
                    self.dirty = false;
                    self.open = None;
                    self.reload();
                }
                Some(false) => self.asking = false,
                None => {}
            }
        }
    }

    fn index(&mut self, ui: &mut Ui) {
        let (w, h) = ui.size;
        ui.header(ui.t("Заметки", "Notes"), false);
        let area = R::new(0.0, 56.0, w, h - 56.0);
        if self.list.is_empty() {
            let r = R::new(40.0, h * 0.36, w - 80.0, 80.0);
            ui.icon(Icon::Notes, w / 2.0, r.y - 30.0, 44.0, ui.th.dim);
            let s = ui.t("Заметок пока нет. Нажмите +, чтобы создать первую.", "No notes yet. Tap + to write the first one.");
            ui.para(r, Font::Regular, 16.0, ui.th.dim, s);
        }
        let off = ui.scroll(&mut self.scroll, area, self.list.len() as f32 * 76.0 + 96.0);
        let mut open = None;
        ui.clip(area, |ui| {
            for (i, n) in self.list.iter().enumerate() {
                let r = R::new(14.0, area.y + i as f32 * 76.0 - off, w - 28.0, 68.0);
                let bg = if ui.pressed(r) { ui.th.raised } else { ui.th.surface };
                ui.card(r, 18.0, bg);
                let y = if n.rest.is_empty() { r.cy() - 11.0 } else { r.cy() - 22.0 };
                ui.label(R::new(r.x + 18.0, y, r.w - 36.0, 22.0), 0.0, Font::Bold, 16.0, ui.th.ink, &n.title);
                ui.label(R::new(r.x + 18.0, r.cy() + 2.0, r.w - 36.0, 18.0), 0.0, Font::Regular, 14.0, ui.th.dim, &n.rest);
                if ui.tapped(r) {
                    open = Some(n.file.clone());
                }
            }
        });
        let add = R::new(w - 80.0, h - 84.0, 60.0, 60.0);
        ui.card(add, 20.0, if ui.pressed(add) { ui.th.mark } else { ui.th.accent });
        ui.icon(Icon::Plus, add.cx(), add.cy(), 28.0, ui.th.on_accent);
        if ui.tapped(add) {
            self.create();
        } else if let Some(f) = open {
            let s = fs::read_to_string(format!("{}/{f}", self.dir)).unwrap_or_default();
            let mut e = TextEdit::new(&s);
            e.focus = false; // open for reading; a tap starts editing
            self.open = Some((f, e, Scroll::default()));
        }
    }
}

impl App for Notes {
    fn frame(&mut self, ui: &mut Ui, cx: &mut Ctx) {
        ui.fill(R::new(0.0, 0.0, ui.size.0, ui.size.1), ui.th.bg);
        if self.open.is_some() {
            self.editor(ui);
        } else {
            self.index(ui);
        }
        if self.dirty {
            let idle = ui.now.saturating_sub(self.edited);
            if idle >= SAVE_AFTER_MS || ui.input.phase == Phase::Down {
                let known = self.failed;
                self.save();
                if self.failed && !known {
                    cx.toast(ui.t("Не удалось сохранить заметку", "The note could not be saved"));
                }
            } else {
                ui.animate(SAVE_AFTER_MS - idle);
            }
        }
    }

    fn back(&mut self, _cx: &mut Ctx) -> bool {
        if std::mem::take(&mut self.asking) {
            return true;
        }
        let was = self.open.is_some();
        self.close();
        was
    }

    fn pause(&mut self) {
        self.save();
    }
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn notes_survive_and_empty_ones_vanish() {
        let d = std::env::temp_dir().join(format!("notes-{}", std::process::id()));
        let dir = d.to_str().unwrap();
        let mut n = Notes::at(dir);
        n.create();
        n.open.as_mut().unwrap().1.insert("Купить\n\nхлеб");
        n.dirty = true;
        n.close();
        let mut n = Notes::at(dir);
        assert_eq!((n.list.len(), n.list[0].title.as_str(), n.list[0].rest.as_str()), (1, "Купить", "хлеб"));
        n.open = Some((n.list[0].file.clone(), TextEdit::new("  "), Scroll::default()));
        n.dirty = true;
        n.close();
        assert!(n.list.is_empty());
        fs::remove_dir_all(d).unwrap();
    }
}
