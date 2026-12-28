package android.content.pm;

import android.content.ComponentName;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.res.Resources;
import android.graphics.drawable.Drawable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import opti.Packages;

/** Knows this app; the others stay hidden from it. */
public abstract class PackageManager {
    public static final int PERMISSION_GRANTED = 0, PERMISSION_DENIED = -1;
    public static final int GET_ACTIVITIES = 1, GET_RECEIVERS = 2, GET_SERVICES = 4, GET_PROVIDERS = 8, GET_SIGNATURES = 0x40, GET_RESOLVED_FILTER = 0x40, GET_META_DATA = 0x80;
    public static final int GET_SHARED_LIBRARY_FILES = 0x400, GET_PERMISSIONS = 0x1000, GET_CONFIGURATIONS = 0x4000, MATCH_DEFAULT_ONLY = 0x10000, MATCH_ALL = 0x20000;
    public static final int COMPONENT_ENABLED_STATE_DEFAULT = 0, COMPONENT_ENABLED_STATE_ENABLED = 1, COMPONENT_ENABLED_STATE_DISABLED = 2, DONT_KILL_APP = 1;
    public static final int SIGNATURE_MATCH = 0, SIGNATURE_NO_MATCH = -3, SIGNATURE_UNKNOWN_PACKAGE = -4;
    public static final String FEATURE_TOUCHSCREEN = "android.hardware.touchscreen", FEATURE_CAMERA = "android.hardware.camera", FEATURE_WIFI = "android.hardware.wifi";

    public static class NameNotFoundException extends android.util.AndroidException {
        public NameNotFoundException() {}

        public NameNotFoundException(String s) {
            super(s);
        }
    }

    private static void own(String pkg) throws NameNotFoundException {
        if (!opti.Native.packageName().equals(pkg)) throw new NameNotFoundException(pkg);
    }

    public PackageInfo getPackageInfo(String pkg, int flags) throws NameNotFoundException {
        own(pkg);
        return Packages.info(flags);
    }

    public ApplicationInfo getApplicationInfo(String pkg, int flags) throws NameNotFoundException {
        own(pkg);
        return Packages.app();
    }

    private static ComponentInfo part(String kind, ComponentName c) throws NameNotFoundException {
        own(c.getPackageName());
        Packages.Part p = Packages.find(kind, c.getClassName());
        if (p == null) throw new NameNotFoundException(c.toString());
        return p.info;
    }

    public ActivityInfo getActivityInfo(ComponentName c, int flags) throws NameNotFoundException {
        return (ActivityInfo) part("activity", c);
    }

    public ActivityInfo getReceiverInfo(ComponentName c, int flags) throws NameNotFoundException {
        return (ActivityInfo) part("receiver", c);
    }

    public ServiceInfo getServiceInfo(ComponentName c, int flags) throws NameNotFoundException {
        return (ServiceInfo) part("service", c);
    }

    public ProviderInfo getProviderInfo(ComponentName c, int flags) throws NameNotFoundException {
        return (ProviderInfo) part("provider", c);
    }

    public PermissionInfo getPermissionInfo(String name, int flags) throws NameNotFoundException {
        throw new NameNotFoundException(name);
    }

    public List<PackageInfo> getInstalledPackages(int flags) {
        return new ArrayList<PackageInfo>(Collections.singletonList(Packages.info(flags)));
    }

    public List<ApplicationInfo> getInstalledApplications(int flags) {
        return new ArrayList<ApplicationInfo>(Collections.singletonList(Packages.app()));
    }

    private static List<ResolveInfo> query(String kind, Intent i, int flags) {
        List<ResolveInfo> l = new ArrayList<ResolveInfo>();
        for (Packages.Match m : Packages.match(kind, i, (flags & MATCH_DEFAULT_ONLY) != 0)) l.add(m.info());
        return l;
    }

    public List<ResolveInfo> queryIntentActivities(Intent i, int flags) {
        return query("activity", i, flags);
    }

    public List<ResolveInfo> queryIntentActivityOptions(ComponentName from, Intent[] first, Intent i, int flags) {
        return query("activity", i, flags);
    }

    public List<ResolveInfo> queryBroadcastReceivers(Intent i, int flags) {
        return query("receiver", i, flags);
    }

    public List<ResolveInfo> queryIntentServices(Intent i, int flags) {
        return query("service", i, flags);
    }

    public List<ResolveInfo> queryIntentContentProviders(Intent i, int flags) {
        return query("provider", i, flags);
    }

    public ResolveInfo resolveActivity(Intent i, int flags) {
        List<ResolveInfo> l = queryIntentActivities(i, flags);
        return l.isEmpty() ? null : l.get(0);
    }

    public ResolveInfo resolveService(Intent i, int flags) {
        List<ResolveInfo> l = queryIntentServices(i, flags);
        return l.isEmpty() ? null : l.get(0);
    }

