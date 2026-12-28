package android.content.pm;

import android.graphics.drawable.Drawable;
import android.os.Bundle;

public class PackageItemInfo {
    public String name, packageName;
    public int labelRes, icon, logo, banner;
    public CharSequence nonLocalizedLabel;
    public Bundle metaData;

    public PackageItemInfo() {}

    public PackageItemInfo(PackageItemInfo o) {
        name = o.name;
        packageName = o.packageName;
        labelRes = o.labelRes;
        icon = o.icon;
        logo = o.logo;
        nonLocalizedLabel = o.nonLocalizedLabel;
        metaData = o.metaData;
    }

    public CharSequence loadLabel(PackageManager m) {
        return nonLocalizedLabel != null ? nonLocalizedLabel : labelRes != 0 ? opti.Packages.resources().getText(labelRes) : name != null ? name : packageName;
    }

    public Drawable loadIcon(PackageManager m) {
        Drawable d = icon == 0 ? null : opti.Drawables.load(icon, 0);
        return d != null ? d : m.getDefaultActivityIcon();
    }

    public Drawable loadUnbadgedIcon(PackageManager m) {
        return loadIcon(m);
    }

    public Drawable loadLogo(PackageManager m) {
        return logo == 0 ? null : opti.Drawables.load(logo, 0);
    }

    public Drawable loadBanner(PackageManager m) {
        return null;
    }

    public android.content.res.XmlResourceParser loadXmlMetaData(PackageManager m, String key) {
        int id = metaData == null ? 0 : metaData.getInt(key);
        return id == 0 ? null : opti.Packages.resources().getXml(id);
    }

    public String toString() {
        return getClass().getSimpleName() + "{" + (name == null ? packageName : name) + "}";
    }
}
