package android.content.pm;

import android.graphics.drawable.Drawable;

public class ResolveInfo implements android.os.Parcelable {
    public ActivityInfo activityInfo;
    public ServiceInfo serviceInfo;
    public ProviderInfo providerInfo;
    public android.content.IntentFilter filter;
    public int priority, preferredOrder, match, labelRes, icon, specificIndex = -1;
    public boolean isDefault;
    public CharSequence nonLocalizedLabel;
    public String resolvePackageName;

    private ComponentInfo info() {
        return activityInfo != null ? activityInfo : serviceInfo != null ? serviceInfo : providerInfo;
    }

    public CharSequence loadLabel(PackageManager m) {
        return nonLocalizedLabel != null ? nonLocalizedLabel : labelRes != 0 ? opti.Packages.resources().getText(labelRes) : info().loadLabel(m);
    }

    public Drawable loadIcon(PackageManager m) {
        return info().loadIcon(m);
    }

    public final int getIconResource() {
        return icon != 0 ? icon : info().getIconResource();
    }

    public static class DisplayNameComparator implements java.util.Comparator<ResolveInfo> {
        private final PackageManager m;

        public DisplayNameComparator(PackageManager m) {
            this.m = m;
        }

        public final int compare(ResolveInfo a, ResolveInfo b) {
            return a.loadLabel(m).toString().compareToIgnoreCase(b.loadLabel(m).toString());
        }
    }

    public String toString() {
        return "ResolveInfo{" + info().name + "}";
    }
}
