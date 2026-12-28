package android.view.accessibility;

import android.view.View;

/** Takes what it is told and forgets it: nobody asks. */
public class AccessibilityNodeInfo implements android.os.Parcelable {
    public static final int ACTION_FOCUS = 1, ACTION_CLEAR_FOCUS = 2, ACTION_SELECT = 4, ACTION_CLEAR_SELECTION = 8, ACTION_CLICK = 16, ACTION_LONG_CLICK = 32;
    public static final int ACTION_ACCESSIBILITY_FOCUS = 64, ACTION_CLEAR_ACCESSIBILITY_FOCUS = 128, ACTION_SCROLL_FORWARD = 0x1000, ACTION_SCROLL_BACKWARD = 0x2000;

    public static final class AccessibilityAction {
        private final int id;
        private final CharSequence label;

        public AccessibilityAction(int id, CharSequence label) {
            this.id = id;
            this.label = label;
        }

        public int getId() {
            return id;
        }

        public CharSequence getLabel() {
            return label;
        }
    }

    public static AccessibilityNodeInfo obtain() {
        return new AccessibilityNodeInfo();
    }

    public static AccessibilityNodeInfo obtain(View v) {
        return obtain();
    }

    public static AccessibilityNodeInfo obtain(View v, int id) {
        return obtain();
    }

    public static AccessibilityNodeInfo obtain(AccessibilityNodeInfo i) {
        return obtain();
    }

    public int getActions() {
        return 0;
    }

    public CharSequence getText() {
        return null;
    }

    public CharSequence getClassName() {
        return null;
    }

    public CharSequence getContentDescription() {
        return null;
    }

    public android.os.Bundle getExtras() {
        return new android.os.Bundle();
    }

    public void addAction(AccessibilityAction a) {}

    public boolean removeAction(AccessibilityAction a) {
        return false;
    }

    public void setSource(android.view.View a) {}
    public void setSource(android.view.View a, int b) {}
    public void addChild(android.view.View a) {}
    public void addChild(android.view.View a, int b) {}
    public void addAction(int a) {}
    public void removeAction(int a) {}
    public void setTraversalBefore(android.view.View a) {}
    public void setTraversalBefore(android.view.View a, int b) {}
    public void setTraversalAfter(android.view.View a) {}
    public void setTraversalAfter(android.view.View a, int b) {}
    public void setMaxTextLength(int a) {}
    public void setMovementGranularities(int a) {}
    public void setParent(android.view.View a) {}
    public void setParent(android.view.View a, int b) {}
    public void getBoundsInParent(android.graphics.Rect a) {}
    public void setBoundsInParent(android.graphics.Rect a) {}
    public void getBoundsInScreen(android.graphics.Rect a) {}
    public void setBoundsInScreen(android.graphics.Rect a) {}
    public void setCheckable(boolean a) {}
    public void setChecked(boolean a) {}
    public void setFocusable(boolean a) {}
    public void setFocused(boolean a) {}
    public void setVisibleToUser(boolean a) {}
    public void setAccessibilityFocused(boolean a) {}
    public void setSelected(boolean a) {}
    public void setClickable(boolean a) {}
    public void setLongClickable(boolean a) {}
    public void setEnabled(boolean a) {}
    public void setPassword(boolean a) {}
    public void setScrollable(boolean a) {}
    public void setEditable(boolean a) {}
    public void setContentInvalid(boolean a) {}
    public void setContextClickable(boolean a) {}
    public void setLiveRegion(int a) {}
    public void setMultiLine(boolean a) {}
    public void setCanOpenPopup(boolean a) {}
    public void setDismissable(boolean a) {}
    public void setPackageName(java.lang.CharSequence a) {}
    public void setClassName(java.lang.CharSequence a) {}
    public void setText(java.lang.CharSequence a) {}
    public void setError(java.lang.CharSequence a) {}
    public void setContentDescription(java.lang.CharSequence a) {}
    public void setLabelFor(android.view.View a) {}
    public void setLabelFor(android.view.View a, int b) {}
    public void setLabeledBy(android.view.View a) {}
    public void setLabeledBy(android.view.View a, int b) {}
    public void setViewIdResourceName(java.lang.String a) {}
    public void setTextSelection(int a, int b) {}
    public void setInputType(int a) {}
    public void recycle() {}
}
