package android.text.method;

import android.text.Editable;
import android.view.KeyEvent;
import android.view.View;

public abstract class MetaKeyKeyListener {
    public static final int META_SHIFT_ON = 1, META_ALT_ON = 2, META_SYM_ON = 4, META_CAP_LOCKED = 0x100, META_ALT_LOCKED = 0x200, META_SYM_LOCKED = 0x400;

    public static final int getMetaState(CharSequence s) {
        return 0;
    }

    public static final int getMetaState(CharSequence s, int which) {
        return 0;
    }

    public static void resetMetaState(android.text.Spannable s) {}

    public boolean onKeyDown(View v, Editable s, int code, KeyEvent e) {
        return false;
    }

    public boolean onKeyUp(View v, Editable s, int code, KeyEvent e) {
        return false;
    }

    public void clearMetaKeyState(View v, Editable s, int states) {}
}
