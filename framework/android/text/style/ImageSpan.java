package android.text.style;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;

public class ImageSpan extends ReplacementSpan {
    public static final int ALIGN_BOTTOM = 0, ALIGN_BASELINE = 1;

    private final Drawable image;
    private final int align;

    public ImageSpan(Drawable d) {
        this(d, ALIGN_BOTTOM);
    }

    public ImageSpan(Drawable d, int align) {
        image = d;
        this.align = align;
    }

    public ImageSpan(Context c, int id) {
        this(c, id, ALIGN_BOTTOM);
    }

    public ImageSpan(Context c, int id, int align) {
        this(natural(c.getResources().getDrawable(id)), align);
    }

    public ImageSpan(Context c, Bitmap b) {
        this(c, b, ALIGN_BOTTOM);
    }

    public ImageSpan(Context c, Bitmap b, int align) {
        this(natural(new BitmapDrawable(c.getResources(), b)), align);
    }

    private static Drawable natural(Drawable d) {
        d.setBounds(0, 0, d.getIntrinsicWidth(), d.getIntrinsicHeight());
        return d;
    }

    public Drawable getDrawable() {
        return image;
    }

    public int getVerticalAlignment() {
        return align;
    }

    public int getSize(Paint p, CharSequence s, int from, int to, Paint.FontMetricsInt m) {
        if (m != null) {
            m.ascent = m.top = -image.getBounds().bottom;
            m.descent = m.bottom = 0;
        }
        return image.getBounds().right;
    }

    public void draw(Canvas c, CharSequence s, int from, int to, float x, int top, int y, int bottom, Paint p) {
        c.save();
        c.translate(x, (align == ALIGN_BASELINE ? y : bottom) - image.getBounds().bottom);
        image.draw(c);
        c.restore();
    }
}
