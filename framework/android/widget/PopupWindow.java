package android.widget;

import android.content.Context;
import android.graphics.drawable.Drawable;
import android.util.AttributeSet;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import opti.Host;
import opti.Layer;
import opti.Theme;

/** A view above the others, at a place on the screen or beside an anchor. */
public class PopupWindow {
    public static final int INPUT_METHOD_FROM_FOCUSABLE = 0, INPUT_METHOD_NEEDED = 1, INPUT_METHOD_NOT_NEEDED = 2;

    public interface OnDismissListener {
        void onDismiss();
    }

    private final Context context;
    private View content;
    private int width, height, softInput, inputMethod;
    private boolean focusable, touchable = true, outside, clipping = true, above, overlap;
    private Drawable background;
    private OnDismissListener listener;
    private View.OnTouchListener onTouch;
    private Layer layer;
    private View anchor;
    private int anchorX, anchorY, anchorGravity;
    private float elevation;

    private final android.view.ViewTreeObserver.OnScrollChangedListener follow = new android.view.ViewTreeObserver.OnScrollChangedListener() {
        public void onScrollChanged() {
            if (layer != null && anchor != null) {
                beside();
                layer.view.requestLayout();
            }
        }
    };

    public PopupWindow(Context c) {
        this(c, null);
    }

    public PopupWindow(Context c, AttributeSet a) {
        this(c, a, android.R.attr.popupWindowStyle);
    }

    public PopupWindow(Context c, AttributeSet a, int attr) {
        this(c, a, attr, 0);
    }

    public PopupWindow(Context c, AttributeSet a, int attr, int style) {
        context = c;
        background = opti.Drawables.stock("opti_card", Theme.of(c));
    }

    public PopupWindow() {
        this(null, 0, 0);
    }

    public PopupWindow(View v) {
        this(v, 0, 0);
    }

    public PopupWindow(int w, int h) {
        this(null, w, h);
    }

    public PopupWindow(View v, int w, int h) {
        this(v, w, h, false);
    }

    public PopupWindow(View v, int w, int h, boolean focusable) {
        context = v == null ? null : v.getContext();
        content = v;
        width = w;
        height = h;
        this.focusable = focusable;
    }

    public Drawable getBackground() {
        return background;
    }

    public void setBackgroundDrawable(Drawable d) {
        background = d;
    }

    public float getElevation() {
        return elevation;
    }

    public void setElevation(float v) {
        elevation = v;
    }

    public View getContentView() {
        return content;
    }

    public void setContentView(View v) {
        if (!isShowing()) content = v;
    }

    public void setTouchInterceptor(View.OnTouchListener l) {
        onTouch = l;
    }

    public boolean isFocusable() {
        return focusable;
    }

    public void setFocusable(boolean on) {
        focusable = on;
    }

    public boolean isTouchable() {
        return touchable;
    }

    public void setTouchable(boolean on) {
        touchable = on;
    }

    public boolean isOutsideTouchable() {
        return outside;
    }

    public void setOutsideTouchable(boolean on) {
        outside = on;
    }

    public boolean isClippingEnabled() {
        return clipping;
    }

    public void setClippingEnabled(boolean on) {
        clipping = on;
    }

    public boolean getOverlapAnchor() {
        return overlap;
    }

    public void setOverlapAnchor(boolean on) {
        overlap = on;
    }

    public int getInputMethodMode() {
        return inputMethod;
    }

    public void setInputMethodMode(int m) {
        inputMethod = m;
    }

    public int getSoftInputMode() {
        return softInput;
    }

    public void setSoftInputMode(int m) {
        softInput = m;
    }

    public int getWidth() {
        return width;
    }

    public void setWidth(int w) {
        width = w;
    }

    public int getHeight() {
        return height;
    }

    public void setHeight(int h) {
        height = h;
    }

    public void setWindowLayoutMode(int w, int h) {
        if (w < 0) width = w;
        if (h < 0) height = h;
    }

