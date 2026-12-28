//! The system's own resources: the names of the public ids, and what its
//! styles say. The styles have this system's look, not that of Android.

use crate::apk::Value;
use std::collections::HashMap;
use std::sync::OnceLock;

/// A line per type: its name, its first id, and the names of the ids from
/// there on. Written by tools/public-ids.py.
const PUBLIC: &str = include_str!("public.txt");
/// Drawables for the attributes of the themes.
const OWN: &str = "drawable 0108f000 opti_press opti_press_round opti_divider opti_up opti_check opti_radio opti_edit opti_button opti_card opti_dialog";

struct Names {
    by_id: HashMap<u32, (&'static str, &'static str)>,
    ids: HashMap<(&'static str, &'static str), u32>,
}

fn names() -> &'static Names {
    static N: OnceLock<Names> = OnceLock::new();
    N.get_or_init(|| {
        let (mut by_id, mut ids) = (HashMap::new(), HashMap::new());
        for l in PUBLIC.lines().chain([OWN]) {
            let mut w = l.split(' ');
            let (typ, base) = (w.next().unwrap(), u32::from_str_radix(w.next().unwrap(), 16).unwrap());
            for (i, n) in w.enumerate().filter(|w| w.1 != "-") {
                by_id.insert(base + i as u32, (typ, n));
                ids.insert((typ, n), base + i as u32);
            }
        }
        Names { by_id, ids }
    })
}

/// (type, name) of a public id
pub fn name(id: u32) -> Option<(&'static str, &'static str)> {
    if id >> 24 != 1 {
        return None;
    }
    names().by_id.get(&id).copied()
}

pub fn id(typ: &'static str, name: &'static str) -> u32 {
    *names().ids.get(&(typ, name)).unwrap_or_else(|| panic!("{typ}/{name} is not public"))
}

fn px(v: u32) -> Value {
    Value::Raw(5, v << 8)
}
fn dp(v: u32) -> Value {
    Value::Raw(5, v << 8 | 1)
}
fn sp(v: u32) -> Value {
    Value::Raw(5, v << 8 | 2)
}
fn color(v: u32) -> Value {
    Value::Raw(0x1c, v)
}
fn yes(v: bool) -> Value {
    Value::Raw(0x12, if v { u32::MAX } else { 0 })
}
fn int(v: u32) -> Value {
    Value::Raw(0x10, v)
}
fn attr(n: &'static str) -> Value {
    Value::Raw(2, id("attr", n))
}
fn style_ref(n: &'static str) -> Value {
    Value::Ref(id("style", n))
}
fn drawable(n: &'static str) -> Value {
    Value::Ref(id("drawable", n))
}

/// Strings, colours and sizes; None for what is not a plain value.
pub fn value(id: u32, ru: bool) -> Option<Value> {
    let (typ, n) = name(id)?;
    let text = |r: &str, e: &str| Some(Value::Str(if ru { r } else { e }.into()));
    match (typ, n) {
        ("string", "ok") => text("ОК", "OK"),
        ("string", "cancel") => text("Отмена", "Cancel"),
        ("string", "yes") => text("Да", "Yes"),
        ("string", "no") => text("Нет", "No"),
        ("string", "copy") => text("Копировать", "Copy"),
        ("string", "copyUrl") => text("Копировать адрес", "Copy URL"),
        ("string", "cut") => text("Вырезать", "Cut"),
        ("string", "paste") => text("Вставить", "Paste"),
        ("string", "selectAll") => text("Выделить всё", "Select all"),
        ("string", "search_go") => text("Искать", "Search"),
        ("string", "dialog_alert_title") => text("Внимание", "Attention"),
        ("string", "untitled") => text("Без названия", "Untitled"),
        ("string", "unknownName" | "emptyPhoneNumber") => text("Неизвестно", "Unknown"),
        ("string", "httpErrorBadUrl") => text("Неверный адрес", "Bad URL"),
        ("string", _) => text("", ""),
        ("color", _) => Some(color(match n {
            "black" | "background_dark" => 0xff000000,
            "white" => 0xffffffff,
            "transparent" => 0,
            "darker_gray" => 0xffaaaaaa,
            "background_light" => 0xfffafafa,
            "holo_blue_light" => 0xff33b5e5,
            "holo_blue_dark" => 0xff0099cc,
            "holo_blue_bright" => 0xff00ddff,
            "holo_green_light" => 0xff99cc00,
            "holo_green_dark" => 0xff669900,
            "holo_red_light" => 0xffff4444,
            "holo_red_dark" => 0xffcc0000,
            "holo_orange_light" => 0xffffbb33,
            "holo_orange_dark" => 0xffff8800,
            "holo_purple" => 0xffaa66cc,
            // Named after the theme they are for.
            _ if n.starts_with("primary_text_dark") => 0xffe6eced,
            _ if n.contains("text_dark") => 0xff98a5a7,
            _ if n.starts_with("primary_text") => 0xff1b1f20,
            _ => 0xff6a7476,
        })),
        ("dimen", "app_icon_size") => Some(dp(48)),
        ("dimen", "thumbnail_width" | "thumbnail_height") => Some(dp(192)),
        ("dimen", _) => Some(dp(64)),
        ("integer", "config_shortAnimTime") => Some(int(200)),
        ("integer", "config_mediumAnimTime") => Some(int(400)),
        ("integer", "config_longAnimTime") => Some(int(500)),
        ("integer", _) => Some(int(999)),
        _ => None,
    }
}

