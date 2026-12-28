package android.view;

import android.content.Context;
import android.graphics.Canvas;
import android.util.AttributeSet;
import java.util.ArrayList;
import opti.Attrs;

public abstract class ViewGroup extends View implements ViewParent, ViewManager {
    public static final int FOCUS_BEFORE_DESCENDANTS = 0x20000, FOCUS_AFTER_DESCENDANTS = 0x40000, FOCUS_BLOCK_DESCENDANTS = 0x60000;
    public static final int PERSISTENT_NO_CACHE = 0, PERSISTENT_ALL_CACHES = 3;

    public interface OnHierarchyChangeListener {
        void onChildViewAdded(View parent, View v);
        void onChildViewRemoved(View parent, View v);
    }

    public static class LayoutParams {
        public static final int MATCH_PARENT = -1, FILL_PARENT = -1, WRAP_CONTENT = -2;

        public int width, height;

        public LayoutParams(int w, int h) {
            width = w;
            height = h;
        }

        public LayoutParams(LayoutParams p) {
            this(p.width, p.height);
        }

        public LayoutParams(Context c, AttributeSet set) {
            this(WRAP_CONTENT, WRAP_CONTENT);
            Attrs a = Attrs.from(set);
            if (a == null) return;
            width = size(a, "layout_width");
            height = size(a, "layout_height");
        }

        protected void setBaseAttributes(android.content.res.TypedArray a, int w, int h) {
            width = a.getLayoutDimension(w, "layout_width");
            height = a.getLayoutDimension(h, "layout_height");
        }

        public void resolveLayoutDirection(int d) {}

        private static int size(Attrs a, String name) {
            int n = a.num(name, 0);
            return n < 0 ? n : a.has(name) ? a.px(name, 0) : WRAP_CONTENT;
        }
    }

    public static class MarginLayoutParams extends LayoutParams {
        public int leftMargin, topMargin, rightMargin, bottomMargin;

        public MarginLayoutParams(int w, int h) {
            super(w, h);
        }

        public MarginLayoutParams(LayoutParams p) {
            super(p);
            if (p instanceof MarginLayoutParams) {
                MarginLayoutParams m = (MarginLayoutParams) p;
                setMargins(m.leftMargin, m.topMargin, m.rightMargin, m.bottomMargin);
            }
        }

        public MarginLayoutParams(MarginLayoutParams p) {
            this((LayoutParams) p);
        }

        public MarginLayoutParams(Context c, AttributeSet set) {
            super(c, set);
            Attrs a = Attrs.from(set);
            if (a == null) return;
            int m = a.px("layout_margin", 0), h = a.px("layout_marginHorizontal", m), v = a.px("layout_marginVertical", m);
            leftMargin = a.px("layout_marginLeft", a.px("layout_marginStart", h));
            rightMargin = a.px("layout_marginRight", a.px("layout_marginEnd", h));
            topMargin = a.px("layout_marginTop", v);
            bottomMargin = a.px("layout_marginBottom", v);
        }

        public void setMargins(int l, int t, int r, int b) {
            leftMargin = l;
            topMargin = t;
            rightMargin = r;
            bottomMargin = b;
        }

        public void setMarginStart(int v) {
            leftMargin = v;
        }

        public void setMarginEnd(int v) {
            rightMargin = v;
        }

        public void setMarginsRelative(int l, int t, int r, int b) {
            setMargins(l, t, r, b);
        }

        public boolean isMarginRelative() {
            return false;
        }

        public void setLayoutDirection(int d) {}

        public int getLayoutDirection() {
            return 0;
        }

        public int getMarginStart() {
            return leftMargin;
        }

        public int getMarginEnd() {
            return rightMargin;
        }
    }

