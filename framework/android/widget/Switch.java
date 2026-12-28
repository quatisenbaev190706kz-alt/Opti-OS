package android.widget;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.PorterDuff;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.util.AttributeSet;
import opti.Drawables;
import opti.Theme;

public class Switch extends CompoundButton {
    private CharSequence on = "ON", off = "OFF";
    private Drawable thumb, track;
    private ColorStateList thumbTint, trackTint;
    private boolean texts, split;
    private int pad, least, thumbPad;

    public Switch(Context c) {
        this(c, null);
    }

    public Switch(Context c, AttributeSet a) {
        this(c, a, android.R.attr.switchStyle);
    }

    public Switch(Context c, AttributeSet a, int attr) {
        this(c, a, attr, 0);
    }

    public Switch(Context c, AttributeSet a, int attr, int style) {
        super(c, a, attr, style);
        if (opti$says("textOn")) on = opti$attrs.str("textOn");
        if (opti$says("textOff")) off = opti$attrs.str("textOff");
        if (opti$attrs == null) return;
        texts = opti$attrs.bool("showText", false);
        setThumbDrawable(Drawables.get(opti$attrs, "thumb"));
        setTrackDrawable(Drawables.get(opti$attrs, "track"));
        thumbTint = opti$attrs.colors("thumbTint");
        trackTint = opti$attrs.colors("trackTint");
        pad = opti$attrs.px("switchPadding", 0);
        least = opti$attrs.px("switchMinWidth", 0);
    }

    private int wide() {
        return Math.max(least, track != null && track.getIntrinsicWidth() > 0 ? track.getIntrinsicWidth() : Theme.px(44));
    }

    public int getCompoundPaddingRight() {
        return super.getCompoundPaddingRight() + wide() + pad + Theme.px(12);
    }

    int opti$least() {
        return Theme.px(28) + getPaddingTop() + getPaddingBottom();
    }

    protected void onDraw(Canvas c) {
        super.onDraw(c);
        Theme t = Theme.of(getContext());
        float d = Theme.dp(1), r = getWidth() - getPaddingRight() - 2 * d, l = r - wide(), y = getHeight() / 2f;
        Paint p = new Paint();
        if (track != null) {
            int h = Math.max(track.getIntrinsicHeight(), Theme.px(14));
            track.setBounds((int) l, (int) (y - h / 2f), (int) r, (int) (y + h / 2f));
            track.draw(c);
        } else {
            int a = isEnabled() ? 0xff : 0x60;
            int back = trackTint != null ? trackTint.getColorForState(getDrawableState(), t.line) : isChecked() ? t.accent : t.line;
            p.setColor(back & 0xffffff | (back >>> 24) * a / 255 << 24);
            c.drawRoundRect(l, y - 13 * d, r, y + 13 * d, 13 * d, 13 * d, p);
        }
        if (texts) {
            p.setTextSize(11 * d);
            p.setColor(isChecked() ? t.onAccent : t.faint);
            String s = String.valueOf(isChecked() ? on : off);
            c.drawText(s, isChecked() ? l + 6 * d : r - 6 * d - p.measureText(s), y + 4 * d, p);
        }
        if (thumb != null) {
            int w = thumb.getIntrinsicWidth(), h = thumb.getIntrinsicHeight();
            int x = (int) (isChecked() ? r - w : l);
            thumb.setBounds(x, (int) (y - h / 2f), x + w, (int) (y + h / 2f));
            thumb.draw(c);
        } else {
            p.setColor(thumbTint != null ? thumbTint.getColorForState(getDrawableState(), t.onAccent) : t.onAccent);
            c.drawCircle(isChecked() ? r - 13 * d : l + 13 * d, y, 10 * d, p);
        }
    }

    private Drawable own(Drawable d) {
        if (d != null) {
            d.setCallback(this);
            if (d.isStateful()) d.setState(getDrawableState());
        }
        requestLayout();
        invalidate();
        return d;
    }

    public void setThumbDrawable(Drawable d) {
        thumb = own(d);
    }

    public void setThumbResource(int id) {
        setThumbDrawable(getContext().getDrawable(id));
    }

    public Drawable getThumbDrawable() {
        return thumb;
    }

    public void setTrackDrawable(Drawable d) {
        track = own(d);
    }

    public void setTrackResource(int id) {
        setTrackDrawable(getContext().getDrawable(id));
    }

    public Drawable getTrackDrawable() {
        return track;
    }

    protected void drawableStateChanged() {
        super.drawableStateChanged();
        if (thumb != null && thumb.isStateful()) thumb.setState(getDrawableState());
        if (track != null && track.isStateful()) track.setState(getDrawableState());
    }

    protected boolean verifyDrawable(Drawable d) {
        return d != null && (d == thumb || d == track) || super.verifyDrawable(d);
    }

    public void setThumbTintList(ColorStateList c) {
        thumbTint = c;
        if (thumb != null) thumb.setTintList(c);
        invalidate();
    }

    public ColorStateList getThumbTintList() {
        return thumbTint;
    }

    public void setTrackTintList(ColorStateList c) {
        trackTint = c;
        if (track != null) track.setTintList(c);
        invalidate();
    }

    public ColorStateList getTrackTintList() {
        return trackTint;
    }

    public void setThumbTintMode(PorterDuff.Mode m) {}
    public void setTrackTintMode(PorterDuff.Mode m) {}
    public void setSwitchTextAppearance(Context c, int id) {}
    public void setSwitchTypeface(Typeface t) {}
    public void setSwitchTypeface(Typeface t, int style) {}

    public CharSequence getTextOn() {
        return on;
    }

    public void setTextOn(CharSequence s) {
        on = s;
        invalidate();
    }

    public CharSequence getTextOff() {
        return off;
    }

    public void setTextOff(CharSequence s) {
        off = s;
        invalidate();
    }

    public void setShowText(boolean v) {
        texts = v;
        invalidate();
    }

    public boolean getShowText() {
        return texts;
    }

    public void setSplitTrack(boolean v) {
        split = v;
    }

    public boolean getSplitTrack() {
        return split;
    }

    public void setSwitchPadding(int px) {
        pad = px;
        requestLayout();
    }

    public int getSwitchPadding() {
        return pad;
    }

    public void setSwitchMinWidth(int px) {
        least = px;
        requestLayout();
    }

    public int getSwitchMinWidth() {
        return least;
    }

    public void setThumbTextPadding(int px) {
        thumbPad = px;
    }

    public int getThumbTextPadding() {
        return thumbPad;
    }

    public CharSequence getAccessibilityClassName() {
        return "android.widget.Switch";
    }
}
