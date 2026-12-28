package android.graphics.drawable;

import android.content.res.ColorStateList;
import android.content.res.Resources;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.PixelFormat;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffColorFilter;
import android.graphics.Rect;
import android.util.AttributeSet;
import android.util.StateSet;
import java.io.InputStream;
import opti.Drawables;

public abstract class Drawable {
    public interface Callback {
        void invalidateDrawable(Drawable d);
        void scheduleDrawable(Drawable d, Runnable what, long when);
        void unscheduleDrawable(Drawable d, Runnable what);
    }

    /** What several of the same share; makes another one. */
    public abstract static class ConstantState {
        public abstract Drawable newDrawable();

        public Drawable newDrawable(Resources r) {
            return newDrawable();
        }

        public Drawable newDrawable(Resources r, Resources.Theme t) {
            return newDrawable();
        }

        public int getChangingConfigurations() {
            return 0;
        }

        public boolean canApplyTheme() {
            return false;
        }
    }

    private Rect bounds = new Rect();
    private int[] state = StateSet.WILD_CARD;
    private int level;
    private boolean visible = true;
    private Callback callback;
    private ColorStateList tint;
    private PorterDuff.Mode tintMode = PorterDuff.Mode.SRC_IN;
    private ColorFilter filter;
    /** How to make another one of those that come from a resource. */
    private ConstantState source;

    public abstract void draw(Canvas c);
    public abstract void setAlpha(int a);

    public int getAlpha() {
        return 255;
    }

    public void setColorFilter(ColorFilter f) {
        filter = f;
        invalidateSelf();
    }

    public void setColorFilter(int color, PorterDuff.Mode m) {
        setColorFilter(new PorterDuffColorFilter(color, m));
    }

    public void clearColorFilter() {
        setColorFilter(null);
    }

    public ColorFilter getColorFilter() {
        return filter;
    }

    public void setTint(int color) {
        setTintList(ColorStateList.valueOf(color));
    }

    public void setTintList(ColorStateList t) {
        tint = t;
        invalidateSelf();
    }

    public void setTintMode(PorterDuff.Mode m) {
        tintMode = m == null ? PorterDuff.Mode.SRC_IN : m;
        invalidateSelf();
    }

    /** The filter to draw with: the one that was set, or else the tint. */
    protected final ColorFilter opti$filter() {
        if (filter != null || tint == null) return filter;
        return new PorterDuffColorFilter(tint.getColorForState(state, tint.getDefaultColor()), tintMode);
    }

    protected final boolean opti$tinted() {
        return tint != null && tint.isStateful();
    }

    @Deprecated
    public int getOpacity() {
        return PixelFormat.TRANSLUCENT;
    }

    public static int resolveOpacity(int a, int b) {
        return a == b ? a : PixelFormat.TRANSLUCENT;
    }

    public void setBounds(int l, int t, int r, int b) {
        if (bounds.left == l && bounds.top == t && bounds.right == r && bounds.bottom == b) return;
        bounds.set(l, t, r, b);
        invalidateSelf();
        onBoundsChange(bounds);
    }

    public void setBounds(Rect r) {
        setBounds(r.left, r.top, r.right, r.bottom);
    }

    public final Rect getBounds() {
        return bounds;
    }

    public final Rect copyBounds() {
        return new Rect(bounds);
    }

    public final void copyBounds(Rect r) {
        r.set(bounds);
    }

    public Rect getDirtyBounds() {
        return bounds;
    }

    protected void onBoundsChange(Rect r) {}

    public int getIntrinsicWidth() {
        return -1;
    }

    public int getIntrinsicHeight() {
        return -1;
    }

    public int getMinimumWidth() {
        return Math.max(0, getIntrinsicWidth());
    }

    public int getMinimumHeight() {
        return Math.max(0, getIntrinsicHeight());
    }

    public boolean getPadding(Rect r) {
        r.set(0, 0, 0, 0);
        return false;
    }

    public void getOutline(android.graphics.Outline o) {
        o.setRect(bounds);
    }

    public android.graphics.Region getTransparentRegion() {
        return null;
    }

