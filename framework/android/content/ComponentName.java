package android.content;

import android.os.Parcel;

public final class ComponentName implements android.os.Parcelable, Cloneable, Comparable<ComponentName> {
    public static final Creator<ComponentName> CREATOR = new Creator<ComponentName>() {
        public ComponentName createFromParcel(Parcel p) {
            return new ComponentName(p);
        }

        public ComponentName[] newArray(int n) {
            return new ComponentName[n];
        }
    };

    private final String pkg, cls;

    public ComponentName(String pkg, String cls) {
        if (pkg == null) throw new NullPointerException("package name is null");
        if (cls == null) throw new NullPointerException("class name is null");
        this.pkg = pkg;
        this.cls = cls;
    }

    public ComponentName(Context c, String cls) {
        this(c.getPackageName(), cls);
    }

    public ComponentName(Context c, Class<?> cls) {
        this(c.getPackageName(), cls.getName());
    }

    public ComponentName(Parcel p) {
        this(p.readString(), p.readString());
    }

    public static ComponentName createRelative(String pkg, String cls) {
        return new ComponentName(pkg, cls.startsWith(".") ? pkg + cls : cls);
    }

    public static ComponentName createRelative(Context c, String cls) {
        return createRelative(c.getPackageName(), cls);
    }

    public ComponentName clone() {
        return this;
    }

    public String getPackageName() {
        return pkg;
    }

    public String getClassName() {
        return cls;
    }

    public String getShortClassName() {
        return cls.startsWith(pkg + ".") ? cls.substring(pkg.length()) : cls;
    }

    public String flattenToString() {
        return pkg + "/" + cls;
    }

    public String flattenToShortString() {
        return pkg + "/" + getShortClassName();
    }

    public static ComponentName unflattenFromString(String s) {
        int i = s.indexOf('/');
        return i < 0 || i + 1 >= s.length() ? null : createRelative(s.substring(0, i), s.substring(i + 1));
    }

    public String toShortString() {
        return "{" + flattenToString() + "}";
    }

    public String toString() {
        return "ComponentInfo" + toShortString();
    }

    public boolean equals(Object o) {
        return o instanceof ComponentName && ((ComponentName) o).pkg.equals(pkg) && ((ComponentName) o).cls.equals(cls);
    }

    public int hashCode() {
        return pkg.hashCode() + cls.hashCode();
    }

    public int compareTo(ComponentName o) {
        return pkg.equals(o.pkg) ? cls.compareTo(o.cls) : pkg.compareTo(o.pkg);
    }

    public void writeToParcel(Parcel p, int flags) {
        p.writeString(pkg);
        p.writeString(cls);
    }

    public static void writeToParcel(ComponentName c, Parcel p) {
        if (c == null) p.writeString(null);
        else c.writeToParcel(p, 0);
    }
}
