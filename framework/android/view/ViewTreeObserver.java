package android.view;

import java.util.ArrayList;

public final class ViewTreeObserver {
    public interface OnGlobalLayoutListener {
        void onGlobalLayout();
    }

    public interface OnPreDrawListener {
        boolean onPreDraw();
    }

    public interface OnDrawListener {
        void onDraw();
    }

    public interface OnScrollChangedListener {
        void onScrollChanged();
    }

    public interface OnGlobalFocusChangeListener {
        void onGlobalFocusChanged(View old, View now);
    }

    public interface OnTouchModeChangeListener {
        void onTouchModeChanged(boolean on);
    }

    public interface OnWindowAttachListener {
        void onWindowAttached();
        void onWindowDetached();
    }

    public interface OnWindowFocusChangeListener {
        void onWindowFocusChanged(boolean on);
    }

    private final ArrayList<Object> all = new ArrayList<Object>();

    /** Nobody minds a listener that comes or goes meanwhile. */
    private Object[] each() {
        return all.toArray();
    }

    public void addOnGlobalLayoutListener(OnGlobalLayoutListener l) {
        all.add(l);
    }

    public void removeOnGlobalLayoutListener(OnGlobalLayoutListener l) {
        all.remove(l);
    }

    public void removeGlobalOnLayoutListener(OnGlobalLayoutListener l) {
        all.remove(l);
    }

    public void addOnPreDrawListener(OnPreDrawListener l) {
        all.add(l);
        opti.Host.invalidate();
    }

    public void removeOnPreDrawListener(OnPreDrawListener l) {
        all.remove(l);
    }

    public void addOnDrawListener(OnDrawListener l) {
        all.add(l);
    }

    public void removeOnDrawListener(OnDrawListener l) {
        all.remove(l);
    }

    public void addOnScrollChangedListener(OnScrollChangedListener l) {
        all.add(l);
    }

    public void removeOnScrollChangedListener(OnScrollChangedListener l) {
        all.remove(l);
    }

    public void addOnGlobalFocusChangeListener(OnGlobalFocusChangeListener l) {
        all.add(l);
    }

    public void removeOnGlobalFocusChangeListener(OnGlobalFocusChangeListener l) {
        all.remove(l);
    }

    public void addOnTouchModeChangeListener(OnTouchModeChangeListener l) {
        all.add(l);
    }

    public void removeOnTouchModeChangeListener(OnTouchModeChangeListener l) {
        all.remove(l);
    }

    public void addOnWindowAttachListener(OnWindowAttachListener l) {
        all.add(l);
    }

    public void removeOnWindowAttachListener(OnWindowAttachListener l) {
        all.remove(l);
    }

    public void addOnWindowFocusChangeListener(OnWindowFocusChangeListener l) {
        all.add(l);
    }

    public void removeOnWindowFocusChangeListener(OnWindowFocusChangeListener l) {
        all.remove(l);
    }

    public boolean isAlive() {
        return true;
    }

    public void dispatchOnGlobalLayout() {
        for (Object l : each()) if (l instanceof OnGlobalLayoutListener) ((OnGlobalLayoutListener) l).onGlobalLayout();
    }

    /** Whether somebody does not want this frame to be drawn. */
    public boolean dispatchOnPreDraw() {
        boolean stop = false;
        for (Object l : each()) if (l instanceof OnPreDrawListener) stop |= !((OnPreDrawListener) l).onPreDraw();
        return stop;
    }

    public void dispatchOnDraw() {
        for (Object l : each()) if (l instanceof OnDrawListener) ((OnDrawListener) l).onDraw();
    }

    public void opti$scrolled() {
        for (Object l : each()) if (l instanceof OnScrollChangedListener) ((OnScrollChangedListener) l).onScrollChanged();
    }

    public void opti$focus(View old, View now) {
        for (Object l : each()) if (l instanceof OnGlobalFocusChangeListener) ((OnGlobalFocusChangeListener) l).onGlobalFocusChanged(old, now);
    }

    public void opti$window(boolean focused) {
        for (Object l : each()) if (l instanceof OnWindowFocusChangeListener) ((OnWindowFocusChangeListener) l).onWindowFocusChanged(focused);
    }
}
