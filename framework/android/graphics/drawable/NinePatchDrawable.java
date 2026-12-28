package android.graphics.drawable;

import android.content.res.Resources;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.NinePatch;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.RectF;

public class NinePatchDrawable extends Drawable {
    private final Bitmap bitmap;
    private final NinePatch patch;
    private final Rect padding;
    private final Paint paint = new Paint();
    private float by = 1;

    public NinePatchDrawable(Bitmap b, byte[] chunk, Rect padding, String name) {
        this(null, b, chunk, padding, name);
    }

    public NinePatchDrawable(Resources r, Bitmap b, byte[] chunk, Rect padding, String name) {
        bitmap = b;
        patch = new NinePatch(b, chunk, name);
        by = b.getDensity() == 0 ? 1 : 160 * opti.Native.density() / b.getDensity();
        int[] n = b.opti$nine();
        if (n != null && (padding == null || padding.isEmpty())) padding = new Rect(n[0], n[2], n[1], n[3]);
        this.padding = padding;
    }

    public NinePatchDrawable(Resources r, NinePatch p) {
        throw new UnsupportedOperationException("from a NinePatch");
    }

    public final Paint getPaint() {
        return paint;
    }

    public int getIntrinsicWidth() {
        return Math.round(bitmap.getWidth() * by);
    }

    public int getIntrinsicHeight() {
        return Math.round(bitmap.getHeight() * by);
    }

    public boolean getPadding(Rect r) {
        if (padding == null) return super.getPadding(r);
        r.set(Math.round(padding.left * by), Math.round(padding.top * by), Math.round(padding.right * by), Math.round(padding.bottom * by));
        return (padding.left | padding.top | padding.right | padding.bottom) != 0;
    }

    public void draw(Canvas c) {
        paint.setColorFilter(opti$filter());
        patch.opti$draw(c, new RectF(getBounds()), paint, by);
    }

    public void setAlpha(int a) {
        paint.setAlpha(a);
        invalidateSelf();
    }

    public int getAlpha() {
        return paint.getAlpha();
    }
}
