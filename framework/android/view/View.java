package android.view;

import android.content.Context;
import android.content.res.Resources;
import android.graphics.Canvas;
import android.graphics.Rect;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.os.Handler;
import android.os.Looper;
import android.os.IBinder;
import android.util.AttributeSet;
import opti.Attrs;
import opti.Drawables;
import opti.Host;

public class View implements Drawable.Callback, KeyEvent.Callback {
    public static final int NO_ID = -1;
    public static final int VISIBLE = 0, INVISIBLE = 4, GONE = 8;
    public static final int SYSTEM_UI_FLAG_FULLSCREEN = 4, SYSTEM_UI_FLAG_HIDE_NAVIGATION = 2, SYSTEM_UI_FLAG_IMMERSIVE_STICKY = 0x1000;
    public static final int LAYER_TYPE_NONE = 0, LAYER_TYPE_SOFTWARE = 1, LAYER_TYPE_HARDWARE = 2;
    public static final int TEXT_ALIGNMENT_CENTER = 4;

    public interface OnClickListener {
        void onClick(View v);
    }

    public interface OnLongClickListener {
        boolean onLongClick(View v);
    }

    public interface OnTouchListener {
        boolean onTouch(View v, MotionEvent e);
    }

    public interface OnKeyListener {
        boolean onKey(View v, int code, KeyEvent e);
    }

    public interface OnFocusChangeListener {
        void onFocusChange(View v, boolean on);
    }

    public static class MeasureSpec {
        public static final int UNSPECIFIED = 0, EXACTLY = 1 << 30, AT_MOST = 2 << 30;

        public static int makeMeasureSpec(int size, int mode) {
            return size & 0x3fffffff | mode;
        }

        public static int getMode(int spec) {
            return spec & 0xc0000000;
        }

        public static int getSize(int spec) {
            return spec & 0x3fffffff;
        }
    }

    private static final Handler HANDLER = new Handler(Looper.getMainLooper());

    private final Context context;
    ViewGroup parent;
    private ViewGroup.LayoutParams params;
    private int id = NO_ID;
    private Object tag;
    private android.util.SparseArray<Object> tags;
    int left, top, right, bottom;
    private int measuredWidth, measuredHeight, minWidth, minHeight;
    private int padLeft, padTop, padRight, padBottom;
    int scrollX, scrollY;
    private float alpha = 1, translationX, translationY, scaleX = 1, scaleY = 1, rotation, pivotX = Float.NaN, pivotY = Float.NaN;
    int visibility = VISIBLE;
    private boolean enabled = true, clickable, longClickable, focusable, pressed, selected, longClicked;
    private Drawable background;
    private OnClickListener onClick;
    private OnLongClickListener onLongClick;
    private OnTouchListener onTouch;
    private OnKeyListener onKey;
    private OnFocusChangeListener onFocus;
    private ViewPropertyAnimator animator;
    private ViewTreeObserver observer;

    private final Runnable longPress = new Runnable() {
        public void run() {
            if (pressed && performLongClick()) {
                longClicked = true;
                setPressed(false);
            }
        }
    };

    public View(Context c) {
        this(c, null);
    }

    public View(Context c, AttributeSet a) {
        this(c, a, 0);
    }

