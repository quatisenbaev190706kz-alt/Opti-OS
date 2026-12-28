package android.text;

public class StaticLayout extends Layout {
    public static final class Builder {
        private CharSequence text;
        private final TextPaint paint;
        private final int width;
        private Alignment align = Alignment.ALIGN_NORMAL;
        private float by = 1, add;
        private int max = Integer.MAX_VALUE, endWidth;
        private TextUtils.TruncateAt end;

        private Builder(CharSequence s, TextPaint p, int w) {
            text = s;
            paint = p;
            width = endWidth = w;
        }

        public static Builder obtain(CharSequence s, int from, int to, TextPaint p, int w) {
            return new Builder(s.subSequence(from, to), p, w);
        }

        public Builder setText(CharSequence s) {
            text = s;
            return this;
        }

        public Builder setAlignment(Alignment a) {
            align = a;
            return this;
        }

        public Builder setLineSpacing(float add, float by) {
            this.add = add;
            this.by = by;
            return this;
        }

        public Builder setMaxLines(int n) {
            max = n;
            return this;
        }

        public Builder setEllipsize(TextUtils.TruncateAt t) {
            end = t;
            return this;
        }

        public Builder setEllipsizedWidth(int w) {
            endWidth = w;
            return this;
        }

        public Builder setIncludePad(boolean on) {
            return this;
        }

        public Builder setBreakStrategy(int s) {
            return this;
        }

        public Builder setHyphenationFrequency(int f) {
            return this;
        }

        public Builder setTextDirection(TextDirectionHeuristic h) {
            return this;
        }

        public StaticLayout build() {
            return new StaticLayout(text, paint, width, align, by, add, false, max, end, endWidth);
        }
    }

    StaticLayout(CharSequence s, TextPaint p, int w, Alignment a, float by, float add, boolean single, int max, TextUtils.TruncateAt end, int endWidth) {
        super(s, p, w, a, by, add, single, max, end, endWidth);
    }

    public StaticLayout(CharSequence s, TextPaint p, int w, Alignment a, float by, float add, boolean pad) {
        super(s, p, w, a, by, add);
    }

    public StaticLayout(CharSequence s, int from, int to, TextPaint p, int w, Alignment a, float by, float add, boolean pad) {
        super(s.subSequence(from, to), p, w, a, by, add);
    }

    public StaticLayout(CharSequence s, int from, int to, TextPaint p, int w, Alignment a, float by, float add, boolean pad, TextUtils.TruncateAt end, int endWidth) {
        super(s.subSequence(from, to), p, w, a, by, add, false, Integer.MAX_VALUE, end, endWidth);
    }

    // For TextView, which is in another package.

    public static StaticLayout opti$make(CharSequence s, TextPaint p, int w, Alignment a, float by, float add, boolean single, int max, TextUtils.TruncateAt end) {
        return new StaticLayout(s, p, w, a, by, add, single, max, end, w);
    }

    public final boolean opti$fit(int w) {
        return fit(w);
    }

    public final float opti$widest() {
        return widest();
    }
}
