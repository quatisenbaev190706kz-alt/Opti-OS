package android.graphics;

import opti.Native;

public class Typeface {
    public static final int NORMAL = 0;
    public static final int BOLD = 1;
    public static final int ITALIC = 2;
    public static final int BOLD_ITALIC = 3;

    public static final Typeface DEFAULT = new Typeface(Native.REGULAR);
    public static final Typeface DEFAULT_BOLD = new Typeface(Native.BOLD);
    public static final Typeface SANS_SERIF = DEFAULT;
    public static final Typeface SERIF = DEFAULT;
    public static final Typeface MONOSPACE = new Typeface(Native.MONO);
    private static final Typeface LIGHT = new Typeface(Native.LIGHT);

    final int font;

    private Typeface(int font) {
        this.font = font;
    }

    public static Typeface create(Typeface t, int style) {
        if (t == MONOSPACE) return t;
        return (style & BOLD) != 0 ? DEFAULT_BOLD : t == null || t == DEFAULT_BOLD ? DEFAULT : t;
    }

    public static Typeface create(String family, int style) {
        String f = family == null ? "" : family;
        return create(f.contains("mono") ? MONOSPACE : f.endsWith("light") || f.endsWith("thin") ? LIGHT : f.endsWith("medium") ? DEFAULT_BOLD : DEFAULT, f.endsWith("medium") ? BOLD : style);
    }

    public static Typeface defaultFromStyle(int style) {
        return create(DEFAULT, style);
    }

    public int getStyle() {
        return font == Native.BOLD ? BOLD : NORMAL;
    }

    public final boolean isBold() {
        return font == Native.BOLD;
    }
}