    public boolean isStateful() {
        return opti$tinted();
    }

    public boolean setState(int[] s) {
        if (java.util.Arrays.equals(state, s)) return false;
        state = s;
        if (opti$tinted()) invalidateSelf();
        return onStateChange(s);
    }

    public int[] getState() {
        return state;
    }

    protected boolean onStateChange(int[] s) {
        return false;
    }

    public void jumpToCurrentState() {}

    public Drawable getCurrent() {
        return this;
    }

    public final boolean setLevel(int l) {
        if (level == l) return false;
        level = l;
        return onLevelChange(l);
    }

    public final int getLevel() {
        return level;
    }

    protected boolean onLevelChange(int l) {
        return false;
    }

    public boolean setVisible(boolean on, boolean restart) {
        boolean changed = visible != on;
        visible = on;
        if (changed) invalidateSelf();
        return changed;
    }

    public final boolean isVisible() {
        return visible;
    }

    public final void setCallback(Callback c) {
        callback = c;
    }

    public Callback getCallback() {
        return callback;
    }

    public void invalidateSelf() {
        if (callback != null) callback.invalidateDrawable(this);
    }

    public void scheduleSelf(Runnable r, long when) {
        if (callback != null) callback.scheduleDrawable(this, r, when);
    }

    public void unscheduleSelf(Runnable r) {
        if (callback != null) callback.unscheduleDrawable(this, r);
    }

    public Drawable mutate() {
        return this;
    }

    public ConstantState getConstantState() {
        return source;
    }

    public final void opti$source(ConstantState s) {
        source = s;
    }

    public int getChangingConfigurations() {
        return 0;
    }

    public void setChangingConfigurations(int c) {}
    public void setDither(boolean on) {}
    public void setFilterBitmap(boolean on) {}

    public boolean isFilterBitmap() {
        return true;
    }

    public void setAutoMirrored(boolean on) {}

    public boolean isAutoMirrored() {
        return false;
    }

    public boolean setLayoutDirection(int d) {
        return false;
    }

    public int getLayoutDirection() {
        return 0;
    }

    public void setHotspot(float x, float y) {}
    public void setHotspotBounds(int l, int t, int r, int b) {}

    public void getHotspotBounds(Rect r) {
        r.set(bounds);
    }

    public void applyTheme(Resources.Theme t) {}

    public boolean canApplyTheme() {
        return false;
    }

    public void inflate(Resources r, org.xmlpull.v1.XmlPullParser p, AttributeSet a) throws org.xmlpull.v1.XmlPullParserException, java.io.IOException {}

    public void inflate(Resources r, org.xmlpull.v1.XmlPullParser p, AttributeSet a, Resources.Theme t) throws org.xmlpull.v1.XmlPullParserException, java.io.IOException {
        inflate(r, p, a);
    }

    public static Drawable createFromStream(InputStream in, String name) {
        Bitmap b = BitmapFactory.decodeStream(in);
        return b == null ? null : new BitmapDrawable(Resources.getSystem(), b);
    }

    public static Drawable createFromResourceStream(Resources r, android.util.TypedValue v, InputStream in, String name) {
        return createFromStream(in, name);
    }

    public static Drawable createFromPath(String path) {
        Bitmap b = path == null ? null : BitmapFactory.decodeFile(path);
        return b == null ? null : new BitmapDrawable(Resources.getSystem(), b);
    }

    public static Drawable createFromXml(Resources r, org.xmlpull.v1.XmlPullParser p) {
        return createFromXml(r, p, null);
    }

    public static Drawable createFromXml(Resources r, org.xmlpull.v1.XmlPullParser p, Resources.Theme t) {
        return Drawables.read(p);
    }

    public static Drawable createFromXmlInner(Resources r, org.xmlpull.v1.XmlPullParser p, AttributeSet a) {
        return Drawables.read(p);
    }

    public static Drawable createFromXmlInner(Resources r, org.xmlpull.v1.XmlPullParser p, AttributeSet a, Resources.Theme t) {
        return Drawables.read(p);
    }
}
