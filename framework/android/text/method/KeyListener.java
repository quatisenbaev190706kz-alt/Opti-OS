package android.text.method;

import android.text.Editable;
import android.view.KeyEvent;
import android.view.View;

/** Which keys a text field takes. The keys themselves are handled by TextView. */
public interface KeyListener {
    int getInputType();
    boolean onKeyDown(View v, Editable s, int code, KeyEvent e);
    boolean onKeyUp(View v, Editable s, int code, KeyEvent e);
    boolean onKeyOther(View v, Editable s, KeyEvent e);
    void clearMetaKeyState(View v, Editable s, int states);
}
