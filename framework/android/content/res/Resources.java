package android.content.res;

import android.graphics.drawable.Drawable;
import android.util.AttributeSet;
import android.util.DisplayMetrics;
import android.util.TypedValue;
import java.io.ByteArrayInputStream;
import java.io.InputStream;
import opti.Attrs;
import opti.Drawables;
import opti.Native;
import opti.Xml;
import opti.XmlReader;

public class Resources {
    public static class NotFoundException extends RuntimeException {
        public NotFoundException() {}

        public NotFoundException(String s) {
            super(s);
        }

        public NotFoundException(String s, Exception cause) {
            super(s, cause);
        }
    }

    public final class Theme {
        private int id;
        /** For opti.Theme. */
        public opti.Theme opti$look;

        /** The number opti.Native knows it by. */
        public int opti$id() {
            return id;
        }

        public void applyStyle(int style, boolean force) {
            if (style != 0) id = Native.theme(id, style, force);
        }

        public void setTo(Theme t) {
            id = t.id;
        }

        public Resources getResources() {
            return Resources.this;
        }

        public boolean resolveAttribute(int attr, TypedValue out, boolean resolve) {
            String s = Native.themeAttr(id, attr);
            if (s == null) return false;
            out.opti$set(s);
            return true;
        }

        public TypedArray obtainStyledAttributes(int[] attrs) {
            return obtainStyledAttributes(null, attrs, 0, 0);
        }

        public TypedArray obtainStyledAttributes(int style, int[] attrs) {
            return obtainStyledAttributes(null, attrs, 0, style);
        }

        public TypedArray obtainStyledAttributes(AttributeSet set, int[] attrs, int defAttr, int defStyle) {
            Attrs a = Attrs.from(set), s = defAttr == 0 && defStyle == 0 ? null : Attrs.of(id, defAttr, defStyle);
            String[] v = new String[attrs.length];
            for (int i = 0; i < v.length; i++) {
                if (a != null) v[i] = a.raw(attrs[i]);
                if (v[i] == null && s != null) v[i] = s.raw(attrs[i]);
                if (v[i] == null) v[i] = Native.themeAttr(id, attrs[i]);
            }
            return new TypedArray(Resources.this, v, id);
        }

        public Drawable getDrawable(int id) {
            return Resources.this.getDrawable(id, this);
        }

        public int getChangingConfigurations() {
            return 0;
        }

        public void rebase() {}
    }

    private static final Resources SYSTEM = new Resources();

    private final DisplayMetrics metrics = new DisplayMetrics();
    private final AssetManager assets = new AssetManager();
    private Theme base;

    public Resources() {}

    public Resources(AssetManager a, DisplayMetrics m, Configuration c) {}

    public static Resources getSystem() {
        return SYSTEM;
    }

    public final Theme newTheme() {
        return new Theme();
    }

    /** What the application itself is in; for resources loaded without a theme. */
    public Theme opti$base() {
        if (base == null) {
            base = newTheme();
            base.applyStyle(Native.appTheme(), true);
        }
        return base;
    }

    public final AssetManager getAssets() {
        return assets;
    }

    public DisplayMetrics getDisplayMetrics() {
        DisplayMetrics m = metrics;
        m.density = m.scaledDensity = Native.density();
        m.xdpi = m.ydpi = 160 * m.density;
        m.densityDpi = Math.round(m.xdpi);
        m.widthPixels = opti.Host.width;
        m.heightPixels = opti.Host.height;
        return m;
    }

    public Configuration getConfiguration() {
        DisplayMetrics m = getDisplayMetrics();
        Configuration c = new Configuration();
        c.screenWidthDp = (int) (m.widthPixels / m.density);
        c.screenHeightDp = (int) (m.heightPixels / m.density);
        c.smallestScreenWidthDp = Math.min(c.screenWidthDp, c.screenHeightDp);
        c.orientation = c.screenWidthDp > c.screenHeightDp ? Configuration.ORIENTATION_LANDSCAPE : Configuration.ORIENTATION_PORTRAIT;
        c.densityDpi = m.densityDpi;
        return c;
    }

