package opti;

import android.content.Context;
import java.util.HashMap;

/** The colours of the standard widgets under a theme. */
public final class Theme {
    public final int background, card, text, faint, accent, onAccent, button, line, press;
    public final boolean light;
    private final int id;

    private static final HashMap<Integer, Theme> ALL = new HashMap<Integer, Theme>();

    private Theme(int theme) {
        id = theme;
        background = color(android.R.attr.colorBackground, 0xfffafafa);
        card = color(android.R.attr.colorBackgroundFloating, 0xffffffff);
        text = color(android.R.attr.textColorPrimary, 0xff1b1f20);
        faint = color(android.R.attr.textColorSecondary, 0xff6a7476);
        // AppCompat has attributes of its own for what came with Android 5.
        int own = Native.resourceId("colorAccent", "attr");
        accent = color(android.R.attr.colorAccent, own == 0 ? 0xff0e5a66 : color(own, 0xff0e5a66));
        onAccent = bright(accent) ? 0xff06282e : 0xffffffff;
        button = color(android.R.attr.colorButtonNormal, 0xffdde7e8);
        press = color(android.R.attr.colorControlHighlight, 0x1f000000);
        light = bright(background);
        line = light ? 0xffc9d2d3 : 0xff3a474a;
    }

    public static boolean bright(int c) {
        return (c >> 16 & 255) * 3 + (c >> 8 & 255) * 6 + (c & 255) > 1500;
    }

    private int color(int attr, int other) {
        String s = Native.themeAttr(id, attr);
        if (s == null) return other;
        return s.startsWith("r:") ? Drawables.color(Attrs.source(s), id, other) : Attrs.is(s, "ci") ? Integer.parseInt(Attrs.body(s)) : other;
    }

    public static Theme of(int theme) {
        Theme t = ALL.get(theme);
        if (t == null) ALL.put(theme, t = new Theme(theme));
        return t;
    }

    public static Theme of(Context c) {
        return of(c.getTheme().opti$id());
    }

    /** What a theme says about an attribute that is true or false. */
    public static boolean flag(Context c, int attr, boolean other) {
        String s = Native.themeAttr(c.getTheme().opti$id(), attr);
        return s == null || s.startsWith("r:") ? other : Attrs.body(s).equals("1");
    }

    /** After the settings changed. */
    static void forget() {
        ALL.clear();
    }

    public static float dp(float v) {
        return v * Native.density();
    }

    /** Letters are as large as everything else. */
    public static float sp(float v) {
        return dp(v);
    }

    public static int px(float v) {
        return Math.round(dp(v));
    }
}
