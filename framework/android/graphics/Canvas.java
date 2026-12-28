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
    /** What is drawn into; null for the screen. */
    private Bitmap bitmap;
    /** What clipPath leaves; null for no limit but the rectangle. On the screen, like the clip. */
    private Path shape;
    /** The shapes and layers (their paints) of the saved states; null while there are none. */
    private Path[] shapes;
    private Paint[] layers;
    /** Who drew last: opti.Native has only one state. */
    private static Canvas current;
    private static final Paint LAYER = new Paint();

    public Canvas() {}

    public Canvas(Bitmap b) {
        setBitmap(b);
    }

    public void setBitmap(Bitmap b) {
        bitmap = b;
        if (b == null) return;
        if (!b.isMutable()) throw new IllegalStateException("Immutable bitmap passed to Canvas constructor");
        opti$begin(b.getWidth(), b.getHeight());
    }

    /** Before anything is drawn. */
    private void use() {
        if (current == this) return;
        current = this;
        Native.target(bitmap);
        clipChanged();
        clipShape();
    }

    private void clipShape() {
        if (shape == null) {
            Native.clipPath(null, null);
        } else {
            Native.clipPath(java.util.Arrays.copyOf(shape.points, shape.size), shape.counts());
        }
    }

    /** Starts a frame. */
    public void opti$begin(int w, int h) {
        current = null;
        shape = null;
        shapes = null;
        layers = null;
        width = w;
        height = h;
        a = d = alpha = 1;
        b = c = e = f = cl = ct = 0;
        cr = w;
        cb = h;
        depth = 0;
        use();
    }

    private void clipChanged() {
        if (current == this) Native.clip(cl, ct, Math.max(cl, cr), Math.max(ct, cb));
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
        if (shape != null || shapes != null) {
            if (shapes == null) shapes = new Path[depth + 8];
            if (depth >= shapes.length) shapes = java.util.Arrays.copyOf(shapes, depth * 2);
            shapes[depth] = shape;
        }
        return ++depth;
    }

    public int save(int flags) {
        return save();
    }

    public static final int ALL_SAVE_FLAG = 31, MATRIX_SAVE_FLAG = 1, CLIP_SAVE_FLAG = 2, HAS_ALPHA_LAYER_SAVE_FLAG = 4, FULL_COLOR_LAYER_SAVE_FLAG = 8, CLIP_TO_LAYER_SAVE_FLAG = 16;

    public int saveLayer(float l, float t, float r, float b, Paint p) {
        int n = save();
        clipRect(l, t, r, b);
        use();
        Native.layer();
        if (layers == null) layers = new Paint[depth + 8];
        if (depth >= layers.length) layers = java.util.Arrays.copyOf(layers, depth * 2);
        layers[depth] = p == null ? LAYER : new Paint(p);
        return n;
    }

    public int saveLayer(RectF r, Paint p) {
        return r == null ? saveLayer(-1e6f, -1e6f, 1e6f, 1e6f, p) : saveLayer(r.left, r.top, r.right, r.bottom, p);
    }

    public int saveLayer(float l, float t, float r, float b, Paint p, int flags) {
        return saveLayer(l, t, r, b, p);
    }

    public int saveLayer(RectF r, Paint p, int flags) {
        return saveLayer(r, p);
    }

    public int saveLayerAlpha(float l, float t, float r, float b, int alpha) {
        Paint p = new Paint();
        p.setAlpha(alpha);
        return saveLayer(l, t, r, b, p);
    }

    public int saveLayerAlpha(RectF r, int alpha) {
        return saveLayerAlpha(r.left, r.top, r.right, r.bottom, alpha);
    }

    public int saveLayerAlpha(float l, float t, float r, float b, int alpha, int flags) {
        return saveLayerAlpha(l, t, r, b, alpha);
    }

    public int saveLayerAlpha(RectF r, int alpha, int flags) {
        return saveLayerAlpha(r, alpha);
    }

    public void restore() {
        if (depth == 0) throw new IllegalStateException("Underflow in restore");
        Paint layer = layers != null && depth < layers.length ? layers[depth] : null;
        if (layer != null) {
            use();
            boolean fancy = begin(layer);
            Native.unlayer(layer.getAlpha());
            if (fancy) Native.plain();
            layers[depth] = null;
        }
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
        Path was = shape;
        shape = shapes != null && depth < shapes.length ? shapes[depth] : null;
        if (shape != was && current == this) clipShape();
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

    public void skew(float x, float y) {
        float na = a + c * y, nb = b + d * y;
        c += a * x;
        d += b * x;
        a = na;
        b = nb;
    }

    public void concat(Matrix m) {
        if (m == null) return;
        float[] v = m.v;
        float na = a * v[0] + c * v[3], nb = b * v[0] + d * v[3], nc = a * v[1] + c * v[4], nd = b * v[1] + d * v[4];
        e += a * v[2] + c * v[5];
        f += b * v[2] + d * v[5];
        a = na;
        b = nb;
        c = nc;
        d = nd;
    }

    public void setMatrix(Matrix m) {
        a = d = 1;
        b = c = e = f = 0;
        concat(m);
    }

    public void getMatrix(Matrix m) {
        m.setValues(new float[] {a, c, e, b, d, f, 0, 0, 1});
    }

    public final Matrix getMatrix() {
        Matrix m = new Matrix();
        getMatrix(m);
        return m;
    }

    public boolean clipPath(Path p) {
        Path q = new Path();
        for (int i = 0; i < p.size; i += 2) q.put(x(p.points[i], p.points[i + 1]), y(p.points[i], p.points[i + 1]));
        q.starts.addAll(p.starts);
        q.closed.addAll(p.closed);
        // Of two shapes the last one counts, inside the rectangle of the first.
        RectF r = new RectF();
        q.computeBounds(r, true);
        cl = Math.max(cl, r.left);
        ct = Math.max(ct, r.top);
        cr = Math.min(cr, r.right);
        cb = Math.min(cb, r.bottom);
        clipChanged();
        shape = q;
        if (current == this) clipShape();
        return cl < cr && ct < cb;
    }

    public boolean clipPath(Path p, Region.Op op) {
        return op == Region.Op.INTERSECT || op == Region.Op.REPLACE ? clipPath(p) : true;
    }

    public boolean clipRect(float l, float t, float r, float b, Region.Op op) {
        return op == Region.Op.INTERSECT || op == Region.Op.REPLACE ? clipRect(l, t, r, b) : true;
    }

    public boolean clipRect(Rect r, Region.Op op) {
        return clipRect(r.left, r.top, r.right, r.bottom, op);
    }

    public boolean clipRect(RectF r, Region.Op op) {
        return clipRect(r.left, r.top, r.right, r.bottom, op);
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

    /** Gets everything about a paint ready that is more than a colour; if there is any, call Native.plain() afterwards. */
    private boolean begin(Paint p) {
        use();
        Shader s = p.getShader();
        ColorFilter k = p.getColorFilter();
        int mode = p.opti$mode();
        float blur = p.getMaskFilter() instanceof BlurMaskFilter ? ((BlurMaskFilter) p.getMaskFilter()).radius * scale() : 0;
        if (s == null && k == null && mode == 3 && blur == 0) return false;
        shade(s, mode, k, blur);
        return true;
    }

    private void shade(Shader s, int mode, ColorFilter k, float blur) {
        float[] m = null;
        if (s != null) {
            Matrix t = new Matrix();
            getMatrix(t);
            Matrix unit = s.opti$unit(), back = new Matrix();
            t.preConcat(unit);
            if (t.invert(back)) m = back.opti$six();
        }
        boolean blend = k instanceof PorterDuffColorFilter;
        Native.shade(s == null ? 0 : s.kind, m, s == null ? null : s.colors, s == null ? null : s.at, s == null ? null : s.bitmap,
            s == null ? 0 : s.tileX, s == null ? 0 : s.tileY, mode, blend ? ((PorterDuffColorFilter) k).mode.ordinal() : -1,
            blend ? ((PorterDuffColorFilter) k).color : 0, k == null ? null : k.opti$matrix(), blur);
    }

    /** Draws the shadow of something with the paint for it; false if there is none. */
    private boolean shadow(Paint p) {
        if (p.shadowRadius <= 0 || p.shadowColor >>> 24 == 0) return false;
        use();
        shade(null, 3, null, p.shadowRadius * scale());
        return true;
    }

    private static int shadowColor(Paint p) {
        return p.shadowColor >>> 24 == 255 ? p.shadowColor & 0xffffff | p.getAlpha() << 24 : p.shadowColor;
    }

    public void drawColor(int k) {
        use();
        Native.rect(cl, ct, cr, cb, 0, color(k));
    }

    public void drawColor(int k, PorterDuff.Mode m) {
        use();
        shade(null, m.ordinal(), null, 0);
        Native.rect(cl, ct, cr, cb, 0, color(k));
        Native.plain();
    }

    public void drawRGB(int r, int g, int b) {
        drawColor(Color.rgb(r, g, b));
    }

    public void drawARGB(int a, int r, int g, int b) {
        drawColor(Color.argb(a, r, g, b));
    }

    public void drawPaint(Paint p) {
        boolean fancy = begin(p);
        Native.rect(cl, ct, cr, cb, 0, color(p.getColor()));
        if (fancy) Native.plain();
    }

    public void drawLine(float x0, float y0, float x1, float y1, Paint p) {
        if (p.getPathEffect() != null) {
            Path o = new Path();
            o.moveTo(x0, y0);
            o.lineTo(x1, y1);
            Paint q = new Paint(p);
            q.setStyle(Paint.Style.STROKE);
            drawPath(o, q);
            return;
        }
        boolean fancy = begin(p);
        // Flat ends are half a width shorter than round ones.
        float w = stroke(p), len = (float) Math.hypot(x1 - x0, y1 - y0), cut = p.getStrokeCap() == Paint.Cap.BUTT && w > 3 ? p.getStrokeWidth() / 2 : 0;
        if (cut > 0 && len > 0 && !turned() && (x0 == x1 || y0 == y1)) {
            float ax = x(Math.min(x0, x1), Math.min(y0, y1)), ay = y(Math.min(x0, x1), Math.min(y0, y1)), bx = x(Math.max(x0, x1), Math.max(y0, y1)), by = y(Math.max(x0, x1), Math.max(y0, y1));
            if (y0 == y1) Native.rect(Math.min(ax, bx), ay - w / 2, Math.max(ax, bx), ay + w / 2, 0, color(p.getColor()));
            else Native.rect(ax - w / 2, Math.min(ay, by), ax + w / 2, Math.max(ay, by), 0, color(p.getColor()));
        } else {
            Native.line(x(x0, y0), y(x0, y0), x(x1, y1), y(x1, y1), w, color(p.getColor()));
        }
        if (fancy) Native.plain();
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
        if (shadow(p)) {
            translate(p.shadowDx, p.shadowDy);
            box(l, t, r, b, rx, ry, p, color(shadowColor(p)));
            translate(-p.shadowDx, -p.shadowDy);
            Native.plain();
        }
        boolean fancy = begin(p);
        box(l, t, r, b, rx, ry, p, color(p.getColor()));
        if (fancy) Native.plain();
    }

    private void box(float l, float t, float r, float b, float rx, float ry, Paint p, int k) {
        if (turned() || p.getPathEffect() != null) {
            Path o = new Path();
            if (rx > 0) o.addRoundRect(new RectF(l, t, r, b), rx, ry, Path.Direction.CW);
            else o.addRect(l, t, r, b, Path.Direction.CW);
            outline(o, p, k);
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
        if (p.getPathEffect() != null || Math.abs(Math.abs(a * d - b * c) - a * a - b * b) > 1e-3f * (a * a + b * b)) {
            Path o = new Path();
            o.addCircle(x, y, r, Path.Direction.CW);
            drawPath(o, p);
            return;
        }
        if (shadow(p)) {
            circle(x + p.shadowDx, y + p.shadowDy, r, p, color(shadowColor(p)));
            Native.plain();
        }
        boolean fancy = begin(p);
        circle(x, y, r, p, color(p.getColor()));
        if (fancy) Native.plain();
    }

    private void circle(float x, float y, float r, Paint p, int k) {
        float cx = x(x, y), cy = y(x, y), s = scale() * r, w = strokes(p) ? stroke(p) : 0;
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
        if (!fills(p) && !center && !turned() && Math.abs(r.width() - r.height()) < 1 && p.getPathEffect() == null) {
            boolean fancy = begin(p);
            float from = (float) Math.toRadians(start + 90);
            float cx = x(r.centerX(), r.centerY()), cy = y(r.centerX(), r.centerY());
            Native.arc(cx, cy, r.width() / 2 * scale(), stroke(p), from, from + (float) Math.toRadians(sweep), color(p.getColor()));
            if (fancy) Native.plain();
            return;
        }
        Path o = new Path();
        if (center) o.moveTo(r.centerX(), r.centerY());
        o.arcTo(r, start, sweep, !center);
        if (center) o.close();
        drawPath(o, p);
    }

    public void drawPath(Path o, Paint p) {
        if (shadow(p)) {
            translate(p.shadowDx, p.shadowDy);
            outline(o, p, color(shadowColor(p)));
            translate(-p.shadowDx, -p.shadowDy);
            Native.plain();
        }
        boolean fancy = begin(p);
        outline(o, p, color(p.getColor()));
        if (fancy) Native.plain();
    }

    private void outline(Path o, Paint p, int k) {
        if (p.getPathEffect() != null) o = p.getPathEffect().apply(o);
        if (o.size == 0) return;
        float[] v = new float[o.size];
        for (int i = 0; i < v.length; i += 2) {
            v[i] = x(o.points[i], o.points[i + 1]);
            v[i + 1] = y(o.points[i], o.points[i + 1]);
        }
        int n = o.starts.size();
        int[] counts = o.counts();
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
        if (shadow(p)) {
            letters(s, x + p.shadowDx, y + p.shadowDy, p, color(shadowColor(p)));
            Native.plain();
        }
        boolean fancy = begin(p);
        letters(s, x, y, p, color(p.getColor()));
        if (fancy) Native.plain();
        int marks = p.getFlags() & (Paint.UNDERLINE_TEXT_FLAG | Paint.STRIKE_THRU_TEXT_FLAG);
        if (marks == 0) return;
        float size = p.getTextSize(), w = p.measureText(s), half = Math.max(1, size / 18) / 2;
        Paint line = new Paint();
        line.setColor(p.getColor());
        if ((marks & Paint.STRIKE_THRU_TEXT_FLAG) != 0) drawRect(x, y - size * 0.26f - half, x + w, y - size * 0.26f + half, line);
        if ((marks & Paint.UNDERLINE_TEXT_FLAG) != 0) drawRect(x, y + size * 0.12f - half, x + w, y + size * 0.12f + half, line);
    }

    private void letters(String s, float x, float y, Paint p, int k) {
        float stretch = p.getTextScaleX();
        if (!turned() && a == d && a > 0 && stretch == 1 && p.getTextSkewX() == 0) {
            Native.text(s, x(x, y), y(x, y), p.getTextSize() * a, p.opti$font(), k);
            return;
        }
        float t = p.getTextSkewX();
        Native.turnedText(s, new float[] {a * stretch, b * stretch, c + a * t, d + b * t, x(x, y), y(x, y)}, p.getTextSize(), p.opti$font(), k);
    }

    public void drawPosText(String s, float[] at, Paint p) {
        for (int i = 0; i < s.length(); i++) drawText(s.substring(i, i + 1), at[i * 2], at[i * 2 + 1], p);
    }

    public void drawTextRun(CharSequence s, int from, int to, int contextFrom, int contextTo, float x, float y, boolean rtl, Paint p) {
        drawText(s, from, to, x, y, p);
    }

    public void drawTextOnPath(String s, Path o, float along, float beside, Paint p) {
        PathMeasure m = new PathMeasure(o, false);
        float x = along, w = p.measureText(s);
        if (p.getTextAlign() != Paint.Align.LEFT) x += (m.getLength() - w) / (p.getTextAlign() == Paint.Align.CENTER ? 2 : 1);
        float[] at = new float[2], way = new float[2];
        Paint q = new Paint(p);
        q.setTextAlign(Paint.Align.LEFT);
        for (int i = 0; i < s.length(); i++) {
            String ch = s.substring(i, i + 1);
            float cw = p.measureText(ch);
            if (x + cw / 2 >= 0 && x + cw / 2 <= m.getLength() && m.getPosTan(x + cw / 2, at, way)) {
                save();
                translate(at[0], at[1]);
                rotate((float) Math.toDegrees(Math.atan2(way[1], way[0])));
                drawText(ch, -cw / 2, beside, q);
                restore();
            }
            x += cw;
        }
    }

    // --- bitmaps ---

    private void put(Bitmap b, float l, float t, float r, float bottom, float[] m, Paint p) {
        if (b.isRecycled()) throw new RuntimeException("Canvas: trying to use a recycled bitmap " + b);
        if (p != null && b.getConfig() == Bitmap.Config.ALPHA_8 && p.getColorFilter() == null) {
            // Only the shape is in the bitmap, the colour is in the paint.
            p = new Paint(p);
            p.setColorFilter(new PorterDuffColorFilter(p.getColor() | 0xff000000, PorterDuff.Mode.SRC_IN));
        }
        Shader s = p == null ? null : p.getShader();
        if (s != null) p.setShader(null);
        boolean fancy = false;
        if (p == null) use();
        else fancy = begin(p);
        Native.image(b, l, t, r, bottom, m, p == null ? Math.round(255 * alpha) : Math.round(p.getAlpha() * alpha));
        if (fancy) Native.plain();
        if (s != null) p.setShader(s);
    }

    public void drawBitmap(Bitmap b, float x, float y, Paint p) {
        put(b, 0, 0, b.getWidth(), b.getHeight(), new float[] {a, this.b, c, d, x(x, y), y(x, y)}, p);
    }

    public void drawBitmap(Bitmap b, Matrix m, Paint p) {
        save();
        concat(m);
        drawBitmap(b, 0, 0, p);
        restore();
    }

    public void drawBitmap(Bitmap b, Rect from, Rect to, Paint p) {
        part(b, from, to.left, to.top, to.right, to.bottom, p);
    }

    public void drawBitmap(Bitmap b, Rect from, RectF to, Paint p) {
        part(b, from, to.left, to.top, to.right, to.bottom, p);
    }

    private void part(Bitmap b, Rect from, float l, float t, float r, float bottom, Paint p) {
        int fl = from == null ? 0 : from.left, ft = from == null ? 0 : from.top, fr = from == null ? b.getWidth() : from.right, fb = from == null ? b.getHeight() : from.bottom;
        if (fr <= fl || fb <= ft) return;
        float sx = (r - l) / (fr - fl), sy = (bottom - t) / (fb - ft), x = l - fl * sx, y = t - ft * sy;
        put(b, fl, ft, fr, fb, new float[] {a * sx, this.b * sx, c * sy, d * sy, x(x, y), y(x, y)}, p);
    }

    public void drawBitmap(int[] colors, int off, int stride, float x, float y, int w, int h, boolean alpha, Paint p) {
        Bitmap b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        b.setPixels(colors, off, stride, 0, 0, w, h);
        drawBitmap(b, x, y, p);
    }

    public void drawBitmap(int[] colors, int off, int stride, int x, int y, int w, int h, boolean alpha, Paint p) {
        drawBitmap(colors, off, stride, (float) x, (float) y, w, h, alpha, p);
    }

    /** Without the bending. */
    public void drawBitmapMesh(Bitmap b, int mw, int mh, float[] v, int at, int[] colors, int colorAt, Paint p) {
        int last = at + ((mw + 1) * (mh + 1) - 1) * 2;
        part(b, null, v[at], v[at + 1], v[last], v[last + 1], p);
    }

    public void drawPicture(Picture p) {
        p.draw(this);
    }

    public void drawPicture(Picture p, Rect r) {
        save();
        translate(r.left, r.top);
        if (p.getWidth() > 0 && p.getHeight() > 0) scale((float) r.width() / p.getWidth(), (float) r.height() / p.getHeight());
        p.draw(this);
        restore();
    }

    public boolean isOpaque() {
        return bitmap == null || !bitmap.hasAlpha();
    }

    public int getDensity() {
        return Bitmap.DENSITY_NONE;
    }

    public void setDensity(int d) {}

    public DrawFilter getDrawFilter() {
        return null;
    }

    public void setDrawFilter(DrawFilter f) {}

    public int getMaximumBitmapWidth() {
        return 16384;
    }

    public int getMaximumBitmapHeight() {
        return 16384;
    }

    public boolean quickReject(RectF r, EdgeType t) {
        return quickReject(r.left, r.top, r.right, r.bottom);
    }

    public boolean quickReject(float l, float t, float r, float b, EdgeType e) {
        return quickReject(l, t, r, b);
    }

    public enum EdgeType { BW, AA }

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
