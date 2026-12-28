package android.text;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Rect;
import android.text.style.CharacterStyle;
import android.text.style.MetricAffectingSpan;
import android.text.style.ReplacementSpan;
import java.util.ArrayList;
import opti.Native;

/** Text broken into lines. */
public abstract class Layout {
    public static final int DIR_LEFT_TO_RIGHT = 1, DIR_RIGHT_TO_LEFT = -1;
    public static final int BREAK_STRATEGY_SIMPLE = 0, BREAK_STRATEGY_HIGH_QUALITY = 1, BREAK_STRATEGY_BALANCED = 2, HYPHENATION_FREQUENCY_NONE = 0, HYPHENATION_FREQUENCY_NORMAL = 1;
    private static final int WIDE = 1 << 20;

    public enum Alignment { ALIGN_NORMAL, ALIGN_OPPOSITE, ALIGN_CENTER, ALIGN_LEFT, ALIGN_RIGHT }

    private final CharSequence text;
    private CharSequence shown;
    private final TextPaint paint;
    private int width;
    private Alignment align;
    private final float by, add;
    /** Start and end of every line, how wide it is, where it begins and where its letters stand. */
    private int[] lines;
    private float[] widths;
    private int[] tops, bases;
    private boolean cut;
    private int cutAt;
    private float widest;

    protected Layout(CharSequence s, TextPaint p, int width, Alignment a, float by, float add) {
        this(s, p, width, a, by, add, false, Integer.MAX_VALUE, null, width);
    }

    Layout(CharSequence s, TextPaint p, int width, Alignment a, float by, float add, boolean single, int maxLines, TextUtils.TruncateAt end, int endWidth) {
        text = shown = s;
        paint = p;
        this.width = width;
        align = a;
        this.by = by;
        this.add = add;
        boolean plain = plain(s);
        float wrap = single ? WIDE : Math.max(1, width);
        lines = plain ? Native.wrap(s.toString(), p.getTextSize(), p.opti$font(), wrap) : wrap(s, p, wrap);
        int n = lines.length / 2;
        boolean over = n > maxLines;
        if (over) lines = java.util.Arrays.copyOf(lines, (n = Math.max(0, maxLines)) * 2);
        if (end != null && n > 0) shorten(n - 1, over, end, endWidth);
        plain = plain(shown);
        widths = new float[n];
        tops = new int[n + 1];
        bases = new int[n];
        Paint.FontMetricsInt m = new Paint.FontMetricsInt();
        for (int i = 0; i < n; i++) {
            int from = lines[i * 2], to = lines[i * 2 + 1];
            // Spaces at the end of a line do not count.
            int solid = to;
            while (i + 1 < n && solid > from && shown.charAt(solid - 1) == ' ') solid--;
            widths[i] = measure(shown, from, solid, p, plain ? null : m);
            if (plain) p.getFontMetricsInt(m);
            widest = Math.max(widest, widths[i]);
            float tall = (m.descent - m.ascent) * by + add;
            if (i == n - 1) tall = Math.max(m.descent - m.ascent, (m.descent - m.ascent) * by);
            bases[i] = tops[i] - m.ascent;
            tops[i + 1] = tops[i] + Math.round(tall);
        }
    }

    /** Puts an ellipsis where text is missing from the last line. */
    private void shorten(int line, boolean over, TextUtils.TruncateAt end, int room) {
        int from = lines[line * 2], to = lines[line * 2 + 1];
        if (!over && measure(shown, from, to, paint, null) <= room) return;
        cut = true;
        float dots = paint.measureText("…");
        if (end == TextUtils.TruncateAt.START || end == TextUtils.TruncateAt.MIDDLE) {
            boolean start = end == TextUtils.TruncateAt.START;
            int a = start ? from : from + (to - from) / 2, b = a;
            while ((a > from || b < to) && measure(shown, from, a, paint, null) + measure(shown, b, to, paint, null) + dots > room) {
                if (b < to && (start || (b - from) + (a - from) <= to - from)) b++;
                else if (a > from) a--;
                else b++;
            }
            cutAt = a;
            shown = new SpannableStringBuilder(shown).replace(b, to, shown.subSequence(b, to)).replace(a, b, "…");
            lines[line * 2 + 1] = to - (b - a) + 1;
            return;
        }
        int lo = from, hi = to;
        while (lo < hi) {
            int mid = (lo + hi + 1) / 2;
            if (measure(shown, from, mid, paint, null) + dots <= room) lo = mid;
            else hi = mid - 1;
        }
        cutAt = lo;
        shown = plain(shown) ? shown.toString().substring(0, lo) + "…" : new SpannableStringBuilder(shown.subSequence(0, lo)).append("…");
        lines[line * 2 + 1] = lo + 1;
    }

    // --- pieces that look alike ---

    static boolean plain(CharSequence s) {
        return !(s instanceof Spanned) || ((Spanned) s).nextSpanTransition(-1, s.length() + 1, CharacterStyle.class) > s.length();
    }

