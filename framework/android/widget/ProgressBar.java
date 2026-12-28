package android.widget;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.PorterDuff;
import android.graphics.drawable.Animatable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.LayerDrawable;
import android.os.Parcelable;
import android.os.SystemClock;
import android.util.AttributeSet;
import android.view.View;
import android.view.animation.Interpolator;
import opti.Attrs;
import opti.Drawables;
import opti.Theme;

/** A bar if there is a progress to show, a turning ring if not. */
public class ProgressBar extends View {
    private int max = 100, progress, secondary, minW, maxW = Integer.MAX_VALUE, minH, maxH = Integer.MAX_VALUE;
    /** A ring never becomes a bar. */
    private boolean bar, endless;
    private Drawable track, turning;
    private ColorStateList tint, backTint, secondTint, endlessTint;
    private Interpolator interpolator;
    private final Paint paint = new Paint();

    public ProgressBar(Context c) {
        this(c, null);
    }

    public ProgressBar(Context c, AttributeSet a) {
        this(c, a, android.R.attr.progressBarStyle);
    }

    public ProgressBar(Context c, AttributeSet a, int attr) {
        this(c, a, attr, 0);
    }

    public ProgressBar(Context c, AttributeSet set, int attr, int style) {
        super(c, set, attr, style);
        // Styles for bars are told by their name: the drawables of all others are rings.
        bar = attr == android.R.attr.progressBarStyleHorizontal || this instanceof AbsSeekBar;
        Attrs a = opti$attrs;
        int size = 48;
        if (a != null) {
            bar |= a.has("progressDrawable") || a.has("indeterminateOnly") && !a.bool("indeterminateOnly", true);
            max = a.num("max", 100);
            progress = Math.max(0, Math.min(max, a.num("progress", 0)));
            secondary = a.num("secondaryProgress", 0);
            minW = a.px("minWidth", 0);
            maxW = a.px("maxWidth", maxW);
            minH = a.px("minHeight", 0);
            maxH = a.px("maxHeight", maxH);
            track = Drawables.get(a, "progressDrawable");
            turning = Drawables.get(a, "indeterminateDrawable");
            endless = a.bool("indeterminate", false);
            tint = a.colors("progressTint");
            backTint = a.colors("progressBackgroundTint");
            secondTint = a.colors("secondaryProgressTint");
            endlessTint = a.colors("indeterminateTint");
            // There is no other way to know that a ring from an old layout wants to be a bar.
            bar |= a.has("max") && !a.has("indeterminate") && a.ref("style") == 0 && !a.has("indeterminateDrawable");
        }
        if (track != null) setProgressDrawable(track);
        if (turning != null) setIndeterminateDrawable(turning);
        if (attr == android.R.attr.progressBarStyleSmall || attr == android.R.attr.progressBarStyleSmallInverse || attr == android.R.attr.progressBarStyleSmallTitle) size = 16;
        else if (attr == android.R.attr.progressBarStyleLarge || attr == android.R.attr.progressBarStyleLargeInverse) size = 76;
        if (!bar && minW == 0) minW = minH = Theme.px(size);
        if (!bar) endless = true;
    }

    public int getMax() {
        return max;
    }

    public void setMax(int m) {
        m = Math.max(0, m);
        if (m == max) return;
        max = m;
        if (progress > m) setProgress(m);
        level();
        invalidate();
    }

    public int getProgress() {
        return endless ? 0 : progress;
    }

    public void setProgress(int p) {
        opti$progress(p, false);
    }

    /** With whether a finger did it. */
    boolean opti$progress(int p, boolean finger) {
        p = Math.max(0, Math.min(max, p));
        if (endless || p == progress) return false;
        progress = p;
        level();
        invalidate();
        onProgress(finger);
        return true;
    }

    void onProgress(boolean finger) {}

    public final void incrementProgressBy(int d) {
        setProgress(progress + d);
    }

    public int getSecondaryProgress() {
        return endless ? 0 : secondary;
    }

    public void setSecondaryProgress(int p) {
        if (endless) return;
        secondary = Math.max(0, Math.min(max, p));
        level();
        invalidate();
    }

    public final void incrementSecondaryProgressBy(int d) {
        setSecondaryProgress(secondary + d);
    }

    public boolean isIndeterminate() {
        return endless;
    }

    public void setIndeterminate(boolean on) {
        if (!bar) on = true;
        if (on == endless) return;
        endless = on;
        turn(on);
        invalidate();
    }

