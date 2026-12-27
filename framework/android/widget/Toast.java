package android.widget;

import android.content.Context;

public class Toast {
    public static final int LENGTH_SHORT = 0, LENGTH_LONG = 1;

    private CharSequence text;

    public Toast(Context c) {}

    public static Toast makeText(Context c, CharSequence s, int length) {
        Toast t = new Toast(c);
        t.text = s;
        return t;
    }

    public static Toast makeText(Context c, int id, int length) {
        return makeText(c, c.getString(id), length);
    }

    public void setText(CharSequence s) {
        text = s;
    }

    public void setDuration(int length) {}
    public void setGravity(int g, int x, int y) {}
    public void cancel() {}

    public void show() {
        if (text != null) opti.Native.toast(text.toString());
    }
}
