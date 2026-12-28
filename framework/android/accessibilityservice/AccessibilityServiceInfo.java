package android.accessibilityservice;

public class AccessibilityServiceInfo implements android.os.Parcelable {
    public int eventTypes, feedbackType, flags;
    public String[] packageNames;
}
