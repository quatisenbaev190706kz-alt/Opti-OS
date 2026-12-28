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
    private float scaleX = 1, skewX, miter = 4, letterSpacing;
    private Shader shader;
    private ColorFilter filter;
    private Xfermode xfermode;
    private MaskFilter mask;
    private PathEffect effect;
    private java.util.Locale locale = java.util.Locale.getDefault();
    float shadowRadius, shadowDx, shadowDy;
    int shadowColor;

    public static final int FAKE_BOLD_TEXT_FLAG = 32, LINEAR_TEXT_FLAG = 64, SUBPIXEL_TEXT_FLAG = 128, DEV_KERN_TEXT_FLAG = 256, EMBEDDED_BITMAP_TEXT_FLAG = 1024;
    public static final int HINTING_OFF = 0, HINTING_ON = 1;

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
        scaleX = p.scaleX;
        skewX = p.skewX;
        miter = p.miter;
        letterSpacing = p.letterSpacing;
        shader = p.shader;
        filter = p.filter;
        xfermode = p.xfermode;
        mask = p.mask;
        effect = p.effect;
        shadowRadius = p.shadowRadius;
        shadowDx = p.shadowDx;
        shadowDy = p.shadowDy;
        shadowColor = p.shadowColor;
    }

    public Shader getShader() {
        return shader;
    }

    public Shader setShader(Shader s) {
        return shader = s;
    }

    public ColorFilter getColorFilter() {
        return filter;
    }

    public ColorFilter setColorFilter(ColorFilter f) {
        return filter = f;
    }

    public Xfermode getXfermode() {
        return xfermode;
    }

    public Xfermode setXfermode(Xfermode x) {
        return xfermode = x;
    }

    /** The number of the PorterDuff.Mode. */
    int opti$mode() {
        return xfermode instanceof PorterDuffXfermode ? ((PorterDuffXfermode) xfermode).mode.ordinal() : 3;
    }

    public MaskFilter getMaskFilter() {
        return mask;
    }

    public MaskFilter setMaskFilter(MaskFilter m) {
        return mask = m;
    }

    public PathEffect getPathEffect() {
        return effect;
    }

    public PathEffect setPathEffect(PathEffect e) {
        return effect = e;
    }

    public void setShadowLayer(float r, float dx, float dy, int c) {
        shadowRadius = r;
        shadowDx = dx;
        shadowDy = dy;
        shadowColor = c;
    }

    public void clearShadowLayer() {
        shadowRadius = 0;
    }

    public float getTextScaleX() {
        return scaleX;
    }

    public void setTextScaleX(float s) {
        scaleX = s;
    }

    public float getTextSkewX() {
        return skewX != 0 || face == null || !face.isItalic() ? skewX : -0.2f;
    }

    public void setTextSkewX(float s) {
        skewX = s;
    }

    public float getStrokeMiter() {
        return miter;
    }

    public void setStrokeMiter(float m) {
        miter = m;
    }

    public float getLetterSpacing() {
        return letterSpacing;
    }

    public void setLetterSpacing(float s) {
        letterSpacing = s;
    }

    public java.util.Locale getTextLocale() {
        return locale;
    }

    public void setTextLocale(java.util.Locale l) {
        locale = l;
    }

    private void flag(int f, boolean on) {
        flags = on ? flags | f : flags & ~f;
    }

    public final boolean isAntiAlias() {
        return (flags & ANTI_ALIAS_FLAG) != 0;
    }

    public final boolean isDither() {
        return (flags & DITHER_FLAG) != 0;
    }

    public final boolean isFilterBitmap() {
        return (flags & FILTER_BITMAP_FLAG) != 0;
    }

    public final boolean isUnderlineText() {
        return (flags & UNDERLINE_TEXT_FLAG) != 0;
    }

    public final boolean isStrikeThruText() {
        return (flags & STRIKE_THRU_TEXT_FLAG) != 0;
    }

    public final boolean isFakeBoldText() {
        return fakeBold;
    }

    public void setUnderlineText(boolean on) {
        flag(UNDERLINE_TEXT_FLAG, on);
    }

    public void setStrikeThruText(boolean on) {
        flag(STRIKE_THRU_TEXT_FLAG, on);
    }

    public void setLinearText(boolean on) {}
    public void setHinting(int h) {}
    public void setFontFeatureSettings(String s) {}
    public void setElegantTextHeight(boolean on) {}

    public boolean hasGlyph(String s) {
        return true;
    }

    /** An outline from the box of the text: its letters cannot be had. */
    public void getTextPath(String s, int from, int to, float x, float y, Path out) {
        Rect r = new Rect();
        getTextBounds(s, from, to, r);
        out.reset();
        out.addRect(x + r.left, y + r.top, x + r.right, y + r.bottom, Path.Direction.CW);
    }

    public float measureText(char[] s, int from, int n) {
        return measureText(new String(s, from, n));
    }

    public int getTextWidths(String s, float[] out) {
        float[] v = Native.advances(s, textSize, opti$font());
        System.arraycopy(v, 0, out, 0, v.length);
        return v.length;
    }

    public int getTextWidths(CharSequence s, int from, int to, float[] out) {
        return getTextWidths(s.subSequence(from, to).toString(), out);
    }

    public int getTextWidths(String s, int from, int to, float[] out) {
        return getTextWidths(s.substring(from, to), out);
    }

    public int breakText(CharSequence s, int from, int to, boolean forward, float max, float[] out) {
        String t = s.subSequence(from, to).toString();
        float[] v = Native.advances(t, textSize, opti$font());
        float w = 0;
        int n = 0;
        while (n < v.length && w + v[forward ? n : v.length - 1 - n] <= max) w += v[forward ? n++ : v.length - 1 - n++];
        if (out != null) out[0] = w;
        return n;
    }

    public int breakText(String s, boolean forward, float max, float[] out) {
        return breakText(s, 0, s.length(), forward, max, out);
    }

    public int breakText(char[] s, int from, int count, float max, float[] out) {
        return breakText(new String(s, from, Math.abs(count)), count >= 0, max, out);
    }

    public int getFontMetricsInt(FontMetricsInt m) {
        m.top = m.ascent = Math.round(ascent());
        m.bottom = m.descent = Math.round(descent());
        return m.descent - m.ascent;
    }

    public void getTextBounds(char[] s, int from, int n, Rect r) {
        getTextBounds(new String(s, from, n), 0, n, r);
    }

    public void getTextBounds(CharSequence s, int from, int to, Rect r) {
        getTextBounds(s.toString(), from, to, r);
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
    public void setAntiAlias(boolean on) {
        flag(ANTI_ALIAS_FLAG, on);
    }

    public void setDither(boolean on) {
        flag(DITHER_FLAG, on);
    }

    public void setFilterBitmap(boolean on) {
        flag(FILTER_BITMAP_FLAG, on);
    }

    public void setSubpixelText(boolean on) {}

    /** The font this paint draws with, as opti.Native numbers them. */
    public int opti$font() {
        int f = face == null ? Native.REGULAR : face.font;
        return fakeBold && f != Native.MONO ? Native.BOLD : f;
    }

    public float measureText(String s) {
        return Native.textWidth(s, textSize, opti$font()) * scaleX;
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
        getFontMetricsInt(m);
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
