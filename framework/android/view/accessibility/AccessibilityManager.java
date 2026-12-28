package android.view.accessibility;

import java.util.ArrayList;
import java.util.List;

/** No service listens. */
public final class AccessibilityManager {
    public interface AccessibilityStateChangeListener {
        void onAccessibilityStateChanged(boolean on);
    }

    public interface TouchExplorationStateChangeListener {
        void onTouchExplorationStateChanged(boolean on);
    }

    public boolean isEnabled() {
        return false;
    }

    public boolean isTouchExplorationEnabled() {
        return false;
    }

    public void sendAccessibilityEvent(AccessibilityEvent e) {}
    public void interrupt() {}

    public List<android.accessibilityservice.AccessibilityServiceInfo> getEnabledAccessibilityServiceList(int kinds) {
        return new ArrayList<android.accessibilityservice.AccessibilityServiceInfo>();
    }

    public List<android.accessibilityservice.AccessibilityServiceInfo> getInstalledAccessibilityServiceList() {
        return new ArrayList<android.accessibilityservice.AccessibilityServiceInfo>();
    }

    public boolean addAccessibilityStateChangeListener(AccessibilityStateChangeListener l) {
        return true;
    }

    public boolean removeAccessibilityStateChangeListener(AccessibilityStateChangeListener l) {
        return true;
    }

    public boolean addTouchExplorationStateChangeListener(TouchExplorationStateChangeListener l) {
        return true;
    }

    public boolean removeTouchExplorationStateChangeListener(TouchExplorationStateChangeListener l) {
        return true;
    }
}
