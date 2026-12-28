package android.graphics;

import java.util.ArrayList;

/** Curves are flattened as they are added. */
public class Path {
    public enum Direction { CW, CCW }
    public enum FillType { WINDING, EVEN_ODD, INVERSE_WINDING, INVERSE_EVEN_ODD }

    float[] points = new float[32];
    int size;
    /** where each outline starts, in floats */
    final ArrayList<Integer> starts = new ArrayList<Integer>();
    final ArrayList<Boolean> closed = new ArrayList<Boolean>();

    public Path() {}

    public Path(Path p) {
        set(p);
    }

    public void set(Path p) {
        points = p.points.clone();
        size = p.size;
        starts.clear();
        starts.addAll(p.starts);
        closed.clear();
        closed.addAll(p.closed);
    }

    public void reset() {
        size = 0;
        starts.clear();
        closed.clear();
    }

    public void rewind() {
        reset();
    }

    public boolean isEmpty() {
        return size == 0;
    }

    /** How many points each outline has. */
    int[] counts() {
        int[] v = new int[starts.size()];
        for (int i = 0; i < v.length; i++) v[i] = ((i + 1 < v.length ? starts.get(i + 1) : size) - starts.get(i)) / 2;
        return v;
    }

    private FillType type = FillType.WINDING;

    public void setFillType(FillType t) {
        type = t;
    }

    public FillType getFillType() {
        return type;
    }

    public boolean isConvex() {
        return false;
    }

    public void incReserve(int n) {}

    public void transform(Matrix m) {
        transform(m, null);
    }

    public void transform(Matrix m, Path out) {
        if (out != null && out != this) {
            out.set(this);
            out.transform(m);
            return;
        }
        float[] v = java.util.Arrays.copyOf(points, size);
        m.mapPoints(v);
        System.arraycopy(v, 0, points, 0, size);
    }

    public void addPath(Path p, Matrix m) {
        Path q = new Path(p);
        q.transform(m);
        addPath(q);
    }

    public void addPath(Path p, float dx, float dy) {
        Path q = new Path(p);
        q.offset(dx, dy);
        addPath(q);
    }

    public void offset(float dx, float dy, Path out) {
        out.set(this);
        out.offset(dx, dy);
    }

    public void setLastPoint(float x, float y) {
        if (size == 0) return;
        points[size - 2] = x;
        points[size - 1] = y;
    }

    public void arcTo(float l, float t, float r, float b, float start, float sweep, boolean move) {
        arcTo(new RectF(l, t, r, b), start, sweep, move);
    }

    public void addArc(float l, float t, float r, float b, float start, float sweep) {
        addArc(new RectF(l, t, r, b), start, sweep);
    }

    public void addOval(float l, float t, float r, float b, Direction d) {
        addOval(new RectF(l, t, r, b), d);
    }

    public void addRoundRect(float l, float t, float r, float b, float rx, float ry, Direction d) {
        addRoundRect(new RectF(l, t, r, b), rx, ry, d);
    }

    /** x and y radius of the corners, clockwise from the top left. */
    public void addRoundRect(RectF r, float[] v, Direction d) {
        if (d == Direction.CCW) {
            curve(r.left + v[0], r.top + v[1], v[0], v[1], -90, -90, true);
            curve(r.left + v[6], r.bottom - v[7], v[6], v[7], 180, -90, false);
            curve(r.right - v[4], r.bottom - v[5], v[4], v[5], 90, -90, false);
            curve(r.right - v[2], r.top + v[3], v[2], v[3], 0, -90, false);
            close();
            return;
        }
        curve(r.right - v[2], r.top + v[3], v[2], v[3], -90, 90, true);
        curve(r.right - v[4], r.bottom - v[5], v[4], v[5], 0, 90, false);
        curve(r.left + v[6], r.bottom - v[7], v[6], v[7], 90, 90, false);
        curve(r.left + v[0], r.top + v[1], v[0], v[1], 180, 90, false);
        close();
    }

    public void addRoundRect(float l, float t, float r, float b, float[] v, Direction d) {
        addRoundRect(new RectF(l, t, r, b), v, d);
    }

    public enum Op { DIFFERENCE, INTERSECT, UNION, XOR, REVERSE_DIFFERENCE }

    /** Only joining is done exactly. */
    public boolean op(Path p, Op o) {
        if (o == Op.UNION || o == Op.XOR) addPath(p);
        return o == Op.UNION;
    }

    public boolean op(Path a, Path b, Op o) {
        Path p = new Path(a);
        boolean r = p.op(b, o);
        set(p);
        return r;
    }

    void put(float x, float y) {
        if (size + 2 > points.length) points = java.util.Arrays.copyOf(points, points.length * 2);
        points[size++] = x;
        points[size++] = y;
    }

    private float lastX() {
        return size == 0 ? 0 : points[size - 2];
    }

    private float lastY() {
        return size == 0 ? 0 : points[size - 1];
    }

    public void moveTo(float x, float y) {
        starts.add(size);
        closed.add(false);
        put(x, y);
    }

    public void rMoveTo(float dx, float dy) {
        moveTo(lastX() + dx, lastY() + dy);
    }

    private void begin() {
        if (starts.isEmpty()) {
            moveTo(0, 0);
        } else if (closed.get(closed.size() - 1)) {
            int s = starts.get(starts.size() - 1);
            moveTo(points[s], points[s + 1]);
        }
    }

