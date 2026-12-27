package android.view;

import android.content.Context;

public class ViewConfiguration {
    private static final ViewConfiguration ONE = new ViewConfiguration();

    public static ViewConfiguration get(Context c) {
        return ONE;
    }

    public static int getLongPressTimeout() {
        return 500;
    }

    public static int getTapTimeout() {
        return 100;
    }

    public static int getDoubleTapTimeout() {
        return 300;
    }

    public int getScaledTouchSlop() {
        return opti.Theme.px(8);
    }

    public int getScaledMinimumFlingVelocity() {
        return opti.Theme.px(50);
    }

    public int getScaledMaximumFlingVelocity() {
        return opti.Theme.px(8000);
    }
}
