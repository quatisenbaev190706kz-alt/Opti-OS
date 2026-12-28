package android.widget;

import android.content.Context;
import android.util.AttributeSet;
import opti.Theme;

public class SeekBar extends AbsSeekBar {
    public interface OnSeekBarChangeListener {
        void onProgressChanged(SeekBar b, int progress, boolean fromUser);
        void onStartTrackingTouch(SeekBar b);
        void onStopTrackingTouch(SeekBar b);
    }

    private OnSeekBarChangeListener listener;

    public SeekBar(Context c) {
        this(c, null);
    }

    public SeekBar(Context c, AttributeSet a) {
        this(c, a, android.R.attr.seekBarStyle);
    }

    public SeekBar(Context c, AttributeSet a, int attr) {
        this(c, a, attr, 0);
    }

    public SeekBar(Context c, AttributeSet a, int attr, int style) {
        super(c, a, attr, style);
        if (!opti$says("focusable")) setFocusable(true);
        if (getPaddingLeft() + getPaddingRight() == 0) setPadding(Theme.px(16), getPaddingTop(), Theme.px(16), getPaddingBottom());
    }

    public void setOnSeekBarChangeListener(OnSeekBarChangeListener l) {
        listener = l;
    }

    void onProgress(boolean finger) {
        if (listener != null) listener.onProgressChanged(this, getProgress(), finger);
    }

    void onStart() {
        if (listener != null) listener.onStartTrackingTouch(this);
    }

    void onStop() {
        if (listener != null) listener.onStopTrackingTouch(this);
    }

    public CharSequence getAccessibilityClassName() {
        return "android.widget.SeekBar";
    }
}
