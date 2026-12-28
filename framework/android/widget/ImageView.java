package android.widget;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Matrix;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffColorFilter;
import android.graphics.RectF;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.Icon;
import android.net.Uri;
import android.util.AttributeSet;
import android.util.Log;
import android.view.View;
import java.io.InputStream;
import opti.Attrs;
import opti.Drawables;

public class ImageView extends View {
    public enum ScaleType {
        MATRIX(0), FIT_XY(1), FIT_START(2), FIT_CENTER(3), FIT_END(4), CENTER(5), CENTER_CROP(6), CENTER_INSIDE(7);

        final int nativeInt;

        ScaleType(int i) {
            nativeInt = i;
        }
    }

    private Drawable image;
    private int resource, level, alpha = 256;
    private Uri uri;
    private ScaleType scale = ScaleType.FIT_CENTER;
    private Matrix matrix, own;
    private boolean adjust, crop, baseBottom, merged;
    private int maxWidth = Integer.MAX_VALUE, maxHeight = Integer.MAX_VALUE, base = -1;
    private int[] state;
    private ColorStateList tint;
    private PorterDuff.Mode tintMode;
    private ColorFilter filter;

    public ImageView(Context c) {
        this(c, null);
    }

    public ImageView(Context c, AttributeSet a) {
        this(c, a, 0);
    }

    public ImageView(Context c, AttributeSet a, int attr) {
        this(c, a, attr, 0);
    }

    public ImageView(Context c, AttributeSet set, int attr, int style) {
        super(c, set, attr, style);
        Attrs a = opti$attrs;
        if (a == null) return;
        baseBottom = a.bool("baselineAlignBottom", false);
        base = a.px("baseline", -1);
        adjust = a.bool("adjustViewBounds", false);
        maxWidth = a.px("maxWidth", Integer.MAX_VALUE);
        maxHeight = a.px("maxHeight", Integer.MAX_VALUE);
        crop = a.bool("cropToPadding", false);
        scale = ScaleType.values()[Math.max(0, a.num("scaleType", 3))];
        tint = a.colors("tint");
        if (a.has("tintMode")) tintMode = Drawables.mode(a.num("tintMode", 9));
        else if (tint != null) tintMode = PorterDuff.Mode.SRC_ATOP;
        if (a.has("src")) set(Drawables.get(a, "src"));
        else if (a.has("srcCompat")) set(Drawables.get(a, "srcCompat"));
    }

    // --- the picture ---

    private void set(Drawable d) {
        if (image == d) return;
        int w = wide(), h = tall();
        if (image != null) image.setCallback(null);
        image = d;
        matrix = null;
        if (d != null) {
            d.setCallback(this);
            if (d.isStateful()) d.setState(getDrawableState());
            d.setVisible(getVisibility() == VISIBLE, true);
            if (level != 0) d.setLevel(level);
            looks();
        }
        if (w != wide() || h != tall()) requestLayout();
        invalidate();
    }

    private void looks() {
        if (image == null) return;
        if (tint != null) image.setTintList(tint);
        if (tintMode != null) image.setTintMode(tintMode);
        if (filter != null) image.setColorFilter(filter);
        if (alpha != 256) image.setAlpha(alpha);
    }

    public Drawable getDrawable() {
        return image;
    }

    public void setImageDrawable(Drawable d) {
        resource = 0;
        uri = null;
        set(d);
    }

    public void setImageResource(int id) {
        uri = null;
        resource = id;
        set(id == 0 ? null : getContext().getDrawable(id));
    }

    public void setImageBitmap(Bitmap b) {
        setImageDrawable(b == null ? null : new BitmapDrawable(getResources(), b));
    }

    public void setImageIcon(Icon i) {
        setImageDrawable(i == null ? null : i.loadDrawable(getContext()));
    }

    public void setImageURI(Uri u) {
        resource = 0;
        uri = u;
        Drawable d = null;
        if (u != null) {
            try {
                InputStream in = u.getScheme() == null ? new java.io.FileInputStream(u.toString()) : getContext().getContentResolver().openInputStream(u);
                d = Drawable.createFromStream(in, null);
                in.close();
            } catch (Exception e) {
                Log.w("ImageView", "Unable to open content: " + u, e);
            }
        }
        set(d);
    }