    public ProviderInfo resolveContentProvider(String authority, int flags) {
        for (Packages.Part p : Packages.parts("provider")) if ((";" + ((ProviderInfo) p.info).authority + ";").contains(";" + authority + ";")) return (ProviderInfo) p.info;
        return null;
    }

    public Intent getLaunchIntentForPackage(String pkg) {
        Intent i = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
        ResolveInfo r = opti.Native.packageName().equals(pkg) ? resolveActivity(i, 0) : null;
        return r == null ? null : i.setComponent(new ComponentName(pkg, r.activityInfo.name)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
    }

    public int checkPermission(String name, String pkg) {
        return opti.Native.packageName().equals(pkg) ? Packages.granted(name) : PERMISSION_DENIED;
    }

    public int checkSignatures(String a, String b) {
        return a.equals(b) ? SIGNATURE_MATCH : SIGNATURE_UNKNOWN_PACKAGE;
    }

    public CharSequence getApplicationLabel(ApplicationInfo i) {
        return i.loadLabel(this);
    }

    public Drawable getApplicationIcon(ApplicationInfo i) {
        return i.loadIcon(this);
    }

    public Drawable getApplicationIcon(String pkg) throws NameNotFoundException {
        return getApplicationInfo(pkg, 0).loadIcon(this);
    }

    public Drawable getActivityIcon(ComponentName c) throws NameNotFoundException {
        return getActivityInfo(c, 0).loadIcon(this);
    }

    public Drawable getActivityIcon(Intent i) throws NameNotFoundException {
        ComponentName c = i.resolveActivity(this);
        if (c == null) throw new NameNotFoundException(i.toString());
        return getActivityIcon(c);
    }

    public Drawable getDefaultActivityIcon() {
        return Resources.getSystem().getDrawable(android.R.drawable.sym_def_app_icon);
    }

    public Drawable getDrawable(String pkg, int id, ApplicationInfo i) {
        return opti.Drawables.load(id, 0);
    }

    public CharSequence getText(String pkg, int id, ApplicationInfo i) {
        return Packages.resources().getText(id, null);
    }

    public android.content.res.XmlResourceParser getXml(String pkg, int id, ApplicationInfo i) {
        return Packages.resources().getXml(id);
    }

    public Resources getResourcesForApplication(String pkg) throws NameNotFoundException {
        own(pkg);
        return Packages.resources();
    }

    public Resources getResourcesForApplication(ApplicationInfo i) throws NameNotFoundException {
        return getResourcesForApplication(i.packageName);
    }

    public Resources getResourcesForActivity(ComponentName c) throws NameNotFoundException {
        return getResourcesForApplication(c.getPackageName());
    }

    public boolean hasSystemFeature(String name) {
        return name.startsWith("android.hardware.touchscreen") || name.equals("android.hardware.screen.portrait") || name.equals("android.hardware.faketouch");
    }

    public FeatureInfo[] getSystemAvailableFeatures() {
        FeatureInfo f = new FeatureInfo();
        f.name = FEATURE_TOUCHSCREEN;
        return new FeatureInfo[] {f};
    }

    public String[] getSystemSharedLibraryNames() {
        return new String[0];
    }

    public String getInstallerPackageName(String pkg) {
        return null;
    }

    public String[] getPackagesForUid(int uid) {
        return uid == android.os.Process.myUid() ? new String[] {opti.Native.packageName()} : null;
    }

    public String getNameForUid(int uid) {
        return uid == android.os.Process.myUid() ? opti.Native.packageName() : null;
    }

    public void setComponentEnabledSetting(ComponentName c, int state, int flags) {
        Packages.Part p = Packages.find(null, c.getClassName());
        if (p != null) p.info.enabled = state == COMPONENT_ENABLED_STATE_DEFAULT ? p.enabled : state == COMPONENT_ENABLED_STATE_ENABLED;
    }

    public int getComponentEnabledSetting(ComponentName c) {
        Packages.Part p = Packages.find(null, c.getClassName());
        return p == null || p.info.enabled == p.enabled ? COMPONENT_ENABLED_STATE_DEFAULT : p.info.enabled ? COMPONENT_ENABLED_STATE_ENABLED : COMPONENT_ENABLED_STATE_DISABLED;
    }

    public int getApplicationEnabledSetting(String pkg) {
        return COMPONENT_ENABLED_STATE_DEFAULT;
    }

    public void clearPackagePreferredActivities(String pkg) {}
    public void addPreferredActivity(IntentFilter f, int match, ComponentName[] set, ComponentName c) {}

    public boolean isSafeMode() {
        return false;
    }

    public boolean canRequestPackageInstalls() {
        return false;
    }

    public boolean isPermissionRevokedByPolicy(String name, String pkg) {
        return false;
    }
}