    public View(Context c, AttributeSet set, int style) {
        context = c;
        if (!(set instanceof Attrs)) return;
        final Attrs a = (Attrs) set;
        if (a.ref("id") != 0) id = a.ref("id");
        int p = a.px("padding", 0), ph = a.px("paddingHorizontal", p), pv = a.px("paddingVertical", p);
        if (a.has("background")) setBackground(Drawables.get(a, "background"));
        if (a.has("padding") || a.has("paddingHorizontal") || a.has("paddingVertical")) setPadding(ph, pv, ph, pv);
        setPadding(a.px("paddingLeft", a.px("paddingStart", padLeft)), a.px("paddingTop", padTop), a.px("paddingRight", a.px("paddingEnd", padRight)), a.px("paddingBottom", padBottom));
        minWidth = a.px("minWidth", 0);
        minHeight = a.px("minHeight", 0);
        int v = a.num("visibility", 0);
        visibility = v == 1 ? INVISIBLE : v == 2 ? GONE : VISIBLE;
        enabled = a.bool("enabled", true);
        clickable = a.bool("clickable", false);
        focusable = a.bool("focusable", false);
        alpha = a.real("alpha", 1);
        rotation = a.real("rotation", 0);
        scaleX = a.real("scaleX", 1);
        scaleY = a.real("scaleY", 1);
        translationX = a.real("translationX", 0);
        translationY = a.real("translationY", 0);
        tag = a.str("tag");
        final String click = a.str("onClick");
        if (click != null) {
            setOnClickListener(new OnClickListener() {
                public void onClick(View v) {
                    opti.Native.click(context, click, v);
                }
            });
        }
    }

    // --- identity ---

    public final Context getContext() {
        return context;
    }

    public Resources getResources() {
        return context.getResources();
    }

    public int getId() {
        return id;
    }

    public void setId(int i) {
        id = i;
    }

    public Object getTag() {
        return tag;
    }

    public void setTag(Object t) {
        tag = t;
    }

    public Object getTag(int key) {
        return tags == null ? null : tags.get(key);
    }

    public void setTag(int key, Object t) {
        if (tags == null) tags = new android.util.SparseArray<Object>();
        tags.put(key, t);
    }

    public final ViewParent getParent() {
        return parent;
    }

    public View getRootView() {
        View v = this;
        while (v.parent != null) v = v.parent;
        return v;
    }

    public final View findViewById(int i) {
        return i == NO_ID ? null : find(i);
    }

    View find(int i) {
        return i == id ? this : null;
    }

    public final View findViewWithTag(Object t) {
        return t == null ? null : findTag(t);
    }

    View findTag(Object t) {
        return t.equals(tag) ? this : null;
    }

    public static View inflate(Context c, int layout, ViewGroup root) {
        return LayoutInflater.from(c).inflate(layout, root);
    }

    public IBinder getWindowToken() {
        return null;
    }

    public boolean isAttachedToWindow() {
        return Host.shows(getRootView());
    }

    protected void onAttachedToWindow() {}
    protected void onDetachedFromWindow() {}
    protected void onFinishInflate() {}

    /** For opti.Host and LayoutInflater, which live in other packages or call it for others. */
    public void opti$attached(boolean on) {
        if (on) onAttachedToWindow();
        else onDetachedFromWindow();
    }

    final void inflated() {
        onFinishInflate();
    }

    public ViewTreeObserver getViewTreeObserver() {
        View r = getRootView();
        if (r.observer == null) r.observer = new ViewTreeObserver();
        return r.observer;
    }

    // --- appearance ---

    public Drawable getBackground() {
        return background;
    }

    public void setBackground(Drawable d) {
        if (background != null) background.setCallback(null);
        background = d;
        if (d != null) {
            d.setCallback(this);
            d.setState(state());
            Rect r = new Rect();
            if (d.getPadding(r)) setPadding(r.left, r.top, r.right, r.bottom);
        }
        requestLayout();
    }

    public void setBackgroundDrawable(Drawable d) {
        setBackground(d);
    }

    public void setBackgroundColor(int c) {
        if (background instanceof ColorDrawable) ((ColorDrawable) background).setColor(c);
        else setBackground(new ColorDrawable(c));
        invalidate();
    }

    public void setBackgroundResource(int r) {
        setBackground(r == 0 ? null : getResources().getDrawable(r));
    }

    public float getAlpha() {
        return alpha;
    }

    public void setAlpha(float a) {
        alpha = a;
        invalidate();
    }

    public float getTranslationX() {
        return translationX;
    }