    public void lineTo(float x, float y) {
        begin();
        put(x, y);
    }

    public void rLineTo(float dx, float dy) {
        lineTo(lastX() + dx, lastY() + dy);
    }

    public void quadTo(float x1, float y1, float x2, float y2) {
        begin();
        float x0 = lastX(), y0 = lastY();
        cubicTo(x0 + (x1 - x0) * 2 / 3, y0 + (y1 - y0) * 2 / 3, x2 + (x1 - x2) * 2 / 3, y2 + (y1 - y2) * 2 / 3, x2, y2);
    }

    public void rQuadTo(float x1, float y1, float x2, float y2) {
        float x = lastX(), y = lastY();
        quadTo(x + x1, y + y1, x + x2, y + y2);
    }

    public void cubicTo(float x1, float y1, float x2, float y2, float x3, float y3) {
        begin();
        float x0 = lastX(), y0 = lastY();
        float len = Math.abs(x1 - x0) + Math.abs(y1 - y0) + Math.abs(x2 - x1) + Math.abs(y2 - y1) + Math.abs(x3 - x2) + Math.abs(y3 - y2);
        int n = Math.max(4, Math.min(40, (int) (len / 6)));
        for (int i = 1; i <= n; i++) {
            float t = i / (float) n, u = 1 - t;
            float a = u * u * u, b = 3 * u * u * t, c = 3 * u * t * t, d = t * t * t;
            put(a * x0 + b * x1 + c * x2 + d * x3, a * y0 + b * y1 + c * y2 + d * y3);
        }
    }

    public void rCubicTo(float x1, float y1, float x2, float y2, float x3, float y3) {
        float x = lastX(), y = lastY();
        cubicTo(x + x1, y + y1, x + x2, y + y2, x + x3, y + y3);
    }

    public void close() {
        if (!closed.isEmpty()) closed.set(closed.size() - 1, true);
    }

    private void curve(float cx, float cy, float rx, float ry, float start, float sweep, boolean first) {
        int n = Math.max(2, (int) Math.ceil(Math.abs(sweep) / 360 * Math.max(16, Math.min(96, (rx + ry) / 2))));
        for (int i = 0; i <= n; i++) {
            double a = Math.toRadians(start + sweep * i / n);
            float x = cx + rx * (float) Math.cos(a), y = cy + ry * (float) Math.sin(a);
            if (i == 0 && first) moveTo(x, y);
            else lineTo(x, y);
        }
    }

    public void arcTo(RectF r, float start, float sweep) {
        arcTo(r, start, sweep, false);
    }

    public void arcTo(RectF r, float start, float sweep, boolean move) {
        curve(r.centerX(), r.centerY(), r.width() / 2, r.height() / 2, start, sweep, move || starts.isEmpty());
    }

    public void addArc(RectF r, float start, float sweep) {
        arcTo(r, start, sweep, true);
    }

    public void addOval(RectF r, Direction d) {
        curve(r.centerX(), r.centerY(), r.width() / 2, r.height() / 2, 0, d == Direction.CCW ? -360 : 360, true);
        close();
    }

    public void addCircle(float x, float y, float r, Direction d) {
        addOval(new RectF(x - r, y - r, x + r, y + r), d);
    }

    public void addRect(RectF r, Direction d) {
        addRect(r.left, r.top, r.right, r.bottom, d);
    }

    public void addRect(float l, float t, float r, float b, Direction d) {
        moveTo(l, t);
        if (d == Direction.CCW) {
            lineTo(l, b);
            lineTo(r, b);
            lineTo(r, t);
        } else {
            lineTo(r, t);
            lineTo(r, b);
            lineTo(l, b);
        }
        close();
    }

    public void addRoundRect(RectF r, float rx, float ry, Direction d) {
        rx = Math.min(rx, r.width() / 2);
        ry = Math.min(ry, r.height() / 2);
        curve(r.right - rx, r.top + ry, rx, ry, -90, 90, true);
        curve(r.right - rx, r.bottom - ry, rx, ry, 0, 90, false);
        curve(r.left + rx, r.bottom - ry, rx, ry, 90, 90, false);
        curve(r.left + rx, r.top + ry, rx, ry, 180, 90, false);
        close();
    }

    public void addPath(Path p) {
        for (int i = 0; i < p.starts.size(); i++) {
            int a = p.starts.get(i), b = i + 1 < p.starts.size() ? p.starts.get(i + 1) : p.size;
            for (int k = a; k < b; k += 2) {
                if (k == a) moveTo(p.points[k], p.points[k + 1]);
                else lineTo(p.points[k], p.points[k + 1]);
            }
            if (p.closed.get(i)) close();
        }
    }

    public void offset(float dx, float dy) {
        for (int i = 0; i < size; i += 2) {
            points[i] += dx;
            points[i + 1] += dy;
        }
    }

    /** For opti.Vector. */
    public void opti$shrink(float by) {
        for (int i = 0; i < size; i++) points[i] /= by;
    }

    public void computeBounds(RectF r, boolean exact) {
        r.setEmpty();
        for (int i = 0; i < size; i += 2) {
            float x = points[i], y = points[i + 1];
            if (i == 0) r.set(x, y, x, y);
            r.set(Math.min(r.left, x), Math.min(r.top, y), Math.max(r.right, x), Math.max(r.bottom, y));
        }
    }
}