    private Drawable layer(int id) {
        return track instanceof LayerDrawable ? ((LayerDrawable) track).findDrawableByLayerId(id) : id == android.R.id.progress ? track : null;
    }

    private void level() {
        if (track == null) return;
        Drawable a = layer(android.R.id.progress), b = layer(android.R.id.secondaryProgress);
        if (a != null) a.setLevel(max == 0 ? 0 : (int) (10000L * progress / max));
        if (b != null) b.setLevel(max == 0 ? 0 : (int) (10000L * secondary / max));
    }

    private void tints() {
        Drawable a = layer(android.R.id.progress), b = layer(android.R.id.background), c = layer(android.R.id.secondaryProgress);
        if (a != null && tint != null) a.setTintList(tint);
        if (b != null && backTint != null) b.setTintList(backTint);
        if (c != null && secondTint != null) c.setTintList(secondTint);
        if (turning != null && endlessTint != null) turning.setTintList(endlessTint);
    }

    public Drawable getProgressDrawable() {
        return track;
    }

    public void setProgressDrawable(Drawable d) {
        if (track != null && track != d) track.setCallback(null);
        track = d;
        if (d != null) {
            d.setCallback(this);
            if (d.isStateful()) d.setState(getDrawableState());
            tints();
            level();
        }
        requestLayout();
        invalidate();
    }

    public void setProgressDrawableTiled(Drawable d) {
        setProgressDrawable(d);
    }

    public Drawable getIndeterminateDrawable() {
        return turning;
    }

    public void setIndeterminateDrawable(Drawable d) {
        if (turning != null && turning != d) {
            turning.setCallback(null);
            if (turning instanceof Animatable) ((Animatable) turning).stop();
        }
        turning = d;
        if (d != null) {
            d.setCallback(this);
            tints();
            turn(endless);
        }
        requestLayout();
        invalidate();
    }

    public void setIndeterminateDrawableTiled(Drawable d) {
        setIndeterminateDrawable(d);
    }

    private void turn(boolean on) {
        if (!(turning instanceof Animatable)) return;
        if (on && isAttachedToWindow() && isShown()) ((Animatable) turning).start();
        else ((Animatable) turning).stop();
    }

    public void setProgressTintList(ColorStateList c) {
        tint = c;
        tints();
        invalidate();
    }

    public ColorStateList getProgressTintList() {
        return tint;
    }

    public void setProgressBackgroundTintList(ColorStateList c) {
        backTint = c;
        tints();
        invalidate();
    }

    public ColorStateList getProgressBackgroundTintList() {
        return backTint;
    }

    public void setSecondaryProgressTintList(ColorStateList c) {
        secondTint = c;
        tints();
        invalidate();
    }

    public ColorStateList getSecondaryProgressTintList() {
        return secondTint;
    }

    public void setIndeterminateTintList(ColorStateList c) {
        endlessTint = c;
        tints();
        invalidate();
    }

    public ColorStateList getIndeterminateTintList() {
        return endlessTint;
    }

    public void setProgressTintMode(PorterDuff.Mode m) {
        if (layer(android.R.id.progress) != null) layer(android.R.id.progress).setTintMode(m);
    }

    public PorterDuff.Mode getProgressTintMode() {
        return null;
    }

    public void setProgressBackgroundTintMode(PorterDuff.Mode m) {
        if (layer(android.R.id.background) != null) layer(android.R.id.background).setTintMode(m);
    }

    public PorterDuff.Mode getProgressBackgroundTintMode() {
        return null;
    }

    public void setSecondaryProgressTintMode(PorterDuff.Mode m) {
        if (layer(android.R.id.secondaryProgress) != null) layer(android.R.id.secondaryProgress).setTintMode(m);
    }

    public PorterDuff.Mode getSecondaryProgressTintMode() {
        return null;
    }

    public void setIndeterminateTintMode(PorterDuff.Mode m) {
        if (turning != null) turning.setTintMode(m);
    }

    public PorterDuff.Mode getIndeterminateTintMode() {
        return null;
    }

    public void setInterpolator(Context c, int id) {
        setInterpolator(android.view.animation.AnimationUtils.loadInterpolator(c, id));
    }

    public void setInterpolator(Interpolator i) {
        interpolator = i;
    }

    public Interpolator getInterpolator() {
        return interpolator;
    }

    protected boolean verifyDrawable(Drawable d) {
        return d != null && (d == track || d == turning) || super.verifyDrawable(d);
    }

