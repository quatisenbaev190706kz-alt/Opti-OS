package android.content.pm;

public class ActivityInfo extends ComponentInfo implements android.os.Parcelable {
    public static final int LAUNCH_MULTIPLE = 0, LAUNCH_SINGLE_TOP = 1, LAUNCH_SINGLE_TASK = 2, LAUNCH_SINGLE_INSTANCE = 3;
    public static final int SCREEN_ORIENTATION_UNSPECIFIED = -1, SCREEN_ORIENTATION_LANDSCAPE = 0, SCREEN_ORIENTATION_PORTRAIT = 1, SCREEN_ORIENTATION_USER = 2, SCREEN_ORIENTATION_SENSOR = 4, SCREEN_ORIENTATION_NOSENSOR = 5;
    public static final int CONFIG_KEYBOARD_HIDDEN = 0x20, CONFIG_ORIENTATION = 0x80, CONFIG_SCREEN_SIZE = 0x400, CONFIG_LOCALE = 4, CONFIG_UI_MODE = 0x200;

    public int theme, launchMode, flags, configChanges, screenOrientation = SCREEN_ORIENTATION_UNSPECIFIED, softInputMode, documentLaunchMode, uiOptions;
    public String permission, taskAffinity, targetActivity, parentActivityName;

    public ActivityInfo() {}

    public ActivityInfo(ActivityInfo o) {
        super(o);
        theme = o.theme;
        launchMode = o.launchMode;
        flags = o.flags;
        configChanges = o.configChanges;
        screenOrientation = o.screenOrientation;
        softInputMode = o.softInputMode;
        parentActivityName = o.parentActivityName;
        targetActivity = o.targetActivity;
    }

    public final int getThemeResource() {
        return theme != 0 ? theme : applicationInfo.theme;
    }
}
