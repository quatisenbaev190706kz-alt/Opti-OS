package android.graphics;

public class PorterDuffColorFilter extends ColorFilter {
    final int color;
    final PorterDuff.Mode mode;

    public PorterDuffColorFilter(int c, PorterDuff.Mode m) {
        color = c;
        mode = m;
    }

    public boolean equals(Object o) {
        return o instanceof PorterDuffColorFilter && ((PorterDuffColorFilter) o).color == color && ((PorterDuffColorFilter) o).mode == mode;
    }

    public int hashCode() {
        return 31 * mode.hashCode() + color;
    }
}
