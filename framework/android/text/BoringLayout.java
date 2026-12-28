package android.text;

import android.graphics.Paint;

public class BoringLayout extends Layout {
    public static class Metrics extends Paint.FontMetricsInt {
        public int width;
    }

    public BoringLayout(CharSequence s, TextPaint p, int w, Alignment a, float by, float add, Metrics m, boolean pad) {
        super(s, p, w, a, by, add, true, 1, null, w);
    }

    public BoringLayout(CharSequence s, TextPaint p, int w, Alignment a, float by, float add, Metrics m, boolean pad, TextUtils.TruncateAt end, int endWidth) {
        super(s, p, w, a, by, add, true, 1, end, endWidth);
    }

    public static BoringLayout make(CharSequence s, TextPaint p, int w, Alignment a, float by, float add, Metrics m, boolean pad) {
        return new BoringLayout(s, p, w, a, by, add, m, pad);
    }

    public static BoringLayout make(CharSequence s, TextPaint p, int w, Alignment a, float by, float add, Metrics m, boolean pad, TextUtils.TruncateAt end, int endWidth) {
        return new BoringLayout(s, p, w, a, by, add, m, pad, end, endWidth);
    }

    public static Metrics isBoring(CharSequence s, TextPaint p) {
        return isBoring(s, p, null);
    }

    /** Null if one line is not enough. */
    public static Metrics isBoring(CharSequence s, TextPaint p, Metrics m) {
        for (int i = 0; i < s.length(); i++) if (s.charAt(i) == '\n' || s.charAt(i) == '\t') return null;
        if (m == null) m = new Metrics();
        m.width = (int) Math.ceil(measure(s, 0, s.length(), p, m));
        return m;
    }
}