    protected void drawableStateChanged() {
        super.drawableStateChanged();
        if (track != null && track.isStateful()) track.setState(getDrawableState());
        if (turning != null && turning.isStateful()) turning.setState(getDrawableState());
    }

    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        turn(endless);
    }

    protected void onDetachedFromWindow() {
        super.onDetachedFromWindow();
        turn(false);
    }

    protected void onVisibilityChanged(View v, int now) {
        super.onVisibilityChanged(v, now);
        turn(endless && now == VISIBLE);
    }

    protected void onMeasure(int w, int h) {
        Drawable d = endless ? turning : track;
        int iw = d == null ? Theme.px(bar ? 160 : 48) : Math.max(0, d.getIntrinsicWidth()), ih = d == null ? Theme.px(bar ? 16 : 48) : Math.max(0, d.getIntrinsicHeight());
        if (!bar && d == null) iw = ih = minW;
        if (bar && d != null && ih == 0) ih = Theme.px(16);
        iw = Math.max(minW, Math.min(maxW, iw)) + getPaddingLeft() + getPaddingRight();
        ih = Math.max(minH, Math.min(maxH, ih)) + getPaddingTop() + getPaddingBottom();
        setMeasuredDimension(resolveSize(Math.max(iw, getSuggestedMinimumWidth()), w), resolveSize(Math.max(ih, getSuggestedMinimumHeight()), h));
    }

    private static int colour(ColorStateList c, int other) {
        return c == null ? other : c.getDefaultColor();
    }

    protected void onDraw(Canvas c) {
        super.onDraw(c);
        int l = getPaddingLeft(), t = getPaddingTop(), w = getWidth() - l - getPaddingRight(), h = getHeight() - t - getPaddingBottom();
        Theme theme = Theme.of(getContext());
        Drawable own = endless ? turning : track;
        if (own != null) {
            int n = c.save();
            c.translate(l, t);
            int high = maxH != Integer.MAX_VALUE && bar ? Math.min(h, maxH) : h;
            own.setBounds(0, (h - high) / 2, w, (h - high) / 2 + high);
            own.draw(c);
            c.restoreToCount(n);
            return;
        }
        float d = Theme.dp(1), y = t + h / 2f;
        if (endless && !bar) {
            float x = l + w / 2f, thick = Math.min(4 * d, Math.min(w, h) / 9f), r = Math.min(w, h) / 2f - thick;
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(thick);
            paint.setColor(colour(endlessTint, theme.accent));
            c.drawArc(x - r, y - r, x + r, y + r, SystemClock.uptimeMillis() % 1000 * 0.36f, 270, false, paint);
            postInvalidateDelayed(32);
            return;
        }
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(colour(backTint, theme.line));
        c.drawRoundRect(l, y - 2 * d, l + w, y + 2 * d, 2 * d, 2 * d, paint);
        if (endless) {
            float at = SystemClock.uptimeMillis() % 1500 / 1500f * 1.4f - 0.4f;
            paint.setColor(colour(endlessTint, theme.accent));
            c.drawRoundRect(l + Math.max(0, at) * w, y - 2 * d, l + Math.min(1, at + 0.4f) * w, y + 2 * d, 2 * d, 2 * d, paint);
            postInvalidateDelayed(32);
            return;
        }
        int accent = isEnabled() ? colour(tint, theme.accent) : theme.faint;
        if (max > 0 && secondary > 0) {
            paint.setColor(colour(secondTint, accent & 0xffffff | 0x60000000));
            c.drawRoundRect(l, y - 2 * d, l + (float) w * secondary / max, y + 2 * d, 2 * d, 2 * d, paint);
        }
        paint.setColor(accent);
        if (max > 0 && progress > 0) c.drawRoundRect(l, y - 2 * d, l + (float) w * progress / max, y + 2 * d, 2 * d, 2 * d, paint);
    }

    static final class Kept extends BaseSavedState {
        int progress, secondary;

        Kept(Parcelable above) {
            super(above);
        }
    }

    public Parcelable onSaveInstanceState() {
        Kept k = new Kept(super.onSaveInstanceState());
        k.progress = progress;
        k.secondary = secondary;
        return k;
    }

    public void onRestoreInstanceState(Parcelable p) {
        if (!(p instanceof Kept)) {
            super.onRestoreInstanceState(p);
            return;
        }
        Kept k = (Kept) p;
        super.onRestoreInstanceState(k.getSuperState());
        setProgress(k.progress);
        setSecondaryProgress(k.secondary);
    }

    public CharSequence getAccessibilityClassName() {
        return "android.widget.ProgressBar";
    }
}
