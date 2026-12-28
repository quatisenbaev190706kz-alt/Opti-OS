package android.view;

import android.graphics.Rect;

public interface ViewParent {
    ViewParent getParent();
    void requestLayout();
    boolean isLayoutRequested();
    void requestDisallowInterceptTouchEvent(boolean on);
    void bringChildToFront(View v);
    void requestChildFocus(View child, View focused);
    void clearChildFocus(View v);
    View focusSearch(View v, int direction);
    void childDrawableStateChanged(View v);
    boolean showContextMenuForChild(View v);
    void createContextMenu(ContextMenu m);
    ActionMode startActionModeForChild(View v, ActionMode.Callback c);
    boolean requestChildRectangleOnScreen(View v, Rect r, boolean now);

    default ActionMode startActionModeForChild(View v, ActionMode.Callback c, int type) {
        return startActionModeForChild(v, c);
    }
}
