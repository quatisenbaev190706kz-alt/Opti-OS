//! File browser for shared storage; also the way to install an APK.

use crate::{size, MEDIA};
use optikit::app::{App, Ctx};
use optikit::proto::{AppMsg, ShellMsg};
use optikit::{sys, Font, Icon, Scroll, TextEdit, Ui, R};
use std::fs;
use std::path::PathBuf;

struct Entry {
    name: String,
    dir: bool,
    size: u64,
    items: usize,
}

enum Dialog {
    None,
    Actions(usize),
    Delete(usize),
    /// Asks for a name: for a new folder, or a new one for the named entry.
    Name(Option<String>, TextEdit),
}

pub struct Files {
    path: PathBuf,
    list: Vec<Entry>,
    scroll: Scroll,
    dialog: Dialog,
    view: Option<(String, String, Scroll)>,
}

impl Files {
    pub fn new() -> Self {
        let mut f = Files {
            path: MEDIA.into(),
            list: vec![],
            scroll: Scroll::default(),
            dialog: Dialog::None,
            view: None,
        };
        f.reload();
        f
    }

    fn reload(&mut self) {
        self.list = fs::read_dir(&self.path)
            .into_iter()
            .flatten()
            .flatten()
            .filter_map(|e| {
                let m = e.metadata().ok()?;
                let items = if m.is_dir() { fs::read_dir(e.path()).map_or(0, |d| d.count()) } else { 0 };
                Some(Entry { name: e.file_name().to_string_lossy().into(), dir: m.is_dir(), size: m.len(), items })
            })
            .filter(|e| !e.name.starts_with('.') && e.name != "lost+found")
            .collect();
        self.list.sort_by_key(|e| (!e.dir, e.name.to_lowercase()));
    }

    fn go(&mut self, p: PathBuf) {
        self.path = p;
        self.scroll = Scroll::default();
        self.reload();
    }

    fn up(&mut self) -> bool {
        if self.path == PathBuf::from(MEDIA) {
            return false;
        }
        let p = self.path.parent().unwrap().to_path_buf();
        self.go(p);
        true
    }

    fn open(&mut self, i: usize, ui: &Ui, cx: &Ctx) {
        let e = &self.list[i];
        let path = self.path.join(&e.name);
        if e.dir {
            self.go(path);
        } else if e.name.to_lowercase().ends_with(".apk") {
            cx.send(AppMsg::Install { path: path.to_string_lossy().into() });
        } else {
            const MAX: u64 = 256 * 1024;
            match fs::read(&path) {
                Ok(b) if e.size <= MAX && std::str::from_utf8(&b).is_ok() => {
                    self.view = Some((e.name.clone(), String::from_utf8(b).unwrap(), Scroll::default()));
                }
                Ok(_) => cx.toast(ui.t("Этот файл нечем открыть", "No app can open this file")),
                Err(e) => cx.toast(&e.to_string()),
            }
        }
    }

    fn show_text(&mut self, ui: &mut Ui) {
        let (w, h) = ui.size;
        let Some((name, text, sc)) = &mut self.view else { return };
        let back = ui.header(name, true);
        let area = R::new(0.0, 56.0, w, h - 56.0);
        let f = (14.0 * ui.dens).round() as u16;
        let lh = 14.0 * 1.42;
        let n = optikit::font::wrap(Font::Mono, f, text, (w - 40.0) * ui.dens).len();
        let off = ui.scroll(sc, area, n as f32 * lh + 40.0);
        ui.clip(area, |ui| {
            ui.para(R::new(20.0, 64.0 - off, w - 40.0, 0.0), Font::Mono, 14.0, ui.th.ink, text);
        });
        if back {
            self.view = None;
        }
    }