    /** Width of a part; also how high its letters reach, if asked for. */
    static float measure(CharSequence s, int from, int to, TextPaint p, Paint.FontMetricsInt m) {
        if (m != null) p.getFontMetricsInt(m);
        if (from >= to) return 0;
        if (plain(s)) return p.measureText(s, from, to);
        Spanned t = (Spanned) s;
        TextPaint q = new TextPaint();
        Paint.FontMetricsInt k = new Paint.FontMetricsInt();
        float w = 0;
        for (int i = from, n; i < to; i = n) {
            n = t.nextSpanTransition(i, to, MetricAffectingSpan.class);
            q.set(p);
            ReplacementSpan instead = null;
            for (MetricAffectingSpan o : t.getSpans(i, n, MetricAffectingSpan.class)) {
                if (o instanceof ReplacementSpan) instead = (ReplacementSpan) o;
                else o.updateMeasureState(q);
            }
            q.getFontMetricsInt(k);
            w += instead != null ? instead.getSize(q, s, i, n, k) : q.measureText(s, i, n);
            if (m == null) continue;
            m.ascent = m.top = Math.min(m.ascent, k.ascent + q.baselineShift);
            m.descent = m.bottom = Math.max(m.descent, k.descent + q.baselineShift);
        }
        return w;
    }

    private static int[] wrap(CharSequence s, TextPaint p, float max) {
        ArrayList<Integer> out = new ArrayList<Integer>();
        int n = s.length(), start = 0, at = 0;
        float w = 0;
        while (at < n) {
            if (s.charAt(at) == '\n') {
                out.add(start);
                out.add(at);
                start = ++at;
                w = 0;
                continue;
            }
            // A word with the spaces behind it.
            int e = at;
            while (e < n && s.charAt(e) != ' ' && s.charAt(e) != '\n') e++;
            float word = measure(s, at, e, p, null);
            if (w + word > max && at > start) {
                out.add(start);
                out.add(at);
                start = at;
                w = 0;
            }
            while (word > max && e - at > 1) {
                int k = at + 1;
                while (k < e && measure(s, at, k + 1, p, null) <= max) k++;
                if (k >= e) break;
                out.add(at);
                out.add(k);
                start = at = k;
                word = measure(s, at, e, p, null);
            }
            int spaces = e;
            while (spaces < n && s.charAt(spaces) == ' ') spaces++;
            w += word + measure(s, e, spaces, p, null);
            at = spaces;
        }
        out.add(start);
        out.add(n);
        int[] v = new int[out.size()];
        for (int i = 0; i < v.length; i++) v[i] = out.get(i);
        return v;
    }

    private void draw(Canvas c, int line) {
        int from = lines[line * 2], to = lines[line * 2 + 1];
        float x = getLineLeft(line);
        int y = bases[line], top = tops[line], bottom = tops[line + 1];
        if (from >= to) return;
        if (plain(shown)) {
            c.drawText(shown, from, to, x, y, paint);
            return;
        }
        Spanned t = (Spanned) shown;
        TextPaint q = new TextPaint();
        for (int i = from, n; i < to; i = n) {
            n = t.nextSpanTransition(i, to, CharacterStyle.class);
            q.set(paint);
            ReplacementSpan instead = null;
            for (CharacterStyle o : t.getSpans(i, n, CharacterStyle.class)) {
                if (o instanceof ReplacementSpan) instead = (ReplacementSpan) o;
                else o.updateDrawState(q);
            }
            float w = instead != null ? instead.getSize(q, shown, i, n, null) : q.measureText(shown, i, n);
            if (q.bgColor != 0) {
                Paint b = new Paint();
                b.setColor(q.bgColor);
                c.drawRect(x, top, x + w, bottom, b);
            }
            if (instead != null) instead.draw(c, shown, i, n, x, top, y, bottom, q);
            else c.drawText(shown, i, n, x, y + q.baselineShift, q);
            x += w;
        }
    }

    public void draw(Canvas c) {
        for (int i = 0; i < getLineCount(); i++) draw(c, i);
    }

    public void draw(Canvas c, Path highlight, Paint p, int offset) {
        if (highlight != null) c.drawPath(highlight, p);
        draw(c);
    }

    /** Makes it narrower or wider if that changes no line. */
    boolean fit(int w) {
        if (w == width) return true;
        if (widest > w || w > width || cut) return false;
        width = w;
        return true;
    }

    float widest() {
        return widest;
    }

    // --- questions about it ---

    public final CharSequence getText() {
        return text;
    }

    public final TextPaint getPaint() {
        return paint;
    }

    public final int getWidth() {
        return width;
    }

    public final void increaseWidthTo(int w) {
        width = Math.max(w, width);
    }

    public int getEllipsizedWidth() {
        return width;
    }

    public final Alignment getAlignment() {
        return align;
    }

