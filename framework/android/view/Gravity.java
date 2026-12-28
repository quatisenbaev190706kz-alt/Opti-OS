package android.view;

import android.graphics.Rect;

public class Gravity {
    public static final int NO_GRAVITY = 0;
    public static final int TOP = 0x30, BOTTOM = 0x50, LEFT = 3, RIGHT = 5;
    public static final int CENTER_VERTICAL = 0x10, FILL_VERTICAL = 0x70, CENTER_HORIZONTAL = 1, FILL_HORIZONTAL = 7;
    public static final int CENTER = 0x11, FILL = 0x77;
    public static final int START = 0x800003, END = 0x800005;
    public static final int HORIZONTAL_GRAVITY_MASK = 7, VERTICAL_GRAVITY_MASK = 0x70;
    public static final int RELATIVE_HORIZONTAL_GRAVITY_MASK = 0x800007, RELATIVE_LAYOUT_DIRECTION = 0x800000;
    public static final int CLIP_VERTICAL = 0x80, CLIP_HORIZONTAL = 8, DISPLAY_CLIP_VERTICAL = 0x10000000, DISPLAY_CLIP_HORIZONTAL = 0x1000000;
    public static final int AXIS_SPECIFIED = 1, AXIS_PULL_BEFORE = 2, AXIS_PULL_AFTER = 4, AXIS_CLIP = 8, AXIS_X_SHIFT = 0, AXIS_Y_SHIFT = 4;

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

    private static int start(int bits, int from, int to, int size, int by) {
        return bits == 3 ? from + by : bits == 5 ? to - size - by : from + (to - from - size) / 2 + by;
    }

    public static void apply(int gravity, int w, int h, Rect in, Rect out) {
        apply(gravity, w, h, in, 0, 0, out);
    }

    public static void apply(int gravity, int w, int h, Rect in, Rect out, int direction) {
        apply(gravity, w, h, in, 0, 0, out);
    }

    public static void apply(int gravity, int w, int h, Rect in, int dx, int dy, Rect out, int direction) {
        apply(gravity, w, h, in, dx, dy, out);
    }

    public static void apply(int gravity, int w, int h, Rect in, int dx, int dy, Rect out) {
        int gx = horizontal(gravity), gy = vertical(gravity);
        if (gx == 7) {
            out.left = in.left + dx;
            out.right = in.right + dx;
        } else {
            out.left = start(gx, in.left, in.right, w, dx);
            out.right = out.left + w;
        }
        if (gy == 7) {
            out.top = in.top + dy;
            out.bottom = in.bottom + dy;
        } else {
            out.top = start(gy, in.top, in.bottom, h, dy);
            out.bottom = out.top + h;
        }
        if ((gravity & CLIP_HORIZONTAL) != 0) {
            out.left = Math.max(out.left, in.left);
            out.right = Math.min(out.right, in.right);
        }
        if ((gravity & CLIP_VERTICAL) != 0) {
            out.top = Math.max(out.top, in.top);
            out.bottom = Math.min(out.bottom, in.bottom);
        }
    }

    public static void applyDisplay(int gravity, Rect screen, Rect r) {
        r.offsetTo(Math.max(screen.left, Math.min(r.left, screen.right - r.width())), Math.max(screen.top, Math.min(r.top, screen.bottom - r.height())));
    }

    public static boolean isVertical(int g) {
        return g > 0 && (g & VERTICAL_GRAVITY_MASK) != 0;
    }

    public static boolean isHorizontal(int g) {
        return g > 0 && (g & HORIZONTAL_GRAVITY_MASK) != 0;
    }

    public static int getAbsoluteGravity(int g, int direction) {
        return g & ~0x800000;
    }
}