    fn dialogs(&mut self, ui: &mut Ui, cx: &Ctx) {
        let (w, h) = ui.size;
        ui.enabled = true;
        match &mut self.dialog {
            Dialog::None => {}
            Dialog::Actions(i) => {
                let i = *i;
                let e = &self.list[i];
                ui.scrim(0.45);
                let r = R::new(0.0, h - 244.0, w, 244.0);
                ui.card(R::new(0.0, r.y, w, r.h + 24.0), 24.0, ui.th.surface);
                ui.label(R::new(20.0, r.y + 14.0, w - 40.0, 32.0), 0.0, Font::Bold, 17.0, ui.th.ink, &e.name);
                let open = if e.name.ends_with(".apk") { ui.t("Установить", "Install") } else { ui.t("Открыть", "Open") };
                if ui.row(R::new(0.0, r.y + 56.0, w, 56.0), Some(Icon::Next), open, "") {
                    self.dialog = Dialog::None;
                    self.open(i, ui, cx);
                } else if ui.row(R::new(0.0, r.y + 112.0, w, 56.0), Some(Icon::Notes), ui.t("Переименовать", "Rename"), "") {
                    self.dialog = Dialog::Name(Some(e.name.clone()), TextEdit::new(&e.name));
                } else if ui.row(R::new(0.0, r.y + 168.0, w, 56.0), Some(Icon::Trash), ui.t("Удалить", "Delete"), "") {
                    self.dialog = Dialog::Delete(i);
                } else if ui.tapped(R::new(0.0, 0.0, w, r.y)) {
                    self.dialog = Dialog::None;
                }
            }
            Dialog::Delete(i) => {
                let e = &self.list[*i];
                let title = format!("{} «{}»?", ui.t("Удалить", "Delete"), e.name);
                let text = if e.dir {
                    ui.t("Папка будет удалена со всем содержимым.", "The folder will be deleted with everything in it.")
                } else {
                    ui.t("Восстановить файл не получится.", "The file cannot be recovered.")
                };
                match ui.confirm(&title, text, ui.t("Удалить", "Delete"), true) {
                    Some(true) => {
                        let p = self.path.join(&e.name);
                        let r = if e.dir { fs::remove_dir_all(p) } else { fs::remove_file(p) };
                        if let Err(e) = r {
                            cx.toast(&e.to_string());
                        }
                        self.dialog = Dialog::None;
                        self.reload();
                    }
                    Some(false) => self.dialog = Dialog::None,
                    None => {}
                }
            }
            Dialog::Name(old, t) => {
                t.typing(ui.input, false);
                ui.scrim(0.45);
                let r = R::new(24.0, (h - 196.0) / 2.0, w - 48.0, 196.0);
                ui.card(r, 24.0, ui.th.surface);
                let (title, yes) = match old {
                    Some(_) => (ui.t("Переименовать", "Rename"), ui.t("Готово", "Done")),
                    None => (ui.t("Новая папка", "New folder"), ui.t("Создать", "Create")),
                };
                ui.label(R::new(r.x + 24.0, r.y + 18.0, r.w - 48.0, 30.0), 0.0, Font::Bold, 19.0, ui.th.ink, title);
                let f = R::new(r.x + 20.0, r.y + 62.0, r.w - 40.0, 48.0);
                ui.card(f, 14.0, ui.th.bg);
                t.show(ui, f.inset(14.0, 11.0), Font::Regular, 17.0, ui.t("Название", "Name"));
                let b = R::new(r.x + 20.0, r.bottom() - 64.0, r.w - 40.0, 44.0);
                let cancel = ui.button(b.cell(2, 1, 0, 0, 10.0), ui.t("Отмена", "Cancel"), false);
                let enter = ui.input.key == Some(optikit::Key::Enter);
                let ok = ui.button(b.cell(2, 1, 1, 0, 10.0), yes, true) || enter;
                if ok && !t.s.trim().is_empty() {
                    let name = t.s.trim().replace('/', "_");
                    let to = self.path.join(&name);
                    let r = match old {
                        Some(old) if *old == name => Ok(()),
                        // Renaming onto a file would silently replace it.
                        Some(_) if to.symlink_metadata().is_ok() => Err(std::io::ErrorKind::AlreadyExists.into()),
                        Some(old) => fs::rename(self.path.join(old), to),
                        None => fs::create_dir(to),
                    };
                    match r {
                        Err(e) if e.kind() == std::io::ErrorKind::AlreadyExists => {
                            return cx.toast(ui.t("Такое имя уже занято", "This name is already taken"));
                        }
                        Err(e) => cx.toast(&e.to_string()),
                        Ok(()) => {}
                    }
                    self.dialog = Dialog::None;
                    self.reload();
                } else if cancel {
                    self.dialog = Dialog::None;
                }
            }
        }
    }
}

