package android.view;

import android.content.Context;
import android.content.res.ColorStateList;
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

public class View implements Drawable.Callback, KeyEvent.Callback, android.view.accessibility.AccessibilityEventSource {
    public static final int NO_ID = -1;
    public static final int VISIBLE = 0, INVISIBLE = 4, GONE = 8;
    public static final int SYSTEM_UI_FLAG_VISIBLE = 0, SYSTEM_UI_FLAG_LOW_PROFILE = 1, SYSTEM_UI_FLAG_HIDE_NAVIGATION = 2, SYSTEM_UI_FLAG_FULLSCREEN = 4;
    public static final int SYSTEM_UI_FLAG_IMMERSIVE = 0x800, SYSTEM_UI_FLAG_IMMERSIVE_STICKY = 0x1000;
    public static final int LAYER_TYPE_NONE = 0, LAYER_TYPE_SOFTWARE = 1, LAYER_TYPE_HARDWARE = 2;
    public static final int TEXT_ALIGNMENT_GRAVITY = 1, TEXT_ALIGNMENT_TEXT_START = 2, TEXT_ALIGNMENT_TEXT_END = 3, TEXT_ALIGNMENT_CENTER = 4, TEXT_ALIGNMENT_INHERIT = 0, TEXT_ALIGNMENT_VIEW_START = 5, TEXT_ALIGNMENT_VIEW_END = 6;
    public static final int FOCUS_BACKWARD = 1, FOCUS_FORWARD = 2, FOCUS_LEFT = 17, FOCUS_UP = 33, FOCUS_RIGHT = 66, FOCUS_DOWN = 130;
    public static final int FOCUSABLES_ALL = 0, FOCUSABLES_TOUCH_MODE = 1;
    public static final int LAYOUT_DIRECTION_LTR = 0, LAYOUT_DIRECTION_RTL = 1, LAYOUT_DIRECTION_INHERIT = 2, LAYOUT_DIRECTION_LOCALE = 3;
    public static final int MEASURED_SIZE_MASK = 0xffffff, MEASURED_STATE_MASK = 0xff000000, MEASURED_HEIGHT_STATE_SHIFT = 16, MEASURED_STATE_TOO_SMALL = 0x1000000;
    public static final int OVER_SCROLL_ALWAYS = 0, OVER_SCROLL_IF_CONTENT_SCROLLS = 1, OVER_SCROLL_NEVER = 2;

    protected static final int[] EMPTY_STATE_SET = {}, PRESSED_STATE_SET = {Drawables.PRESSED}, SELECTED_STATE_SET = {Drawables.SELECTED};
    protected static final int[] FOCUSED_STATE_SET = {Drawables.FOCUSED}, ENABLED_STATE_SET = {Drawables.ENABLED}, WINDOW_FOCUSED_STATE_SET = {android.R.attr.state_window_focused};
    protected static final int[] PRESSED_ENABLED_STATE_SET = {Drawables.ENABLED, Drawables.PRESSED}, ENABLED_FOCUSED_STATE_SET = {Drawables.ENABLED, Drawables.FOCUSED}, ENABLED_SELECTED_STATE_SET = {Drawables.ENABLED, Drawables.SELECTED};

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

    public interface OnCreateContextMenuListener {
        void onCreateContextMenu(ContextMenu m, View v, ContextMenu.ContextMenuInfo i);
    }

    public interface OnLayoutChangeListener {
        void onLayoutChange(View v, int l, int t, int r, int b, int ol, int ot, int or, int ob);
    }

    public interface OnAttachStateChangeListener {
        void onViewAttachedToWindow(View v);
        void onViewDetachedFromWindow(View v);
    }

    public interface OnSystemUiVisibilityChangeListener {
        void onSystemUiVisibilityChange(int v);
    }

    public interface OnScrollChangeListener {
        void onScrollChange(View v, int x, int y, int ox, int oy);
    }

    public interface OnApplyWindowInsetsListener {
        WindowInsets onApplyWindowInsets(View v, WindowInsets i);
    }

    // Nothing here ever calls these three.
    public interface OnHoverListener {
        boolean onHover(View v, MotionEvent e);
    }

    public interface OnGenericMotionListener {
        boolean onGenericMotion(View v, MotionEvent e);
    }

    public interface OnDragListener {
        boolean onDrag(View v, DragEvent e);
    }

    public static class DragShadowBuilder {
        private final View view;

        public DragShadowBuilder() {
            this(null);
        }

        public DragShadowBuilder(View v) {
            view = v;
        }

        public final View getView() {
            return view;
        }

        public void onProvideShadowMetrics(android.graphics.Point size, android.graphics.Point touch) {
            if (view == null) return;
            size.set(view.getWidth(), view.getHeight());
            touch.set(size.x / 2, size.y / 2);
        }

        public void onDrawShadow(Canvas c) {
            if (view != null) view.draw(c);
        }
    }

    public static class AccessibilityDelegate {
        public void sendAccessibilityEvent(View v, int type) {}
        public void sendAccessibilityEventUnchecked(View v, android.view.accessibility.AccessibilityEvent e) {}
        public void onPopulateAccessibilityEvent(View v, android.view.accessibility.AccessibilityEvent e) {}
        public void onInitializeAccessibilityEvent(View v, android.view.accessibility.AccessibilityEvent e) {}
        public void onInitializeAccessibilityNodeInfo(View v, android.view.accessibility.AccessibilityNodeInfo i) {}

        public boolean performAccessibilityAction(View v, int action, android.os.Bundle b) {
            return false;
        }

        public boolean dispatchPopulateAccessibilityEvent(View v, android.view.accessibility.AccessibilityEvent e) {
            return false;
        }

        public boolean onRequestSendAccessibilityEvent(ViewGroup g, View v, android.view.accessibility.AccessibilityEvent e) {
            return true;
        }

        public android.view.accessibility.AccessibilityNodeProvider getAccessibilityNodeProvider(View v) {
            return null;
        }
    }

    public static class BaseSavedState extends AbsSavedState {
        public static final Creator<BaseSavedState> CREATOR = new Creator<BaseSavedState>() {
            public BaseSavedState createFromParcel(android.os.Parcel p) {
                return new BaseSavedState(p);
            }

            public BaseSavedState[] newArray(int n) {
                return new BaseSavedState[n];
            }
        };

