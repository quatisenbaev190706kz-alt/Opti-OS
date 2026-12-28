package opti;

import android.content.res.ColorStateList;
import android.graphics.Rect;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.InsetDrawable;
import android.graphics.drawable.RippleDrawable;
import android.graphics.drawable.StateListDrawable;

/** The drawables that apps take from the system, in this system's style. */
final class Stock {
    private Stock() {}

    /** A word in the name of a drawable, and the shape for it on a field of 24 by 24. The first match counts. */
    private static final String[] ICONS = {
        "star", "M12 2l3 6.9 7.5.7-5.7 5 1.7 7.4L12 18l-6.5 4 1.7-7.4-5.7-5 7.5-.7z",
        "close|clear|input_delete|missed", "M6.4 5L12 10.6 17.6 5 19 6.4 13.4 12 19 17.6 17.6 19 12 13.4 6.4 19 5 17.6 10.6 12 5 6.4z",
        "opti_up", "M20 11H7.8l5.6-5.6L12 4l-8 8 8 8 1.4-1.4L7.8 13H20z",
        "opti_sub", "M9 6l6 6-6 6z",
        "arrow_down|input_get", "M7 10h10l-5 5z",
        "arrow_up", "M7 14h10l-5-5z",
        "delete", "M6 8h12l-1 13H7zM9 3h6l1 2h4v2H4V5h4z",
        "add|plus", "M11 5h2v6h6v2h-6v6h-2v-6H5v-2h6z",
        "minus", "M5 11h14v2H5z",
        "edit|crop", "M4 16.5V20h3.5L18 9.5 14.5 6zM19 8.5l1.7-1.7a1 1 0 0 0 0-1.4L18.6 3.3a1 1 0 0 0-1.4 0L15.5 5z",
        "search|zoom", "M10 3a7 7 0 1 0 4.2 12.6l5 5 1.4-1.4-5-5A7 7 0 0 0 10 3zM10 5a5 5 0 1 1 0 10 5 5 0 0 1 0-10z",
        "share", "M18 3a3 3 0 1 1-2.8 4L8.9 10.7a3 3 0 0 1 0 2.6l6.3 3.7a3 3 0 1 1-1 1.7L7.9 15a3 3 0 1 1 0-6l6.3-3.7A3 3 0 0 1 18 3z",
        "info", "M12 2a10 10 0 1 0 0 20 10 10 0 0 0 0-20zM11 10h2v7h-2zM11 7h2v2h-2z",
        "alert|error|warning|report", "M12 3L1 21h22zM11 10h2v5h-2zM11 17h2v2h-2z",
        "help", "M12 2a10 10 0 1 0 0 20 10 10 0 0 0 0-20zM11 17h2v2h-2zM8 10a4 4 0 1 1 6 3.4c-.7.5-1 .9-1 1.6h-2c0-1.7.8-2.5 1.9-3.2A2 2 0 1 0 10 10z",
        "camera", "M4 7h4l2-2h4l2 2h4v13H4zM12 9a4.5 4.5 0 1 0 0 9 4.5 4.5 0 0 0 0-9z",
        "gallery|set_as|disk|sdcard", "M4 4h16v16H4zM6 17h12l-3-5.5-3.5 4.5L9 13z",
        "call|dialer|phone|voicemail", "M6 3h4l1.5 5-2.3 1.7a12 12 0 0 0 5.1 5.1L16 12.5l5 1.5v4a3 3 0 0 1-3 3A15 15 0 0 1 3 6a3 3 0 0 1 3-3z",
        "map|compass|directions|location|places", "M12 2a7 7 0 0 0-7 7c0 5 7 13 7 13s7-8 7-13a7 7 0 0 0-7-7zM12 6.5a2.5 2.5 0 1 1 0 5 2.5 2.5 0 0 1 0-5z",
        "preferences|manage", "M4 6h9v2H4zM15 4h2v6h-2zM17 6h3v2h-3zM4 16h3v2H4zM7 14h2v6H7zM9 16h11v2H9z",
        "more", "M12 4a2 2 0 1 1 0 4 2 2 0 0 1 0-4zM12 10a2 2 0 1 1 0 4 2 2 0 0 1 0-4zM12 16a2 2 0 1 1 0 4 2 2 0 0 1 0-4z",
        "save", "M4 4h13l3 3v13H4zM7 6v4h8V6z",
        "send", "M3 20v-6l10-2L3 10V4l19 8z",
        "rotate|sync|landscape", "M12 5V1L7 6l5 5V7a5 5 0 1 1-5 5H5a7 7 0 1 0 7-7z",
        "revert", "M10 5v4c6 0 9 4 10 9-2-3-5-4.5-10-4.5V18l-7-6.5z",
        "pause", "M6 4h4v16H6zM14 4h4v16h-4z",
        "next", "M5 5l10 7-10 7zM16 5h3v14h-3z",
        "previous", "M19 5L9 12l10 7zM5 5h3v14H5z",
        "_ff", "M3 5l9 7-9 7zM12 5l9 7-9 7z",
        "_rew", "M21 5l-9 7 9 7zM12 5l-9 7 9 7z",
        "play|slideshow|tube", "M7 4l13 8L7 20z",
        "month|today|day|week|calendar", "M4 5h3V3h2v2h6V3h2v2h3v16H4zM6 10v9h12v-9z",
        "agenda|sort", "M4 6h16v2H4zM4 11h16v2H4zM4 16h16v2H4z",
        "history|alarm|reminder", "M12 2a10 10 0 1 1 0 20 10 10 0 0 1 0-20zM12 4a8 8 0 1 0 0 16 8 8 0 0 0 0-16zM11 7h2v4.5l3.5 2-1 1.8L11 13z",
        "upload", "M12 3l7 7h-4v7H9v-7H5zM5 19h14v2H5z",
        "download", "M9 3h6v7h4l-7 7-7-7h4zM5 19h14v2H5z",
        "view", "M12 5C7 5 3 8 1 12c2 4 6 7 11 7s9-3 11-7c-2-4-6-7-11-7zM12 8a4 4 0 1 1 0 8 4 4 0 0 1 0-8z",
        "email", "M3 5h18v14H3zM5 7.5v2l7 4.5 7-4.5v-2L12 12z",
        "lock|secure", "M6 10h1V7a5 5 0 0 1 10 0v3h1v11H6zM9 10h6V7a3 3 0 0 0-6 0z",
        "chat", "M3 4h18v13H8l-5 4z",
        "speak|headset|silent", "M12 2a3 3 0 0 1 3 3v6a3 3 0 0 1-6 0V5a3 3 0 0 1 3-3zM5 11h2a5 5 0 0 0 10 0h2a7 7 0 0 1-6 6.9V21h-2v-3.1A7 7 0 0 1 5 11z",
        "contact", "M12 4a4 4 0 1 1 0 8 4 4 0 0 1 0-8zM4 20c0-4 4-6 8-6s8 2 8 6z",
        "", "M12 6a6 6 0 1 1 0 12 6 6 0 0 1 0-12z",
    };