    public void setImageLevel(int l) {
        level = l;
        if (image != null) image.setLevel(l);
    }

    public void setImageState(int[] s, boolean merge) {
        state = s;
        merged = merge;
        refreshDrawableState();
    }

    public int[] onCreateDrawableState(int extra) {
        if (state == null) return super.onCreateDrawableState(extra);
        return merged ? mergeDrawableStates(super.onCreateDrawableState(extra + state.length), state) : state;
    }

    public void setImageTintList(ColorStateList c) {
        tint = c;
        if (image != null) image.setTintList(c);
        invalidate();
    }

    public ColorStateList getImageTintList() {
        return tint;
    }

    public void setImageTintMode(PorterDuff.Mode m) {
        tintMode = m;
        if (image != null) image.setTintMode(m);
        invalidate();
    }

    public PorterDuff.Mode getImageTintMode() {
        return tintMode;
    }

    public final void setColorFilter(int c) {
        setColorFilter(c, PorterDuff.Mode.SRC_ATOP);
    }

    public final void setColorFilter(int c, PorterDuff.Mode m) {
        setColorFilter(new PorterDuffColorFilter(c, m));
    }

    public void setColorFilter(ColorFilter f) {
        filter = f;
        if (image != null) image.setColorFilter(f);
        invalidate();
    }

    public final void clearColorFilter() {
        setColorFilter(null);
    }

    public ColorFilter getColorFilter() {
        return filter;
    }

    public int getImageAlpha() {
        return Math.min(255, alpha);
    }

    public void setImageAlpha(int a) {
        alpha = a & 255;
        if (image != null) image.setAlpha(alpha);
        invalidate();
    }

    @Deprecated
    public void setAlpha(int a) {
        setImageAlpha(a);
    }

    // --- where it goes ---

    public void setScaleType(ScaleType s) {
        if (s == null) throw new NullPointerException();
        scale = s;
        matrix = null;
        invalidate();
    }

    public ScaleType getScaleType() {
        return scale;
    }

    public Matrix getImageMatrix() {
        Matrix m = matrix();
        return m == null ? new Matrix() : m;
    }

    public void setImageMatrix(Matrix m) {
        own = m == null || m.isIdentity() ? null : new Matrix(m);
        matrix = null;
        invalidate();
    }

    public boolean getAdjustViewBounds() {
        return adjust;
    }

    public void setAdjustViewBounds(boolean on) {
        adjust = on;
        if (on) setScaleType(ScaleType.FIT_CENTER);
        requestLayout();
    }

    public int getMaxWidth() {
        return maxWidth;
    }

    public void setMaxWidth(int w) {
        maxWidth = w;
    }

    public int getMaxHeight() {
        return maxHeight;
    }

    public void setMaxHeight(int h) {
        maxHeight = h;
    }

    public boolean getCropToPadding() {
        return crop;
    }

    public void setCropToPadding(boolean on) {
        crop = on;
        invalidate();
    }

    public int getBaseline() {
        return baseBottom ? getMeasuredHeight() : base;
    }

    public void setBaseline(int b) {
        base = b;
        requestLayout();
    }

    public void setBaselineAlignBottom(boolean on) {
        baseBottom = on;
        requestLayout();
    }

    public boolean getBaselineAlignBottom() {
        return baseBottom;
    }

    private int wide() {
        return image == null ? 0 : image.getIntrinsicWidth();
    }

    private int tall() {
        return image == null ? 0 : image.getIntrinsicHeight();
    }

    protected void onMeasure(int w, int h) {
        int pw = getPaddingLeft() + getPaddingRight(), ph = getPaddingTop() + getPaddingBottom();
        int iw = Math.max(0, wide()), ih = Math.max(0, tall());
        int mw = resolveSize(Math.max(Math.min(iw, maxWidth) + pw, getSuggestedMinimumWidth()), w), mh = resolveSize(Math.max(Math.min(ih, maxHeight) + ph, getSuggestedMinimumHeight()), h);
        if (adjust && iw > 0 && ih > 0) {
            boolean freeW = MeasureSpec.getMode(w) != MeasureSpec.EXACTLY, freeH = MeasureSpec.getMode(h) != MeasureSpec.EXACTLY;
            float ratio = (float) iw / ih;
            if (freeH && (!freeW || (float) (mw - pw) / iw <= (float) (mh - ph) / ih)) mh = Math.min(limit(h, maxHeight + ph), Math.round((mw - pw) / ratio) + ph);
            else if (freeW) mw = Math.min(limit(w, maxWidth + pw), Math.round((mh - ph) * ratio) + pw);
        }
        setMeasuredDimension(mw, mh);
    }

