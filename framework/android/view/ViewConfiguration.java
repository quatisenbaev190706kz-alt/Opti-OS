package android.view;

import android.content.Context;
import opti.Theme;

public class ViewConfiguration {
    private static final ViewConfiguration ONE = new ViewConfiguration();

    public static ViewConfiguration get(Context c) {
        return ONE;
    }

    public static int getLongPressTimeout() {
        return 500;
    }

    public static int getPressedStateDuration() {
        return 64;
    }

    public static int getKeyRepeatTimeout() {
        return 500;
    }

    public static int getKeyRepeatDelay() {
        return 50;
    }

    public static int getTapTimeout() {
        return 100;
    }

    public static int getJumpTapTimeout() {
        return 500;
    }

    public static int getDoubleTapTimeout() {
        return 300;
    }

    public static int getScrollBarFadeDuration() {
        return 250;
    }

    public static int getScrollDefaultDelay() {
        return 300;
    }

    public static long getZoomControlsTimeout() {
        return 3000;
    }

    public static long getGlobalActionKeyTimeout() {
        return 500;
    }

    public static float getScrollFriction() {
        return 0.015f;
    }

    // Those without a density, as they came first.

    @Deprecated
    public static int getScrollBarSize() {
        return 4;
    }

    @Deprecated
    public static int getFadingEdgeLength() {
        return 12;
    }

    @Deprecated
    public static int getEdgeSlop() {
        return 12;
    }

    @Deprecated
    public static int getTouchSlop() {
        return 8;
    }

    @Deprecated
    public static int getWindowTouchSlop() {
        return 16;
    }

    @Deprecated
    public static int getMinimumFlingVelocity() {
        return 50;
    }

    @Deprecated
    public static int getMaximumFlingVelocity() {
        return 8000;
    }

    @Deprecated
    public static int getMaximumDrawingCacheSize() {
        return 480 * 800 * 4;
    }

    public int getScaledTouchSlop() {
        return Theme.px(8);
    }

    public int getScaledPagingTouchSlop() {
        return Theme.px(16);
    }

    public int getScaledDoubleTapSlop() {
        return Theme.px(100);
    }

    public int getScaledWindowTouchSlop() {
        return Theme.px(16);
    }

    public int getScaledEdgeSlop() {
        return Theme.px(12);
    }

    public int getScaledFadingEdgeLength() {
        return Theme.px(12);
    }

    public int getScaledScrollBarSize() {
        return Theme.px(4);
    }

    public int getScaledMinimumFlingVelocity() {
        return Theme.px(50);
    }

    public int getScaledMaximumFlingVelocity() {
        return Theme.px(8000);
    }

    public int getScaledOverscrollDistance() {
        return 0;
    }

    public int getScaledOverflingDistance() {
        return Theme.px(6);
    }

    public int getScaledMaximumDrawingCacheSize() {
        return 4 * opti.Host.width * opti.Host.height;
    }

    public float getScaledVerticalScrollFactor() {
        return Theme.dp(64);
    }

    public float getScaledHorizontalScrollFactor() {
        return Theme.dp(64);
    }

    public boolean hasPermanentMenuKey() {
        return false;
    }
}