    // Language and size are the system's.
    public void updateConfiguration(Configuration c, DisplayMetrics m) {}

    private static NotFoundException missing(int id, String as) {
        return new NotFoundException("Resource ID #0x" + Integer.toHexString(id) + " as " + as);
    }

    private static String value(int id, String types, String as) {
        String v = Native.resource(id);
        if (v == null || types.indexOf(v.charAt(0)) < 0) throw missing(id, as);
        return Attrs.body(v);
    }

    public String getString(int id) {
        return value(id, "sidfb", "string");
    }

    public String getString(int id, Object... args) {
        return String.format(getString(id), args);
    }

    public CharSequence getText(int id) {
        return opti.Html.resource(getString(id));
    }

    public CharSequence getText(int id, CharSequence other) {
        String v = Native.resource(id);
        return v == null || v.charAt(0) != 's' ? other : getText(id);
    }

    public String[] getStringArray(int id) {
        String[] v = Native.array(id);
        if (v == null) throw missing(id, "array");
        String[] out = new String[v.length / 2];
        for (int i = 0; i < out.length; i++) out[i] = Attrs.body(v[i * 2 + 1]);
        return out;
    }

    public CharSequence[] getTextArray(int id) {
        String[] v = getStringArray(id);
        CharSequence[] out = new CharSequence[v.length];
        for (int i = 0; i < v.length; i++) out[i] = opti.Html.resource(v[i]);
        return out;
    }

    public int[] getIntArray(int id) {
        String[] v = getStringArray(id);
        int[] out = new int[v.length];
        for (int i = 0; i < out.length; i++) out[i] = Integer.parseInt(v[i]);
        return out;
    }

    public TypedArray obtainTypedArray(int id) {
        String[] v = Native.array(id);
        if (v == null) throw missing(id, "array");
        String[] out = new String[v.length / 2];
        for (int i = 0; i < out.length; i++) out[i] = v[i * 2 + 1];
        return new TypedArray(this, out, opti$base().id);
    }

    public TypedArray obtainAttributes(AttributeSet set, int[] attrs) {
        Attrs a = Attrs.from(set);
        String[] v = new String[attrs.length];
        for (int i = 0; i < v.length && a != null; i++) v[i] = a.raw(attrs[i]);
        return new TypedArray(this, v, 0);
    }

    /** Which form a number takes: 4 is "other", 6 "one", 8 "few", 9 "many", as the resource table counts them. */
    private static int quantity(int n) {
        n = Math.abs(n);
        if (!Native.language().equals("ru")) return n == 1 ? 6 : 4;
        int d = n % 10, h = n % 100;
        if (d == 1 && h != 11) return 6;
        return d >= 2 && d <= 4 && (h < 12 || h > 14) ? 8 : 9;
    }

    public String getQuantityString(int id, int n) {
        String[] v = Native.array(id);
        if (v == null) throw missing(id, "plurals");
        String other = "";
        for (int i = 0; i < v.length; i += 2) {
            if (v[i].equals(String.valueOf(quantity(n)))) return Attrs.body(v[i + 1]);
            if (v[i].equals("4")) other = Attrs.body(v[i + 1]);
        }
        return other;
    }

    public CharSequence getQuantityText(int id, int n) {
        return getQuantityString(id, n);
    }

    public String getQuantityString(int id, int n, Object... args) {
        return String.format(getQuantityString(id, n), args);
    }

    public int getColor(int id) {
        return getColor(id, null);
    }

    public int getColor(int id, Theme t) {
        String v = Native.resource(id);
        if (v == null) throw missing(id, "color");
        return v.startsWith("r:") ? Drawables.color(id, theme(t), 0) : Integer.parseInt(value(id, "ci", "color"));
    }

    public ColorStateList getColorStateList(int id) {
        return getColorStateList(id, null);
    }

