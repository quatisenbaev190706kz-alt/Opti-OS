package android.widget;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.util.AttributeSet;
import opti.Theme;

public class CheckBox extends CompoundButton {
    public CheckBox(Context c) {
        super(c);
    }

    public CheckBox(Context c, AttributeSet a) {
        super(c, a);
    }

    public CheckBox(Context c, AttributeSet a, int style) {
        super(c, a, style);
    }

    protected void onDraw(Canvas c) {
        super.onDraw(c);
        float d = Theme.dp(1), x = getPaddingLeft() + 2 * d, y = getHeight() / 2f - 10 * d;
        Paint p = new Paint();
        p.setStrokeWidth(2 * d);
        p.setColor(isChecked() ? Theme.ACCENT : Theme.FAINT);
        if (!isChecked()) p.setStyle(Paint.Style.STROKE);
        float in = isChecked() ? 0 : d;
        c.drawRoundRect(x + in, y + in, x + 20 * d - in, y + 20 * d - in, 5 * d, 5 * d, p);
        if (!isChecked()) return;
        p.setColor(Theme.ON_ACCENT);
        c.drawLine(x + 5 * d, y + 10.5f * d, x + 8.5f * d, y + 14 * d, p);
        c.drawLine(x + 8.5f * d, y + 14 * d, x + 15 * d, y + 6.5f * d, p);
    }
}
