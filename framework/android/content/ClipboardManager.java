package android.content;

import java.util.ArrayList;

/** What this app copied; the system has no clipboard for all of them yet. */
public class ClipboardManager extends android.text.ClipboardManager {
    public interface OnPrimaryClipChangedListener {
        void onPrimaryClipChanged();
    }

    private static final ClipboardManager ONE = new ClipboardManager();

    private ClipData clip;
    private final ArrayList<OnPrimaryClipChangedListener> listeners = new ArrayList<OnPrimaryClipChangedListener>();

    public static ClipboardManager opti$get() {
        return ONE;
    }

    public void setPrimaryClip(ClipData c) {
        clip = c;
        for (OnPrimaryClipChangedListener l : new ArrayList<OnPrimaryClipChangedListener>(listeners)) l.onPrimaryClipChanged();
    }

    public void clearPrimaryClip() {
        setPrimaryClip(null);
    }

    public ClipData getPrimaryClip() {
        return clip;
    }

    public ClipDescription getPrimaryClipDescription() {
        return clip == null ? null : clip.getDescription();
    }

    public boolean hasPrimaryClip() {
        return clip != null;
    }

    public void addPrimaryClipChangedListener(OnPrimaryClipChangedListener l) {
        listeners.add(l);
    }

    public void removePrimaryClipChangedListener(OnPrimaryClipChangedListener l) {
        listeners.remove(l);
    }

    public CharSequence getText() {
        return clip == null || clip.getItemCount() == 0 ? null : clip.getItemAt(0).coerceToText(null);
    }

    public void setText(CharSequence s) {
        setPrimaryClip(ClipData.newPlainText(null, s));
    }

    public boolean hasText() {
        return getText() != null && getText().length() > 0;
    }
}
