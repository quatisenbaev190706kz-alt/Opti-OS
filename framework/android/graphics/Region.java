package android.graphics;

import java.util.ArrayList;

/** An area made of rectangles that do not overlap. */
public class Region {
    public enum Op { DIFFERENCE, INTERSECT, UNION, XOR, REVERSE_DIFFERENCE, REPLACE }

    ArrayList<Rect> parts = new ArrayList<Rect>();

    public Region() {}

    public Region(Region r) {
        set(r);
    }

    public Region(Rect r) {
        set(r);
    }

    public Region(int l, int t, int r, int b) {
        set(l, t, r, b);
    }

    public void setEmpty() {
        parts.clear();
    }

    public boolean set(Region r) {
        parts = new ArrayList<Rect>(r.parts);
        return !isEmpty();
    }

    public boolean set(Rect r) {
        return set(r.left, r.top, r.right, r.bottom);
    }

    public boolean set(int l, int t, int r, int b) {
        parts.clear();
        if (l < r && t < b) parts.add(new Rect(l, t, r, b));
        return !isEmpty();
    }

    /** The box around it. */
    public boolean setPath(Path p, Region clip) {
        RectF f = new RectF();
        p.computeBounds(f, true);
        Rect r = new Rect();
        f.round(r);
        set(r);
        return op(clip, Op.INTERSECT);
    }

    public boolean isEmpty() {
        return parts.isEmpty();
    }

    public boolean isRect() {
        return parts.size() == 1;
    }

    public boolean isComplex() {
        return parts.size() > 1;
    }

    public Rect getBounds() {
        Rect r = new Rect();
        getBounds(r);
        return r;
    }

    public boolean getBounds(Rect r) {
        r.setEmpty();
        for (Rect p : parts) r.union(p);
        return !isEmpty();
    }

    public Path getBoundaryPath() {
        Path p = new Path();
        for (Rect r : parts) p.addRect(r.left, r.top, r.right, r.bottom, Path.Direction.CW);
        return p;
    }

    public boolean contains(int x, int y) {
        for (Rect r : parts) if (r.contains(x, y)) return true;
        return false;
    }

    public boolean quickContains(Rect r) {
        return isRect() && parts.get(0).contains(r);
    }

    public boolean quickReject(Rect r) {
        return !Rect.intersects(getBounds(), r);
    }

    public void translate(int dx, int dy) {
        for (int i = 0; i < parts.size(); i++) {
            Rect r = new Rect(parts.get(i));
            r.offset(dx, dy);
            parts.set(i, r);
        }
    }

    private static ArrayList<Rect> minus(ArrayList<Rect> a, ArrayList<Rect> b) {
        for (Rect k : b) {
            ArrayList<Rect> next = new ArrayList<Rect>();
            for (Rect r : a) {
                if (!Rect.intersects(r, k)) {
                    next.add(r);
                    continue;
                }
                int t = Math.max(r.top, k.top), m = Math.min(r.bottom, k.bottom);
                if (r.top < t) next.add(new Rect(r.left, r.top, r.right, t));
                if (r.left < k.left) next.add(new Rect(r.left, t, k.left, m));
                if (k.right < r.right) next.add(new Rect(k.right, t, r.right, m));
                if (m < r.bottom) next.add(new Rect(r.left, m, r.right, r.bottom));
            }
            a = next;
        }
        return a;
    }

    public boolean op(Region o, Op how) {
        return op(this, o, how);
    }

    public boolean op(Rect r, Op how) {
        return op(new Region(r), how);
    }

    public boolean op(int l, int t, int r, int b, Op how) {
        return op(new Region(l, t, r, b), how);
    }

    public boolean op(Rect a, Region b, Op how) {
        return op(new Region(a), b, how);
    }

    public boolean op(Region a, Region b, Op how) {
        ArrayList<Rect> x = a.parts, y = b.parts, r;
        switch (how) {
            case DIFFERENCE: r = minus(x, y); break;
            case REVERSE_DIFFERENCE: r = minus(y, x); break;
            case INTERSECT: r = minus(x, minus(x, y)); break;
            case REPLACE: r = y; break;
            default:
                r = new ArrayList<Rect>(minus(x, y));
                r.addAll(how == Op.XOR ? minus(y, x) : y);
        }
        parts = new ArrayList<Rect>(r);
        return !isEmpty();
    }

    public final boolean union(Rect r) {
        return op(r, Op.UNION);
    }

    public String toString() {
        return "SkRegion" + parts;
    }
}