        public BaseSavedState(android.os.Parcel p) {
            super(p);
        }

        public BaseSavedState(android.os.Parcel p, ClassLoader l) {
            super(p, l);
        }

        public BaseSavedState(android.os.Parcelable p) {
            super(p);
        }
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

        public static String toString(int spec) {
            int m = getMode(spec);
            return "MeasureSpec: " + (m == EXACTLY ? "EXACTLY " : m == AT_MOST ? "AT_MOST " : "UNSPECIFIED ") + getSize(spec);
        }
    }

    private static final Handler HANDLER = new Handler(Looper.getMainLooper());

    /** Numbers that no resource has. */
    private static int nextId = 1;

    private final Context context;
    /** What a layout file and the theme say, for the constructors. */
    protected Attrs opti$attrs;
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
    private boolean enabled = true, clickable, longClickable, focusable, focusableTouch, pressed, selected, activated, longClicked, followParent;
    /** Layout has to look at this one again. */
    private boolean forced = true, sized;
    private int lastW = -1, lastH = -1;
    private float rotationX, rotationY, elevation;
    private int[] states;
    private int textAlign = TEXT_ALIGNMENT_GRAVITY;
    private Drawable background, foreground;
    private int foreGravity = Gravity.FILL;
    private int backgroundRes;
    private CharSequence description;
    private android.view.animation.Animation animation;
    private OnCreateContextMenuListener onMenu;
    private java.util.ArrayList<OnLayoutChangeListener> onLayout;
    private java.util.ArrayList<OnAttachStateChangeListener> onAttach;
    private OnScrollChangeListener onScroll;
    private TouchDelegate delegate;
    private boolean caching;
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

    public View(Context c, AttributeSet set, int attr) {
        this(c, set, attr, 0);
    }

    public View(Context c, AttributeSet set, int attr, int style) {
        context = c;
        final Attrs a = opti$attrs = Attrs.of(c, set, attr, style);
        if (a == null) return;
        if (a.ref("id") != 0) id = a.ref("id");
        if (a.has("background")) {
            backgroundRes = a.ref("background");
            setBackground(Drawables.get(a, "background"));
        }
        if (background != null && a.has("backgroundTint")) setBackgroundTintList(a.colors("backgroundTint"));
        pad(a);
        minWidth = a.px("minWidth", 0);
        minHeight = a.px("minHeight", 0);
        int s = a.num("visibility", 0);
        visibility = s == 1 ? INVISIBLE : s == 2 ? GONE : VISIBLE;
        enabled = a.bool("enabled", true);
        clickable = a.bool("clickable", false);
        longClickable = a.bool("longClickable", false);
        focusableTouch = a.bool("focusableInTouchMode", false);
        focusable = a.bool("focusable", false) || focusableTouch;
        followParent = a.bool("duplicateParentState", false);
        alpha = a.real("alpha", 1);
        rotation = a.real("rotation", 0);
        rotationX = a.real("rotationX", 0);
        rotationY = a.real("rotationY", 0);
        scaleX = a.real("scaleX", 1);
        scaleY = a.real("scaleY", 1);
        translationX = a.real("translationX", 0);
        translationY = a.real("translationY", 0);
        elevation = a.real("elevation", 0);
        pivotX = a.real("transformPivotX", Float.NaN);
        pivotY = a.real("transformPivotY", Float.NaN);
        scrollX = a.px("scrollX", 0);
        scrollY = a.px("scrollY", 0);
        description = a.str("contentDescription");
        textAlign = a.num("textAlignment", TEXT_ALIGNMENT_GRAVITY);
        if (a.has("foreground")) {
            setForeground(Drawables.get(a, "foreground"));
            foreGravity = a.num("foregroundGravity", Gravity.FILL);
        }
        tag = a.str("tag");
        final String click = a.str("onClick");
        if (click != null) {
            setOnClickListener(new OnClickListener() {
                public void onClick(View v) {
                    Context c = context;
                    while (!(c instanceof android.app.Activity) && c instanceof android.content.ContextWrapper) c = ((android.content.ContextWrapper) c).getBaseContext();
                    opti.Mirror.call(c == null ? context : c, click, View.class, v);
                }
            });
        }
    }

    private void pad(Attrs a) {
        int none = Integer.MIN_VALUE, p = a.px("padding", none), h = a.px("paddingHorizontal", p), v = a.px("paddingVertical", p);
        int l = a.px("paddingLeft", a.px("paddingStart", h)), t = a.px("paddingTop", v), r = a.px("paddingRight", a.px("paddingEnd", h)), b = a.px("paddingBottom", v);
        setPadding(l == none ? padLeft : l, t == none ? padTop : t, r == none ? padRight : r, b == none ? padBottom : b);
    }

    /** Whether the layout file or a style says something about it. */
    protected final boolean opti$says(String attribute) {
        return opti$attrs != null && opti$attrs.has(attribute);
    }

