package android.view;

public final class PointerIcon implements android.os.Parcelable {
    public static final int TYPE_NULL = 0, TYPE_ARROW = 1000, TYPE_HAND = 1002, TYPE_TEXT = 1008;

    private PointerIcon() {}

    public static PointerIcon getSystemIcon(android.content.Context c, int type) {
        return new PointerIcon();
    }

    public static PointerIcon load(android.content.res.Resources r, int id) {
        return new PointerIcon();
    }

    public static PointerIcon create(android.graphics.Bitmap b, float x, float y) {
        return new PointerIcon();
    }
}
