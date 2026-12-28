package android.app;

public class UiModeManager {
    public static final int MODE_NIGHT_AUTO = 0, MODE_NIGHT_NO = 1, MODE_NIGHT_YES = 2;

    public int getCurrentModeType() {
        return android.content.res.Configuration.UI_MODE_TYPE_NORMAL;
    }

    public int getNightMode() {
        return opti.Native.dark() ? MODE_NIGHT_YES : MODE_NIGHT_NO;
    }

    public void setNightMode(int m) {}
    public void enableCarMode(int flags) {}
    public void disableCarMode(int flags) {}
}
