package android.content.pm;

public class PackageInfo implements android.os.Parcelable {
    public static final int REQUESTED_PERMISSION_GRANTED = 2;

    public String packageName, versionName, sharedUserId;
    public int versionCode, installLocation = -1;
    public long firstInstallTime, lastUpdateTime;
    public ApplicationInfo applicationInfo;
    public ActivityInfo[] activities, receivers;
    public ServiceInfo[] services;
    public ProviderInfo[] providers;
    public String[] requestedPermissions;
    public int[] requestedPermissionsFlags, gids;
    public PermissionInfo[] permissions;
    public FeatureInfo[] reqFeatures;
    public Signature[] signatures;

    public long getLongVersionCode() {
        return versionCode;
    }
}
