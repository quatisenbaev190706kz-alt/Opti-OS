package android.view.inputmethod;

import android.os.Bundle;
import android.view.KeyEvent;

public class InputConnectionWrapper implements InputConnection {
    private InputConnection to;

    public InputConnectionWrapper(InputConnection to, boolean mutable) {
        this.to = to;
    }

    public void setTarget(InputConnection c) {
        to = c;
    }

    public CharSequence getTextBeforeCursor(int n, int flags) {
        return to.getTextBeforeCursor(n, flags);
    }

    public CharSequence getTextAfterCursor(int n, int flags) {
        return to.getTextAfterCursor(n, flags);
    }

    public CharSequence getSelectedText(int flags) {
        return to.getSelectedText(flags);
    }

    public int getCursorCapsMode(int modes) {
        return to.getCursorCapsMode(modes);
    }

    public ExtractedText getExtractedText(ExtractedTextRequest r, int flags) {
        return to.getExtractedText(r, flags);
    }

    public boolean deleteSurroundingText(int before, int after) {
        return to.deleteSurroundingText(before, after);
    }

    public boolean setComposingText(CharSequence s, int cursor) {
        return to.setComposingText(s, cursor);
    }

    public boolean setComposingRegion(int a, int b) {
        return to.setComposingRegion(a, b);
    }

    public boolean finishComposingText() {
        return to.finishComposingText();
    }

    public boolean commitText(CharSequence s, int cursor) {
        return to.commitText(s, cursor);
    }

    public boolean commitCompletion(CompletionInfo i) {
        return to.commitCompletion(i);
    }

    public boolean commitCorrection(CorrectionInfo i) {
        return to.commitCorrection(i);
    }

    public boolean setSelection(int a, int b) {
        return to.setSelection(a, b);
    }

    public boolean performEditorAction(int action) {
        return to.performEditorAction(action);
    }

    public boolean performContextMenuAction(int id) {
        return to.performContextMenuAction(id);
    }

    public boolean beginBatchEdit() {
        return to.beginBatchEdit();
    }

    public boolean endBatchEdit() {
        return to.endBatchEdit();
    }

    public boolean sendKeyEvent(KeyEvent e) {
        return to.sendKeyEvent(e);
    }

    public boolean clearMetaKeyStates(int states) {
        return to.clearMetaKeyStates(states);
    }

    public boolean reportFullscreenMode(boolean on) {
        return to.reportFullscreenMode(on);
    }

    public boolean performPrivateCommand(String action, Bundle b) {
        return to.performPrivateCommand(action, b);
    }

    public boolean requestCursorUpdates(int mode) {
        return to.requestCursorUpdates(mode);
    }
}