    private final ArrayList<View> children = new ArrayList<View>();
    boolean clipChildren = true;
    private View target;
    private boolean keepTouch, splits = true;
    private int descend = FOCUS_BEFORE_DESCENDANTS;
    private OnHierarchyChangeListener onChange;
    private android.view.animation.LayoutAnimationController entrance;
    private android.animation.LayoutTransition transition;
    /** Gone, but still fading out. */
    private ArrayList<View> leaving;

    public ViewGroup(Context c) {
        this(c, null);
    }

    public ViewGroup(Context c, AttributeSet a) {
        this(c, a, 0);
    }

    public ViewGroup(Context c, AttributeSet a, int attr) {
        this(c, a, attr, 0);
    }

    public ViewGroup(Context c, AttributeSet set, int attr, int style) {
        super(c, set, attr, style);
        Attrs a = opti$attrs;
        if (a == null) return;
        clipChildren = a.bool("clipChildren", true);
        int d = a.num("descendantFocusability", 0);
        descend = d == 1 ? FOCUS_AFTER_DESCENDANTS : d == 2 ? FOCUS_BLOCK_DESCENDANTS : FOCUS_BEFORE_DESCENDANTS;
        if (a.bool("animateLayoutChanges", false)) setLayoutTransition(new android.animation.LayoutTransition());
        if (a.ref("layoutAnimation") != 0) entrance = android.view.animation.AnimationUtils.loadLayoutAnimation(c, a.ref("layoutAnimation"));
    }

    protected abstract void onLayout(boolean changed, int l, int t, int r, int b);

    public void setClipChildren(boolean on) {
        clipChildren = on;
    }

    public boolean getClipChildren() {
        return clipChildren;
    }

    public void setClipToPadding(boolean on) {}

    public boolean getClipToPadding() {
        return true;
    }

    public void setMotionEventSplittingEnabled(boolean on) {
        splits = on;
    }

    public boolean isMotionEventSplittingEnabled() {
        return splits;
    }

    public void setAddStatesFromChildren(boolean on) {}
    public void setAlwaysDrawnWithCacheEnabled(boolean on) {}
    protected void setChildrenDrawnWithCacheEnabled(boolean on) {}
    protected void setChildrenDrawingCacheEnabled(boolean on) {}
    protected void setChildrenDrawingOrderEnabled(boolean on) {}
    protected void setStaticTransformationsEnabled(boolean on) {}
    public void setPersistentDrawingCache(int kinds) {}
    public void setAnimationCacheEnabled(boolean on) {}
    public void setTransitionGroup(boolean on) {}
    public void setTouchscreenBlocksFocus(boolean on) {}
    public void setLayoutMode(int m) {}

    public boolean shouldDelayChildPressedState() {
        return true;
    }

    public void setOnHierarchyChangeListener(OnHierarchyChangeListener l) {
        onChange = l;
    }

    public void setLayoutTransition(android.animation.LayoutTransition t) {
        transition = t;
    }

    public android.animation.LayoutTransition getLayoutTransition() {
        return transition;
    }

    public void setLayoutAnimation(android.view.animation.LayoutAnimationController c) {
        entrance = c;
    }

    public android.view.animation.LayoutAnimationController getLayoutAnimation() {
        return entrance;
    }

    public void scheduleLayoutAnimation() {
        if (entrance == null) return;
        for (int i = 0; i < children.size(); i++) children.get(i).setAnimation(entrance.opti$for(i, children.size()));
        invalidate();
    }

    public void startLayoutAnimation() {
        scheduleLayoutAnimation();
    }

    protected void onLayoutDone() {
        android.view.animation.LayoutAnimationController c = entrance;
        if (c == null || c.isDone()) return;
        scheduleLayoutAnimation();
        c.opti$done();
    }

    public void layout(int l, int t, int r, int b) {
        super.layout(l, t, r, b);
        if (entrance != null && !children.isEmpty()) onLayoutDone();
    }

    // --- children ---

    public int getChildCount() {
        return children.size();
    }

    public View getChildAt(int i) {
        return i < 0 || i >= children.size() ? null : children.get(i);
    }

