package android.text.method;

import android.text.Editable;
import android.view.KeyEvent;
import android.view.View;

public abstract class BaseKeyListener extends MetaKeyKeyListener implements KeyListener {
    public boolean backspace(View v, Editable s, int code, KeyEvent e) {
        int a = android.text.Selection.getSelectionStart(s), b = android.text.Selection.getSelectionEnd(s);
        if (b <= 0) return false;
        s.delete(Math.min(a, b) - (a == b ? 1 : 0), Math.max(a, b));
        return true;
    }

    public boolean onKeyOther(View v, Editable s, KeyEvent e) {
        return false;
    }
}
