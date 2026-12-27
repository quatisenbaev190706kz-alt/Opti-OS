package android.widget;

import android.content.Context;
import android.util.AttributeSet;
import opti.Attrs;

public class ToggleButton extends CompoundButton {
    private CharSequence on = "ON", off = "OFF";

    public ToggleButton(Context c) {
        this(c, null);
    }

    public ToggleButton(Context c, AttributeSet set) {
        super(c, set);
        if (set instanceof Attrs) {
            Attrs a = (Attrs) set;
            if (a.str("textOn") != null) on = a.str("textOn");
            if (a.str("textOff") != null) off = a.str("textOff");
        }
        setText(isChecked() ? on : off);
    }

    public void setTextOn(CharSequence s) {
        on = s;
        setText(isChecked() ? on : off);
    }

    public void setTextOff(CharSequence s) {
        off = s;
        setText(isChecked() ? on : off);
    }

    public void setChecked(boolean v) {
        super.setChecked(v);
        if (on != null) setText(v ? on : off);
    }

    protected void onDraw(android.graphics.Canvas c) {
        super.onDraw(c);
        float d = opti.Theme.dp(1);
        android.graphics.Paint p = new android.graphics.Paint();
        p.setColor(isChecked() ? opti.Theme.ACCENT : opti.Theme.LINE);
        c.drawRoundRect(getPaddingLeft() + 4 * d, getHeight() / 2f - 8 * d, getPaddingLeft() + 20 * d, getHeight() / 2f + 8 * d, 4 * d, 4 * d, p);
    }
}
