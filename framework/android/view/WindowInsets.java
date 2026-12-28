package android.view;

/** The bars of the system lie outside the windows, so there is nothing to keep clear of. */
public final class WindowInsets {
    public WindowInsets() {}
    public WindowInsets(WindowInsets o) {}

    public int getSystemWindowInsetLeft() {
        return 0;
    }

    public int getSystemWindowInsetTop() {
        return 0;
    }

    public int getSystemWindowInsetRight() {
        return 0;
    }

    public int getSystemWindowInsetBottom() {
        return 0;
    }

    public int getStableInsetLeft() {
        return 0;
    }

    public int getStableInsetTop() {
        return 0;
    }

    public int getStableInsetRight() {
        return 0;
    }

    public int getStableInsetBottom() {
        return 0;
    }

    public boolean hasSystemWindowInsets() {
        return false;
    }

    public boolean hasStableInsets() {
        return false;
    }

    public boolean hasInsets() {
        return false;
    }

    public boolean isConsumed() {
        return true;
    }

    public boolean isRound() {
        return false;
    }

    public WindowInsets consumeSystemWindowInsets() {
        return this;
    }

    public WindowInsets consumeStableInsets() {
        return this;
    }

    public WindowInsets replaceSystemWindowInsets(int l, int t, int r, int b) {
        return this;
    }

    public WindowInsets replaceSystemWindowInsets(android.graphics.Rect r) {
        return this;
    }
}
