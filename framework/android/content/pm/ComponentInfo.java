package android.content.pm;

public class ComponentInfo extends PackageItemInfo {
    public ApplicationInfo applicationInfo;
    public String processName;
    public boolean enabled = true, exported, directBootAware;
    public int descriptionRes;

    public ComponentInfo() {}

    public ComponentInfo(ComponentInfo o) {
        super(o);
        applicationInfo = o.applicationInfo;
        processName = o.processName;
        enabled = o.enabled;
        exported = o.exported;
    }

    public boolean isEnabled() {
        return enabled && applicationInfo.enabled;
    }

    public CharSequence loadLabel(PackageManager m) {
        return nonLocalizedLabel != null || labelRes != 0 ? super.loadLabel(m) : applicationInfo.loadLabel(m);
    }

    public android.graphics.drawable.Drawable loadIcon(PackageManager m) {
        return icon != 0 ? super.loadIcon(m) : applicationInfo.loadIcon(m);
    }

    public final int getIconResource() {
        return icon != 0 ? icon : applicationInfo.icon;
    }
}