    public int indexOfChild(View v) {
        return children.indexOf(v);
    }

    public LayoutParams generateLayoutParams(AttributeSet a) {
        return new LayoutParams(getContext(), a);
    }

    protected LayoutParams generateLayoutParams(LayoutParams p) {
        return p;
    }

    protected LayoutParams generateDefaultLayoutParams() {
        return new LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT);
    }

    protected boolean checkLayoutParams(LayoutParams p) {
        return p != null;
    }

    public void addView(View v) {
        addView(v, -1);
    }

    public void addView(View v, int at) {
        LayoutParams p = v.getLayoutParams();
        addView(v, at, p == null ? generateDefaultLayoutParams() : p);
    }

    public void addView(View v, int w, int h) {
        LayoutParams p = generateDefaultLayoutParams();
        p.width = w;
        p.height = h;
        addView(v, -1, p);
    }

    public void addView(View v, LayoutParams p) {
        addView(v, -1, p);
    }

    public void addView(View v, int at, LayoutParams p) {
        add(v, at, p);
    }

    /** Also for containers that do not let anybody else add views. */
    private void add(View v, int at, LayoutParams p) {
        if (v == null) throw new IllegalArgumentException("Cannot add a null child view to a ViewGroup");
        if (v.parent != null) throw new IllegalStateException("The specified child already has a parent. You must call removeView() on the child's parent first.");
        v.setLayoutParams(checkLayoutParams(p) ? p : generateLayoutParams(p));
        attach(v, at);
        if (isAttachedToWindow()) v.opti$attached(true);
        onViewAdded(v);
        if (onChange != null) onChange.onChildViewAdded(this, v);
        if (transition != null && v.visibility == VISIBLE) transition.opti$add(this, v);
    }

    private void attach(View v, int at) {
        if (leaving != null && leaving.remove(v)) v.clearAnimation();
        v.parent = this;
        children.add(at < 0 ? children.size() : at, v);
        requestLayout();
    }

    // For containers that move views about: nobody hears of it.
    protected boolean addViewInLayout(View v, int at, LayoutParams p) {
        return addViewInLayout(v, at, p, false);
    }

    protected boolean addViewInLayout(View v, int at, LayoutParams p, boolean quiet) {
        v.parent = null;
        add(v, at, p);
        return true;
    }

    protected void attachViewToParent(View v, int at, LayoutParams p) {
        v.setLayoutParams(p);
        attach(v, at);
    }

    protected void detachViewFromParent(int i) {
        children.remove(i).parent = null;
    }

    protected void detachViewFromParent(View v) {
        int i = children.indexOf(v);
        if (i >= 0) detachViewFromParent(i);
    }

    protected void detachViewsFromParent(int from, int n) {
        while (n-- > 0) detachViewFromParent(from);
    }

    protected void detachAllViewsFromParent() {
        detachViewsFromParent(0, children.size());
    }

    protected void removeDetachedView(View v, boolean animate) {
        v.opti$attached(false);
    }

    protected void cleanupLayoutState(View v) {}

    public void onViewAdded(View v) {}
    public void onViewRemoved(View v) {}

    public void removeViewInLayout(View v) {
        int i = children.indexOf(v);
        if (i >= 0) take(i);
    }

    public void removeViewsInLayout(int from, int n) {
        while (n-- > 0) take(from);
    }

    public void removeAllViewsInLayout() {
        while (!children.isEmpty()) take(children.size() - 1);
    }

    public void updateViewLayout(View v, LayoutParams p) {
        v.setLayoutParams(p);
    }

    public void removeViewAt(int i) {
        take(i);
    }

    private void take(int i) {
        View v = children.remove(i);
        boolean shown = isAttachedToWindow();
        if (target == v) target = null;
        if (v.findFocused()) opti.Host.setFocus(null);
        v.parent = null;
        if (shown) v.opti$attached(false);
        onViewRemoved(v);
        if (onChange != null) onChange.onChildViewRemoved(this, v);
        if (transition != null && v.visibility == VISIBLE && transition.opti$remove(this, v)) {
            if (leaving == null) leaving = new ArrayList<View>();
            leaving.add(v);
        }
        requestLayout();
    }

    /** From LayoutTransition: v has faded away. */
    public void opti$gone(View v) {
        if (leaving != null) leaving.remove(v);
        invalidate();
    }

    /** Keeps showing v while its animation runs, though it was removed. */
    public void startViewTransition(View v) {}
    public void endViewTransition(View v) {}

    public void removeView(View v) {
        int i = children.indexOf(v);
        if (i >= 0) removeViewAt(i);
    }

    public void removeAllViews() {
        while (!children.isEmpty()) removeViewAt(children.size() - 1);
    }

    public void removeViews(int from, int count) {
        while (count-- > 0) removeViewAt(from);
    }

    public void bringChildToFront(View v) {
        children.remove(v);
        children.add(v);
        requestLayout();
    }

    public ViewParent invalidateChildInParent(int[] at, android.graphics.Rect r) {
        invalidate();
        return parent;
    }

    public final void invalidateChild(View v, android.graphics.Rect r) {
        invalidate();
    }

    public void childDrawableStateChanged(View v) {}

    public void recomputeViewAttributes(View v) {}

    public final void offsetDescendantRectToMyCoords(View v, android.graphics.Rect r) {
        for (; v != null && v != this; v = v.parent) r.offset(v.left - v.parent.scrollX, v.top - v.parent.scrollY);
    }

    public final void offsetRectIntoDescendantCoords(View v, android.graphics.Rect r) {
        for (; v != null && v != this; v = v.parent) r.offset(v.parent.scrollX - v.left, v.parent.scrollY - v.top);
    }

    public boolean getChildVisibleRect(View v, android.graphics.Rect r, android.graphics.Point offset) {
        return v.getGlobalVisibleRect(r, offset);
    }

    public void focusableViewAvailable(View v) {}
    public void onDescendantInvalidated(View v, View target) {}

    public View focusSearch(View v, int direction) {
        return v.focusSearch(direction);
    }

    /** Scrolls so that r, in the coordinates of v, can be seen. */
    public boolean requestChildRectangleOnScreen(View v, android.graphics.Rect r, boolean now) {
        return false;
    }

    public boolean showContextMenuForChild(View v) {
        return parent != null && parent.showContextMenuForChild(v);
    }

    public ActionMode startActionModeForChild(View v, ActionMode.Callback c) {
        return parent == null ? null : parent.startActionModeForChild(v, c);
    }

    public ActionMode startActionModeForChild(View v, ActionMode.Callback c, int type) {
        return startActionModeForChild(v, c);
    }

    protected void drawableStateChanged() {
        super.drawableStateChanged();
        for (int i = 0; children != null && i < children.size(); i++) if (children.get(i).followsParent()) children.get(i).refreshDrawableState();
    }

    protected void dispatchSetSelected(boolean on) {
        for (View v : children) v.setSelected(on);
    }

    protected void dispatchSetActivated(boolean on) {
        for (View v : children) v.setActivated(on);
    }

    protected void dispatchVisibilityChanged(View v, int now) {
        super.dispatchVisibilityChanged(v, now);
        for (int i = 0; children != null && i < children.size(); i++) children.get(i).dispatchVisibilityChanged(v, now);
    }

    public void opti$windowFocus(boolean on) {
        super.opti$windowFocus(on);
        for (View v : new ArrayList<View>(children)) v.opti$windowFocus(on);
    }

    public void dispatchConfigurationChanged(android.content.res.Configuration c) {
        super.dispatchConfigurationChanged(c);
        for (View v : new ArrayList<View>(children)) v.dispatchConfigurationChanged(c);
    }

    protected void dispatchSaveInstanceState(android.util.SparseArray<android.os.Parcelable> out) {
        super.dispatchSaveInstanceState(out);
        for (View v : children) v.dispatchSaveInstanceState(out);
    }

    protected void dispatchRestoreInstanceState(android.util.SparseArray<android.os.Parcelable> in) {
        super.dispatchRestoreInstanceState(in);
        for (View v : new ArrayList<View>(children)) v.dispatchRestoreInstanceState(in);
    }

    protected void dispatchFreezeSelfOnly(android.util.SparseArray<android.os.Parcelable> out) {
        super.dispatchSaveInstanceState(out);
    }

    protected void dispatchThawSelfOnly(android.util.SparseArray<android.os.Parcelable> in) {
        super.dispatchRestoreInstanceState(in);
    }

    // --- focus ---

    public int getDescendantFocusability() {
        return descend;
    }

    public void setDescendantFocusability(int how) {
        descend = how;
    }

    public boolean requestFocus(int direction, android.graphics.Rect from) {
        if (descend == FOCUS_BLOCK_DESCENDANTS) return super.requestFocus(direction, from);
        if (descend == FOCUS_BEFORE_DESCENDANTS && super.requestFocus(direction, from)) return true;
        return onRequestFocusInDescendants(direction, from) || descend == FOCUS_AFTER_DESCENDANTS && super.requestFocus(direction, from);
    }

    protected boolean onRequestFocusInDescendants(int direction, android.graphics.Rect from) {
        for (View v : children) if (v.visibility == VISIBLE && v.requestFocus(direction, from)) return true;
        return false;
    }

    public void addFocusables(ArrayList<View> out, int direction, int mode) {
        if (descend != FOCUS_AFTER_DESCENDANTS) super.addFocusables(out, direction, mode);
        if (descend != FOCUS_BLOCK_DESCENDANTS && visibility == VISIBLE) for (View v : children) v.addFocusables(out, direction, mode);
        if (descend == FOCUS_AFTER_DESCENDANTS) super.addFocusables(out, direction, mode);
    }

    public boolean hasFocusable() {
        if (visibility != VISIBLE) return false;
        if (isFocusable()) return true;
        if (descend != FOCUS_BLOCK_DESCENDANTS) for (View v : children) if (v.hasFocusable()) return true;
        return false;
    }

    public View findFocus() {
        return findFocused() ? opti.Host.focus() : null;
    }

    public View getFocusedChild() {
        for (View v : children) if (v.findFocused()) return v;
        return null;
    }

    public boolean dispatchKeyEvent(KeyEvent e) {
        View v = getFocusedChild();
        return v != null ? v.dispatchKeyEvent(e) : isFocused() && super.dispatchKeyEvent(e);
    }

    public void requestChildFocus(View v, View focused) {
        if (parent != null) parent.requestChildFocus(this, focused);
    }
    public void clearChildFocus(View v) {}

    public void clearFocus() {
        if (findFocused()) opti.Host.setFocus(null);
    }

    View find(int i) {
        View v = super.find(i);
        for (int k = 0; v == null && k < children.size(); k++) v = children.get(k).find(i);
        return v;
    }

    View findTag(Object t) {
        View v = super.findTag(t);
        for (int k = 0; v == null && k < children.size(); k++) v = children.get(k).findTag(t);
        return v;
    }

    public boolean hasFocus() {
        return findFocused();
    }

    public void opti$attached(boolean on) {
        super.opti$attached(on);
        for (int i = 0; i < children.size(); i++) children.get(i).opti$attached(on);
    }

    // --- measuring ---

    /** What a child may be, given what its parent may be and what the child asks for. */
    public static int getChildMeasureSpec(int spec, int used, int wants) {
        int mode = MeasureSpec.getMode(spec), room = Math.max(0, MeasureSpec.getSize(spec) - used);
        if (wants >= 0) return MeasureSpec.makeMeasureSpec(wants, MeasureSpec.EXACTLY);
        if (mode == MeasureSpec.UNSPECIFIED) return MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED);
        return MeasureSpec.makeMeasureSpec(room, wants == LayoutParams.MATCH_PARENT ? mode : MeasureSpec.AT_MOST);
    }

    protected void measureChild(View v, int w, int h) {
        LayoutParams p = v.getLayoutParams();
        v.measure(getChildMeasureSpec(w, getPaddingLeft() + getPaddingRight(), p.width), getChildMeasureSpec(h, getPaddingTop() + getPaddingBottom(), p.height));
    }

    protected void measureChildren(int w, int h) {
        for (int i = 0; i < children.size(); i++) if (children.get(i).visibility != GONE) measureChild(children.get(i), w, h);
    }

    protected void measureChildWithMargins(View v, int w, int usedW, int h, int usedH) {
        MarginLayoutParams p = (MarginLayoutParams) v.getLayoutParams();
        v.measure(getChildMeasureSpec(w, getPaddingLeft() + getPaddingRight() + p.leftMargin + p.rightMargin + usedW, p.width), getChildMeasureSpec(h, getPaddingTop() + getPaddingBottom() + p.topMargin + p.bottomMargin + usedH, p.height));
    }

    // --- drawing ---

    protected void dispatchDraw(Canvas c) {
        for (int i = 0; i < children.size(); i++) drawChild(c, children.get(i), 0);
        for (int i = leaving == null ? -1 : leaving.size() - 1; i >= 0; i--) {
            View v = leaving.get(i);
            if (v.getAnimation() == null) leaving.remove(i);
            else v.opti$render(c);
        }
    }

    protected boolean drawChild(Canvas c, View v, long time) {
        v.opti$render(c);
        return false;
    }

    public android.view.ViewGroupOverlay getOverlay() {
        return new ViewGroupOverlay();
    }

    // --- touch ---

    public boolean onInterceptTouchEvent(MotionEvent e) {
        return false;
    }

    public void requestDisallowInterceptTouchEvent(boolean on) {
        keepTouch = on;
        if (parent != null) parent.requestDisallowInterceptTouchEvent(on);
    }

    private boolean send(View v, MotionEvent e, float[] at) {
        float dx = at[0] - e.getX(), dy = at[1] - e.getY();
        e.offsetLocation(dx, dy);
        boolean r = v.dispatchTouchEvent(e);
        e.offsetLocation(-dx, -dy);
        return r;
    }

    /** Where e is in v. */
    private float[] point(View v, MotionEvent e) {
        float[] at = {e.getX() + scrollX, e.getY() + scrollY};
        v.toLocal(at);
        return at;
    }

    public boolean dispatchTouchEvent(MotionEvent e) {
        int action = e.getAction();
        boolean down = action == MotionEvent.ACTION_DOWN;
        if (down) {
            target = null;
            keepTouch = false;
        }
        boolean steal = (down || target != null) && !keepTouch && onInterceptTouchEvent(e);
        if (down && !steal) {
            // A listener may take views away.
            for (View v : opti$touchOrder()) {
                if (v.parent != this || v.visibility != VISIBLE) continue;
                float[] at = point(v, e);
                if (at[0] < 0 || at[1] < 0 || at[0] >= v.getWidth() || at[1] >= v.getHeight()) continue;
                if (!send(v, e, at)) continue;
                target = v;
                return true;
            }
        }
        if (target == null) return super.dispatchTouchEvent(e);
        View v = target;
        if (steal) {
            e.setAction(MotionEvent.ACTION_CANCEL);
            send(v, e, point(v, e));
            e.setAction(action);
            target = null;
            return true;
        }
        if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) target = null;
        return send(v, e, point(v, e));
    }

    /** The children, the one on top first. */
    protected ArrayList<View> opti$touchOrder() {
        ArrayList<View> l = new ArrayList<View>(children);
        java.util.Collections.reverse(l);
        return l;
    }
}