    public void setAnimationStyle(int id) {}
    public void setIgnoreCheekPress() {}
    public void setSplitTouchEnabled(boolean on) {}
    public void setAttachedInDecor(boolean on) {}
    public void setWindowLayoutType(int t) {}
    public void setEnterTransition(android.transition.Transition t) {}
    public void setExitTransition(android.transition.Transition t) {}

    public int getAnimationStyle() {
        return -1;
    }

    public boolean isSplitTouchEnabled() {
        return true;
    }

    public boolean isShowing() {
        return layer != null;
    }

    public boolean isAboveAnchor() {
        return above;
    }

    public void setOnDismissListener(OnDismissListener l) {
        listener = l;
    }

    // --- where ---

    private final class Box extends FrameLayout {
        Box(Context c) {
            super(c);
        }

        protected int[] onCreateDrawableState(int extra) {
            int[] s = super.onCreateDrawableState(extra + 1);
            if (above) mergeDrawableStates(s, new int[] {android.R.attr.state_above_anchor});
            return s;
        }
    }

    private void open(WindowManager.LayoutParams p) {
        Context c = content.getContext();
        if (content.getParent() != null) ((ViewGroup) content.getParent()).removeView(content);
        final Box box = new Box(c);
        box.setBackground(background);
        ViewGroup.LayoutParams own = content.getLayoutParams();
        box.addView(content, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
            own != null && own.height == ViewGroup.LayoutParams.WRAP_CONTENT ? ViewGroup.LayoutParams.WRAP_CONTENT : ViewGroup.LayoutParams.MATCH_PARENT));
        p.width = width == 0 ? WindowManager.LayoutParams.WRAP_CONTENT : width;
        p.height = height == 0 ? WindowManager.LayoutParams.WRAP_CONTENT : height;
        flags(p);
        layer = new Layer(box, p, new Layer.Events() {
            public boolean touch(MotionEvent e) {
                if (onTouch != null && onTouch.onTouch(box, e)) return true;
                boolean in = e.getX() >= 0 && e.getX() < box.getWidth() && e.getY() >= 0 && e.getY() < box.getHeight();
                if (e.getAction() == MotionEvent.ACTION_OUTSIDE || e.getAction() == MotionEvent.ACTION_DOWN && !in) {
                    // Without a background it is up to the application, as it has always been.
                    if (background != null || focusable) dismiss();
                    return true;
                }
                return box.dispatchTouchEvent(e);
            }

            public boolean key(KeyEvent e) {
                if (box.dispatchKeyEvent(e)) return true;
                if (e.getKeyCode() != KeyEvent.KEYCODE_BACK) return false;
                if (e.getAction() == KeyEvent.ACTION_UP) dismiss();
                return true;
            }

            public void focus(boolean on) {}
        });
        Host.open(layer, c);
    }

    private void flags(WindowManager.LayoutParams p) {
        p.flags &= ~(WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE | WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS);
        if (!focusable) p.flags |= WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE;
        if (!touchable) p.flags |= WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE;
        if (outside) p.flags |= WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH;
        if (!clipping) p.flags |= WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS;
        p.softInputMode = softInput;
    }

    public void showAtLocation(View parent, int gravity, int x, int y) {
        if (isShowing() || content == null) return;
        WindowManager.LayoutParams p = new WindowManager.LayoutParams();
        p.gravity = gravity == Gravity.NO_GRAVITY ? Gravity.TOP | Gravity.LEFT : gravity;
        p.x = x;
        p.y = y;
        open(p);
    }

    public void showAsDropDown(View anchor) {
        showAsDropDown(anchor, 0, 0);
    }

    public void showAsDropDown(View anchor, int x, int y) {
        showAsDropDown(anchor, x, y, Gravity.TOP | Gravity.LEFT);
    }

    public void showAsDropDown(View a, int x, int y, int gravity) {
        if (isShowing() || content == null) return;
        anchor = a;
        anchorX = x;
        anchorY = y;
        anchorGravity = gravity;
        WindowManager.LayoutParams p = new WindowManager.LayoutParams();
        open(p);
        beside();
        a.getViewTreeObserver().addOnScrollChangedListener(follow);
    }

    /** Below the anchor if there is room, else where there is more. */
    private void beside() {
        WindowManager.LayoutParams p = layer.params;
        int[] at = new int[2];
        anchor.getLocationOnScreen(at);
        int top = at[1] + (overlap ? 0 : anchor.getHeight()) + anchorY, bottom = at[1] + (overlap ? anchor.getHeight() : 0) - anchorY;
        int w = width > 0 ? width : Host.width, h = height > 0 ? height : ViewGroup.LayoutParams.WRAP_CONTENT;
        View v = layer.view;
        v.measure(View.MeasureSpec.makeMeasureSpec(w, width > 0 || width == ViewGroup.LayoutParams.MATCH_PARENT ? View.MeasureSpec.EXACTLY : View.MeasureSpec.AT_MOST),
            View.MeasureSpec.makeMeasureSpec(h > 0 ? h : Host.height, h > 0 ? View.MeasureSpec.EXACTLY : View.MeasureSpec.AT_MOST));
        int need = v.getMeasuredHeight(), under = Host.height - top, over = bottom;
        above = need > under && over > under;
        if (!focusable && need <= under + anchor.getHeight()) above = false;
        int room = Math.max(0, above ? over : under);
        p.height = height == ViewGroup.LayoutParams.MATCH_PARENT ? room : Math.min(need, room);
        p.gravity = Gravity.TOP | Gravity.LEFT;
        p.y = above ? bottom - p.height : top;
        p.x = at[0] + anchorX;
        if ((anchorGravity & Gravity.HORIZONTAL_GRAVITY_MASK) == Gravity.RIGHT) p.x += anchor.getWidth() - v.getMeasuredWidth();
        v.refreshDrawableState();
    }

    public int getMaxAvailableHeight(View a) {
        return getMaxAvailableHeight(a, 0);
    }

    public int getMaxAvailableHeight(View a, int y) {
        int[] at = new int[2];
        a.getLocationOnScreen(at);
        return Math.max(Host.height - at[1] - a.getHeight() - y, at[1] + y);
    }

    public void dismiss() {
        if (layer == null) return;
        Layer l = layer;
        layer = null;
        if (anchor != null) anchor.getViewTreeObserver().removeOnScrollChangedListener(follow);
        anchor = null;
        Host.close(l);
        ((ViewGroup) l.view).removeView(content);
        if (listener != null) listener.onDismiss();
    }

    public void update() {
        if (layer == null) return;
        flags(layer.params);
        if (anchor != null) beside();
        Host.front();
        layer.view.requestLayout();
    }

    public void update(int w, int h) {
        update(layer == null ? 0 : layer.params.x, layer == null ? 0 : layer.params.y, w, h);
    }

    public void update(int x, int y, int w, int h) {
        update(x, y, w, h, false);
    }

    public void update(int x, int y, int w, int h, boolean force) {
        if (w != -1) width = w;
        if (h != -1) height = h;
        if (layer == null) return;
        layer.params.x = x;
        layer.params.y = y;
        if (w != -1) layer.params.width = w;
        if (h != -1) layer.params.height = h;
        flags(layer.params);
        layer.view.requestLayout();
    }

    public void update(View a, int w, int h) {
        update(a, anchorX, anchorY, w, h);
    }

    public void update(View a, int x, int y, int w, int h) {
        if (w != -1) width = w;
        if (h != -1) height = h;
        if (layer == null) return;
        if (anchor != null) anchor.getViewTreeObserver().removeOnScrollChangedListener(follow);
        anchor = a;
        anchorX = x;
        anchorY = y;
        a.getViewTreeObserver().addOnScrollChangedListener(follow);
        beside();
        if (w != -1) layer.params.width = w;
        layer.view.requestLayout();
    }
}
