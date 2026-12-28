package android.widget;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.util.AttributeSet;
import opti.Theme;

public class ToggleButton extends CompoundButton {
    private CharSequence on = "ON", off = "OFF";

    public ToggleButton(Context c) {
        this(c, null);
    }

    public ToggleButton(Context c, AttributeSet a) {
        this(c, a, android.R.attr.buttonStyleToggle);
    }

    public ToggleButton(Context c, AttributeSet a, int attr) {
        this(c, a, attr, 0);
    }

    public ToggleButton(Context c, AttributeSet a, int attr, int style) {
        super(c, a, attr, style);
        if (opti$says("textOn")) on = opti$attrs.str("textOn");
        if (opti$says("textOff")) off = opti$attrs.str("textOff");
        words();
    }

    private void words() {
        CharSequence s = isChecked() ? on : off;
        if (s != null) setText(s);
    }

    public CharSequence getTextOn() {
        return on;
    }

    public void setTextOn(CharSequence s) {
        on = s;
    }

    public CharSequence getTextOff() {
        return off;
    }

    public void setTextOff(CharSequence s) {
        off = s;
    }

    public void setChecked(boolean v) {
        super.setChecked(v);
        words();
    }

    protected void onDraw(Canvas c) {
        super.onDraw(c);
        if (opti$says("background")) return;
        Theme t = Theme.of(getContext());
        float d = Theme.dp(1), x = getWidth() / 2f, y = getHeight() - 9 * d;
        Paint p = new Paint();
        p.setColor(isChecked() ? t.accent : t.line);
        c.drawRoundRect(x - 14 * d, y - 1.5f * d, x + 14 * d, y + 1.5f * d, 1.5f * d, 1.5f * d, p);
    }

    public CharSequence getAccessibilityClassName() {
        return "android.widget.ToggleButton";
    }
}
