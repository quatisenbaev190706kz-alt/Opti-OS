package android.view;

import android.graphics.Rect;

public class Gravity {
    public static final int NO_GRAVITY = 0;
    public static final int TOP = 0x30, BOTTOM = 0x50, LEFT = 3, RIGHT = 5;
    public static final int CENTER_VERTICAL = 0x10, FILL_VERTICAL = 0x70, CENTER_HORIZONTAL = 1, FILL_HORIZONTAL = 7;
    public static final int CENTER = 0x11, FILL = 0x77;
    public static final int START = 0x800003, END = 0x800005;
    public static final int HORIZONTAL_GRAVITY_MASK = 7, VERTICAL_GRAVITY_MASK = 0x70;
    public static final int RELATIVE_HORIZONTAL_GRAVITY_MASK = 0x800007;

    /** Where something `size` long starts in `room`, by the bits of one direction. */
    public static int place(int bits, int room, int size) {
        return bits == 1 ? (room - size) / 2 : bits == 5 ? room - size : 0;
    }

    public static int horizontal(int gravity) {
        return gravity & HORIZONTAL_GRAVITY_MASK;
    }

    /** The vertical bits, numbered like the horizontal ones. */
    public static int vertical(int gravity) {
        return (gravity & VERTICAL_GRAVITY_MASK) >> 4;
    }

    public static void apply(int gravity, int w, int h, Rect in, Rect out) {
        int x = in.left + place(horizontal(gravity), in.width(), w), y = in.top + place(vertical(gravity), in.height(), h);
        out.set(x, y, x + w, y + h);
    }
}
