package org.opti.weather;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.util.AttributeSet;
import android.view.View;

/** A drawing of the weather: sun or moon, clouds and what falls from them. */
public class SkyView extends View {
    private static final int SUN = 0xffffd257, MOON = 0xfff3ecd2, WATER = 0xff8fd0ff, FLASH = 0xffffe066;

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private int kind;
    private boolean light = true;

    public SkyView(Context context, AttributeSet attrs) {
        super(context, attrs);
        paint.setStrokeCap(Paint.Cap.ROUND);
    }

    void show(int kind, boolean light) {
        this.kind = kind;
        this.light = light;
        invalidate();
    }

    /** The sun or the moon, with the middle at x, y. */
    private void star(Canvas c, float x, float y, float r) {
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(light ? SUN : MOON);
        c.drawCircle(x, y, r, paint);
        if (!light) {
            paint.setColor(0x33000000);
            c.drawCircle(x - r * 0.3f, y - r * 0.2f, r * 0.22f, paint);
            c.drawCircle(x + r * 0.35f, y + r * 0.3f, r * 0.16f, paint);
            return;
        }
        paint.setStrokeWidth(r * 0.2f);
        for (int i = 0; i < 8; i++) {
            float dx = (float) Math.cos(i * Math.PI / 4), dy = (float) Math.sin(i * Math.PI / 4);
            c.drawLine(x + dx * r * 1.4f, y + dy * r * 1.4f, x + dx * r * 1.75f, y + dy * r * 1.75f, paint);
        }
    }

    private void cloud(Canvas c, float x, float y, float s, int color) {
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(color);
        c.drawCircle(x - s * 0.24f, y, s * 0.17f, paint);
        c.drawCircle(x - s * 0.02f, y - s * 0.11f, s * 0.23f, paint);
        c.drawCircle(x + s * 0.24f, y - s * 0.01f, s * 0.18f, paint);
        c.drawRoundRect(x - s * 0.41f, y - s * 0.05f, x + s * 0.42f, y + s * 0.17f, s * 0.11f, s * 0.11f, paint);
    }

    private void drops(Canvas c, float s, int n, float length) {
        paint.setColor(WATER);
        paint.setStrokeWidth(s * 0.045f);
        for (int i = 0; i < n; i++) {
            float x = s * (0.5f + (i - (n - 1) / 2f) * 0.19f), y = s * 0.74f + (i & 1) * s * 0.05f;
            c.drawLine(x, y, x - s * length * 0.35f, y + s * length, paint);
        }
    }

    @Override
    protected void onDraw(Canvas c) {
        float s = Math.min(getWidth(), getHeight());
        c.save();
        c.translate((getWidth() - s) / 2, (getHeight() - s) / 2);
        switch (kind) {
            case 0:
                star(c, s * 0.5f, s * 0.5f, s * 0.24f);
                break;
            case 1:
                star(c, s * 0.62f, s * 0.36f, s * 0.17f);
                cloud(c, s * 0.46f, s * 0.62f, s * 0.95f, 0xffffffff);
                break;
            case 2:
                cloud(c, s * 0.6f, s * 0.42f, s * 0.75f, 0xffc3ccd6);
                cloud(c, s * 0.46f, s * 0.58f, s * 0.95f, 0xffffffff);
                break;
            case 3:
                cloud(c, s * 0.5f, s * 0.42f, s * 0.85f, 0xffd5dbe2);
                paint.setColor(0xffffffff);
                paint.setStrokeWidth(s * 0.05f);
                for (int i = 0; i < 3; i++) c.drawLine(s * (0.18f + i * 0.05f), s * (0.68f + i * 0.1f), s * (0.8f - i * 0.03f), s * (0.68f + i * 0.1f), paint);
                break;
            case 4:
            case 5:
                cloud(c, s * 0.5f, s * 0.46f, s * 0.95f, 0xffffffff);
                drops(c, s, kind == 4 ? 3 : 4, kind == 4 ? 0.06f : 0.14f);
                break;
            case 6:
                cloud(c, s * 0.5f, s * 0.46f, s * 0.95f, 0xffffffff);
                paint.setColor(0xffffffff);
                for (int i = 0; i < 4; i++) c.drawCircle(s * (0.22f + i * 0.19f), s * (i % 2 == 0 ? 0.76f : 0.87f), s * 0.035f, paint);
                break;
            default:
                cloud(c, s * 0.5f, s * 0.44f, s * 0.95f, 0xffdfe4ea);
                paint.setColor(FLASH);
                paint.setStrokeWidth(s * 0.06f);
                c.drawLine(s * 0.54f, s * 0.56f, s * 0.43f, s * 0.75f, paint);
                c.drawLine(s * 0.43f, s * 0.75f, s * 0.56f, s * 0.75f, paint);
                c.drawLine(s * 0.56f, s * 0.75f, s * 0.46f, s * 0.95f, paint);
        }
        c.restore();
    }
}
