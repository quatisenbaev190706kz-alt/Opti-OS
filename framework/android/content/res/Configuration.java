package android.content.res;

import java.util.Locale;

public final class Configuration {
    public static final int ORIENTATION_PORTRAIT = 1;
    public static final int ORIENTATION_LANDSCAPE = 2;
    public static final int UI_MODE_NIGHT_MASK = 0x30;
    public static final int UI_MODE_NIGHT_NO = 0x10;
    public static final int UI_MODE_NIGHT_YES = 0x20;

    public int orientation = ORIENTATION_PORTRAIT;
    public int uiMode = 1 | (opti.Native.dark() ? UI_MODE_NIGHT_YES : UI_MODE_NIGHT_NO);
    public int screenWidthDp, screenHeightDp, densityDpi;
    public float fontScale = 1;
    public Locale locale = Locale.getDefault();
}
