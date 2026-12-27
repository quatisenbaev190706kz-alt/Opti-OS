package android.widget;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.util.AttributeSet;
import android.view.View;
import opti.Attrs;
import opti.Drawables;

/** Shows drawables. Bitmaps cannot be decoded yet and stay empty. */
public class ImageView extends View {
    public enum ScaleType { MATRIX, FIT_XY, FIT_START, FIT_CENTER, FIT_END, CENTER, CENTER_CROP, CENTER_INSIDE }

    private Drawable image;
    private ScaleType scale = ScaleType.FIT_CENTER;

    public ImageView(Context c) {
        this(c, null);
    }

    public ImageView(Context c, AttributeSet a) {
        this(c, a, 0);
    }

    public ImageView(Context c, AttributeSet set, int style) {
        super(c, set, style);
        if (!(set instanceof Attrs)) return;
        Attrs a = (Attrs) set;
        if (a.has("src")) setImageDrawable(Drawables.get(a, "src"));
        else if (a.has("srcCompat")) setImageDrawable(Drawables.get(a, "srcCompat"));
        scale = ScaleType.values()[a.num("scaleType", 3)];
    }

    public void setImageDrawable(Drawable d) {
        image = d;
        if (d != null) {
            d.setCallback(this);
            d.setState(getDrawableState());
        }
        requestLayout();
    }

    public void setImageResource(int id) {
        setImageDrawable(id == 0 ? null : Drawables.load(id));
    }

    public Drawable getDrawable() {
        return image;
    }

    public void setScaleType(ScaleType s) {
        scale = s;
        invalidate();
    }

    public void setAdjustViewBounds(boolean on) {}

    public void setImageAlpha(int a) {
        if (image != null) image.setAlpha(a);
        invalidate();
    }

    protected void drawableStateChanged() {
        super.drawableStateChanged();
        if (image != null && image.isStateful()) image.setState(getDrawableState());
    }

    protected void onMeasure(int w, int h) {
        int pw = getPaddingLeft() + getPaddingRight(), ph = getPaddingTop() + getPaddingBottom();
        int iw = image == null ? 0 : Math.max(0, image.getIntrinsicWidth()), ih = image == null ? 0 : Math.max(0, image.getIntrinsicHeight());
        setMeasuredDimension(resolveSize(Math.max(iw + pw, getSuggestedMinimumWidth()), w), resolveSize(Math.max(ih + ph, getSuggestedMinimumHeight()), h));
    }

    protected void onDraw(Canvas c) {
        if (image == null) return;
        int x = getPaddingLeft(), y = getPaddingTop(), w = getWidth() - x - getPaddingRight(), h = getHeight() - y - getPaddingBottom();
        int iw = image.getIntrinsicWidth(), ih = image.getIntrinsicHeight();
        if (iw > 0 && ih > 0 && scale != ScaleType.FIT_XY) {
            float s = Math.min(w / (float) iw, h / (float) ih);
            if (scale == ScaleType.CENTER_CROP) s = Math.max(w / (float) iw, h / (float) ih);
            if (scale == ScaleType.CENTER || scale == ScaleType.MATRIX) s = 1;
            if (scale == ScaleType.CENTER_INSIDE) s = Math.min(1, s);
            int nw = Math.round(iw * s), nh = Math.round(ih * s);
            boolean start = scale == ScaleType.FIT_START || scale == ScaleType.MATRIX, end = scale == ScaleType.FIT_END;
            x += start ? 0 : end ? w - nw : (w - nw) / 2;
            y += start ? 0 : end ? h - nh : (h - nh) / 2;
            w = nw;
            h = nh;
        }
        image.setBounds(x, y, x + w, y + h);
        image.draw(c);
    }
}