    public ColorStateList getColorStateList(int id, Theme t) {
        ColorStateList c = Drawables.colors(id, theme(t));
        if (c == null) throw missing(id, "color state list");
        return c;
    }

    private int theme(Theme t) {
        return (t == null ? opti$base() : t).id;
    }

    public int getInteger(int id) {
        return Integer.parseInt(value(id, "i", "integer"));
    }

    public boolean getBoolean(int id) {
        return !value(id, "bi", "bool").equals("0");
    }

    public float getDimension(int id) {
        return Float.parseFloat(value(id, "d", "dimension"));
    }

    public int getDimensionPixelSize(int id) {
        float v = getDimension(id);
        int n = Math.round(v);
        return n != 0 || v == 0 ? n : v > 0 ? 1 : -1;
    }

    public int getDimensionPixelOffset(int id) {
        return (int) getDimension(id);
    }

    public float getFloat(int id) {
        return Float.parseFloat(value(id, "f", "float"));
    }

    public float getFraction(int id, int base, int parent) {
        float f = Float.parseFloat(value(id, "p", "fraction"));
        return f > 500 ? (f - 1000) * parent : f * base;
    }

    public Drawable getDrawable(int id) {
        return getDrawable(id, null);
    }

    public Drawable getDrawable(int id, Theme t) {
        Drawable d = Drawables.load(id, theme(t));
        if (d == null) throw missing(id, "drawable");
        return d;
    }

    public Drawable getDrawableForDensity(int id, int density) {
        return getDrawable(id, null);
    }

    public Drawable getDrawableForDensity(int id, int density, Theme t) {
        return getDrawable(id, t);
    }

    private XmlResourceParser xml(int id, String as) {
        Xml x = Xml.load(id, opti$base().id);
        if (x == null) throw missing(id, as);
        return new XmlReader(x);
    }

    public XmlResourceParser getXml(int id) {
        return xml(id, "xml");
    }

    public XmlResourceParser getLayout(int id) {
        return xml(id, "layout");
    }

    public XmlResourceParser getAnimation(int id) {
        return xml(id, "animation");
    }

    public InputStream openRawResource(int id) {
        String path = Native.file(id);
        byte[] b = path == null ? null : Native.zipRead(path);
        if (b == null) throw missing(id, "raw");
        return new ByteArrayInputStream(b);
    }

    public InputStream openRawResource(int id, TypedValue v) {
        getValue(id, v, true);
        return openRawResource(id);
    }

    public void getValue(int id, TypedValue out, boolean resolve) {
        String v = Native.resource(id);
        if (v == null) throw missing(id, "value");
        out.opti$set(v);
        if (out.resourceId == 0) out.resourceId = id;
    }

    public void getValue(String name, TypedValue out, boolean resolve) {
        getValue(getIdentifier(name, "string", null), out, resolve);
    }

    public int getIdentifier(String name, String type, String pkg) {
        if (name == null) throw new NullPointerException("name is null");
        int colon = name.indexOf(':'), slash = name.indexOf('/');
        if (colon >= 0) pkg = name.substring(0, colon);
        if (slash >= 0) type = name.substring(colon + 1, slash);
        name = name.substring(Math.max(colon, slash) + 1);
        return Native.resourceId("android".equals(pkg) ? "android:" + name : name, type == null ? "string" : type);
    }

    public String getResourceEntryName(int id) {
        String n = Native.resourceName(id);
        if (n == null) throw missing(id, "name");
        return n.substring(n.indexOf('/') + 1);
    }

    public String getResourceTypeName(int id) {
        String n = Native.resourceName(id);
        if (n == null) throw missing(id, "name");
        return n.substring(0, n.indexOf('/'));
    }

    public String getResourcePackageName(int id) {
        if (Native.resourceName(id) == null) throw missing(id, "name");
        return id >>> 24 == 1 ? "android" : Native.packageName();
    }

    public String getResourceName(int id) {
        return getResourcePackageName(id) + ":" + Native.resourceName(id);
    }

    public final void flushLayoutCache() {}
    public final void finishPreloading() {}
}
