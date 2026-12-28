package android.view.inputmethod;

/** There is only the keyboard of the system. */
public final class InputMethodInfo {
    public String getId() {
        return "opti/keyboard";
    }

    public String getPackageName() {
        return "opti";
    }

    public CharSequence loadLabel(android.content.pm.PackageManager m) {
        return "Opti";
    }
}
