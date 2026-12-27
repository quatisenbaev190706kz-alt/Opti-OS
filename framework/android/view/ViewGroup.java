package android.view;

import android.content.Context;
import android.graphics.Canvas;
import android.util.AttributeSet;
import java.util.ArrayList;
import opti.Attrs;

public abstract class ViewGroup extends View implements ViewParent, ViewManager {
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
            if (!(set instanceof Attrs)) return;
            width = size((Attrs) set, "layout_width");
            height = size((Attrs) set, "layout_height");
        }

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
            if (!(set instanceof Attrs)) return;
            Attrs a = (Attrs) set;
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
    private boolean keepTouch;

    public ViewGroup(Context c) {
        this(c, null);
    }

    public ViewGroup(Context c, AttributeSet a) {
        this(c, a, 0);
    }

    public ViewGroup(Context c, AttributeSet a, int style) {
        super(c, a, style);
        if (a instanceof Attrs) clipChildren = ((Attrs) a).bool("clipChildren", true);
    }

    protected abstract void onLayout(boolean changed, int l, int t, int r, int b);

    public void setClipChildren(boolean on) {
        clipChildren = on;
    }

    public void setClipToPadding(boolean on) {}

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
        if (v == null) throw new IllegalArgumentException("Cannot add a null child view to a ViewGroup");
        if (v.parent != null) throw new IllegalStateException("The specified child already has a parent. You must call removeView() on the child's parent first.");
        v.setLayoutParams(checkLayoutParams(p) ? p : generateLayoutParams(p));
        v.parent = this;
        children.add(at < 0 ? children.size() : at, v);
        if (isAttachedToWindow()) v.opti$attached(true);
    }

    public void updateViewLayout(View v, LayoutParams p) {
        v.setLayoutParams(p);
    }

    public void removeViewAt(int i) {
        View v = children.remove(i);
        boolean shown = isAttachedToWindow();
        if (target == v) target = null;
        if (v.findFocused()) opti.Host.setFocus(null);
        v.parent = null;
        if (shown) v.opti$attached(false);
        requestLayout();
    }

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
    }

    protected boolean drawChild(Canvas c, View v, long time) {
        v.opti$render(c);
        return false;
    }

    // --- touch ---

    public boolean onInterceptTouchEvent(MotionEvent e) {
        return false;
    }

    public void requestDisallowInterceptTouchEvent(boolean on) {
        keepTouch = on;
        if (parent != null) parent.requestDisallowInterceptTouchEvent(on);
    }

    private boolean send(View v, MotionEvent e) {
        float dx = scrollX - v.getX(), dy = scrollY - v.getY();
        e.offsetLocation(dx, dy);
        boolean r = v.dispatchTouchEvent(e);
        e.offsetLocation(-dx, -dy);
        return r;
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
            for (int i = children.size() - 1; i >= 0 && target == null; i--) {
                View v = children.get(i);
                float x = e.getX() + scrollX - v.getX(), y = e.getY() + scrollY - v.getY();
                if (v.visibility != VISIBLE || x < 0 || y < 0 || x >= v.getWidth() || y >= v.getHeight()) continue;
                if (send(v, e)) target = v;
            }
            if (target != null) return true;
        }
        if (target == null) return super.dispatchTouchEvent(e);
        View v = target;
        if (steal) {
            e.setAction(MotionEvent.ACTION_CANCEL);
            send(v, e);
            e.setAction(action);
            target = null;
            return true;
        }
        if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) target = null;
        return send(v, e);
    }
}
