package opti;

import android.Manifest;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.ActivityInfo;
import android.content.pm.ApplicationInfo;
import android.content.pm.ComponentInfo;
import android.content.pm.PackageInfo;
import android.content.pm.PackageItemInfo;
import android.content.pm.PackageManager;
import android.content.pm.ProviderInfo;
import android.content.pm.ResolveInfo;
import android.content.pm.ServiceInfo;
import android.content.res.Resources;
import android.net.Uri;
import android.os.Bundle;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;

/** The manifest of this app. */
public final class Packages {
    /** An activity, a service, a receiver or a provider. */
    public static final class Part {
        public String kind, name;
        public ComponentInfo info;
        /** As the manifest says; an app may change it. */
        public boolean enabled;
        final ArrayList<IntentFilter> filters = new ArrayList<IntentFilter>();
        final ArrayList<Attrs> looks = new ArrayList<Attrs>();
    }

    public static final class Match {
        public final Part part;
        final int filter, how;

        Match(Part p, int filter, int how) {
            part = p;
            this.filter = filter;
            this.how = how;
        }

        public ResolveInfo info() {
            ResolveInfo r = new ResolveInfo();
            if (part.info instanceof ActivityInfo) r.activityInfo = (ActivityInfo) part.info;
            else if (part.info instanceof ServiceInfo) r.serviceInfo = (ServiceInfo) part.info;
            else r.providerInfo = (ProviderInfo) part.info;
            r.resolvePackageName = part.info.packageName;
            r.match = how;
            if (filter < 0) return r;
            r.filter = part.filters.get(filter);
            r.priority = r.filter.getPriority();
            r.isDefault = r.filter.hasCategory(Intent.CATEGORY_DEFAULT);
            Attrs a = part.looks.get(filter);
            r.labelRes = resource(a, "label");
            if (r.labelRes == 0) r.nonLocalizedLabel = a.str("label");
            r.icon = a.ref("icon");
            return r;
        }
    }

    private static final ArrayList<Part> parts = new ArrayList<Part>();
    private static final ArrayList<String> permissions = new ArrayList<String>();
    private static ApplicationInfo app;
    private static int version = 1;
    private static String versionName;

    private Packages() {}

    public static Resources resources() {
        return Resources.getSystem();
    }

    /** The resource behind a value, also when it is a string. */
    private static int resource(Attrs a, String name) {
        String s = a.raw(name);
        return s == null ? 0 : Attrs.source(s);
    }

    private static void load() {
        if (app != null) return;
        app = new ApplicationInfo();
        app.packageName = app.processName = Native.packageName();
        app.dataDir = Files.home();
        app.nativeLibraryDir = app.dataDir + "/lib";
        app.sourceDir = app.publicSourceDir = app.dataDir + "/base.apk";
        app.uid = android.os.Process.myUid();
        app.flags = ApplicationInfo.FLAG_HAS_CODE | ApplicationInfo.FLAG_INSTALLED | ApplicationInfo.FLAG_ALLOW_BACKUP;
        app.nonLocalizedLabel = app.packageName;
        Xml m = Xml.read(Native.manifest(), 0);
        if (m == null) return;
        version = m.attrs.num("versionCode", 1);
        versionName = m.attrs.str("versionName");
        for (Xml x : m.children) {
            if (x.name.equals("uses-permission")) {
                permissions.add(x.attrs.str("name"));
            } else if (x.name.equals("uses-sdk")) {
                app.minSdkVersion = app.targetSdkVersion = x.attrs.num("minSdkVersion", 1);
                app.targetSdkVersion = x.attrs.num("targetSdkVersion", app.minSdkVersion);
            } else if (x.name.equals("application")) {
                look(app, x);
                app.className = app.name = name(x.attrs.str("name"));
                app.theme = x.attrs.ref("theme");
                if (x.attrs.bool("debuggable", false)) app.flags |= ApplicationInfo.FLAG_DEBUGGABLE;
                for (Xml i : x.children) part(i);
            }
        }
    }

    private static String name(String s) {
        return s == null ? null : s.startsWith(".") ? app.packageName + s : s.indexOf('.') < 0 ? app.packageName + "." + s : s;
    }

