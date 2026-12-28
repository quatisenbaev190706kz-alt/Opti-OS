package opti;

import android.content.Context;
import android.content.res.ColorStateList;
import android.util.AttributeSet;

/**
 * The attributes of one element of a compiled XML file. Each is a name, an id
 * and a value as opti.Native.xml gives it: a type letter, the resource the
 * value comes from if any, a colon, the value.
 */
public final class Attrs implements AttributeSet {
    private final String[] v;
    private final int from, n;
    /** The theme they were read with, for what they refer to. */
    public final int theme;
    /** What counts where these say nothing. */
    private Attrs style;

    public Attrs(String[] tokens, int from, int n, int theme) {
        v = tokens;
        this.from = from;
        this.n = n;
        this.theme = theme;
    }

    /** Those of a layout file, or null. */
    public static Attrs from(AttributeSet set) {
        return set instanceof Attrs ? (Attrs) set : set instanceof XmlReader ? ((XmlReader) set).attrs() : null;
    }

    /** Also what the theme says about views of a kind; null if nothing says anything. */
    public static Attrs of(Context c, AttributeSet set, int attr, int style) {
        Attrs a = from(set);
        if (attr == 0 && style == 0 || c == null) return a;
        Attrs b = of(c.getTheme().opti$id(), attr, style);
        if (a == null || b == null) return a == null ? b : a;
        Attrs r = new Attrs(a.v, a.from, a.n, a.theme);
        r.style = b;
        return r;
    }

    /** Those of the style in a theme's attribute, or else of the given one; null if there are none. */
    public static Attrs of(int theme, int attr, int style) {
        String[] s = Native.styled(theme, attr, style);
        return s == null ? null : new Attrs(s, 0, s.length / 3, theme);
    }

    /** Those of a style such as a text appearance; null if it is empty. */
    public static Attrs style(Context c, int style) {
        return of(c, null, 0, style);
    }

    /** Attributes of apps have ids of ten digits, the system's are shorter. */
    private String raw(String name) {
        for (int i = from; i < from + n * 3; i += 3) if (v[i].equals(name) && v[i + 1].length() < 10) return v[i + 2];
        return style == null ? null : style.raw(name);
    }

    /** The value of an attribute given by its id, or null. */
    public String raw(int id) {
        String s = String.valueOf(id);
        for (int i = from; i < from + n * 3; i += 3) if (v[i + 1].equals(s)) return v[i + 2];
        return style == null ? null : style.raw(id);
    }

    public static String body(String s) {
        return s.charAt(1) == ':' ? s.substring(2) : s.substring(s.indexOf(':') + 1);
    }

    /** The resource a value is or comes from, 0 if it stands for itself. */
    public static int source(String s) {
        if (s.charAt(0) == 'r') return Integer.parseInt(s.substring(2));
        return s.charAt(1) == ':' ? 0 : Integer.parseInt(s.substring(1, s.indexOf(':')));
    }

    static boolean is(String s, String types) {
        return s != null && types.indexOf(s.charAt(0)) >= 0;
    }

    public boolean has(String name) {
        return raw(name) != null;
    }

    public String str(String name) {
        String s = raw(name);
        return s == null || s.startsWith("r:") ? null : body(s);
    }

    /** A whole number, a colour, a flag or an enum. */
    public int num(String name, int other) {
        String s = raw(name);
        return is(s, "icb") ? Integer.parseInt(body(s)) : other;
    }

    public float real(String name, float other) {
        String s = raw(name);
        return is(s, "fdip") ? Float.parseFloat(body(s)) : other;
    }

    public int px(String name, int other) {
        return Math.round(real(name, other));
    }

    public boolean bool(String name, boolean other) {
        return num(name, other ? 1 : 0) != 0;
    }

    /** A reference to something that is not a plain value: a layout, a drawable, an id. */
    public int ref(String name) {
        String s = raw(name);
        return s == null || !s.startsWith("r:") ? 0 : source(s);
    }

