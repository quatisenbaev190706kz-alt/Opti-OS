package opti;

import java.util.ArrayList;
import java.util.HashMap;

/** An element of a compiled XML file. */
public final class Xml {
    public String name;
    public Attrs attrs;
    public final ArrayList<Xml> children = new ArrayList<Xml>();

    /** The last ones used: the rows of a list all come from one layout. */
    private static final HashMap<Long, Xml> recent = new HashMap<Long, Xml>();

    /** Null if the resource is not XML. */
    public static Xml load(int id, int theme) {
        long key = (long) theme << 32 | id & 0xffffffffL;
        Xml x = recent.get(key);
        if (x != null) return x;
        x = read(Native.xml(id, theme), theme);
        if (recent.size() > 20) recent.clear();
        if (x != null) recent.put(key, x);
        return x;
    }

    /** After the language or the colours of the system changed. */
    static void forget() {
        recent.clear();
    }

    static Xml read(String[] t, int theme) {
        return t == null || t.length == 0 ? null : read(t, new int[1], theme);
    }

    private static Xml read(String[] t, int[] at, int theme) {
        Xml x = new Xml();
        x.name = t[at[0] + 1];
        int n = Integer.parseInt(t[at[0] + 2]);
        x.attrs = new Attrs(t, at[0] + 3, n, theme);
        at[0] += 3 + 3 * n;
        while (t[at[0]].equals("<")) x.children.add(read(t, at, theme));
        at[0]++;
        return x;
    }

    public Xml child(String name) {
        for (Xml i : children) if (i.name.equals(name)) return i;
        return null;
    }
}
