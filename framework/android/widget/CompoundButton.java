package android.widget;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Canvas;
import android.graphics.PorterDuff;
import android.graphics.drawable.Drawable;
import android.os.Parcelable;
import android.util.AttributeSet;
import android.view.Gravity;
import opti.Drawables;
import opti.Theme;

/** A text with a mark that is on or off. */
public abstract class CompoundButton extends Button implements Checkable {
    public interface OnCheckedChangeListener {
        void onCheckedChanged(CompoundButton b, boolean on);
    }

    private static final int[] CHECKED = {android.R.attr.state_checked};

    private boolean checked, telling;
    private OnCheckedChangeListener listener;
    OnCheckedChangeListener group;
    private Drawable mark;
    private ColorStateList tint;
    private PorterDuff.Mode mode;

    public CompoundButton(Context c) {
        this(c, null);
    }

    public CompoundButton(Context c, AttributeSet a) {
        this(c, a, 0);
    }

    public CompoundButton(Context c, AttributeSet a, int attr) {
        this(c, a, attr, 0);
    }

    public CompoundButton(Context c, AttributeSet a, int attr, int style) {
        super(c, a, attr, style);
        if (!(this instanceof ToggleButton) && !opti$says("gravity")) setGravity(Gravity.CENTER_VERTICAL | Gravity.LEFT);
        if (opti$attrs == null) return;
        tint = opti$attrs.colors("buttonTint");
        if (opti$attrs.has("button")) setButtonDrawable(Drawables.get(opti$attrs, "button"));
        checked = opti$attrs.bool("checked", false);
        if (checked) refreshDrawableState();
    }

    /** The mark of a standard button. */
    final void mark(String stock) {
        if (!opti$says("button")) setButtonDrawable(Drawables.stock(stock, Theme.of(getContext())));
        if (!opti$says("background")) setBackground(Drawables.stock("opti_press_round", Theme.of(getContext())));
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
        if (listener != null) listener.onCheckedChanged(this, on);
        if (group != null) group.onCheckedChanged(this, on);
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

    public void setButtonDrawable(int id) {
        setButtonDrawable(id == 0 ? null : getContext().getDrawable(id));
    }

    public void setButtonDrawable(Drawable d) {
        if (mark == d) return;
        if (mark != null) mark.setCallback(null);
        mark = d;
        if (d != null) {
            d.setCallback(this);
            if (d.isStateful()) d.setState(getDrawableState());
            if (tint != null) d.setTintList(tint);
            if (mode != null) d.setTintMode(mode);
            if (d.getIntrinsicHeight() > getMinHeight()) setMinHeight(d.getIntrinsicHeight());
        }
        requestLayout();
        invalidate();
    }

    public Drawable getButtonDrawable() {
        return mark;
    }

    public void setButtonTintList(ColorStateList c) {
        tint = c;
        if (mark != null) mark.setTintList(c);
        invalidate();
    }

    public ColorStateList getButtonTintList() {
        return tint;
    }

    public void setButtonTintMode(PorterDuff.Mode m) {
        mode = m;
        if (mark != null) mark.setTintMode(m);
        invalidate();
    }

    public PorterDuff.Mode getButtonTintMode() {
        return mode;
    }

    public int getCompoundPaddingLeft() {
        return super.getCompoundPaddingLeft() + (mark == null ? 0 : mark.getIntrinsicWidth());
    }

    protected void onDraw(Canvas c) {
        if (mark != null) {
            int w = mark.getIntrinsicWidth(), h = mark.getIntrinsicHeight(), g = Gravity.vertical(getGravity());
            int y = g == Gravity.BOTTOM ? getHeight() - h : g == Gravity.CENTER_VERTICAL ? (getHeight() - h) / 2 : 0, x = getScrollX();
            mark.setBounds(x, y + getScrollY(), x + w, y + h + getScrollY());
        }
        super.onDraw(c);
        if (mark != null) mark.draw(c);
    }

    protected int[] onCreateDrawableState(int extra) {
        int[] s = super.onCreateDrawableState(extra + 1);
        if (checked) mergeDrawableStates(s, CHECKED);
        return s;
    }

    protected void drawableStateChanged() {
        super.drawableStateChanged();
        if (mark != null && mark.isStateful()) mark.setState(getDrawableState());
    }

    protected boolean verifyDrawable(Drawable d) {
        return d != null && d == mark || super.verifyDrawable(d);
    }

    static final class Kept extends BaseSavedState {
        final boolean on;

        Kept(Parcelable above, boolean on) {
            super(above);
            this.on = on;
        }
    }

    public Parcelable onSaveInstanceState() {
        return new Kept(super.onSaveInstanceState(), checked);
    }

    public void onRestoreInstanceState(Parcelable p) {
        super.onRestoreInstanceState(p instanceof Kept ? ((Kept) p).getSuperState() : p);
        if (p instanceof Kept) setChecked(((Kept) p).on);
    }

    public CharSequence getAccessibilityClassName() {
        return "android.widget.CompoundButton";
    }
}