    /** A colour, also when it is given by a list of colours for states. */
    public int color(String name, int other) {
        int r = ref(name);
        return r != 0 ? Drawables.color(r, theme, other) : num(name, other);
    }

    public ColorStateList colors(String name) {
        int r = ref(name);
        return r != 0 ? Drawables.colors(r, theme) : is(raw(name), "c") ? ColorStateList.valueOf(num(name, 0)) : null;
    }

    public int getAttributeCount() {
        return n;
    }

    public String getAttributeName(int i) {
        return v[from + i * 3];
    }

    public int getAttributeNameResource(int i) {
        return Integer.parseInt(v[from + i * 3 + 1]);
    }

    public String getAttributeNamespace(int i) {
        int id = getAttributeNameResource(i);
        return id == 0 ? "" : id >>> 24 == 1 ? "http://schemas.android.com/apk/res/android" : "http://schemas.android.com/apk/res-auto";
    }

    private int find(String namespace, String name) {
        boolean system = namespace != null && namespace.endsWith("/android");
        for (int i = 0; i < n; i++) {
            int len = v[from + i * 3 + 1].length();
            if (v[from + i * 3].equals(name) && (namespace == null || namespace.isEmpty() || (len > 1 && len < 10) == system)) return i;
        }
        return -1;
    }

    private String value(String namespace, String name) {
        int i = find(namespace, name);
        return i < 0 ? null : v[from + i * 3 + 2];
    }

    public String getAttributeValue(int i) {
        String s = v[from + i * 3 + 2];
        int r = source(s);
        return r != 0 ? "@" + r : s.startsWith("r:") ? null : s.startsWith("b") ? String.valueOf(s.endsWith("1")) : body(s);
    }

    public String getAttributeValue(String namespace, String name) {
        int i = find(namespace, name);
        return i < 0 ? null : getAttributeValue(i);
    }

    public int getAttributeIntValue(String namespace, String name, int other) {
        String s = value(namespace, name);
        return is(s, "icb") ? Integer.parseInt(body(s)) : other;
    }

    public int getAttributeIntValue(int i, int other) {
        String s = v[from + i * 3 + 2];
        return is(s, "icb") ? Integer.parseInt(body(s)) : other;
    }

    public int getAttributeUnsignedIntValue(String namespace, String name, int other) {
        return getAttributeIntValue(namespace, name, other);
    }

    public float getAttributeFloatValue(String namespace, String name, float other) {
        String s = value(namespace, name);
        return is(s, "fdi") ? Float.parseFloat(body(s)) : other;
    }

    public boolean getAttributeBooleanValue(String namespace, String name, boolean other) {
        return getAttributeIntValue(namespace, name, other ? 1 : 0) != 0;
    }

    public boolean getAttributeBooleanValue(int i, boolean other) {
        return getAttributeIntValue(i, other ? 1 : 0) != 0;
    }

    public int getAttributeResourceValue(String namespace, String name, int other) {
        String s = value(namespace, name);
        return s == null || source(s) == 0 ? other : source(s);
    }

    public int getAttributeResourceValue(int i, int other) {
        int r = source(v[from + i * 3 + 2]);
        return r == 0 ? other : r;
    }

    public int getAttributeListValue(String namespace, String name, String[] options, int other) {
        String s = value(namespace, name);
        for (int i = 0; s != null && i < options.length; i++) if (options[i].equals(body(s))) return i;
        return other;
    }

    public String getIdAttribute() {
        return getAttributeValue(null, "id");
    }

    public String getClassAttribute() {
        return getAttributeValue(null, "class");
    }

    public int getIdAttributeResourceValue(int other) {
        return getAttributeResourceValue(null, "id", other);
    }

    public int getStyleAttribute() {
        return getAttributeResourceValue(null, "style", 0);
    }

    public String getPositionDescription() {
        return "Binary XML file";
    }
}