    private static void look(PackageItemInfo i, Xml x) {
        i.packageName = app.packageName;
        i.labelRes = resource(x.attrs, "label");
        if (i.labelRes == 0 && x.attrs.has("label")) i.nonLocalizedLabel = x.attrs.str("label");
        i.icon = x.attrs.ref("icon");
        i.logo = x.attrs.ref("logo");
        for (Xml m : x.children) {
            if (!m.name.equals("meta-data") || m.attrs.str("name") == null) continue;
            if (i.metaData == null) i.metaData = new Bundle();
            String k = m.attrs.str("name"), v = m.attrs.raw("value");
            if (m.attrs.raw("resource") != null) i.metaData.putInt(k, resource(m.attrs, "resource"));
            else if (v == null) continue;
            else if (Attrs.is(v, "b")) i.metaData.putBoolean(k, m.attrs.bool("value", false));
            else if (Attrs.is(v, "ic")) i.metaData.putInt(k, m.attrs.num("value", 0));
            else if (Attrs.is(v, "f")) i.metaData.putFloat(k, m.attrs.real("value", 0));
            else i.metaData.putString(k, m.attrs.str("value"));
        }
    }

    private static void part(Xml x) {
        boolean alias = x.name.equals("activity-alias");
        Part p = new Part();
        p.kind = alias ? "activity" : x.name;
        Attrs a = x.attrs;
        if (p.kind.equals("activity") || p.kind.equals("receiver")) {
            ActivityInfo i = new ActivityInfo();
            i.theme = a.ref("theme");
            i.launchMode = a.num("launchMode", 0);
            i.configChanges = a.num("configChanges", 0);
            i.screenOrientation = a.num("screenOrientation", -1);
            i.softInputMode = a.num("windowSoftInputMode", 0);
            i.parentActivityName = name(a.str("parentActivityName"));
            i.taskAffinity = a.str("taskAffinity");
            i.targetActivity = name(a.str("targetActivity"));
            Part t = alias ? find("activity", i.targetActivity) : null;
            if (t != null && i.theme == 0) i.theme = ((ActivityInfo) t.info).theme;
            p.info = i;
        } else if (p.kind.equals("service")) {
            p.info = new ServiceInfo();
        } else if (p.kind.equals("provider")) {
            ProviderInfo i = new ProviderInfo();
            i.authority = a.str("authorities");
            i.initOrder = a.num("initOrder", 0);
            i.grantUriPermissions = a.bool("grantUriPermissions", false);
            p.info = i;
        } else {
            return;
        }
        look(p.info, x);
        p.name = p.info.name = name(a.str("name"));
        p.info.applicationInfo = app;
        p.info.processName = app.processName;
        p.enabled = p.info.enabled = a.bool("enabled", true);
        for (Xml f : x.children) {
            if (!f.name.equals("intent-filter")) continue;
            p.filters.add(filter(f));
            p.looks.add(f.attrs);
        }
        p.info.exported = a.bool("exported", !p.filters.isEmpty());
        parts.add(p);
    }

    private static IntentFilter filter(Xml x) {
        IntentFilter f = new IntentFilter();
        f.setPriority(x.attrs.num("priority", 0));
        for (Xml i : x.children) {
            Attrs a = i.attrs;
            if (i.name.equals("action")) f.addAction(a.str("name"));
            if (i.name.equals("category")) f.addCategory(a.str("name"));
            if (!i.name.equals("data")) continue;
            if (a.has("scheme")) f.addDataScheme(a.str("scheme"));
            if (a.has("host")) f.addDataAuthority(a.str("host"), a.str("port"));
            if (a.has("path")) f.addDataPath(a.str("path"), 0);
            if (a.has("pathPrefix")) f.addDataPath(a.str("pathPrefix"), 1);
            if (a.has("pathPattern")) f.addDataPath(a.str("pathPattern"), 2);
            try {
                if (a.has("mimeType")) f.addDataType(a.str("mimeType"));
            } catch (IntentFilter.MalformedMimeTypeException e) {
                android.util.Log.w("Packages", "strange type " + e.getMessage());
            }
        }
        return f;
    }

    public static ApplicationInfo app() {
        load();
        return app;
    }

