package android.view.accessibility;

import java.util.ArrayList;
import java.util.List;

public class AccessibilityRecord {
    private final List<CharSequence> text = new ArrayList<CharSequence>();
    private CharSequence type, description;
    private int count = -1, at = -1;

    public List<CharSequence> getText() {
        return text;
    }

    public CharSequence getClassName() {
        return type;
    }

    public void setClassName(CharSequence s) {
        type = s;
    }

    public CharSequence getContentDescription() {
        return description;
    }

    public void setContentDescription(CharSequence s) {
        description = s;
    }

    public int getItemCount() {
        return count;
    }

    public void setItemCount(int n) {
        count = n;
    }

    public int getCurrentItemIndex() {
        return at;
    }

    public void setCurrentItemIndex(int i) {
        at = i;
    }

    public void setSource(android.view.View v) {}
    public void setSource(android.view.View v, int id) {}
    public void setChecked(boolean on) {}
    public void setEnabled(boolean on) {}
    public void setPassword(boolean on) {}
    public void setFullScreen(boolean on) {}
    public void setScrollable(boolean on) {}
    public void setFromIndex(int i) {}
    public void setToIndex(int i) {}
    public void setScrollX(int v) {}
    public void setScrollY(int v) {}
    public void setMaxScrollX(int v) {}
    public void setMaxScrollY(int v) {}
    public void setAddedCount(int n) {}
    public void setRemovedCount(int n) {}
    public void setBeforeText(CharSequence s) {}
    public void setParcelableData(android.os.Parcelable p) {}
    public void recycle() {}
}
