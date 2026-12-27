package android.view;

import android.graphics.drawable.Drawable;

/** What an activity or a dialog draws into. The bars belong to the system. */
public class Window {
    public static final int FEATURE_NO_TITLE = 1, FEATURE_ACTION_BAR = 8;

    private final View decor;
    private final WindowManager.LayoutParams params = new WindowManager.LayoutParams();

    public Window(View decor) {
        this.decor = decor;
    }

    public View getDecorView() {
        return decor;
    }

    public WindowManager.LayoutParams getAttributes() {
        return params;
    }

    public void setAttributes(WindowManager.LayoutParams p) {}

    public void setBackgroundDrawable(Drawable d) {
        decor.setBackground(d);
    }

    public void setBackgroundDrawableResource(int id) {
        decor.setBackgroundResource(id);
    }

    public boolean requestFeature(int f) {
        return true;
    }

    public void setLayout(int w, int h) {}
    public void setGravity(int g) {}
    public void setFlags(int flags, int mask) {}
    public void addFlags(int flags) {}
    public void clearFlags(int flags) {}
    public void setSoftInputMode(int mode) {}
    public void setStatusBarColor(int c) {}
    public void setNavigationBarColor(int c) {}
}