    public static PackageInfo info(int flags) {
        load();
        PackageInfo i = new PackageInfo();
        i.packageName = app.packageName;
        i.versionCode = version;
        i.versionName = versionName;
        i.applicationInfo = app;
        i.firstInstallTime = i.lastUpdateTime = new java.io.File(app.dataDir).lastModified();
        if ((flags & PackageManager.GET_ACTIVITIES) != 0) i.activities = infos("activity").toArray(new ActivityInfo[0]);
        if ((flags & PackageManager.GET_RECEIVERS) != 0) i.receivers = infos("receiver").toArray(new ActivityInfo[0]);
        if ((flags & PackageManager.GET_SERVICES) != 0) i.services = infos("service").toArray(new ServiceInfo[0]);
        if ((flags & PackageManager.GET_PROVIDERS) != 0) i.providers = infos("provider").toArray(new ProviderInfo[0]);
        if ((flags & PackageManager.GET_SIGNATURES) != 0) i.signatures = new android.content.pm.Signature[0];
        if ((flags & PackageManager.GET_PERMISSIONS) != 0) {
            i.requestedPermissions = permissions.toArray(new String[0]);
            i.requestedPermissionsFlags = new int[permissions.size()];
            for (int k = 0; k < permissions.size(); k++) if (granted(permissions.get(k)) == 0) i.requestedPermissionsFlags[k] = PackageInfo.REQUESTED_PERMISSION_GRANTED;
        }
        return i;
    }

    private static ArrayList<ComponentInfo> infos(String kind) {
        ArrayList<ComponentInfo> l = new ArrayList<ComponentInfo>();
        for (Part p : parts(kind)) l.add(p.info);
        return l;
    }

    public static ArrayList<Part> parts(String kind) {
        load();
        ArrayList<Part> l = new ArrayList<Part>();
        for (Part p : parts) if (kind == null || p.kind.equals(kind)) l.add(p);
        return l;
    }

    public static Part find(String kind, String name) {
        load();
        for (Part p : parts) if (p.name.equals(name) && (kind == null || p.kind.equals(kind))) return p;
        return null;
    }

    /** Granted is what the manifest asks for and the system has at all. */
    public static int granted(String name) {
        boolean has = name.equals(Manifest.permission.INTERNET) || name.equals(Manifest.permission.ACCESS_NETWORK_STATE) || name.equals(Manifest.permission.VIBRATE) || name.equals("android.permission.WAKE_LOCK");
        return has && Native.asksFor(name) ? PackageManager.PERMISSION_GRANTED : PackageManager.PERMISSION_DENIED;
    }

    /** What the intent is for, the best first. */
    public static ArrayList<Match> match(String kind, Intent i, boolean byDefault) {
        load();
        ArrayList<Match> l = new ArrayList<Match>();
        if (i.getComponent() != null) {
            Part p = find(kind, i.getComponent().getClassName());
            if (p != null && i.getComponent().getPackageName().equals(app.packageName)) l.add(new Match(p, -1, 0));
            return l;
        }
        if (i.getPackage() != null && !i.getPackage().equals(app.packageName)) return l;
        for (Part p : parts) {
            if (!p.kind.equals(kind) || !p.info.enabled) continue;
            int best = -1, how = 0;
            for (int k = 0; k < p.filters.size(); k++) {
                IntentFilter f = p.filters.get(k);
                int m = f.match(null, i, false, null);
                if (m <= how || byDefault && !f.hasCategory(Intent.CATEGORY_DEFAULT)) continue;
                best = k;
                how = m;
            }
            if (best >= 0) l.add(new Match(p, best, how));
        }
        Collections.sort(l, new Comparator<Match>() {
            public int compare(Match a, Match b) {
                int x = a.part.filters.get(a.filter).getPriority(), y = b.part.filters.get(b.filter).getPriority();
                return x != y ? Integer.compare(y, x) : Integer.compare(b.how, a.how);
            }
        });
        return l;
    }

    /** An &lt;intent&gt; in an XML resource. */
    public static Intent intent(Resources r, org.xmlpull.v1.XmlPullParser p) {
        XmlReader x = (XmlReader) p;
        Xml e = x.element();
        Attrs a = e.attrs;
        Intent i = new Intent(a.str("action"));
        String data = a.str("data"), cls = a.str("targetClass"), pkg = a.str("targetPackage");
        i.setDataAndType(data == null ? null : Uri.parse(data), a.str("mimeType"));
        if (cls != null) i.setClassName(pkg == null ? Native.packageName() : pkg, cls);
        for (Xml c : e.children) {
            if (c.name.equals("category")) i.addCategory(c.attrs.str("name"));
            if (!c.name.equals("extra")) continue;
            String k = c.attrs.str("name"), v = c.attrs.raw("value");
            if (Attrs.is(v, "b")) i.putExtra(k, c.attrs.bool("value", false));
            else if (Attrs.is(v, "ic")) i.putExtra(k, c.attrs.num("value", 0));
            else if (Attrs.is(v, "f")) i.putExtra(k, c.attrs.real("value", 0));
            else i.putExtra(k, c.attrs.str("value"));
        }
        x.skip();
        return i;
    }
}
