package android.view.inputmethod;

import android.os.IBinder;
import android.view.View;

public final class InputMethodManager {
    public static final int SHOW_IMPLICIT = 1, SHOW_FORCED = 2, HIDE_IMPLICIT_ONLY = 1, HIDE_NOT_ALWAYS = 2;

    public boolean showSoftInput(View v, int flags) {
        v.requestFocus();
        opti.Host.keyboard(true);
        return true;
    }

    public boolean hideSoftInputFromWindow(IBinder token, int flags) {
        opti.Host.keyboard(false);
        return true;
    }

    public void toggleSoftInput(int show, int hide) {
        opti.Host.keyboard(true);
    }
}