    public void setTranslationX(float v) {
        translationX = v;
        invalidate();
    }

    public float getTranslationY() {
        return translationY;
    }

    public void setTranslationY(float v) {
        translationY = v;
        invalidate();
    }

    public float getX() {
        return left + translationX;
    }

    public void setX(float v) {
        setTranslationX(v - left);
    }

    public float getY() {
        return top + translationY;
    }

    public void setY(float v) {
        setTranslationY(v - top);
    }

    public float getScaleX() {
        return scaleX;
    }

    public void setScaleX(float v) {
        scaleX = v;
        invalidate();
    }

    public float getScaleY() {
        return scaleY;
    }

    public void setScaleY(float v) {
        scaleY = v;
        invalidate();
    }

    public float getRotation() {
        return rotation;
    }

    public void setRotation(float v) {
        rotation = v;
        invalidate();
    }

    public void setPivotX(float v) {
        pivotX = v;
        invalidate();
    }

    public void setPivotY(float v) {
        pivotY = v;
        invalidate();
    }

    public ViewPropertyAnimator animate() {
        if (animator == null) animator = new ViewPropertyAnimator(this);
        return animator;
    }

    // Shadows are not drawn.
    public void setElevation(float v) {}
    public void setTranslationZ(float v) {}

    public float getElevation() {
        return 0;
    }

    public int getVisibility() {
        return visibility;
    }

    public void setVisibility(int v) {
        if (v == visibility) return;
        visibility = v;
        requestLayout();
    }

    public boolean isShown() {
        for (View v = this; v != null; v = v.parent) if (v.visibility != VISIBLE) return false;
        return isAttachedToWindow();
    }

    public void setKeepScreenOn(boolean on) {}
    public void setLayerType(int t, android.graphics.Paint p) {}
    public void setSystemUiVisibility(int v) {}
    public void setContentDescription(CharSequence s) {}
    public void setFitsSystemWindows(boolean on) {}
    public void setWillNotDraw(boolean on) {}
    public void setHapticFeedbackEnabled(boolean on) {}
    public void setSoundEffectsEnabled(boolean on) {}

    public boolean performHapticFeedback(int kind) {
        return false;
    }

    public boolean isInEditMode() {
        return false;
    }

    // --- state ---

    int[] state() {
        int[] s = new int[5];
        int n = 0;
        if (enabled) s[n++] = Drawables.ENABLED;
        if (pressed) s[n++] = Drawables.PRESSED;
        if (selected) s[n++] = Drawables.SELECTED;
        if (isFocused()) s[n++] = Drawables.FOCUSED;
        if (this instanceof android.widget.Checkable && ((android.widget.Checkable) this).isChecked()) s[n++] = Drawables.CHECKED;
        return java.util.Arrays.copyOf(s, n);
    }

    public final int[] getDrawableState() {
        return state();
    }

    public void refreshDrawableState() {
        drawableStateChanged();
    }

