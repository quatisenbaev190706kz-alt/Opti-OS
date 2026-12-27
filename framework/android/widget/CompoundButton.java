package android.widget;

import android.content.Context;
import android.util.AttributeSet;
import android.view.Gravity;
import opti.Attrs;
import opti.Theme;

/** A text with a mark that is on or off. */
public abstract class CompoundButton extends Button implements Checkable {
    public interface OnCheckedChangeListener {
        void onCheckedChanged(CompoundButton b, boolean on);
    }

    private boolean checked, telling;
    private OnCheckedChangeListener listener;
    OnCheckedChangeListener group;

    public CompoundButton(Context c) {
        this(c, null);
    }

    public CompoundButton(Context c, AttributeSet a) {
        this(c, a, 0);
    }

    public CompoundButton(Context c, AttributeSet set, int style) {
        super(c, set, style);
        if (getBackground() instanceof opti.Face) {
            setBackground(null);
            setPadding(0, 0, 0, 0);
        }
        Attrs a = set instanceof Attrs ? (Attrs) set : null;
        if (a == null || !a.has("gravity")) setGravity(Gravity.CENTER_VERTICAL | Gravity.LEFT);
        if (a != null) checked = a.bool("checked", false);
    }

    public boolean isChecked() {
        return checked;
    }

    public void setChecked(boolean on) {
        if (checked == on) return;
        checked = on;
        refreshDrawableState();
        if (telling) return;
        telling = true;
        if (group != null) group.onCheckedChanged(this, on);
        if (listener != null) listener.onCheckedChanged(this, on);
        telling = false;
    }

    public void toggle() {
        setChecked(!checked);
    }

    public boolean performClick() {
        toggle();
        return super.performClick();
    }

    public void setOnCheckedChangeListener(OnCheckedChangeListener l) {
        listener = l;
    }

    int extraLeft() {
        return Theme.px(32);
    }

    int extraHeight() {
        return Theme.px(24);
    }
}
