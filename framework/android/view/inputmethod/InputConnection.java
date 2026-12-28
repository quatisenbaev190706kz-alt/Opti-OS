package android.view.inputmethod;

import android.os.Bundle;
import android.view.KeyEvent;

public interface InputConnection {
    int GET_TEXT_WITH_STYLES = 1, GET_EXTRACTED_TEXT_MONITOR = 1, CURSOR_UPDATE_IMMEDIATE = 1, CURSOR_UPDATE_MONITOR = 2;

    CharSequence getTextBeforeCursor(int n, int flags);
    CharSequence getTextAfterCursor(int n, int flags);
    CharSequence getSelectedText(int flags);
    int getCursorCapsMode(int modes);
    ExtractedText getExtractedText(ExtractedTextRequest r, int flags);
    boolean deleteSurroundingText(int before, int after);
    boolean setComposingText(CharSequence s, int cursor);
    boolean setComposingRegion(int from, int to);
    boolean finishComposingText();
    boolean commitText(CharSequence s, int cursor);
    boolean commitCompletion(CompletionInfo i);
    boolean commitCorrection(CorrectionInfo i);
    boolean setSelection(int from, int to);
    boolean performEditorAction(int action);
    boolean performContextMenuAction(int id);
    boolean beginBatchEdit();
    boolean endBatchEdit();
    boolean sendKeyEvent(KeyEvent e);
    boolean clearMetaKeyStates(int states);
    boolean reportFullscreenMode(boolean on);
    boolean performPrivateCommand(String action, Bundle b);
    boolean requestCursorUpdates(int mode);
}
