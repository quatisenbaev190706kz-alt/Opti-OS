package android.widget;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Canvas;
import android.graphics.PorterDuff;
import android.graphics.drawable.Drawable;
import android.util.AttributeSet;
import opti.Drawables;

public class CheckedTextView extends TextView implements Checkable {
    private static final int[] CHECKED = {android.R.attr.state_checked};

    private boolean checked;
    private Drawable mark;
    private ColorStateList tint;

    public CheckedTextView(Context c) {
        this(c, null);
    }

    public CheckedTextView(Context c, AttributeSet a) {
        this(c, a, android.R.attr.checkedTextViewStyle);
    }

    public CheckedTextView(Context c, AttributeSet a, int attr) {
        this(c, a, attr, 0);
    }

    public CheckedTextView(Context c, AttributeSet a, int attr, int style) {
        super(c, a, attr, style);
        if (opti$attrs == null) return;
        tint = opti$attrs.colors("checkMarkTint");
        setCheckMarkDrawable(Drawables.get(opti$attrs, "checkMark"));
        setChecked(opti$attrs.bool("checked", false));
    }

    public void toggle() {
        setChecked(!checked);
    }

    public boolean isChecked() {
        return checked;
    }

    public void setChecked(boolean on) {
        if (checked == on) return;
        checked = on;
        refreshDrawableState();
    }

    public void setCheckMarkDrawable(int id) {
        setCheckMarkDrawable(id == 0 ? null : getContext().getDrawable(id));
    }

    public void setCheckMarkDrawable(Drawable d) {
        if (mark != null) mark.setCallback(null);
        mark = d;
        if (d != null) {
            d.setCallback(this);
            if (tint != null) d.setTintList(tint);
            d.setState(getDrawableState());
        }
        requestLayout();
        invalidate();
    }

    public Drawable getCheckMarkDrawable() {
        return mark;
    }

    public void setCheckMarkTintList(ColorStateList c) {
        tint = c;
        if (mark != null) mark.setTintList(c);
        invalidate();
    }

    public ColorStateList getCheckMarkTintList() {
        return tint;
    }

    public void setCheckMarkTintMode(PorterDuff.Mode m) {
        if (mark != null) mark.setTintMode(m);
    }

    public PorterDuff.Mode getCheckMarkTintMode() {
        return null;
    }

    public int getCompoundPaddingRight() {
        return super.getCompoundPaddingRight() + (mark == null ? 0 : mark.getIntrinsicWidth());
    }

    protected void onDraw(Canvas c) {
        super.onDraw(c);
        if (mark == null) return;
        int w = mark.getIntrinsicWidth(), h = mark.getIntrinsicHeight(), x = getWidth() - getPaddingRight() - w, y = (getHeight() - h) / 2;
        mark.setBounds(x, y, x + w, y + h);
        mark.draw(c);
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

    public CharSequence getAccessibilityClassName() {
        return "android.widget.CheckedTextView";
    }
}
