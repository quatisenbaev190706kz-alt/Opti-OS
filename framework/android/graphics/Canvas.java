package android.graphics;

import opti.Native;

/**
 * Records drawing commands. Points go through a full 2x3 matrix; text and
 * rounded corners follow its position and scale but not its rotation.
 */
public class Canvas {
    // x' = a x + c y + e, y' = b x + d y + f
    private float a = 1, b, c, d = 1, e, f;
    // The clip, on the screen.
    private float cl, ct, cr, cb;
    /** Multiplies the opacity of everything drawn. */
    private float alpha = 1;
    private float[] saved = new float[11 * 16];
    private int depth;
    private int width, height;

    public Canvas() {}

    /** Starts a frame. */
    public void opti$begin(int w, int h) {
        width = w;
        height = h;
        a = d = alpha = 1;
        b = c = e = f = cl = ct = 0;
        cr = w;
        cb = h;
        depth = 0;
        clipChanged();
    }

    private void clipChanged() {
        Native.clip(cl, ct, Math.max(cl, cr), Math.max(ct, cb));
    }

    public int getWidth() {
        return width;
    }

    public int getHeight() {
        return height;
    }

    /** The app draws with its own density in mind already. */
    public boolean isHardwareAccelerated() {
        return false;
    }

    // --- state ---

    public int save() {
        if ((depth + 1) * 11 > saved.length) saved = java.util.Arrays.copyOf(saved, saved.length * 2);
        float[] s = saved;
        int i = depth * 11;
        s[i] = a;
        s[i + 1] = b;
        s[i + 2] = c;
        s[i + 3] = d;
        s[i + 4] = e;
        s[i + 5] = f;
        s[i + 6] = cl;
        s[i + 7] = ct;
        s[i + 8] = cr;
        s[i + 9] = cb;
        s[i + 10] = alpha;
        return ++depth;
    }

    public void restore() {
        if (depth == 0) throw new IllegalStateException("Underflow in restore");
        float[] s = saved;
        int i = --depth * 11;
        a = s[i];
        b = s[i + 1];
        c = s[i + 2];
        d = s[i + 3];
        e = s[i + 4];
        f = s[i + 5];
        cl = s[i + 6];
        ct = s[i + 7];
        cr = s[i + 8];
        cb = s[i + 9];
        alpha = s[i + 10];
        clipChanged();
    }

    public int getSaveCount() {
        return depth + 1;
    }

    public void restoreToCount(int n) {
        while (depth >= Math.max(1, n)) restore();
    }

    public void opti$fade(float by) {
        alpha *= Math.max(0, Math.min(1, by));
    }

    public void translate(float x, float y) {
        e += a * x + c * y;
        f += b * x + d * y;
    }

    public void scale(float x, float y) {
        a *= x;
        b *= x;
        c *= y;
        d *= y;
    }

    public final void scale(float x, float y, float px, float py) {
        translate(px, py);
        scale(x, y);
        translate(-px, -py);
    }

    public void rotate(float degrees) {
        float s = (float) Math.sin(Math.toRadians(degrees)), k = (float) Math.cos(Math.toRadians(degrees));
        float na = a * k + c * s, nb = b * k + d * s;
        c = c * k - a * s;
        d = d * k - b * s;
        a = na;
        b = nb;
    }

    public final void rotate(float degrees, float px, float py) {
        translate(px, py);
        rotate(degrees);
        translate(-px, -py);
    }

    public boolean clipRect(float l, float t, float r, float b) {
        float x0 = x(l, t), y0 = y(l, t), x1 = x(r, b), y1 = y(r, b), x2 = x(l, b), y2 = y(l, b), x3 = x(r, t), y3 = y(r, t);
        cl = Math.max(cl, Math.min(Math.min(x0, x1), Math.min(x2, x3)));
        ct = Math.max(ct, Math.min(Math.min(y0, y1), Math.min(y2, y3)));
        cr = Math.min(cr, Math.max(Math.max(x0, x1), Math.max(x2, x3)));
        cb = Math.min(cb, Math.max(Math.max(y0, y1), Math.max(y2, y3)));
        clipChanged();
        return cl < cr && ct < cb;
    }

    public boolean clipRect(int l, int t, int r, int b) {
        return clipRect((float) l, (float) t, (float) r, (float) b);
    }

    public boolean clipRect(Rect r) {
        return clipRect(r.left, r.top, r.right, r.bottom);
    }

    public boolean clipRect(RectF r) {
        return clipRect(r.left, r.top, r.right, r.bottom);
    }

    /** True if nothing drawn there could be seen. */
    public boolean quickReject(float l, float t, float r, float b) {
        if (turned()) return false;
        float x0 = x(l, t), y0 = y(l, t), x1 = x(r, b), y1 = y(r, b);
        return Math.max(x0, x1) <= cl || Math.min(x0, x1) >= cr || Math.max(y0, y1) <= ct || Math.min(y0, y1) >= cb;
    }

    public final Rect getClipBounds() {
        Rect r = new Rect();
        getClipBounds(r);
        return r;
    }

