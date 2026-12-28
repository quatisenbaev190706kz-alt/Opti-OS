package android.content.pm;

public class ApplicationInfo extends PackageItemInfo implements android.os.Parcelable {
    public static final int FLAG_SYSTEM = 1, FLAG_DEBUGGABLE = 2, FLAG_HAS_CODE = 4, FLAG_PERSISTENT = 8, FLAG_ALLOW_BACKUP = 0x8000, FLAG_INSTALLED = 0x800000, FLAG_UPDATED_SYSTEM_APP = 0x80;
    public static final int FLAG_LARGE_HEAP = 0x100000, FLAG_SUPPORTS_RTL = 0x400000, FLAG_EXTERNAL_STORAGE = 0x40000;

    public String className, processName, taskAffinity, permission, sourceDir, publicSourceDir, dataDir, deviceProtectedDataDir, nativeLibraryDir, backupAgentName, manageSpaceActivityName;
    public String[] splitSourceDirs, sharedLibraryFiles;
    public int flags, targetSdkVersion = 1, minSdkVersion = 1, uid, theme, descriptionRes, uiOptions, category = -1;
    public boolean enabled = true;

    public ApplicationInfo() {}

    public ApplicationInfo(ApplicationInfo o) {
        super(o);
        className = o.className;
        processName = o.processName;
        sourceDir = publicSourceDir = o.sourceDir;
        dataDir = o.dataDir;
        nativeLibraryDir = o.nativeLibraryDir;
        flags = o.flags;
        targetSdkVersion = o.targetSdkVersion;
        minSdkVersion = o.minSdkVersion;
        uid = o.uid;
        theme = o.theme;
    }

    public CharSequence loadDescription(PackageManager m) {
        return descriptionRes == 0 ? null : opti.Packages.resources().getText(descriptionRes);
    }
}