    protected void drawableStateChanged() {
        if (background != null && background.isStateful()) background.setState(state());
        invalidate();
    }

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean on) {
        if (enabled == on) return;
        enabled = on;
        refreshDrawableState();
    }

    public boolean isPressed() {
        return pressed;
    }

    public void setPressed(boolean on) {
        if (pressed == on) return;
        pressed = on;
        refreshDrawableState();
    }

    public boolean isSelected() {
        return selected;
    }

    public void setSelected(boolean on) {
        if (selected == on) return;
        selected = on;
        refreshDrawableState();
    }

    public boolean isClickable() {
        return clickable;
    }

    public void setClickable(boolean on) {
        clickable = on;
    }

    public void setLongClickable(boolean on) {
        longClickable = on;
    }

    // --- focus ---

    public final boolean isFocusable() {
        return focusable;
    }

    public void setFocusable(boolean on) {
        focusable = on;
    }

    public void setFocusableInTouchMode(boolean on) {
        if (on) focusable = true;
    }

    public boolean isFocused() {
        return Host.focus() == this;
    }

    public boolean hasFocus() {
        return isFocused();
    }

    /** This view, or for a group anything inside it, has the focus. */
    boolean findFocused() {
        for (View v = Host.focus(); v != null; v = v.parent) if (v == this) return true;
        return false;
    }

    public final boolean requestFocus() {
        if (!focusable || !enabled || visibility != VISIBLE) return false;
        Host.setFocus(this);
        return true;
    }

    public void clearFocus() {
        if (isFocused()) Host.setFocus(null);
    }

    public void opti$focusChanged(boolean on) {
        refreshDrawableState();
        if (onFocus != null) onFocus.onFocusChange(this, on);
    }

    public void setOnFocusChangeListener(OnFocusChangeListener l) {
        onFocus = l;
    }

    /** Whether typing into this view makes sense. */
    public boolean onCheckIsTextEditor() {
        return false;
    }

    /** Text from the keyboard; true if it was taken. */
    public boolean opti$typed(String s) {
        return false;
    }

    public void setOnKeyListener(OnKeyListener l) {
        onKey = l;
    }

    public boolean dispatchKeyEvent(KeyEvent e) {
        int code = e.getKeyCode();
        if (onKey != null && onKey.onKey(this, code, e)) return true;
        return e.getAction() == KeyEvent.ACTION_DOWN ? onKeyDown(code, e) : onKeyUp(code, e);
    }

    public boolean onKeyDown(int code, KeyEvent e) {
        return false;
    }

    public boolean onKeyUp(int code, KeyEvent e) {
        return false;
    }

    // --- layout ---

    public ViewGroup.LayoutParams getLayoutParams() {
        return params;
    }

    public void setLayoutParams(ViewGroup.LayoutParams p) {
        if (p == null) throw new NullPointerException("Layout parameters cannot be null");
        params = p;
        requestLayout();
    }

    public void requestLayout() {
        Host.requestLayout(this);
    }

    public boolean isLayoutRequested() {
        return Host.layoutRequested();
    }

    public final void measure(int w, int h) {
        onMeasure(w, h);
    }

    protected void onMeasure(int w, int h) {
        setMeasuredDimension(getDefaultSize(getSuggestedMinimumWidth(), w), getDefaultSize(getSuggestedMinimumHeight(), h));
    }

    protected final void setMeasuredDimension(int w, int h) {
        measuredWidth = w;
        measuredHeight = h;
    }

    public static int getDefaultSize(int size, int spec) {
        return MeasureSpec.getMode(spec) == MeasureSpec.UNSPECIFIED ? size : MeasureSpec.getSize(spec);
    }

    public static int resolveSize(int size, int spec) {
        int s = MeasureSpec.getSize(spec);
        switch (MeasureSpec.getMode(spec)) {
            case MeasureSpec.EXACTLY: return s;
            case MeasureSpec.AT_MOST: return Math.min(size, s);
        }
        return size;
    }

    public static int resolveSizeAndState(int size, int spec, int state) {
        return resolveSize(size, spec);
    }

    protected int getSuggestedMinimumWidth() {
        return Math.max(minWidth, background == null ? 0 : background.getMinimumWidth());
    }

    protected int getSuggestedMinimumHeight() {
        return Math.max(minHeight, background == null ? 0 : background.getMinimumHeight());
    }

    public int getMinimumWidth() {
        return minWidth;
    }

    public int getMinimumHeight() {
        return minHeight;
    }

    public void setMinimumWidth(int v) {
        minWidth = v;
        requestLayout();
    }

    public void setMinimumHeight(int v) {
        minHeight = v;
        requestLayout();
    }

    public final int getMeasuredWidth() {
        return measuredWidth;
    }

    public final int getMeasuredHeight() {
        return measuredHeight;
    }

    public void layout(int l, int t, int r, int b) {
        int ow = right - left, oh = bottom - top;
        boolean changed = l != left || t != top || r != right || b != bottom;
        left = l;
        top = t;
        right = r;
        bottom = b;
        if (r - l != ow || b - t != oh) onSizeChanged(r - l, b - t, ow, oh);
        onLayout(changed, l, t, r, b);
    }

    protected void onLayout(boolean changed, int l, int t, int r, int b) {}
    protected void onSizeChanged(int w, int h, int oldW, int oldH) {}

    public final int getWidth() {
        return right - left;
    }

    public final int getHeight() {
        return bottom - top;
    }

    public final int getLeft() {
        return left;
    }

    public final int getTop() {
        return top;
    }

    public final int getRight() {
        return right;
    }

    public final int getBottom() {
        return bottom;
    }

    public void offsetTopAndBottom(int d) {
        top += d;
        bottom += d;
        invalidate();
    }

    public void getLocationOnScreen(int[] at) {
        float x = 0, y = 0;
        for (View v = this; v != null; v = v.parent) {
            x += v.left + v.translationX;
            y += v.top + v.translationY;
            if (v.parent != null) {
                x -= v.parent.scrollX;
                y -= v.parent.scrollY;
            }
        }
        at[0] = Math.round(x);
        at[1] = Math.round(y);
    }

    public void getLocationInWindow(int[] at) {
        getLocationOnScreen(at);
    }

    public final boolean getGlobalVisibleRect(Rect r) {
        int[] at = new int[2];
        getLocationOnScreen(at);
        r.set(at[0], at[1], at[0] + getWidth(), at[1] + getHeight());
        return r.intersect(0, 0, Host.width, Host.height);
    }

    public void getHitRect(Rect r) {
        r.set(left, top, right, bottom);
    }

    public void setPadding(int l, int t, int r, int b) {
        padLeft = l;
        padTop = t;
        padRight = r;
        padBottom = b;
        requestLayout();
    }

    public int getPaddingLeft() {
        return padLeft;
    }

    public int getPaddingTop() {
        return padTop;
    }

    public int getPaddingRight() {
        return padRight;
    }

    public int getPaddingBottom() {
        return padBottom;
    }

    public int getPaddingStart() {
        return padLeft;
    }

    public int getPaddingEnd() {
        return padRight;
    }

    // --- scrolling ---

    public final int getScrollX() {
        return scrollX;
    }

    public final int getScrollY() {
        return scrollY;
    }

    public void scrollTo(int x, int y) {
        if (x == scrollX && y == scrollY) return;
        int ox = scrollX, oy = scrollY;
        scrollX = x;
        scrollY = y;
        onScrollChanged(x, y, ox, oy);
        invalidate();
    }

    public void scrollBy(int x, int y) {
        scrollTo(scrollX + x, scrollY + y);
    }

    protected void onScrollChanged(int x, int y, int ox, int oy) {}

    // --- drawing ---

    public void invalidate() {
        Host.invalidate();
    }

    public void invalidate(int l, int t, int r, int b) {
        invalidate();
    }

    public void invalidate(Rect r) {
        invalidate();
    }

    public void postInvalidate() {
        invalidate();
    }

    public void postInvalidateDelayed(long ms) {
        postDelayed(new Runnable() {
            public void run() {
                invalidate();
            }
        }, ms);
    }

    public void postInvalidateOnAnimation() {
        invalidate();
    }

    public void invalidateDrawable(Drawable d) {
        invalidate();
    }

    public void scheduleDrawable(Drawable d, Runnable what, long when) {
        HANDLER.postAtTime(what, when);
    }

    public void unscheduleDrawable(Drawable d, Runnable what) {
        HANDLER.removeCallbacks(what);
    }

    /** Places the view on its parent's canvas and draws it. */
    public final void opti$render(Canvas c) {
        if (visibility != VISIBLE || alpha <= 0) return;
        float x = left + translationX, y = top + translationY;
        int w = right - left, h = bottom - top;
        boolean plain = scaleX == 1 && scaleY == 1 && rotation == 0;
        if (plain && c.quickReject(x, y, x + w, y + h)) return;
        c.save();
        c.translate(x, y);
        if (!plain) {
            float px = pivotX == pivotX ? pivotX : w / 2f, py = pivotY == pivotY ? pivotY : h / 2f;
            c.translate(px, py);
            c.rotate(rotation);
            c.scale(scaleX, scaleY);
            c.translate(-px, -py);
        }
        if (alpha < 1) c.opti$fade(alpha);
        if (parent == null || parent.clipChildren) c.clipRect(0, 0, w, h);
        c.translate(-scrollX, -scrollY);
        draw(c);
        c.restore();
    }

    public void draw(Canvas c) {
        if (background != null) {
            background.setBounds(0, 0, getWidth(), getHeight());
            c.translate(scrollX, scrollY);
            background.draw(c);
            c.translate(-scrollX, -scrollY);
        }
        onDraw(c);
        dispatchDraw(c);
    }

    protected void onDraw(Canvas c) {}
    protected void dispatchDraw(Canvas c) {}

    // --- messages ---

    public Handler getHandler() {
        return HANDLER;
    }

    public boolean post(Runnable r) {
        return HANDLER.post(r);
    }

    public boolean postDelayed(Runnable r, long ms) {
        return HANDLER.postDelayed(r, ms);
    }

    public void postOnAnimation(Runnable r) {
        HANDLER.postDelayed(r, 16);
    }

    public boolean removeCallbacks(Runnable r) {
        HANDLER.removeCallbacks(r);
        return true;
    }

    // --- touch ---

    public void setOnClickListener(OnClickListener l) {
        onClick = l;
        clickable = true;
    }

    public boolean hasOnClickListeners() {
        return onClick != null;
    }

    public void setOnLongClickListener(OnLongClickListener l) {
        onLongClick = l;
        longClickable = true;
    }

    public void setOnTouchListener(OnTouchListener l) {
        onTouch = l;
    }

    public boolean performClick() {
        if (onClick == null) return false;
        onClick.onClick(this);
        return true;
    }

    public boolean callOnClick() {
        return performClick();
    }

    public boolean performLongClick() {
        return onLongClick != null && onLongClick.onLongClick(this);
    }

    public boolean dispatchTouchEvent(MotionEvent e) {
        return enabled && onTouch != null && onTouch.onTouch(this, e) || onTouchEvent(e);
    }

    public boolean onTouchEvent(MotionEvent e) {
        if (!clickable && !longClickable) return false;
        if (!enabled) return true;
        switch (e.getAction()) {
            case MotionEvent.ACTION_DOWN:
                longClicked = false;
                setPressed(true);
                if (longClickable) postDelayed(longPress, ViewConfiguration.getLongPressTimeout());
                break;
            case MotionEvent.ACTION_MOVE: {
                int slop = ViewConfiguration.get(context).getScaledTouchSlop();
                if (e.getX() < -slop || e.getY() < -slop || e.getX() > getWidth() + slop || e.getY() > getHeight() + slop) {
                    removeCallbacks(longPress);
                    setPressed(false);
                }
                break;
            }
            case MotionEvent.ACTION_UP: {
                removeCallbacks(longPress);
                boolean click = pressed && !longClicked;
                if (focusable && !isFocused() && click) requestFocus();
                setPressed(false);
                if (click) performClick();
                break;
            }
            case MotionEvent.ACTION_CANCEL:
                removeCallbacks(longPress);
                setPressed(false);
                break;
        }
        return true;
    }

    public String toString() {
        return getClass().getName() + "{" + left + "," + top + "-" + right + "," + bottom + (id == NO_ID ? "" : " #" + Integer.toHexString(id)) + "}";
    }
}