    public boolean getClipBounds(Rect r) {
        float det = a * d - b * c;
        if (det == 0) {
            r.setEmpty();
            return false;
        }
        float x0 = (d * (cl - e) - c * (ct - f)) / det, y0 = (a * (ct - f) - b * (cl - e)) / det;
        float x1 = (d * (cr - e) - c * (cb - f)) / det, y1 = (a * (cb - f) - b * (cr - e)) / det;
        r.set(Math.round(Math.min(x0, x1)), Math.round(Math.min(y0, y1)), Math.round(Math.max(x0, x1)), Math.round(Math.max(y0, y1)));
        return !r.isEmpty();
    }

    private float x(float px, float py) {
        return a * px + c * py + e;
    }

    private float y(float px, float py) {
        return b * px + d * py + f;
    }

    private boolean turned() {
        return b != 0 || c != 0;
    }

    /** By how much lengths grow. */
    private float scale() {
        return (float) Math.sqrt(Math.abs(a * d - b * c));
    }

    private int color(int k) {
        return alpha == 1 ? k : k & 0xffffff | Math.round((k >>> 24) * alpha) << 24;
    }

    private static boolean fills(Paint p) {
        return p.getStyle() != Paint.Style.STROKE;
    }

    private static boolean strokes(Paint p) {
        return p.getStyle() != Paint.Style.FILL;
    }

    /** Width of a stroke on the screen; 0 means a hairline. */
    private float stroke(Paint p) {
        return Math.max(1, p.getStrokeWidth() * scale());
    }

    // --- drawing ---

    public void drawColor(int k) {
        Native.rect(cl, ct, cr, cb, 0, color(k));
    }

    public void drawRGB(int r, int g, int b) {
        drawColor(Color.rgb(r, g, b));
    }

    public void drawARGB(int a, int r, int g, int b) {
        drawColor(Color.argb(a, r, g, b));
    }

    public void drawPaint(Paint p) {
        drawColor(p.getColor());
    }

    public void drawLine(float x0, float y0, float x1, float y1, Paint p) {
        Native.line(x(x0, y0), y(x0, y0), x(x1, y1), y(x1, y1), stroke(p), color(p.getColor()));
    }

    public void drawLines(float[] v, Paint p) {
        drawLines(v, 0, v.length, p);
    }

    public void drawLines(float[] v, int from, int count, Paint p) {
        for (int i = from; i + 3 < from + count; i += 4) drawLine(v[i], v[i + 1], v[i + 2], v[i + 3], p);
    }

    public void drawPoint(float x, float y, Paint p) {
        drawLine(x, y, x, y, p);
    }

    public void drawPoints(float[] v, Paint p) {
        for (int i = 0; i + 1 < v.length; i += 2) drawPoint(v[i], v[i + 1], p);
    }

    public void drawRect(RectF r, Paint p) {
        drawRect(r.left, r.top, r.right, r.bottom, p);
    }

    public void drawRect(Rect r, Paint p) {
        drawRect((float) r.left, (float) r.top, (float) r.right, (float) r.bottom, p);
    }

    public void drawRect(float l, float t, float r, float b, Paint p) {
        drawRoundRect(l, t, r, b, 0, 0, p);
    }

    public void drawRoundRect(RectF r, float rx, float ry, Paint p) {
        drawRoundRect(r.left, r.top, r.right, r.bottom, rx, ry, p);
    }

    public void drawRoundRect(float l, float t, float r, float b, float rx, float ry, Paint p) {
        int k = color(p.getColor());
        if (turned()) {
            Path o = new Path();
            if (rx > 0) o.addRoundRect(new RectF(l, t, r, b), rx, ry, Path.Direction.CW);
            else o.addRect(l, t, r, b, Path.Direction.CW);
            drawPath(o, p);
            return;
        }
        float x0 = Math.min(x(l, t), x(r, b)), x1 = Math.max(x(l, t), x(r, b));
        float y0 = Math.min(y(l, t), y(r, b)), y1 = Math.max(y(l, t), y(r, b));
        float rad = Math.min(rx * scale(), Math.min(x1 - x0, y1 - y0) / 2);
        if (fills(p)) {
            float w = strokes(p) ? stroke(p) / 2 : 0;
            Native.rect(x0 - w, y0 - w, x1 + w, y1 + w, rad > 0 ? rad + w : 0, k);
            return;
        }
        float w = stroke(p), h = w / 2;
        if (rad <= 0) {
            // Four strips that do not overlap, so translucent colours stay even.
            Native.rect(x0 - h, y0 - h, x1 + h, y0 + h, 0, k);
            Native.rect(x0 - h, y1 - h, x1 + h, y1 + h, 0, k);
            Native.rect(x0 - h, y0 + h, x0 + h, y1 - h, 0, k);
            Native.rect(x1 - h, y0 + h, x1 + h, y1 - h, 0, k);
            return;
        }
        float q = (float) Math.PI / 2;
        Native.rect(x0 + rad, y0 - h, x1 - rad, y0 + h, 0, k);
        Native.rect(x0 + rad, y1 - h, x1 - rad, y1 + h, 0, k);
        Native.rect(x0 - h, y0 + rad, x0 + h, y1 - rad, 0, k);
        Native.rect(x1 - h, y0 + rad, x1 + h, y1 - rad, 0, k);
        corner(x1 - rad, y0 + rad, rad, w, 0, k);
        corner(x1 - rad, y1 - rad, rad, w, q, k);
        corner(x0 + rad, y1 - rad, rad, w, 2 * q, k);
        corner(x0 + rad, y0 + rad, rad, w, 3 * q, k);
    }

