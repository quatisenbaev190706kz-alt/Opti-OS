package opti;

import android.util.AttributeSet;

/** The attributes of one element of a compiled XML file, values as opti.Native.xml gives them. */
public final class Attrs implements AttributeSet {
    private final String[] v;
    private final int from, n;

    Attrs(String[] tokens, int from, int n) {
        v = tokens;
        this.from = from;
        this.n = n;
    }

    private String raw(String name) {
        for (int i = 0; i < n; i++) if (v[from + i * 2].equals(name)) return v[from + i * 2 + 1];
        return null;
    }

    public boolean has(String name) {
        return raw(name) != null;
    }

    public String str(String name) {
        String s = raw(name);
        return s == null || s.startsWith("r:") ? null : s.substring(2);
    }

    /** A whole number, a colour, a flag or an enum. */
    public int num(String name, int other) {
        String s = raw(name);
        if (s == null || "icb".indexOf(s.charAt(0)) < 0) return other;
        return Integer.parseInt(s.substring(2));
    }

    public float real(String name, float other) {
        String s = raw(name);
        if (s == null || "fdi".indexOf(s.charAt(0)) < 0) return other;
        return Float.parseFloat(s.substring(2));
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
        return s == null || !s.startsWith("r:") ? 0 : Integer.parseInt(s.substring(2));
    }

    /** A colour, also when it is given by a list of colours for states. */
    public int color(String name, int other) {
        int r = ref(name);
        return r != 0 ? Drawables.color(r, other) : num(name, other);
    }

    public int getAttributeCount() {
        return n;
    }

    public String getAttributeName(int i) {
        return v[from + i * 2];
    }

    public String getAttributeValue(int i) {
        String s = v[from + i * 2 + 1];
        return s.startsWith("r:") ? "@" + s.substring(2) : s.startsWith("b:") ? String.valueOf(s.endsWith("1")) : s.substring(2);
    }

    public String getAttributeValue(String namespace, String name) {
        for (int i = 0; i < n; i++) if (v[from + i * 2].equals(name)) return getAttributeValue(i);
        return null;
    }

    public int getAttributeIntValue(String namespace, String name, int other) {
        return num(name, other);
    }

    public float getAttributeFloatValue(String namespace, String name, float other) {
        return real(name, other);
    }

    public boolean getAttributeBooleanValue(String namespace, String name, boolean other) {
        return bool(name, other);
    }

    public int getAttributeResourceValue(String namespace, String name, int other) {
        return ref(name) == 0 ? other : ref(name);
    }
}
