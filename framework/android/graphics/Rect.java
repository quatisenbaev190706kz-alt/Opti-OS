package android.graphics;

public class Rect implements android.os.Parcelable {
    public static final android.os.Parcelable.Creator<Rect> CREATOR = new android.os.Parcelable.Creator<Rect>() {
        public Rect createFromParcel(android.os.Parcel p) {
            return new Rect(p.readInt(), p.readInt(), p.readInt(), p.readInt());
        }

        public Rect[] newArray(int n) {
            return new Rect[n];
        }
    };

    public int describeContents() {
        return 0;
    }

    public void writeToParcel(android.os.Parcel p, int flags) {
        p.writeInt(left);
        p.writeInt(top);
        p.writeInt(right);
        p.writeInt(bottom);
    }

    public boolean contains(int l, int t, int r, int b) {
        return left < right && top < bottom && left <= l && top <= t && right >= r && bottom >= b;
    }

    public void union(int l, int t, int r, int b) {
        union(new Rect(l, t, r, b));
    }

    public void union(int x, int y) {
        left = Math.min(left, x);
        top = Math.min(top, y);
        right = Math.max(right, x);
        bottom = Math.max(bottom, y);
    }

    public boolean setIntersect(Rect a, Rect b) {
        set(a);
        return intersect(b);
    }

    public void sort() {
        if (left > right) {
            int t = left;
            left = right;
            right = t;
        }
        if (top > bottom) {
            int t = top;
            top = bottom;
            bottom = t;
        }
    }

    public String toShortString() {
        return "[" + left + "," + top + "][" + right + "," + bottom + "]";
    }

    public String flattenToString() {
        return left + " " + top + " " + right + " " + bottom;
    }

    public int left, top, right, bottom;

    public Rect() {}

    public Rect(int l, int t, int r, int b) {
        set(l, t, r, b);
    }

    public Rect(Rect r) {
        set(r.left, r.top, r.right, r.bottom);
    }

    public void set(int l, int t, int r, int b) {
        left = l;
        top = t;
        right = r;
        bottom = b;
    }

    public void set(Rect r) {
        set(r.left, r.top, r.right, r.bottom);
    }

    public void setEmpty() {
        set(0, 0, 0, 0);
    }

    public final boolean isEmpty() {
        return left >= right || top >= bottom;
    }

    public final int width() {
        return right - left;
    }

    public final int height() {
        return bottom - top;
    }

    public final int centerX() {
        return left + right >> 1;
    }

    public final int centerY() {
        return top + bottom >> 1;
    }

    public final float exactCenterX() {
        return (left + right) * 0.5f;
    }

    public final float exactCenterY() {
        return (top + bottom) * 0.5f;
    }

    public void offset(int dx, int dy) {
        set(left + dx, top + dy, right + dx, bottom + dy);
    }

    public void offsetTo(int l, int t) {
        set(l, t, l + width(), t + height());
    }

    public void inset(int dx, int dy) {
        set(left + dx, top + dy, right - dx, bottom - dy);
    }

    public boolean contains(int x, int y) {
        return x >= left && x < right && y >= top && y < bottom;
    }

    public boolean contains(Rect r) {
        return !isEmpty() && left <= r.left && top <= r.top && right >= r.right && bottom >= r.bottom;
    }

    public boolean intersects(int l, int t, int r, int b) {
        return left < r && l < right && top < b && t < bottom;
    }

    public static boolean intersects(Rect a, Rect b) {
        return a.intersects(b.left, b.top, b.right, b.bottom);
    }

    public boolean intersect(Rect r) {
        return intersect(r.left, r.top, r.right, r.bottom);
    }

    public boolean intersect(int l, int t, int r, int b) {
        if (!intersects(l, t, r, b)) return false;
        set(Math.max(left, l), Math.max(top, t), Math.min(right, r), Math.min(bottom, b));
        return true;
    }

    public void union(Rect r) {
        if (r.isEmpty()) return;
        if (isEmpty()) set(r);
        else set(Math.min(left, r.left), Math.min(top, r.top), Math.max(right, r.right), Math.max(bottom, r.bottom));
    }

    public boolean equals(Object o) {
        if (!(o instanceof Rect)) return false;
        Rect r = (Rect) o;
        return left == r.left && top == r.top && right == r.right && bottom == r.bottom;
    }

    public int hashCode() {
        return (int) (31 * (31 * (31 * left + top) + right) + bottom);
    }

    public String toString() {
        return "Rect(" + left + ", " + top + " - " + right + ", " + bottom + ")";
    }
}