    /** The background a standard widget has if nothing says otherwise. */
    protected final void opti$standard(String name) {
        if (opti$says("background")) return;
        setBackground(Drawables.stock(name, Theme.of(context)));
        if (opti$attrs != null) pad(opti$attrs);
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

    public static int generateViewId() {
        return nextId++;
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

    public void bringToFront() {
        if (parent != null) parent.bringChildToFront(this);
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
        return isAttachedToWindow() ? new android.os.Binder() : null;
    }

    public IBinder getApplicationWindowToken() {
        return getWindowToken();
    }

    public int getWindowVisibility() {
        return isAttachedToWindow() ? VISIBLE : GONE;
    }

    public boolean hasWindowFocus() {
        return Host.isFront(getRootView());
    }

    public Display getDisplay() {
        return isAttachedToWindow() ? new Display() : null;
    }

    public void onWindowFocusChanged(boolean on) {}
    protected void onWindowVisibilityChanged(int v) {}
    protected void onVisibilityChanged(View v, int now) {}

    public void opti$windowFocus(boolean on) {
        onWindowFocusChanged(on);
    }

    protected void onConfigurationChanged(android.content.res.Configuration c) {}

    public void dispatchConfigurationChanged(android.content.res.Configuration c) {
        onConfigurationChanged(c);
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
        if (on) onWindowVisibilityChanged(VISIBLE);
        if (!on && animation != null) clearAnimation();
        if (onAttach == null) return;
        for (OnAttachStateChangeListener l : new java.util.ArrayList<OnAttachStateChangeListener>(onAttach)) {
            if (on) l.onViewAttachedToWindow(this);
            else l.onViewDetachedFromWindow(this);
        }
    }

    public void addOnAttachStateChangeListener(OnAttachStateChangeListener l) {
        if (onAttach == null) onAttach = new java.util.ArrayList<OnAttachStateChangeListener>();
        onAttach.add(l);
    }

    public void removeOnAttachStateChangeListener(OnAttachStateChangeListener l) {
        if (onAttach != null) onAttach.remove(l);
    }

    final void inflated() {
        onFinishInflate();
    }

    // --- state that outlives the view ---

    protected android.os.Parcelable onSaveInstanceState() {
        return BaseSavedState.EMPTY_STATE;
    }

    protected void onRestoreInstanceState(android.os.Parcelable p) {}

    public void saveHierarchyState(android.util.SparseArray<android.os.Parcelable> out) {
        dispatchSaveInstanceState(out);
    }

    public void restoreHierarchyState(android.util.SparseArray<android.os.Parcelable> in) {
        dispatchRestoreInstanceState(in);
    }

    protected void dispatchSaveInstanceState(android.util.SparseArray<android.os.Parcelable> out) {
        if (id == NO_ID) return;
        android.os.Parcelable p = onSaveInstanceState();
        if (p != null) out.put(id, p);
    }

    protected void dispatchRestoreInstanceState(android.util.SparseArray<android.os.Parcelable> in) {
        android.os.Parcelable p = id == NO_ID ? null : in.get(id);
        if (p != null) onRestoreInstanceState(p);
    }

    public void setSaveEnabled(boolean on) {}
    public void setSaveFromParentEnabled(boolean on) {}

    public boolean isSaveEnabled() {
        return true;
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
        backgroundRes = 0;
        if (d != null) {
            d.setCallback(this);
            d.setState(getDrawableState());
            d.setVisible(visibility == VISIBLE, false);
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
        if (r != 0 && r == backgroundRes) return;
        setBackground(r == 0 ? null : context.getDrawable(r));
        backgroundRes = r;
    }

    public void setBackgroundTintList(ColorStateList c) {
        if (background == null) return;
        background.setTintList(c);
        background.setState(getDrawableState());
    }

    public void setBackgroundTintMode(android.graphics.PorterDuff.Mode m) {
        if (background != null) background.setTintMode(m);
    }

    public ColorStateList getBackgroundTintList() {
        return null;
    }

    public Drawable getForeground() {
        return foreground;
    }

    public void setForeground(Drawable d) {
        if (foreground != null) foreground.setCallback(null);
        foreground = d;
        if (d != null) {
            d.setCallback(this);
            d.setState(getDrawableState());
        }
        invalidate();
    }

    public int getForegroundGravity() {
        return foreGravity;
    }

    public void setForegroundGravity(int g) {
        foreGravity = g;
        invalidate();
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

    // Turning into the depth is shown as getting narrower.
    public float getRotationX() {
        return rotationX;
    }

    public void setRotationX(float v) {
        rotationX = v;
        invalidate();
    }

    public float getRotationY() {
        return rotationY;
    }

    public void setRotationY(float v) {
        rotationY = v;
        invalidate();
    }

    public void setCameraDistance(float v) {}

    public float getPivotX() {
        return pivotX == pivotX ? pivotX : getWidth() / 2f;
    }

    public float getPivotY() {
        return pivotY == pivotY ? pivotY : getHeight() / 2f;
    }

    public android.graphics.Matrix getMatrix() {
        android.graphics.Matrix m = new android.graphics.Matrix();
        float px = getPivotX(), py = getPivotY();
        m.postTranslate(-px, -py);
        m.postScale(scaleX * (float) Math.cos(Math.toRadians(rotationY)), scaleY * (float) Math.cos(Math.toRadians(rotationX)));
        m.postRotate(rotation);
        m.postTranslate(px + translationX, py + translationY);
        return m;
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

    // --- animations ---

    public android.view.animation.Animation getAnimation() {
        return animation;
    }

    public void setAnimation(android.view.animation.Animation a) {
        animation = a;
        if (a != null) a.reset();
    }

    public void startAnimation(android.view.animation.Animation a) {
        a.setStartTime(android.view.animation.Animation.START_ON_FIRST_FRAME);
        setAnimation(a);
        invalidate();
    }

    public void clearAnimation() {
        if (animation == null) return;
        android.view.animation.Animation a = animation;
        animation = null;
        a.cancel();
        a.opti$detach();
        invalidate();
    }

    private android.animation.StateListAnimator stateAnimator;

    protected void onAnimationStart() {}
    protected void onAnimationEnd() {}

    // Shadows are not drawn.
    public void setElevation(float v) {
        elevation = v;
    }

    public float getElevation() {
        return elevation;
    }

    public void setTranslationZ(float v) {}

    public void setStateListAnimator(android.animation.StateListAnimator a) {
        if (stateAnimator == a) return;
        if (stateAnimator != null) stateAnimator.opti$target(null);
        stateAnimator = a;
        if (a == null) return;
        a.opti$target(this);
        a.opti$state(getDrawableState());
    }

    public android.animation.StateListAnimator getStateListAnimator() {
        return stateAnimator;
    }

    public void setOutlineProvider(ViewOutlineProvider p) {}
    public void invalidateOutline() {}
    public void setClipToOutline(boolean on) {}
    public void setClipBounds(Rect r) {}

    public float getTranslationZ() {
        return 0;
    }

    public float getZ() {
        return elevation;
    }

    public void setZ(float v) {}

    private String transition;

    public final void setTransitionName(String s) {
        transition = s;
    }

    public String getTransitionName() {
        return transition;
    }

    public int getVisibility() {
        return visibility;
    }

    public void setVisibility(int v) {
        if (v == visibility) return;
        visibility = v;
        if (background != null) background.setVisible(v == VISIBLE, false);
        if (v != VISIBLE && findFocused()) Host.setFocus(null);
        dispatchVisibilityChanged(this, v);
        requestLayout();
    }

    protected void dispatchVisibilityChanged(View v, int now) {
        onVisibilityChanged(v, now);
    }

    public boolean isShown() {
        for (View v = this; v != null; v = v.parent) if (v.visibility != VISIBLE) return false;
        return isAttachedToWindow();
    }

    public void setKeepScreenOn(boolean on) {}

    public boolean getKeepScreenOn() {
        return false;
    }

    public void setLayerType(int t, android.graphics.Paint p) {}
    public void setLayerPaint(android.graphics.Paint p) {}
    public void buildLayer() {}

    public int getLayerType() {
        return LAYER_TYPE_NONE;
    }

    public boolean isHardwareAccelerated() {
        return false;
    }

    private int systemUi;

    public void setSystemUiVisibility(int v) {
        systemUi = v;
    }

    public int getSystemUiVisibility() {
        return systemUi;
    }

    public void setOnSystemUiVisibilityChangeListener(OnSystemUiVisibilityChangeListener l) {}

    public void setContentDescription(CharSequence s) {
        description = s;
    }

    public CharSequence getContentDescription() {
        return description;
    }

    public void setFitsSystemWindows(boolean on) {}

    public boolean getFitsSystemWindows() {
        return false;
    }

    public void setOnApplyWindowInsetsListener(OnApplyWindowInsetsListener l) {}
    public void requestApplyInsets() {}
    public void requestFitSystemWindows() {}

    protected boolean fitSystemWindows(Rect r) {
        return false;
    }

    public WindowInsets onApplyWindowInsets(WindowInsets i) {
        return i;
    }

    public WindowInsets dispatchApplyWindowInsets(WindowInsets i) {
        return i;
    }

    public WindowInsets getRootWindowInsets() {
        return new WindowInsets();
    }

    public void setWillNotDraw(boolean on) {}

    public boolean willNotDraw() {
        return false;
    }

    public void setHapticFeedbackEnabled(boolean on) {}
    public void setSoundEffectsEnabled(boolean on) {}
    public void playSoundEffect(int which) {}

    public boolean performHapticFeedback(int kind) {
        return false;
    }

    public boolean performHapticFeedback(int kind, int flags) {
        return false;
    }

    public boolean isInEditMode() {
        return false;
    }

    public void setTooltipText(CharSequence s) {}
    public void setFilterTouchesWhenObscured(boolean on) {}
    public void setNextFocusDownId(int id) {}
    public void setNextFocusUpId(int id) {}
    public void setNextFocusLeftId(int id) {}
    public void setNextFocusRightId(int id) {}
    public void setNextFocusForwardId(int id) {}
    public void setLabelFor(int id) {}
    public void setOnHoverListener(OnHoverListener l) {}
    public void setOnGenericMotionListener(OnGenericMotionListener l) {}
    public void setOnDragListener(OnDragListener l) {}
    public void setPointerIcon(PointerIcon i) {}

    /** There is no dragging between views yet. */
    public final boolean startDrag(android.content.ClipData d, DragShadowBuilder s, Object local, int flags) {
        return false;
    }

    public boolean onDragEvent(DragEvent e) {
        return false;
    }

    // --- accessibility: there is no service that would ask ---

    public void setAccessibilityDelegate(AccessibilityDelegate d) {}
    public void setImportantForAccessibility(int mode) {}
    public void setAccessibilityLiveRegion(int mode) {}
    public void setAccessibilityTraversalBefore(int id) {}
    public void setAccessibilityTraversalAfter(int id) {}
    public void announceForAccessibility(CharSequence s) {}
    public void sendAccessibilityEvent(int type) {}
    public void sendAccessibilityEventUnchecked(android.view.accessibility.AccessibilityEvent e) {}
    public void onInitializeAccessibilityEvent(android.view.accessibility.AccessibilityEvent e) {}
    public void onPopulateAccessibilityEvent(android.view.accessibility.AccessibilityEvent e) {}
    public void onInitializeAccessibilityNodeInfo(android.view.accessibility.AccessibilityNodeInfo i) {}

    public CharSequence getAccessibilityClassName() {
        return getClass().getName();
    }

    public int getImportantForAccessibility() {
        return 0;
    }

    public boolean performAccessibilityAction(int action, android.os.Bundle b) {
        return false;
    }

    public boolean dispatchPopulateAccessibilityEvent(android.view.accessibility.AccessibilityEvent e) {
        return false;
    }

    public android.view.accessibility.AccessibilityNodeProvider getAccessibilityNodeProvider() {
        return null;
    }

    public android.view.accessibility.AccessibilityNodeInfo createAccessibilityNodeInfo() {
        return android.view.accessibility.AccessibilityNodeInfo.obtain(this);
    }

    // --- state ---

    /** Subclasses add theirs with mergeDrawableStates; there is room for `extra` more. */
    protected int[] onCreateDrawableState(int extra) {
        if (followParent && parent != null) return parent.onCreateDrawableState(extra);
        int[] s = new int[6 + extra];
        int n = 0;
        if (enabled) s[n++] = Drawables.ENABLED;
        if (pressed) s[n++] = Drawables.PRESSED;
        if (selected) s[n++] = Drawables.SELECTED;
        if (activated) s[n++] = android.R.attr.state_activated;
        if (isFocused()) s[n++] = Drawables.FOCUSED;
        s[n] = android.R.attr.state_window_focused;
        return s;
    }

    /** Puts more behind those in base, which has room for them. */
    protected static int[] mergeDrawableStates(int[] base, int[] more) {
        int n = base.length;
        while (n > 0 && base[n - 1] == 0) n--;
        System.arraycopy(more, 0, base, n, more.length);
        return base;
    }

    public final int[] getDrawableState() {
        if (states == null) states = onCreateDrawableState(0);
        return states;
    }

    public void refreshDrawableState() {
        states = null;
        drawableStateChanged();
        if (parent != null && followParent) invalidate();
    }

    protected void drawableStateChanged() {
        if (stateAnimator != null) stateAnimator.opti$state(getDrawableState());
        if (background != null && background.isStateful()) background.setState(getDrawableState());
        if (foreground != null && foreground.isStateful()) foreground.setState(getDrawableState());
        invalidate();
    }

    final boolean followsParent() {
        return followParent;
    }

    public void setDuplicateParentStateEnabled(boolean on) {
        followParent = on;
    }

    public boolean isDuplicateParentStateEnabled() {
        return followParent;
    }

    public void jumpDrawablesToCurrentState() {}

    protected boolean verifyDrawable(Drawable d) {
        return d == background || d == foreground;
    }

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean on) {
        if (enabled == on) return;
        enabled = on;
        if (!on) {
            setPressed(false);
            if (isFocused()) Host.setFocus(null);
        }
        refreshDrawableState();
    }

    public boolean isPressed() {
        return pressed;
    }

    public void setPressed(boolean on) {
        if (pressed == on) return;
        pressed = on;
        refreshDrawableState();
        dispatchSetPressed(on);
    }

    protected void dispatchSetPressed(boolean on) {}

    public boolean isSelected() {
        return selected;
    }

    public void setSelected(boolean on) {
        if (selected == on) return;
        selected = on;
        refreshDrawableState();
        dispatchSetSelected(on);
    }

    protected void dispatchSetSelected(boolean on) {}

    public boolean isActivated() {
        return activated;
    }

    public void setActivated(boolean on) {
        if (activated == on) return;
        activated = on;
        refreshDrawableState();
        dispatchSetActivated(on);
    }

    protected void dispatchSetActivated(boolean on) {}

    public boolean isClickable() {
        return clickable;
    }

    public void setClickable(boolean on) {
        clickable = on;
    }

    public boolean isLongClickable() {
        return longClickable;
    }

    public void setLongClickable(boolean on) {
        longClickable = on;
    }

    public void setContextClickable(boolean on) {}

    // --- focus ---

    public final boolean isFocusable() {
        return focusable;
    }

    public void setFocusable(boolean on) {
        focusable = on;
        if (!on) focusableTouch = false;
        if (!on && isFocused()) Host.setFocus(null);
    }

    public final boolean isFocusableInTouchMode() {
        return focusableTouch;
    }

    public void setFocusableInTouchMode(boolean on) {
        focusableTouch = on;
        if (on) focusable = true;
    }

    public boolean isInTouchMode() {
        return Host.touching;
    }

    public boolean isFocused() {
        return Host.focus() == this;
    }

    public boolean hasFocus() {
        return isFocused();
    }

    public boolean hasFocusable() {
        return visibility == VISIBLE && focusable;
    }

    public View findFocus() {
        return isFocused() ? this : null;
    }

    /** This view, or for a group anything inside it, has the focus. */
    boolean findFocused() {
        for (View v = Host.focus(); v != null; v = v.parent) if (v == this) return true;
        return false;
    }

    public final boolean requestFocus() {
        return requestFocus(FOCUS_DOWN);
    }

    public final boolean requestFocus(int direction) {
        return requestFocus(direction, null);
    }

    public boolean requestFocus(int direction, Rect from) {
        if (!focusable || !enabled || visibility != VISIBLE || Host.touching && !focusableTouch) return false;
        Host.setFocus(this);
        return true;
    }

    public final boolean requestFocusFromTouch() {
        if (!focusableTouch) Host.touching = false;
        return requestFocus();
    }

    /** The next one in the order of reading, or null. */
    public View focusSearch(int direction) {
        java.util.ArrayList<View> all = new java.util.ArrayList<View>();
        getRootView().addFocusables(all, direction, FOCUSABLES_ALL);
        int i = all.indexOf(this), step = direction == FOCUS_UP || direction == FOCUS_LEFT || direction == FOCUS_BACKWARD ? -1 : 1;
        return i < 0 || i + step < 0 || i + step >= all.size() ? null : all.get(i + step);
    }

    public void addFocusables(java.util.ArrayList<View> out, int direction) {
        addFocusables(out, direction, FOCUSABLES_TOUCH_MODE);
    }

    public void addFocusables(java.util.ArrayList<View> out, int direction, int mode) {
        if (focusable && enabled && visibility == VISIBLE) out.add(this);
    }

    public java.util.ArrayList<View> getFocusables(int direction) {
        java.util.ArrayList<View> out = new java.util.ArrayList<View>();
        addFocusables(out, direction);
        return out;
    }

    protected void onFocusChanged(boolean on, int direction, Rect from) {}

    public void clearFocus() {
        if (isFocused()) Host.setFocus(null);
    }

    public void opti$focusChanged(boolean on) {
        onFocusChanged(on, FOCUS_DOWN, null);
        refreshDrawableState();
        if (onFocus != null) onFocus.onFocusChange(this, on);
    }

    public OnFocusChangeListener getOnFocusChangeListener() {
        return onFocus;
    }

    public void setOnFocusChangeListener(OnFocusChangeListener l) {
        onFocus = l;
    }

    /** Whether typing into this view makes sense. */
    public boolean onCheckIsTextEditor() {
        return false;
    }

    public android.view.inputmethod.InputConnection onCreateInputConnection(android.view.inputmethod.EditorInfo i) {
        return null;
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
        return e.dispatch(this);
    }

    public boolean dispatchKeyEventPreIme(KeyEvent e) {
        return onKeyPreIme(e.getKeyCode(), e);
    }

    public boolean onKeyPreIme(int code, KeyEvent e) {
        return false;
    }

    public boolean onKeyLongPress(int code, KeyEvent e) {
        return false;
    }

    public boolean onKeyMultiple(int code, int n, KeyEvent e) {
        return false;
    }

    public boolean onKeyShortcut(int code, KeyEvent e) {
        return false;
    }

    public boolean onTrackballEvent(MotionEvent e) {
        return false;
    }

    public boolean onGenericMotionEvent(MotionEvent e) {
        return false;
    }

    public boolean onHoverEvent(MotionEvent e) {
        return false;
    }

    public void onHoverChanged(boolean on) {}

    public boolean isHovered() {
        return false;
    }

    public void setHovered(boolean on) {}

    public boolean onKeyDown(int code, KeyEvent e) {
        if (!enabled || !clickable || code != KeyEvent.KEYCODE_DPAD_CENTER && code != KeyEvent.KEYCODE_ENTER) return false;
        setPressed(true);
        return true;
    }

    public boolean onKeyUp(int code, KeyEvent e) {
        if (!pressed || code != KeyEvent.KEYCODE_DPAD_CENTER && code != KeyEvent.KEYCODE_ENTER) return false;
        setPressed(false);
        return performClick();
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
        for (View v = this; v != null; v = v.parent) v.forced = true;
        Host.requestLayout(this);
    }

    public void forceLayout() {
        forced = true;
    }

    public boolean isLayoutRequested() {
        return forced;
    }

    public boolean isInLayout() {
        return false;
    }

    public final boolean isLaidOut() {
        return right > left || bottom > top;
    }

    public final void measure(int w, int h) {
        if (!forced && w == lastW && h == lastH) return;
        sized = false;
        onMeasure(w, h);
        if (!sized) throw new IllegalStateException(getClass().getName() + "#onMeasure() did not set the measured dimension by calling setMeasuredDimension()");
        if (w != lastW || h != lastH) forced = true;
        lastW = w;
        lastH = h;
    }

    protected void onMeasure(int w, int h) {
        setMeasuredDimension(getDefaultSize(getSuggestedMinimumWidth(), w), getDefaultSize(getSuggestedMinimumHeight(), h));
    }

    protected final void setMeasuredDimension(int w, int h) {
        measuredWidth = w;
        measuredHeight = h;
        sized = true;
    }

    public final int getMeasuredWidthAndState() {
        return measuredWidth;
    }

    public final int getMeasuredHeightAndState() {
        return measuredHeight;
    }

    public final int getMeasuredState() {
        return measuredWidth & MEASURED_STATE_MASK | measuredHeight >> 16 & MEASURED_STATE_MASK >> 16;
    }

    public static int combineMeasuredStates(int a, int b) {
        return a | b;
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
        boolean small = MeasureSpec.getMode(spec) == MeasureSpec.AT_MOST && MeasureSpec.getSize(spec) < size;
        return resolveSize(size, spec) | (small ? MEASURED_STATE_TOO_SMALL : state & MEASURED_STATE_MASK);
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
        return measuredWidth & MEASURED_SIZE_MASK;
    }

    public final int getMeasuredHeight() {
        return measuredHeight & MEASURED_SIZE_MASK;
    }

    public void layout(int l, int t, int r, int b) {
        int ol = left, ot = top, or = right, ob = bottom;
        boolean changed = l != ol || t != ot || r != or || b != ob;
        if (!changed && !forced) return;
        left = l;
        top = t;
        right = r;
        bottom = b;
        if (r - l != or - ol || b - t != ob - ot) onSizeChanged(r - l, b - t, or - ol, ob - ot);
        onLayout(changed, l, t, r, b);
        forced = false;
        if (onLayout == null) return;
        for (OnLayoutChangeListener x : new java.util.ArrayList<OnLayoutChangeListener>(onLayout)) x.onLayoutChange(this, l, t, r, b, ol, ot, or, ob);
    }

    public void addOnLayoutChangeListener(OnLayoutChangeListener l) {
        if (onLayout == null) onLayout = new java.util.ArrayList<OnLayoutChangeListener>();
        onLayout.add(l);
    }

    public void removeOnLayoutChangeListener(OnLayoutChangeListener l) {
        if (onLayout != null) onLayout.remove(l);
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

    public final void setLeft(int v) {
        left = v;
        invalidate();
    }

    public final void setTop(int v) {
        top = v;
        invalidate();
    }

    public final void setRight(int v) {
        right = v;
        invalidate();
    }

    public final void setBottom(int v) {
        bottom = v;
        invalidate();
    }

    public int getBaseline() {
        return -1;
    }

    // Everything runs from left to right.
    public int getLayoutDirection() {
        return LAYOUT_DIRECTION_LTR;
    }

    public void setLayoutDirection(int d) {}
    public void onRtlPropertiesChanged(int d) {}
    public void setTextDirection(int d) {}

    public int getTextDirection() {
        return 1;
    }

    public void setTextAlignment(int a) {
        textAlign = a;
        requestLayout();
    }

    public int getTextAlignment() {
        return textAlign;
    }

    public void offsetLeftAndRight(int d) {
        left += d;
        right += d;
        invalidate();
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

    public boolean getGlobalVisibleRect(Rect r, android.graphics.Point offset) {
        if (offset != null) {
            int[] at = new int[2];
            getLocationOnScreen(at);
            offset.set(at[0], at[1]);
        }
        return getGlobalVisibleRect(r);
    }

    public final boolean getLocalVisibleRect(Rect r) {
        int[] at = new int[2];
        getLocationOnScreen(at);
        boolean any = getGlobalVisibleRect(r);
        r.offset(-at[0], -at[1]);
        return any;
    }

    public void getDrawingRect(Rect r) {
        r.set(scrollX, scrollY, scrollX + getWidth(), scrollY + getHeight());
    }

    public void getFocusedRect(Rect r) {
        getDrawingRect(r);
    }

    public void getWindowVisibleDisplayFrame(Rect r) {
        r.set(0, 0, Host.width, Host.height);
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

    public void setPaddingRelative(int l, int t, int r, int b) {
        setPadding(l, t, r, b);
    }

    public boolean isPaddingRelative() {
        return false;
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

    public void setScrollX(int v) {
        scrollTo(v, scrollY);
    }

    public void setScrollY(int v) {
        scrollTo(scrollX, v);
    }

    public void scrollTo(int x, int y) {
        if (x == scrollX && y == scrollY) return;
        int ox = scrollX, oy = scrollY;
        scrollX = x;
        scrollY = y;
        onScrollChanged(x, y, ox, oy);
        if (onScroll != null) onScroll.onScrollChange(this, x, y, ox, oy);
        invalidate();
    }

    public void setOnScrollChangeListener(OnScrollChangeListener l) {
        onScroll = l;
    }

    /** Called before drawing, to move on with a scroll of one's own. */
    public void computeScroll() {}

    protected int computeVerticalScrollOffset() {
        return scrollY;
    }

    protected int computeVerticalScrollRange() {
        return getHeight();
    }

    protected int computeVerticalScrollExtent() {
        return getHeight();
    }

    protected int computeHorizontalScrollOffset() {
        return scrollX;
    }

    protected int computeHorizontalScrollRange() {
        return getWidth();
    }

    protected int computeHorizontalScrollExtent() {
        return getWidth();
    }

    public boolean canScrollVertically(int direction) {
        int at = computeVerticalScrollOffset(), most = computeVerticalScrollRange() - computeVerticalScrollExtent();
        return most > 0 && (direction < 0 ? at > 0 : at < most - 1);
    }

    public boolean canScrollHorizontally(int direction) {
        int at = computeHorizontalScrollOffset(), most = computeHorizontalScrollRange() - computeHorizontalScrollExtent();
        return most > 0 && (direction < 0 ? at > 0 : at < most - 1);
    }

    protected boolean overScrollBy(int dx, int dy, int x, int y, int rangeX, int rangeY, int overX, int overY, boolean touch) {
        int nx = Math.max(-overX, Math.min(rangeX + overX, x + dx)), ny = Math.max(-overY, Math.min(rangeY + overY, y + dy));
        boolean cx = nx != x + dx, cy = ny != y + dy;
        onOverScrolled(nx, ny, cx, cy);
        return cx || cy;
    }

    protected void onOverScrolled(int x, int y, boolean clampedX, boolean clampedY) {}
    public void setOverScrollMode(int m) {}

    public int getOverScrollMode() {
        return OVER_SCROLL_NEVER;
    }

    // Scrolling shows no bars.
    public void setVerticalScrollBarEnabled(boolean on) {}
    public void setHorizontalScrollBarEnabled(boolean on) {}
    public void setScrollbarFadingEnabled(boolean on) {}
    public void setScrollBarStyle(int style) {}
    public void setScrollBarSize(int px) {}
    public void setVerticalScrollbarPosition(int p) {}
    public void setScrollContainer(boolean on) {}
    public void setVerticalFadingEdgeEnabled(boolean on) {}
    public void setHorizontalFadingEdgeEnabled(boolean on) {}
    public void setFadingEdgeLength(int px) {}
    public void setNestedScrollingEnabled(boolean on) {}

    public boolean isNestedScrollingEnabled() {
        return false;
    }

    public boolean startNestedScroll(int axes) {
        return false;
    }

    public void stopNestedScroll() {}

    public int getVerticalScrollbarWidth() {
        return 0;
    }

    public boolean isVerticalScrollBarEnabled() {
        return false;
    }

    protected boolean awakenScrollBars() {
        return false;
    }

    public boolean requestRectangleOnScreen(Rect r) {
        return requestRectangleOnScreen(r, false);
    }

    public boolean requestRectangleOnScreen(Rect r, boolean now) {
        Rect at = new Rect(r);
        boolean moved = false;
        for (View v = this; v.parent != null; v = v.parent) {
            moved |= v.parent.requestChildRectangleOnScreen(v, at, now);
            at.offset(v.left - v.scrollX, v.top - v.scrollY);
        }
        return moved;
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

    public void postInvalidate(int l, int t, int r, int b) {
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
        HANDLER.postAtTime(what, d, when);
    }

    public void unscheduleDrawable(Drawable d, Runnable what) {
        HANDLER.removeCallbacks(what, d);
    }

    public void unscheduleDrawable(Drawable d) {
        HANDLER.removeCallbacksAndMessages(d);
    }

    /** Places the view on its parent's canvas and draws it. */
    public final void opti$render(Canvas c) {
        if (visibility != VISIBLE && animation == null || alpha <= 0) return;
        float x = left + translationX, y = top + translationY, a = alpha;
        int w = right - left, h = bottom - top;
        boolean plain = scaleX == 1 && scaleY == 1 && rotation == 0 && rotationX == 0 && rotationY == 0;
        if (plain && animation == null && c.quickReject(x, y, x + w, y + h)) return;
        computeScroll();
        c.save();
        if (plain) {
            c.translate(x, y);
        } else {
            c.translate(left, top);
            c.concat(getMatrix());
        }
        if (animation != null) {
            android.view.animation.Animation now = animation;
            if (!now.isInitialized()) {
                now.initialize(w, h, parent == null ? w : parent.getWidth(), parent == null ? h : parent.getHeight());
                onAnimationStart();
            }
            android.view.animation.Transformation t = new android.view.animation.Transformation();
            boolean more = now.getTransformation(android.os.SystemClock.uptimeMillis(), t);
            if (more || now.getFillAfter()) {
                c.concat(t.getMatrix());
                a *= t.getAlpha();
            }
            if (more) {
                invalidate();
            } else if (animation == now && !now.getFillAfter()) {
                animation = null;
                now.opti$detach();
                onAnimationEnd();
                // What it hid until now shows again.
                invalidate();
            }
        }
        if (a < 1) c.opti$fade(a);
        if (a > 0) {
            if (parent == null || parent.clipChildren) c.clipRect(0, 0, w, h);
            c.translate(-scrollX, -scrollY);
            draw(c);
        }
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
        onDrawForeground(c);
    }

    public void onDrawForeground(Canvas c) {
        if (foreground == null) return;
        Rect all = new Rect(0, 0, getWidth(), getHeight()), r = all;
        if (foreGravity != Gravity.FILL) {
            r = new Rect();
            int w = foreground.getIntrinsicWidth(), h = foreground.getIntrinsicHeight();
            Gravity.apply(foreGravity, w < 0 ? all.right : w, h < 0 ? all.bottom : h, all, r);
        }
        foreground.setBounds(r);
        c.translate(scrollX, scrollY);
        foreground.draw(c);
        c.translate(-scrollX, -scrollY);
    }

    protected void onDraw(Canvas c) {}
    protected void dispatchDraw(Canvas c) {}

    public void setDrawingCacheEnabled(boolean on) {
        caching = on;
    }

    public boolean isDrawingCacheEnabled() {
        return caching;
    }

    public void buildDrawingCache() {}
    public void buildDrawingCache(boolean scale) {}
    public void destroyDrawingCache() {}
    public void setDrawingCacheQuality(int q) {}
    public void setDrawingCacheBackgroundColor(int c) {}

    public android.graphics.Bitmap getDrawingCache(boolean scale) {
        return getDrawingCache();
    }

    /** A picture of the view as it is now. */
    public android.graphics.Bitmap getDrawingCache() {
        if (!caching || getWidth() <= 0 || getHeight() <= 0) return null;
        android.graphics.Bitmap b = android.graphics.Bitmap.createBitmap(getWidth(), getHeight(), android.graphics.Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(b);
        c.translate(-scrollX, -scrollY);
        draw(c);
        return b;
    }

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

    public void postOnAnimationDelayed(Runnable r, long ms) {
        HANDLER.postDelayed(r, ms);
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
        return onLongClick != null && onLongClick.onLongClick(this) || showContextMenu();
    }

    public boolean performLongClick(float x, float y) {
        return performLongClick();
    }

    public void setOnCreateContextMenuListener(OnCreateContextMenuListener l) {
        onMenu = l;
        longClickable = true;
    }

    public boolean showContextMenu() {
        return parent != null && parent.showContextMenuForChild(this);
    }

    protected void onCreateContextMenu(ContextMenu m) {}

    protected ContextMenu.ContextMenuInfo getContextMenuInfo() {
        return null;
    }

    public void createContextMenu(ContextMenu m) {
        ContextMenu.ContextMenuInfo i = getContextMenuInfo();
        ((opti.Menus) m).info = i;
        onCreateContextMenu(m);
        if (onMenu != null) onMenu.onCreateContextMenu(m, this, i);
        ((opti.Menus) m).info = null;
        if (parent != null) parent.createContextMenu(m);
        if (i != null) ((opti.Menus) m).info = i;
    }

    public ActionMode startActionMode(ActionMode.Callback c) {
        return parent == null ? null : parent.startActionModeForChild(this, c);
    }

    public ActionMode startActionMode(ActionMode.Callback c, int type) {
        return startActionMode(c);
    }

    public void setTouchDelegate(TouchDelegate d) {
        delegate = d;
    }

    public TouchDelegate getTouchDelegate() {
        return delegate;
    }

    public void cancelLongPress() {
        removeCallbacks(longPress);
    }

    public void cancelPendingInputEvents() {
        cancelLongPress();
    }

    public final void cancelDragAndDrop() {}

    /** The coordinates of the parent as those of this view. */
    final boolean toLocal(float[] xy) {
        if (scaleX == 1 && scaleY == 1 && rotation == 0 && rotationX == 0 && rotationY == 0) {
            xy[0] -= left + translationX;
            xy[1] -= top + translationY;
            return true;
        }
        android.graphics.Matrix back = new android.graphics.Matrix();
        if (!getMatrix().invert(back)) return false;
        xy[0] -= left;
        xy[1] -= top;
        back.mapPoints(xy);
        return true;
    }

    public boolean dispatchTouchEvent(MotionEvent e) {
        return enabled && onTouch != null && onTouch.onTouch(this, e) || onTouchEvent(e);
    }

    public boolean onTouchEvent(MotionEvent e) {
        if (delegate != null && delegate.onTouchEvent(e)) return true;
        if (!clickable && !longClickable) return false;
        if (!enabled) return true;
        switch (e.getActionMasked()) {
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
                if (focusableTouch && !isFocused() && click) requestFocus();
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

    private abstract static class Prop extends android.util.FloatProperty<View> {
        Prop(String name) {
            super(name);
        }
    }

    public static final android.util.Property<View, Float> ALPHA = new Prop("alpha") {
        public void setValue(View v, float f) {
            v.setAlpha(f);
        }

        public Float get(View v) {
            return v.getAlpha();
        }
    };

    public static final android.util.Property<View, Float> TRANSLATION_X = new Prop("translationX") {
        public void setValue(View v, float f) {
            v.setTranslationX(f);
        }

        public Float get(View v) {
            return v.getTranslationX();
        }
    };

    public static final android.util.Property<View, Float> TRANSLATION_Y = new Prop("translationY") {
        public void setValue(View v, float f) {
            v.setTranslationY(f);
        }

        public Float get(View v) {
            return v.getTranslationY();
        }
    };

    public static final android.util.Property<View, Float> TRANSLATION_Z = new Prop("translationZ") {
        public void setValue(View v, float f) {
            v.setTranslationZ(f);
        }

        public Float get(View v) {
            return v.getTranslationZ();
        }
    };

    public static final android.util.Property<View, Float> X = new Prop("x") {
        public void setValue(View v, float f) {
            v.setX(f);
        }

        public Float get(View v) {
            return v.getX();
        }
    };

    public static final android.util.Property<View, Float> Y = new Prop("y") {
        public void setValue(View v, float f) {
            v.setY(f);
        }

        public Float get(View v) {
            return v.getY();
        }
    };

    public static final android.util.Property<View, Float> Z = new Prop("z") {
        public void setValue(View v, float f) {
            v.setZ(f);
        }

        public Float get(View v) {
            return v.getZ();
        }
    };

    public static final android.util.Property<View, Float> ROTATION = new Prop("rotation") {
        public void setValue(View v, float f) {
            v.setRotation(f);
        }

        public Float get(View v) {
            return v.getRotation();
        }
    };

    public static final android.util.Property<View, Float> ROTATION_X = new Prop("rotationX") {
        public void setValue(View v, float f) {
            v.setRotationX(f);
        }

        public Float get(View v) {
            return v.getRotationX();
        }
    };

    public static final android.util.Property<View, Float> ROTATION_Y = new Prop("rotationY") {
        public void setValue(View v, float f) {
            v.setRotationY(f);
        }

        public Float get(View v) {
            return v.getRotationY();
        }
    };

    public static final android.util.Property<View, Float> SCALE_X = new Prop("scaleX") {
        public void setValue(View v, float f) {
            v.setScaleX(f);
        }

        public Float get(View v) {
            return v.getScaleX();
        }
    };

    public static final android.util.Property<View, Float> SCALE_Y = new Prop("scaleY") {
        public void setValue(View v, float f) {
            v.setScaleY(f);
        }

        public Float get(View v) {
            return v.getScaleY();
        }
    };
}
