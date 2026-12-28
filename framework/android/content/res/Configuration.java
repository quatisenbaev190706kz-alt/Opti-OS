package android.content.res;

import java.util.Locale;

public final class Configuration implements android.os.Parcelable, Comparable<Configuration> {
    public static final int ORIENTATION_UNDEFINED = 0, ORIENTATION_PORTRAIT = 1, ORIENTATION_LANDSCAPE = 2, ORIENTATION_SQUARE = 3;
    public static final int UI_MODE_NIGHT_MASK = 0x30, UI_MODE_NIGHT_UNDEFINED = 0, UI_MODE_NIGHT_NO = 0x10, UI_MODE_NIGHT_YES = 0x20;
    public static final int UI_MODE_TYPE_MASK = 15, UI_MODE_TYPE_NORMAL = 1, UI_MODE_TYPE_CAR = 3, UI_MODE_TYPE_TELEVISION = 4, UI_MODE_TYPE_WATCH = 6;
    public static final int SCREENLAYOUT_SIZE_MASK = 15, SCREENLAYOUT_SIZE_UNDEFINED = 0, SCREENLAYOUT_SIZE_SMALL = 1, SCREENLAYOUT_SIZE_NORMAL = 2,
        SCREENLAYOUT_SIZE_LARGE = 3, SCREENLAYOUT_SIZE_XLARGE = 4, SCREENLAYOUT_LONG_MASK = 0x30, SCREENLAYOUT_LONG_NO = 0x10, SCREENLAYOUT_LONG_YES = 0x20,
        SCREENLAYOUT_LAYOUTDIR_MASK = 0xc0, SCREENLAYOUT_LAYOUTDIR_LTR = 0x40;
    public static final int KEYBOARD_NOKEYS = 1, KEYBOARD_QWERTY = 2, KEYBOARDHIDDEN_NO = 1, KEYBOARDHIDDEN_YES = 2, HARDKEYBOARDHIDDEN_NO = 1, HARDKEYBOARDHIDDEN_YES = 2;
    public static final int TOUCHSCREEN_NOTOUCH = 1, TOUCHSCREEN_FINGER = 3, NAVIGATION_NONAV = 1, NAVIGATIONHIDDEN_YES = 2;

    public int orientation = ORIENTATION_PORTRAIT;
    public int uiMode = UI_MODE_TYPE_NORMAL | (opti.Native.dark() ? UI_MODE_NIGHT_YES : UI_MODE_NIGHT_NO);
    public int screenWidthDp, screenHeightDp, smallestScreenWidthDp, densityDpi, mcc, mnc;
    public int screenLayout = SCREENLAYOUT_SIZE_NORMAL | SCREENLAYOUT_LONG_YES | SCREENLAYOUT_LAYOUTDIR_LTR;
    public int keyboard = KEYBOARD_NOKEYS, keyboardHidden = KEYBOARDHIDDEN_NO, hardKeyboardHidden = HARDKEYBOARDHIDDEN_YES;
    public int touchscreen = TOUCHSCREEN_FINGER, navigation = NAVIGATION_NONAV, navigationHidden = NAVIGATIONHIDDEN_YES;
    public float fontScale = 1;
    public Locale locale = Locale.getDefault();

    public Configuration() {}

    public Configuration(Configuration c) {
        setTo(c);
    }

    public void setTo(Configuration c) {
        orientation = c.orientation;
        uiMode = c.uiMode;
        screenWidthDp = c.screenWidthDp;
        screenHeightDp = c.screenHeightDp;
        smallestScreenWidthDp = c.smallestScreenWidthDp;
        densityDpi = c.densityDpi;
        screenLayout = c.screenLayout;
        fontScale = c.fontScale;
        locale = c.locale;
    }

    public int updateFrom(Configuration c) {
        int d = diff(c);
        setTo(c);
        return d;
    }

    public int diff(Configuration c) {
        return (orientation != c.orientation ? 0x80 : 0) | (uiMode != c.uiMode ? 0x200 : 0) | (densityDpi != c.densityDpi ? 0x1000 : 0)
            | (screenWidthDp != c.screenWidthDp || screenHeightDp != c.screenHeightDp ? 0x400 : 0) | (locale.equals(c.locale) ? 0 : 4);
    }

    public void setLocale(Locale l) {
        locale = l;
    }

    public void setToDefaults() {}

    public int getLayoutDirection() {
        return 0;
    }

    public boolean isLayoutSizeAtLeast(int size) {
        return (screenLayout & SCREENLAYOUT_SIZE_MASK) >= size;
    }

    public int compareTo(Configuration c) {
        return diff(c);
    }

    public boolean equals(Object o) {
        return o instanceof Configuration && diff((Configuration) o) == 0;
    }

    public int hashCode() {
        return orientation + 31 * (uiMode + 31 * (densityDpi + 31 * screenWidthDp));
    }

    public String toString() {
        return "{" + fontScale + " " + locale + " sw" + smallestScreenWidthDp + "dp w" + screenWidthDp + "dp h" + screenHeightDp + "dp " + densityDpi + "dpi}";
    }
}