    public final float getSpacingMultiplier() {
        return by;
    }

    public final float getSpacingAdd() {
        return add;
    }

    public int getLineCount() {
        return widths.length;
    }

    public int getHeight() {
        return tops[tops.length - 1];
    }

    public int getLineTop(int i) {
        return tops[Math.min(i, tops.length - 1)];
    }

    public final int getLineBottom(int i) {
        return tops[i + 1];
    }

    public final int getLineBaseline(int i) {
        return bases[i];
    }

    public final int getLineAscent(int i) {
        return tops[i] - bases[i];
    }

    public int getLineDescent(int i) {
        return tops[i + 1] - bases[i];
    }

    public int getTopPadding() {
        return 0;
    }

    public int getBottomPadding() {
        return 0;
    }

    public int getLineStart(int i) {
        return i >= widths.length ? text.length() : lines[i * 2];
    }

    public final int getLineEnd(int i) {
        return i + 1 >= widths.length ? text.length() : lines[i * 2 + 2];
    }

    public int getLineVisibleEnd(int i) {
        return lines[i * 2 + 1];
    }

    public float getLineWidth(int i) {
        return widths[i];
    }

    public float getLineMax(int i) {
        return widths[i];
    }

    public float getLineLeft(int i) {
        float room = Math.max(0, width - widths[i]);
        return align == Alignment.ALIGN_CENTER ? room / 2 : align == Alignment.ALIGN_OPPOSITE || align == Alignment.ALIGN_RIGHT ? room : 0;
    }

    public float getLineRight(int i) {
        return getLineLeft(i) + widths[i];
    }

    public int getLineBounds(int i, Rect r) {
        if (r != null) r.set(0, tops[i], width, tops[i + 1]);
        return bases[i];
    }

    public int getParagraphDirection(int i) {
        return DIR_LEFT_TO_RIGHT;
    }

    public final Alignment getParagraphAlignment(int i) {
        return align;
    }

    public final int getParagraphLeft(int i) {
        return 0;
    }

    public final int getParagraphRight(int i) {
        return width;
    }

    public boolean isRtlCharAt(int i) {
        return false;
    }

    public int getLineForVertical(int y) {
        int i = 0;
        while (i + 1 < widths.length && tops[i + 1] <= y) i++;
        return i;
    }

    public int getLineForOffset(int at) {
        int i = 0;
        while (i + 1 < widths.length && lines[i * 2 + 2] <= at) i++;
        return i;
    }

    public float getPrimaryHorizontal(int at) {
        if (widths.length == 0) return 0;
        int i = getLineForOffset(at), from = lines[i * 2];
        return getLineLeft(i) + measure(shown, from, Math.max(from, Math.min(at, lines[i * 2 + 1])), paint, null);
    }

    public float getSecondaryHorizontal(int at) {
        return getPrimaryHorizontal(at);
    }

    public int getOffsetForHorizontal(int line, float x) {
        int at = lines[line * 2], end = lines[line * 2 + 1];
        float left = getLineLeft(line), last = 0;
        for (int from = at; at < end; at++) {
            float w = measure(shown, from, at + 1, paint, null);
            if (x < left + (last + w) / 2) break;
            last = w;
        }
        return at;
    }

    public int getOffsetToLeftOf(int at) {
        return Math.max(0, at - 1);
    }

    public int getOffsetToRightOf(int at) {
        return Math.min(text.length(), at + 1);
    }

    public int getEllipsisCount(int line) {
        return cut && line == widths.length - 1 ? text.length() - cutAt : 0;
    }

    public int getEllipsisStart(int line) {
        return cut && line == widths.length - 1 ? cutAt - lines[line * 2] : 0;
    }

    public void getSelectionPath(int from, int to, Path out) {
        out.reset();
        for (int i = getLineForOffset(from); from < to && i <= getLineForOffset(to); i++) {
            float l = i == getLineForOffset(from) ? getPrimaryHorizontal(from) : getLineLeft(i);
            float r = i == getLineForOffset(to) ? getPrimaryHorizontal(to) : getLineRight(i);
            out.addRect(l, tops[i], r, tops[i + 1], Path.Direction.CW);
        }
    }

    public void getCursorPath(int at, Path out, CharSequence s) {
        out.reset();
        int i = getLineForOffset(at);
        float x = getPrimaryHorizontal(at);
        out.moveTo(x, tops[i]);
        out.lineTo(x, tops[i + 1]);
    }

    public static float getDesiredWidth(CharSequence s, TextPaint p) {
        return getDesiredWidth(s, 0, s.length(), p);
    }

    public static float getDesiredWidth(CharSequence s, int from, int to, TextPaint p) {
        float w = 0;
        for (int i = from; i <= to; ) {
            int e = i;
            while (e < to && s.charAt(e) != '\n') e++;
            w = Math.max(w, measure(s, i, e, p, null));
            i = e + 1;
        }
        return w;
    }
}
