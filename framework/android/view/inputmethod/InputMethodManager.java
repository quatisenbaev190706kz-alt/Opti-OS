package android.view.inputmethod;

import android.os.IBinder;
import android.os.ResultReceiver;
import android.view.View;
import java.util.Collections;
import java.util.List;
import opti.Host;

public final class InputMethodManager {
    public static final int SHOW_IMPLICIT = 1, SHOW_FORCED = 2, HIDE_IMPLICIT_ONLY = 1, HIDE_NOT_ALWAYS = 2;
    public static final int RESULT_UNCHANGED_SHOWN = 0, RESULT_UNCHANGED_HIDDEN = 1, RESULT_SHOWN = 2, RESULT_HIDDEN = 3;

    private static void tell(ResultReceiver r, boolean before) {
        boolean now = Host.keyboardShown();
        if (r != null) r.send(now ? before ? RESULT_UNCHANGED_SHOWN : RESULT_SHOWN : before ? RESULT_HIDDEN : RESULT_UNCHANGED_HIDDEN, null);
    }

    public boolean showSoftInput(View v, int flags) {
        return showSoftInput(v, flags, null);
    }

    public boolean showSoftInput(View v, int flags, ResultReceiver r) {
        boolean before = Host.keyboardShown();
        // Only what has the focus can be typed into.
        if (v != Host.focus()) v.requestFocus();
        Host.keyboard(true);
        tell(r, before);
        return Host.keyboardShown();
    }

    public boolean hideSoftInputFromWindow(IBinder token, int flags) {
        return hideSoftInputFromWindow(token, flags, null);
    }

    public boolean hideSoftInputFromWindow(IBinder token, int flags, ResultReceiver r) {
        boolean before = Host.keyboardShown();
        Host.keyboard(false);
        tell(r, before);
        return before;
    }

    public void toggleSoftInput(int show, int hide) {
        Host.keyboard(!Host.keyboardShown());
    }

    public void toggleSoftInputFromWindow(IBinder token, int show, int hide) {
        toggleSoftInput(show, hide);
    }

    public boolean isActive() {
        return Host.focus() != null && Host.focus().onCheckIsTextEditor();
    }

    public boolean isActive(View v) {
        return isActive() && Host.focus() == v;
    }

    public boolean isAcceptingText() {
        return isActive();
    }

    public boolean isFullscreenMode() {
        return false;
    }

    public List<InputMethodInfo> getInputMethodList() {
        return Collections.singletonList(new InputMethodInfo());
    }

    public List<InputMethodInfo> getEnabledInputMethodList() {
        return getInputMethodList();
    }

    public void restartInput(View v) {}
    public void showInputMethodPicker() {}
    public void updateSelection(View v, int from, int to, int a, int b) {}
    public void updateExtractedText(View v, int token, ExtractedText t) {}
    public void updateCursor(View v, int l, int t, int r, int b) {}
    public void displayCompletions(View v, CompletionInfo[] l) {}
    public void viewClicked(View v) {}
}
