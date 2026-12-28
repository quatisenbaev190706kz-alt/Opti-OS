package android.widget;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.drawable.Drawable;
import android.util.AttributeSet;
import opti.Attrs;
import opti.Drawables;
import opti.Theme;

public class RatingBar extends AbsSeekBar {
    public interface OnRatingBarChangeListener {
        void onRatingChanged(RatingBar b, float rating, boolean fromUser);
    }

    private int stars = 5, size = 36;
    private OnRatingBarChangeListener listener;
    private Drawable on, off;

    public RatingBar(Context c) {
        this(c, null);
    }

    public RatingBar(Context c, AttributeSet a) {
        this(c, a, android.R.attr.ratingBarStyle);
    }

    public RatingBar(Context c, AttributeSet a, int attr) {
        this(c, a, attr, 0);
    }

    public RatingBar(Context c, AttributeSet set, int attr, int style) {
        super(c, set, attr, style);
        if (attr == android.R.attr.ratingBarStyleSmall) size = 16;
        still = attr == android.R.attr.ratingBarStyleSmall || attr == android.R.attr.ratingBarStyleIndicator;
        Attrs a = opti$attrs;
        float step = 0.5f, rating = 0;
        if (a != null) {
            stars = Math.max(1, a.num("numStars", 5));
            still = a.bool("isIndicator", still);
            step = a.real("stepSize", 0.5f);
            rating = a.real("rating", 0);
        }
        setIndeterminate(false);
        setStepSize(step);
        setRating(rating);
        setFocusable(!still);
        on = Drawables.stock("btn_star_big_on", Theme.of(c));
        off = Drawables.stock("btn_star_big_off", Theme.of(c));
    }

    public void setOnRatingBarChangeListener(OnRatingBarChangeListener l) {
        listener = l;
    }

    public OnRatingBarChangeListener getOnRatingBarChangeListener() {
        return listener;
    }

    public void setIsIndicator(boolean only) {
        still = only;
        setFocusable(!only);
    }

    public boolean isIndicator() {
        return still;
    }

    public void setNumStars(int n) {
        if (n <= 0) return;
        float r = getRating(), s = getStepSize();
        stars = n;
        setMax(Math.round(n / s));
        setRating(r);
        requestLayout();
    }

    public int getNumStars() {
        return stars;
    }

    public void setRating(float r) {
        setProgress(Math.round(r * getMax() / stars));
    }

    public float getRating() {
        return getMax() == 0 ? 0 : (float) getProgress() * stars / getMax();
    }

    public void setStepSize(float s) {
        if (s <= 0) return;
        float r = getRating();
        setMax(Math.round(stars / s));
        setRating(r);
    }

    public float getStepSize() {
        return getMax() == 0 ? 1 : (float) stars / getMax();
    }

    /** A finger on a star counts up to the end of the step it is on. */
    int opti$at(float part) {
        return part <= 0 ? 0 : (int) Math.ceil(Math.min(1, part) * getMax());
    }

    void onProgress(boolean finger) {
        if (listener != null) listener.onRatingChanged(this, getRating(), finger);
    }

    protected void onMeasure(int w, int h) {
        if (getProgressDrawable() != null) {
            super.onMeasure(w, h);
            return;
        }
        int d = Theme.px(size);
        setMeasuredDimension(resolveSize(d * stars + getPaddingLeft() + getPaddingRight(), w), resolveSize(d + getPaddingTop() + getPaddingBottom(), h));
    }

    protected void onDraw(Canvas c) {
        if (getProgressDrawable() != null) {
            super.onDraw(c);
            return;
        }
        int d = Theme.px(size), y = (getHeight() - d) / 2;
        for (int i = 0; i < stars; i++) {
            int x = getPaddingLeft() + i * d;
            off.setBounds(x, y, x + d, y + d);
            off.draw(c);
            float part = Math.min(1, getRating() - i);
            if (part <= 0) continue;
            int n = c.save();
            c.clipRect(x, y, x + d * part, y + d);
            on.setBounds(x, y, x + d, y + d);
            on.draw(c);
            c.restoreToCount(n);
        }
    }

    public CharSequence getAccessibilityClassName() {
        return "android.widget.RatingBar";
    }
}