    static Drawable icon(String name, int color, float dp) {
        for (int i = 0; ; i += 2) {
            for (String w : ICONS[i].split("[|]")) {
                if (!name.contains(w)) continue;
                Vector v = new Vector(Theme.px(dp), Theme.px(dp), 24, 24);
                v.add(ICONS[i + 1], color, 0, 0, null);
                return v;
            }
        }
    }

    private static Drawable rounded(int color, float radius) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(Theme.dp(radius));
        return d;
    }

    private static Drawable divider(final int color) {
        return new ColorDrawable(color) {
            public int getIntrinsicWidth() {
                return Theme.px(1);
            }

            public int getIntrinsicHeight() {
                return Theme.px(1);
            }
        };
    }

    static Drawable make(String name, Theme t) {
        switch (name) {
            case "opti_press":
            case "list_selector_background":
            case "menuitem_background": {
                StateListDrawable s = new StateListDrawable();
                s.addState(new int[] {Drawables.ENABLED, Drawables.PRESSED}, new ColorDrawable(t.press));
                s.addState(new int[] {android.R.attr.state_activated}, new ColorDrawable(t.accent & 0xffffff | 0x33000000));
                s.addState(new int[0], new ColorDrawable(0));
                return s;
            }
            case "opti_press_round":
                return new RippleDrawable(ColorStateList.valueOf(t.press), null, null);
            case "opti_divider":
            case "divider_horizontal_bright":
            case "divider_horizontal_textfield":
            case "divider_horizontal_dim_dark":
            case "divider_horizontal_dark":
                return divider(t.line);
            case "opti_check":
                return new Face(Face.CHECK, t);
            case "opti_radio":
            case "btn_radio":
                return new Face(Face.RADIO, t);
            case "checkbox_on_background":
            case "checkbox_off_background":
            case "radiobutton_on_background":
            case "radiobutton_off_background": {
                Drawable d = new Face(name.startsWith("c") ? Face.CHECK : Face.RADIO, t) {
                    public boolean setState(int[] s) {
                        return false;
                    }
                };
                return d;
            }
            case "opti_edit":
            case "edit_text":
            case "editbox_background":
            case "editbox_background_normal":
                return new Face(Face.LINE, t);
            case "opti_button":
            case "btn_default":
            case "btn_default_small":
                return new Face(Face.BUTTON, t);
            case "opti_card":
                return rounded(t.card, 16);
            case "opti_dialog":
                return new InsetDrawable(rounded(t.card, 20), Theme.px(16));
            case "alert_dark_frame":
            case "alert_light_frame":
            case "dialog_frame":
            case "menu_frame":
            case "menu_full_frame":
            case "editbox_dropdown_dark_frame":
            case "editbox_dropdown_light_frame":
            case "toast_frame": {
                Drawable d = rounded(name.contains("dark") || name.contains("toast") ? 0xff2b3335 : t.card, 12);
                ((GradientDrawable) d).setPadding(Theme.px(12), Theme.px(12), Theme.px(12), Theme.px(12));
                return d;
            }
            case "picture_frame":
            case "gallery_thumb": {
                GradientDrawable d = new GradientDrawable();
                d.setColor(0xffffffff);
                d.setStroke(Theme.px(1), 0xffa0a0a0);
                d.setPadding(Theme.px(8), Theme.px(8), Theme.px(8), Theme.px(8));
                return d;
            }
            case "screen_background_light":
                return new ColorDrawable(0xffffffff);
            case "screen_background_dark":
                return new ColorDrawable(0xff000000);
            case "screen_background_light_transparent":
                return new ColorDrawable(0x99ffffff);
            case "screen_background_dark_transparent":
                return new ColorDrawable(0x99000000);
            case "title_bar":
            case "title_bar_tall":
            case "bottom_bar":
            case "dark_header":
                return new ColorDrawable(t.button);
            case "presence_online":
                return icon("", 0xff2e9d57, 16);
            case "presence_busy":
                return icon("", 0xffd0453a, 16);
            case "presence_away":
                return icon("", 0xffe0a02a, 16);
            case "presence_offline":
            case "presence_invisible":
                return icon("", 0xff9aa5a6, 16);
            case "sym_def_app_icon": {
                android.graphics.drawable.LayerDrawable d = new android.graphics.drawable.LayerDrawable(new Drawable[] {rounded(0xff2e9d57, 12), new InsetDrawable(icon("contact", 0xffffffff, 28), Theme.px(10))});
                return d;
            }
            case "progress_horizontal":
            case "progress_indeterminate_horizontal":
                return null;
        }
        boolean star = name.contains("star"), off = name.contains("off");
        // For the status bar, whose icons are white.
        int color = star ? off ? t.line : 0xffe8a92c : name.startsWith("stat_") ? 0xffffffff : name.startsWith("ic_dialog") ? t.accent : name.equals("opti_up") ? t.text : t.faint;
        return icon(name, color, name.startsWith("ic_dialog") || name.contains("big") ? 32 : 24);
    }
}