    private static void corner(float x, float y, float r, float w, float from, int k) {
        Native.arc(x, y, r, w, from, from + (float) Math.PI / 2, k);
    }

    public void drawCircle(float x, float y, float r, Paint p) {
        float cx = x(x, y), cy = y(x, y), s = scale() * r, w = strokes(p) ? stroke(p) : 0;
        int k = color(p.getColor());
        if (fills(p)) Native.rect(cx - s - w / 2, cy - s - w / 2, cx + s + w / 2, cy + s + w / 2, s + w / 2, k);
        else Native.arc(cx, cy, s, w, 0, 7, k);
    }

    public void drawOval(RectF r, Paint p) {
        if (Math.abs(r.width() - r.height()) < 1) {
            drawCircle(r.centerX(), r.centerY(), r.width() / 2, p);
        } else {
            Path o = new Path();
            o.addOval(r, Path.Direction.CW);
            drawPath(o, p);
        }
    }

    public void drawOval(float l, float t, float r, float b, Paint p) {
        drawOval(new RectF(l, t, r, b), p);
    }

    public void drawArc(float l, float t, float r, float b, float start, float sweep, boolean center, Paint p) {
        drawArc(new RectF(l, t, r, b), start, sweep, center, p);
    }

    public void drawArc(RectF r, float start, float sweep, boolean center, Paint p) {
        if (sweep < 0) {
            start += sweep;
            sweep = -sweep;
        }
        if (!fills(p) && !center && !turned() && Math.abs(r.width() - r.height()) < 1) {
            float from = (float) Math.toRadians(start + 90);
            float cx = x(r.centerX(), r.centerY()), cy = y(r.centerX(), r.centerY());
            Native.arc(cx, cy, r.width() / 2 * scale(), stroke(p), from, from + (float) Math.toRadians(sweep), color(p.getColor()));
            return;
        }
        Path o = new Path();
        if (center) o.moveTo(r.centerX(), r.centerY());
        o.arcTo(r, start, sweep, !center);
        if (center) o.close();
        drawPath(o, p);
    }

    public void drawPath(Path o, Paint p) {
        if (o.size == 0) return;
        float[] v = new float[o.size];
        for (int i = 0; i < v.length; i += 2) {
            v[i] = x(o.points[i], o.points[i + 1]);
            v[i + 1] = y(o.points[i], o.points[i + 1]);
        }
        int n = o.starts.size(), k = color(p.getColor());
        int[] counts = new int[n];
        for (int i = 0; i < n; i++) counts[i] = ((i + 1 < n ? o.starts.get(i + 1) : v.length) - o.starts.get(i)) / 2;
        if (fills(p)) Native.fill(v, counts, k);
        if (!strokes(p)) return;
        float w = stroke(p);
        for (int i = 0, at = 0; i < n; at += counts[i++] * 2) {
            int end = at + counts[i] * 2 - 2;
            for (int j = at; j < end; j += 2) Native.line(v[j], v[j + 1], v[j + 2], v[j + 3], w, k);
            if (o.closed.get(i)) Native.line(v[end], v[end + 1], v[at], v[at + 1], w, k);
        }
    }

    public void drawText(String s, float x, float y, Paint p) {
        if (p.getTextAlign() != Paint.Align.LEFT) {
            float w = p.measureText(s);
            x -= p.getTextAlign() == Paint.Align.CENTER ? w / 2 : w;
        }
        Native.text(s, x(x, y), y(x, y), p.getTextSize() * scale(), p.opti$font(), color(p.getColor()));
        int marks = p.getFlags() & (Paint.UNDERLINE_TEXT_FLAG | Paint.STRIKE_THRU_TEXT_FLAG);
        if (marks == 0) return;
        float size = p.getTextSize(), w = p.measureText(s), half = Math.max(1, size / 18) / 2;
        Paint line = new Paint();
        line.setColor(p.getColor());
        if ((marks & Paint.STRIKE_THRU_TEXT_FLAG) != 0) drawRect(x, y - size * 0.26f - half, x + w, y - size * 0.26f + half, line);
        if ((marks & Paint.UNDERLINE_TEXT_FLAG) != 0) drawRect(x, y + size * 0.12f - half, x + w, y + size * 0.12f + half, line);
    }

    public void drawText(CharSequence s, int from, int to, float x, float y, Paint p) {
        drawText(s.toString().substring(from, to), x, y, p);
    }

    public void drawText(String s, int from, int to, float x, float y, Paint p) {
        drawText(s.substring(from, to), x, y, p);
    }

    public void drawText(char[] v, int from, int count, float x, float y, Paint p) {
        drawText(new String(v, from, count), x, y, p);
    }
}
