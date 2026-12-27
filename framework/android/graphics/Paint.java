package android.graphics;

import opti.Native;

public class Paint {
    public static final int ANTI_ALIAS_FLAG = 1;
    public static final int FILTER_BITMAP_FLAG = 2;
    public static final int DITHER_FLAG = 4;
    public static final int UNDERLINE_TEXT_FLAG = 8;
    public static final int STRIKE_THRU_TEXT_FLAG = 16;

    public enum Style { FILL, STROKE, FILL_AND_STROKE }
    public enum Cap { BUTT, ROUND, SQUARE }
    public enum Join { MITER, ROUND, BEVEL }
    public enum Align { LEFT, CENTER, RIGHT }

    public static class FontMetrics {
        public float top, ascent, descent, bottom, leading;
    }

    public static class FontMetricsInt {
        public int top, ascent, descent, bottom, leading;
    }

    private int color = 0xff000000;
    private Style style = Style.FILL;
    private Cap cap = Cap.BUTT;
    private Join join = Join.MITER;
    private float strokeWidth, textSize = 12;
    private Typeface face;
    private Align align = Align.LEFT;
    private boolean fakeBold;
    private int flags;

    public Paint() {}

    public Paint(int flags) {
        this.flags = flags;
    }

    public Paint(Paint p) {
        set(p);
    }

    public void set(Paint p) {
        color = p.color;
        style = p.style;
        cap = p.cap;
        join = p.join;
        strokeWidth = p.strokeWidth;
        textSize = p.textSize;
        face = p.face;
        align = p.align;
        fakeBold = p.fakeBold;
        flags = p.flags;
    }

    public void reset() {
        set(new Paint());
    }

    public void setColor(int c) {
        color = c;
    }

    public int getColor() {
        return color;
    }

    public void setAlpha(int a) {
        color = color & 0xffffff | a << 24;
    }

    public int getAlpha() {
        return color >>> 24;
    }

    public void setARGB(int a, int r, int g, int b) {
        color = Color.argb(a, r, g, b);
    }

    public void setStyle(Style s) {
        style = s;
    }

    public Style getStyle() {
        return style;
    }

    public void setStrokeWidth(float w) {
        strokeWidth = w;
    }

    public float getStrokeWidth() {
        return strokeWidth;
    }

    // Lines always have round ends.
    public void setStrokeCap(Cap c) {
        cap = c;
    }

    public Cap getStrokeCap() {
        return cap;
    }

    public void setStrokeJoin(Join j) {
        join = j;
    }

    public Join getStrokeJoin() {
        return join;
    }

    public void setTextSize(float s) {
        textSize = s;
    }

    public float getTextSize() {
        return textSize;
    }

    public Typeface setTypeface(Typeface t) {
        return face = t;
    }

    public Typeface getTypeface() {
        return face;
    }

    public void setTextAlign(Align a) {
        align = a;
    }

    public Align getTextAlign() {
        return align;
    }

    public void setFakeBoldText(boolean on) {
        fakeBold = on;
    }

    public final int getFlags() {
        return flags;
    }

    public void setFlags(int f) {
        flags = f;
    }

    // Everything is drawn smooth.
    public void setAntiAlias(boolean on) {}
    public void setDither(boolean on) {}
    public void setFilterBitmap(boolean on) {}
    public void setSubpixelText(boolean on) {}

    /** The font this paint draws with, as opti.Native numbers them. */
    public int opti$font() {
        int f = face == null ? Native.REGULAR : face.font;
        return fakeBold && f != Native.MONO ? Native.BOLD : f;
    }

    public float measureText(String s) {
        return Native.textWidth(s, textSize, opti$font());
    }

    public float measureText(CharSequence s, int from, int to) {
        return measureText(s.toString().substring(from, to));
    }

    public float measureText(String s, int from, int to) {
        return measureText(s.substring(from, to));
    }

    // The proportions of IBM Plex Sans.
    public float ascent() {
        return -1.025f * textSize;
    }

    public float descent() {
        return 0.275f * textSize;
    }

    public FontMetrics getFontMetrics() {
        FontMetrics m = new FontMetrics();
        getFontMetrics(m);
        return m;
    }

    public float getFontMetrics(FontMetrics m) {
        if (m != null) {
            m.top = m.ascent = ascent();
            m.bottom = m.descent = descent();
        }
        return getFontSpacing();
    }

    public FontMetricsInt getFontMetricsInt() {
        FontMetricsInt m = new FontMetricsInt();
        m.top = m.ascent = Math.round(ascent());
        m.bottom = m.descent = Math.round(descent());
        return m;
    }

    public float getFontSpacing() {
        return descent() - ascent();
    }

    /** Height is that of capitals and digits, plus descenders if the text has any. */
    public void getTextBounds(String s, int from, int to, Rect r) {
        s = s.substring(from, to);
        boolean low = false;
        for (int i = 0; i < s.length(); i++) low |= "gjpqy,;()[]{}|Qдрущцф".indexOf(s.charAt(i)) >= 0;
        r.set(0, -Math.round(0.698f * textSize), Math.round(measureText(s)), low ? Math.round(0.21f * textSize) : 0);
    }
}
