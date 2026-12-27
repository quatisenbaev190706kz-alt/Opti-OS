package android.widget;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.util.AttributeSet;
import opti.Theme;

public class RadioButton extends CompoundButton {
    public RadioButton(Context c) {
        super(c);
    }

    public RadioButton(Context c, AttributeSet a) {
        super(c, a);
    }

    public RadioButton(Context c, AttributeSet a, int style) {
        super(c, a, style);
    }

    public void toggle() {
        if (!isChecked()) super.toggle();
    }

    protected void onDraw(Canvas c) {
        super.onDraw(c);
        float d = Theme.dp(1), x = getPaddingLeft() + 12 * d, y = getHeight() / 2f;
        Paint p = new Paint();
        p.setStrokeWidth(2 * d);
        p.setStyle(Paint.Style.STROKE);
        p.setColor(isChecked() ? Theme.ACCENT : Theme.FAINT);
        c.drawCircle(x, y, 9 * d, p);
        p.setStyle(Paint.Style.FILL);
        if (isChecked()) c.drawCircle(x, y, 5 * d, p);
    }
}
