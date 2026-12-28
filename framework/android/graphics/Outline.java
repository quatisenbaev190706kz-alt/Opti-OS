package android.graphics;

/** The shape of a shadow; this system draws none. */
public final class Outline {
    private final Rect rect = new Rect();
    private float radius;

    public void setEmpty() {
        rect.setEmpty();
    }

    public boolean isEmpty() {
        return rect.isEmpty();
    }

    public void set(Outline o) {
        rect.set(o.rect);
        radius = o.radius;
    }

    public void setRect(Rect r) {
        rect.set(r);
        radius = 0;
    }

    public void setRect(int l, int t, int r, int b) {
        rect.set(l, t, r, b);
        radius = 0;
    }

    public void setRoundRect(Rect r, float radius) {
        rect.set(r);
        this.radius = radius;
    }

    public void setRoundRect(int l, int t, int r, int b, float radius) {
        rect.set(l, t, r, b);
        this.radius = radius;
    }

    public void setOval(int l, int t, int r, int b) {
        setRoundRect(l, t, r, b, Math.min(r - l, b - t) / 2f);
    }

    public void setOval(Rect r) {
        setOval(r.left, r.top, r.right, r.bottom);
    }

    public void setConvexPath(Path p) {}
    public void setAlpha(float a) {}
    public void offset(int x, int y) {
        rect.offset(x, y);
    }

    public boolean getRect(Rect r) {
        r.set(rect);
        return radius == 0;
    }

    public float getRadius() {
        return radius;
    }

    public boolean canClip() {
        return true;
    }
}