    private static int limit(int spec, int most) {
        most = most < 0 ? Integer.MAX_VALUE : most;
        return MeasureSpec.getMode(spec) == MeasureSpec.UNSPECIFIED ? most : Math.min(most, MeasureSpec.getSize(spec));
    }

    protected void onSizeChanged(int w, int h, int ow, int oh) {
        super.onSizeChanged(w, h, ow, oh);
        matrix = null;
    }

    public void setPadding(int l, int t, int r, int b) {
        super.setPadding(l, t, r, b);
        matrix = null;
    }

    /** From the picture into the room inside the padding; null if the picture fills it. */
    private Matrix matrix() {
        int iw = wide(), ih = tall(), w = getWidth() - getPaddingLeft() - getPaddingRight(), h = getHeight() - getPaddingTop() - getPaddingBottom();
        if (image == null) return null;
        if (iw <= 0 || ih <= 0 || scale == ScaleType.FIT_XY) {
            image.setBounds(0, 0, w, h);
            return null;
        }
        image.setBounds(0, 0, iw, ih);
        if (matrix != null) return matrix;
        Matrix m = new Matrix();
        float s;
        switch (scale) {
            case MATRIX:
                if (own != null) m.set(own);
                break;
            case CENTER:
                m.setTranslate(Math.round((w - iw) * 0.5f), Math.round((h - ih) * 0.5f));
                break;
            case CENTER_CROP:
                s = Math.max((float) w / iw, (float) h / ih);
                m.setScale(s, s);
                m.postTranslate(Math.round((w - iw * s) * 0.5f), Math.round((h - ih * s) * 0.5f));
                break;
            case CENTER_INSIDE:
                s = Math.min(1, Math.min((float) w / iw, (float) h / ih));
                m.setScale(s, s);
                m.postTranslate(Math.round((w - iw * s) * 0.5f), Math.round((h - ih * s) * 0.5f));
                break;
            default:
                m.setRectToRect(new RectF(0, 0, iw, ih), new RectF(0, 0, w, h), scale == ScaleType.FIT_START ? Matrix.ScaleToFit.START : scale == ScaleType.FIT_END ? Matrix.ScaleToFit.END : Matrix.ScaleToFit.CENTER);
        }
        return matrix = m;
    }

    protected void onDraw(Canvas c) {
        super.onDraw(c);
        if (image == null) return;
        Matrix m = matrix();
        int n = c.save();
        if (crop) c.clipRect(getScrollX() + getPaddingLeft(), getScrollY() + getPaddingTop(), getScrollX() + getWidth() - getPaddingRight(), getScrollY() + getHeight() - getPaddingBottom());
        else if (scale == ScaleType.CENTER_CROP) c.clipRect(getScrollX(), getScrollY(), getScrollX() + getWidth(), getScrollY() + getHeight());
        c.translate(getPaddingLeft(), getPaddingTop());
        if (m != null) c.concat(m);
        image.draw(c);
        c.restoreToCount(n);
    }

    // --- as a view ---

    protected boolean verifyDrawable(Drawable d) {
        return d != null && d == image || super.verifyDrawable(d);
    }

    public void invalidateDrawable(Drawable d) {
        // A picture that changes may also change its size.
        if (d == image && d != null) matrix = null;
        super.invalidateDrawable(d);
    }

    protected void drawableStateChanged() {
        super.drawableStateChanged();
        if (image != null && image.isStateful()) image.setState(getDrawableState());
    }

    public void setVisibility(int v) {
        super.setVisibility(v);
        if (image != null) image.setVisible(v == VISIBLE, false);
    }

    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        if (image != null) image.setVisible(getVisibility() == VISIBLE, false);
    }

    protected void onDetachedFromWindow() {
        super.onDetachedFromWindow();
        if (image != null) image.setVisible(false, false);
    }

    public CharSequence getAccessibilityClassName() {
        return "android.widget.ImageView";
    }
}
