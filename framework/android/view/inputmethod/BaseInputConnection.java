package android.view.inputmethod;

import android.os.Bundle;
import android.text.Editable;
import android.text.Selection;
import android.text.SpannableStringBuilder;
import android.view.KeyEvent;
import android.view.View;
import android.widget.TextView;

/** The way of a keyboard into a view. */
public class BaseInputConnection implements InputConnection {
    private final View view;
    private Editable own;

    public BaseInputConnection(View v, boolean full) {
        view = v;
    }

    public Editable getEditable() {
        Editable e = view instanceof TextView ? ((TextView) view).getEditableText() : null;
        if (e != null) return e;
        if (own == null) Selection.setSelection(own = new SpannableStringBuilder(), 0);
        return own;
    }

    private int from() {
        return Math.max(0, Math.min(Selection.getSelectionStart(getEditable()), Selection.getSelectionEnd(getEditable())));
    }

    private int to() {
        return Math.max(0, Math.max(Selection.getSelectionStart(getEditable()), Selection.getSelectionEnd(getEditable())));
    }

    public CharSequence getTextBeforeCursor(int n, int flags) {
        return getEditable().subSequence(Math.max(0, from() - n), from());
    }

    public CharSequence getTextAfterCursor(int n, int flags) {
        return getEditable().subSequence(to(), Math.min(getEditable().length(), to() + n));
    }

    public CharSequence getSelectedText(int flags) {
        return from() == to() ? null : getEditable().subSequence(from(), to());
    }

    public int getCursorCapsMode(int modes) {
        return 0;
    }

    public ExtractedText getExtractedText(ExtractedTextRequest r, int flags) {
        ExtractedText t = new ExtractedText();
        t.text = getEditable();
        t.selectionStart = from();
        t.selectionEnd = to();
        return t;
    }

    public boolean deleteSurroundingText(int before, int after) {
        int a = from(), b = to();
        getEditable().delete(b, Math.min(getEditable().length(), b + after));
        getEditable().delete(Math.max(0, a - before), a);
        return true;
    }

    public boolean setComposingText(CharSequence s, int cursor) {
        return commitText(s, cursor);
    }

    public boolean setComposingRegion(int from, int to) {
        return true;
    }

    public boolean finishComposingText() {
        return true;
    }

    public boolean commitText(CharSequence s, int cursor) {
        getEditable().replace(from(), to(), s);
        return true;
    }

    public boolean commitCompletion(CompletionInfo i) {
        return false;
    }

    public boolean commitCorrection(CorrectionInfo i) {
        return false;
    }

    public boolean setSelection(int from, int to) {
        Selection.setSelection(getEditable(), from, to);
        return true;
    }

    public boolean performEditorAction(int action) {
        if (view instanceof TextView) ((TextView) view).onEditorAction(action);
        return true;
    }

    public boolean performContextMenuAction(int id) {
        return view instanceof TextView && ((TextView) view).onTextContextMenuItem(id);
    }

    public boolean beginBatchEdit() {
        return false;
    }

    public boolean endBatchEdit() {
        return false;
    }

    public boolean sendKeyEvent(KeyEvent e) {
        return view.dispatchKeyEvent(e);
    }

    public boolean clearMetaKeyStates(int states) {
        return true;
    }

    public boolean reportFullscreenMode(boolean on) {
        return true;
    }

    public boolean performPrivateCommand(String action, Bundle b) {
        return false;
    }

    public boolean requestCursorUpdates(int mode) {
        return false;
    }
}
