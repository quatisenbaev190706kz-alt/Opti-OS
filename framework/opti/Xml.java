package opti;

import java.util.ArrayList;

/** An element of a compiled XML file. */
public final class Xml {
    public String name;
    public Attrs attrs;
    public final ArrayList<Xml> children = new ArrayList<Xml>();

    /** Null if the resource is not XML. */
    public static Xml load(int id) {
        String[] t = Native.xml(id);
        return t == null ? null : read(t, new int[1]);
    }

    private static Xml read(String[] t, int[] at) {
        Xml x = new Xml();
        x.name = t[at[0] + 1];
        int n = Integer.parseInt(t[at[0] + 2]);
        x.attrs = new Attrs(t, at[0] + 3, n);
        at[0] += 3 + 2 * n;
        while (t[at[0]].equals("<")) x.children.add(read(t, at));
        at[0]++;
        return x;
    }
}
