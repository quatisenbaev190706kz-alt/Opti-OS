package android.graphics.drawable;

import android.content.res.ColorStateList;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffXfermode;
import android.graphics.Rect;

/** Colours the content while it is pressed: at once, without waves. */
public class RippleDrawable extends LayerDrawable {
    public static final int RADIUS_AUTO = -1;

    private ColorStateList color;
    private final Drawable mask;
    private int radius = RADIUS_AUTO;

    public RippleDrawable(ColorStateList color, Drawable content, Drawable mask) {
        super(content == null ? new Drawable[0] : new Drawable[] {content});
        this.color = color;
        this.mask = mask;
    }

    public void setColor(ColorStateList c) {
        color = c;
        invalidateSelf();
    }

    public void setRadius(int r) {
        radius = r;
    }

    public int getRadius() {
        return radius;
    }

    public boolean isStateful() {
        return true;
    }

    protected boolean onStateChange(int[] s) {
        super.onStateChange(s);
        invalidateSelf();
        return true;
    }

    public Drawable findDrawableByLayerId(int id) {
        return id == android.R.id.mask ? mask : super.findDrawableByLayerId(id);
    }

    public void draw(Canvas c) {
        super.draw(c);
        boolean on = false, pressed = false;
        for (int s : getState()) {
            on |= s == android.R.attr.state_enabled;
            pressed |= s == android.R.attr.state_pressed || s == android.R.attr.state_focused;
        }
        Rect b = getBounds();
        if (!on || !pressed || b.isEmpty()) return;
        int k = color.getColorForState(getState(), color.getDefaultColor());
        // Opaque colours are meant to be seen through, too.
        if (k >>> 24 > 0x60) k = k & 0xffffff | 0x60000000;
        Paint p = new Paint();
        p.setColor(k);
        if (mask == null && getNumberOfLayers() == 0) {
            float r = radius >= 0 ? radius : (float) Math.min(Math.hypot(b.width(), b.height()) / 2, opti.Theme.dp(24));
            c.drawCircle(b.exactCenterX(), b.exactCenterY(), r, p);
            return;
        }
        if (mask instanceof ColorDrawable) {
            c.drawRect(b, p);
            return;
        }
        // Where there is mask, or else content.
        int n = c.saveLayer(b.left, b.top, b.right, b.bottom, null);
        if (mask != null) {
            mask.setBounds(b);
            mask.draw(c);
        } else {
            super.draw(c);
        }
        p.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.SRC_IN));
        c.drawRect(b, p);
        c.restoreToCount(n);
    }
}