pub fn style(style: u32) -> Vec<(u32, Value)> {
    let Some(("style", n)) = name(style) else { return vec![] };
    let v = if n.starts_with("ThemeOverlay") {
        overlay(n)
    } else if n.starts_with("Theme") {
        theme(n)
    } else if n.starts_with("TextAppearance") {
        text(n)
    } else {
        widget(n)
    };
    v.into_iter().map(|(a, v)| (id("attr", a), v)).collect()
}

type Attrs = Vec<(&'static str, Value)>;

fn palette(light: bool) -> Attrs {
    let c = |l: u32, d: u32| color(if light { l } else { d });
    vec![
        ("colorBackground", c(0xfffafafa, 0xff101617)),
        ("colorForeground", c(0xff1b1f20, 0xffe6eced)),
        ("colorPrimary", c(0xff0e5a66, 0xff1c2527)),
        ("colorPrimaryDark", c(0xff0a434c, 0xff101617)),
        ("colorAccent", c(0xff0e5a66, 0xff7cc7d1)),
        ("colorControlNormal", c(0xff6a7476, 0xff98a5a7)),
        ("colorControlActivated", attr("colorAccent")),
        ("colorControlHighlight", c(0x1f000000, 0x33ffffff)),
        ("colorButtonNormal", c(0xffdde7e8, 0xff2a3638)),
        ("colorActivatedHighlight", c(0x330e5a66, 0x337cc7d1)),
        ("textColorPrimary", c(0xff1b1f20, 0xffe6eced)),
        ("textColorPrimaryDisableOnly", c(0xff1b1f20, 0xffe6eced)),
        ("textColorPrimaryNoDisable", c(0xff1b1f20, 0xffe6eced)),
        ("textColorSecondary", c(0xff6a7476, 0xff98a5a7)),
        ("textColorSecondaryNoDisable", c(0xff6a7476, 0xff98a5a7)),
        ("textColorTertiary", c(0xff6a7476, 0xff98a5a7)),
        ("textColorPrimaryInverse", c(0xffe6eced, 0xff1b1f20)),
        ("textColorPrimaryInverseDisableOnly", c(0xffe6eced, 0xff1b1f20)),
        ("textColorPrimaryInverseNoDisable", c(0xffe6eced, 0xff1b1f20)),
        ("textColorSecondaryInverse", c(0xff98a5a7, 0xff6a7476)),
        ("textColorSecondaryInverseNoDisable", c(0xff98a5a7, 0xff6a7476)),
        ("textColorTertiaryInverse", c(0xff98a5a7, 0xff6a7476)),
        ("textColorHint", c(0xff8a9496, 0xff7a8789)),
        ("textColorHintInverse", c(0xff7a8789, 0xff8a9496)),
        ("textColorHighlight", c(0x550e5a66, 0x557cc7d1)),
        ("textColorLink", attr("colorAccent")),
        ("textColorAlertDialogListItem", attr("textColorPrimary")),
        ("panelColorBackground", c(0xffffffff, 0xff1c2527)),
        ("panelColorForeground", attr("textColorPrimary")),
    ]
}

fn overlay(n: &str) -> Attrs {
    if n == "ThemeOverlay" || n == "ThemeOverlay_Material" { vec![] } else { palette(n.contains("Light")) }
}

fn theme(n: &str) -> Attrs {
    let has = |s: &str| n.contains(s);
    let light = has("Light");
    let modern = has("Holo") || has("Material") || has("DeviceDefault") || has("WithActionBar");
    let bare = has("NoTitleBar") || has("NoActionBar") || has("Panel") || has("InputMethod");
    let floats = has("Dialog") && !has("WhenLarge");
    let clear = has("Translucent") || has("Wallpaper") || has("Panel") || has("NoDisplay");
    let mut v = palette(light);
    if has("Black") {
        v.retain(|a| a.0 != "colorBackground");
        v.push(("colorBackground", color(0xff000000)));
    }
    v.extend([
        ("windowNoTitle", yes(bare || floats && has("NoActionBar"))),
        ("windowActionBar", yes(modern && !bare && !floats)),
        ("windowFullscreen", yes(has("Fullscreen"))),
        ("windowIsFloating", yes(floats)),
        ("windowIsTranslucent", yes(clear || floats)),
        ("windowBackground", if clear { color(0) } else if floats { drawable("opti_dialog") } else { attr("colorBackground") }),
        ("backgroundDimEnabled", yes(floats)),
        ("windowActionModeOverlay", yes(bare)),
        ("actionBarSize", dp(56)),
        ("disabledAlpha", Value::Raw(4, 0.3f32.to_bits())),
        ("listPreferredItemHeight", dp(64)),
        ("listPreferredItemHeightSmall", dp(48)),
        ("listPreferredItemHeightLarge", dp(80)),
        ("listPreferredItemPaddingLeft", dp(16)),
        ("listPreferredItemPaddingRight", dp(16)),
        ("listPreferredItemPaddingStart", dp(16)),
        ("listPreferredItemPaddingEnd", dp(16)),
        ("scrollbarSize", dp(4)),
        ("dialogPreferredPadding", dp(24)),
        ("selectableItemBackground", drawable("opti_press")),
        ("selectableItemBackgroundBorderless", drawable("opti_press_round")),
        ("actionBarItemBackground", drawable("opti_press_round")),
        ("activatedBackgroundIndicator", drawable("opti_press")),
        ("listChoiceBackgroundIndicator", drawable("opti_press")),
        ("listDivider", drawable("opti_divider")),
        ("dividerHorizontal", drawable("opti_divider")),
        ("dividerVertical", drawable("opti_divider")),
        ("homeAsUpIndicator", drawable("opti_up")),
        ("listChoiceIndicatorMultiple", drawable("opti_check")),
        ("listChoiceIndicatorSingle", drawable("opti_radio")),
        ("editTextBackground", drawable("opti_edit")),
        ("editTextColor", attr("textColorPrimary")),
        ("panelBackground", drawable("opti_card")),
        ("panelFullBackground", drawable("opti_card")),
        ("panelTextAppearance", style_ref("TextAppearance_Medium")),
        ("galleryItemBackground", drawable("opti_card")),
        ("alertDialogIcon", drawable("ic_dialog_alert")),
        ("textAppearance", style_ref("TextAppearance")),
        ("textAppearanceInverse", style_ref("TextAppearance_Inverse")),
        ("textAppearanceLarge", style_ref("TextAppearance_Large")),
        ("textAppearanceMedium", style_ref("TextAppearance_Medium")),
        ("textAppearanceSmall", style_ref("TextAppearance_Small")),
        ("textAppearanceLargeInverse", style_ref("TextAppearance_Large_Inverse")),
        ("textAppearanceMediumInverse", style_ref("TextAppearance_Medium_Inverse")),
        ("textAppearanceSmallInverse", style_ref("TextAppearance_Small_Inverse")),
        ("textAppearanceButton", style_ref("TextAppearance_Material_Button")),
        ("textAppearanceListItem", style_ref("TextAppearance_Material_Subhead")),
        ("textAppearanceListItemSmall", style_ref("TextAppearance_Material_Subhead")),
        ("textAppearanceLargePopupMenu", style_ref("TextAppearance_Material_Subhead")),
        ("textAppearanceSmallPopupMenu", style_ref("TextAppearance_Material_Body1")),
        ("textAppearanceSearchResultTitle", style_ref("TextAppearance_Material_Subhead")),
        ("textAppearanceSearchResultSubtitle", style_ref("TextAppearance_Material_Caption")),
        ("buttonStyleSmall", style_ref("Widget_Button_Small")),
        ("borderlessButtonStyle", style_ref("Widget_Material_Button_Borderless")),
        ("buttonBarButtonStyle", style_ref("Widget_Material_Button_Borderless_Colored")),
        ("progressBarStyleHorizontal", style_ref("Widget_ProgressBar_Horizontal")),
        ("progressBarStyleLarge", style_ref("Widget_ProgressBar_Large")),
        ("progressBarStyleLargeInverse", style_ref("Widget_ProgressBar_Large")),
        ("progressBarStyleSmall", style_ref("Widget_ProgressBar_Small")),
        ("progressBarStyleSmallInverse", style_ref("Widget_ProgressBar_Small")),
        ("progressBarStyleSmallTitle", style_ref("Widget_ProgressBar_Small")),
        ("ratingBarStyleSmall", style_ref("Widget_Material_RatingBar_Small")),
        ("ratingBarStyleIndicator", style_ref("Widget_Material_RatingBar_Indicator")),
        ("starStyle", style_ref("Widget_CompoundButton_Star")),
        ("listSeparatorTextViewStyle", style_ref("TextAppearance_Material_Caption")),
        ("dialogTheme", style_ref(if light { "Theme_Material_Light_Dialog" } else { "Theme_Material_Dialog" })),
        ("alertDialogTheme", style_ref(if light { "Theme_Material_Light_Dialog_Alert" } else { "Theme_Material_Dialog_Alert" })),
        ("actionBarTheme", style_ref(if has("DarkActionBar") { "ThemeOverlay_Material_Dark_ActionBar" } else { "ThemeOverlay_Material" })),
        ("actionBarPopupTheme", style_ref("ThemeOverlay_Material")),
    ]);
    v
}

fn text(n: &str) -> Attrs {
    let has = |s: &str| n.contains(s);
    // (part of the name, size, bold, faint)
    const LOOKS: [(&str, u32, bool, bool); 21] = [
        ("Display4", 112, false, true),
        ("Display3", 56, false, true),
        ("Display2", 45, false, true),
        ("Display1", 34, false, true),
        ("Headline", 24, false, false),
        ("PopupMenu_Large", 16, false, false),
        ("PopupMenu_Small", 14, false, false),
        ("Large", 22, false, false),
        ("Medium", 18, false, false),
        ("Small", 14, false, true),
        ("Subhead", 16, false, false),
        ("Subtitle", 14, false, true),
        ("WindowTitle", 20, true, false),
        ("Title", 20, true, false),
        ("Body2", 14, true, false),
        ("Body1", 14, false, false),
        ("Caption", 12, false, true),
        ("Menu", 16, false, false),
        ("Button", 14, true, false),
        ("TabWidget", 14, true, false),
        ("EditText", 16, false, false),
    ];
    let (size, bold, faint) = LOOKS.iter().find(|l| has(l.0)).map_or((16, false, false), |l| (l.1, l.2, l.3));
    let c = match (has("Inverse"), faint) {
        (false, false) => "textColorPrimary",
        (false, true) => "textColorSecondary",
        (true, false) => "textColorPrimaryInverse",
        (true, true) => "textColorSecondaryInverse",
    };
    let mut v = vec![("textSize", sp(size)), ("textColor", attr(c)), ("textStyle", int(bold as u32))];
    if has("Display4") {
        v.push(("fontFamily", Value::Str("sans-serif-light".into())));
    }
    v
}

fn widget(n: &str) -> Attrs {
    let has = |s: &str| n.contains(s);
    if has("ProgressBar_Horizontal") {
        vec![("indeterminateOnly", yes(false)), ("minHeight", dp(16)), ("maxHeight", dp(16))]
    } else if has("ProgressBar") {
        let s = if has("Large") { 76 } else if has("Small") { 16 } else { 48 };
        vec![("indeterminateOnly", yes(true)), ("minWidth", dp(s)), ("minHeight", dp(s)), ("maxWidth", dp(s)), ("maxHeight", dp(s))]
    } else if has("Button_Borderless") {
        let mut v = vec![("background", drawable("opti_press")), ("minHeight", dp(48)), ("paddingLeft", dp(12)), ("paddingRight", dp(12))];
        if has("Colored") {
            v.push(("textColor", attr("colorAccent")));
        }
        v
    } else if has("Button_Small") {
        vec![("textSize", sp(14)), ("minHeight", dp(40)), ("minWidth", px(0))]
    } else if has("RatingBar_Small") {
        vec![("isIndicator", yes(true)), ("minHeight", dp(16)), ("maxHeight", dp(16))]
    } else if has("RatingBar_Indicator") {
        vec![("isIndicator", yes(true)), ("minHeight", dp(32)), ("maxHeight", dp(32))]
    } else if has("CompoundButton_Star") {
        vec![("button", drawable("btn_star"))]
    } else {
        vec![]
    }
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn known_ids() {
        assert_eq!(name(0x010100d0), Some(("attr", "id")));
        assert_eq!(id("style", "Theme_Holo_Light"), 0x0103006e);
        assert_eq!(id("layout", "simple_list_item_1"), 0x01090003);
        assert_eq!(name(0x01010000 + 60000), None);
    }

    /// Every name used above exists, in every style there is.
    #[test]
    fn all_styles() {
        let count = names().by_id.iter().filter(|n| n.1 .0 == "style").map(|n| style(*n.0).len()).filter(|n| *n > 0).count();
        assert!(count > 200);
    }
}
