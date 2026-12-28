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
    private final boolean italic;

    private Typeface(int font) {
        this(font, false);
    }

    private Typeface(int font, boolean italic) {
        this.font = font;
        this.italic = italic;
    }

    /** Slanted, for want of a real one. */
    public final boolean isItalic() {
        return italic;
    }

    // Fonts of the app's own are not read: the system's stands in for them.

    public static Typeface createFromAsset(android.content.res.AssetManager a, String path) {
        return named(path);
    }

    public static Typeface createFromFile(String path) {
        return named(path);
    }

    public static Typeface createFromFile(java.io.File f) {
        return named(f.getName());
    }

    private static Typeface named(String s) {
        s = s.toLowerCase();
        return create(s.contains("mono") ? MONOSPACE : s.contains("light") || s.contains("thin") ? LIGHT : DEFAULT, (s.contains("bold") ? BOLD : 0) | (s.contains("italic") ? ITALIC : 0));
    }

    public static Typeface create(Typeface t, int style) {
        int f = t == null ? Native.REGULAR : t.font;
        if (f != Native.MONO) f = (style & BOLD) != 0 ? Native.BOLD : f == Native.BOLD ? Native.REGULAR : f;
        if ((style & ITALIC) != 0) return new Typeface(f, true);
        return f == Native.MONO ? MONOSPACE : f == Native.BOLD ? DEFAULT_BOLD : f == Native.LIGHT ? LIGHT : DEFAULT;
    }

    public static Typeface create(Typeface t, int weight, boolean italic) {
        return create(t, (weight >= 600 ? BOLD : 0) | (italic ? ITALIC : 0));
    }

    public static Typeface create(String family, int style) {
        String f = family == null ? "" : family;
        return create(f.contains("mono") ? MONOSPACE : f.endsWith("light") || f.endsWith("thin") ? LIGHT : f.endsWith("medium") ? DEFAULT_BOLD : DEFAULT, f.endsWith("medium") ? BOLD : style);
    }

    public static Typeface defaultFromStyle(int style) {
        return create(DEFAULT, style);
    }

    public int getStyle() {
        return (font == Native.BOLD ? BOLD : NORMAL) | (italic ? ITALIC : 0);
    }

    public final boolean isBold() {
        return font == Native.BOLD;
    }
}