impl App for Files {
    fn frame(&mut self, ui: &mut Ui, cx: &mut Ctx) {
        let (w, h) = ui.size;
        ui.fill(R::new(0.0, 0.0, w, h), ui.th.bg);
        if self.view.is_some() {
            return self.show_text(ui);
        }
        ui.enabled = matches!(self.dialog, Dialog::None);
        let root = self.path == PathBuf::from(MEDIA);
        let title = match self.path.file_name() {
            Some(n) if !root => n.to_string_lossy().to_string(),
            _ => ui.t("Файлы", "Files").to_string(),
        };
        if ui.header(&title, !root) {
            self.up();
            return;
        }
        if ui.header_icon(Icon::Plus, 0) {
            self.dialog = Dialog::Name(None, TextEdit::new(""));
        }
        let (total, free) = sys::disk(MEDIA);
        let used = total - free;
        let s = if ui.ru {
            format!("Занято {} из {}", size(used, true), size(total, true))
        } else {
            format!("{} of {} used", size(used, false), size(total, false))
        };
        ui.label(R::new(20.0, 56.0, w - 40.0, 20.0), 0.0, Font::Regular, 13.0, ui.th.dim, &s);
        let bar = R::new(20.0, 82.0, w - 40.0, 4.0);
        ui.card(bar, 2.0, ui.th.raised);
        let k = if total > 0 { used as f32 / total as f32 } else { 0.0 };
        ui.card(R::new(bar.x, bar.y, (bar.w * k).max(4.0), 4.0), 2.0, ui.th.accent);

        let area = R::new(0.0, 96.0, w, h - 96.0);
        if self.list.is_empty() {
            ui.label(R::new(0.0, h * 0.42, w, 30.0), 0.5, Font::Regular, 16.0, ui.th.dim, ui.t("Папка пуста", "Empty folder"));
        }
        let off = ui.scroll(&mut self.scroll, area, self.list.len() as f32 * 64.0 + 16.0);
        let (mut open, mut menu) = (None, None);
        ui.clip(area, |ui| {
            for (i, e) in self.list.iter().enumerate() {
                let r = R::new(0.0, area.y + i as f32 * 64.0 - off, w, 64.0);
                let apk = e.name.to_lowercase().ends_with(".apk");
                let icon = if e.dir { Icon::Folder } else if apk { Icon::Package } else { Icon::File };
                let sub = if e.dir {
                    format!("{}: {}", ui.t("Объектов", "Items"), e.items)
                } else if apk {
                    format!("{} · {}", size(e.size, ui.ru), ui.t("нажмите, чтобы установить", "tap to install"))
                } else {
                    size(e.size, ui.ru)
                };
                if ui.row(r, Some(icon), &e.name, &sub) {
                    open = Some(i);
                }
                if ui.long_pressed(r) {
                    menu = Some(i);
                }
            }
        });
        if let Some(i) = open {
            self.open(i, ui, cx);
        }
        if let Some(i) = menu {
            self.dialog = Dialog::Actions(i);
        }
        self.dialogs(ui, cx);
    }

    fn back(&mut self, _cx: &mut Ctx) -> bool {
        if !matches!(self.dialog, Dialog::None) {
            self.dialog = Dialog::None;
            return true;
        }
        self.view.take().is_some() || self.up()
    }

    fn message(&mut self, m: &ShellMsg, _cx: &mut Ctx) {
        if let ShellMsg::Visible { on: true } | ShellMsg::Installed { .. } = m {
            self.reload();
        }
    }
}
