package android.widget;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.util.AttributeSet;
import opti.Theme;

public class Switch extends CompoundButton {
    public Switch(Context c) {
        super(c);
    }

    public Switch(Context c, AttributeSet a) {
        super(c, a);
    }

    public Switch(Context c, AttributeSet a, int style) {
        super(c, a, style);
    }

    int extraLeft() {
        return 0;
    }

    int extraRight() {
        return Theme.px(56);
    }

    int extraHeight() {
        return Theme.px(28);
    }

    protected void onDraw(Canvas c) {
        super.onDraw(c);
        float d = Theme.dp(1), r = getWidth() - getPaddingRight() - 2 * d, l = r - 44 * d, y = getHeight() / 2f;
        Paint p = new Paint();
        p.setColor(isChecked() ? Theme.ACCENT : Theme.LINE);
        c.drawRoundRect(l, y - 13 * d, r, y + 13 * d, 13 * d, 13 * d, p);
        p.setColor(Theme.ON_ACCENT);
        c.drawCircle(isChecked() ? r - 13 * d : l + 13 * d, y, 10 * d, p);
    }
}
