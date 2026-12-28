package org.opti.weather;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.util.AttributeSet;
import android.view.View;

/** Where a day lies between the coldest and the warmest of the week. */
public class RangeView extends View {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private float from, to = 1;
    private int color;

    public RangeView(Context context, AttributeSet attrs) {
        super(context, attrs);
    }

    void show(double low, double high, double min, double max) {
        double span = Math.max(1, max - min);
        from = (float) ((low - min) / span);
        to = (float) ((high - min) / span);
        double middle = (low + high) / 2;
        color = middle < 0 ? 0xff9ad0ff : middle < 12 ? 0xffa8e6cf : middle < 22 ? 0xffffe08a : 0xffffb26b;
        invalidate();
    }

    @Override
    protected void onDraw(Canvas c) {
        float w = getWidth(), h = getHeight(), r = h / 2;
        paint.setColor(0x33000000);
        c.drawRoundRect(0, 0, w, h, r, r, paint);
        paint.setColor(color);
        float x = from * (w - h);
        c.drawRoundRect(x, 0, Math.max(x + h, to * (w - h) + h), h, r, r, paint);
    }
}
