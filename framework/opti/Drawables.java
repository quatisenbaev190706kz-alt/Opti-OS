package opti;

import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.LayerDrawable;
import android.graphics.drawable.StateListDrawable;

/** Drawables from resources: colours, shape, selector, layer-list, ripple, vector. */
public final class Drawables {
    // android.R.attr
    public static final int PRESSED = 0x010100a7, ENABLED = 0x0101009e, CHECKED = 0x010100a0, FOCUSED = 0x0101009c, SELECTED = 0x010100a1;

    private Drawables() {}

    /** Null if the resource is something this system cannot show, such as a bitmap. */
    public static Drawable load(int id) {
        String v = Native.resource(id);
        if (v != null && v.startsWith("c:")) return new ColorDrawable(Integer.parseInt(v.substring(2)));
        Xml x = Xml.load(id);
        return x == null ? null : build(x);
    }

    /** What an attribute such as android:background holds. */
    public static Drawable get(Attrs a, String name) {
        int r = a.ref(name);
        if (r != 0) return load(r);
        return a.has(name) ? new ColorDrawable(a.num(name, 0)) : null;
    }

    static int color(int id, int other) {
        String v = Native.resource(id);
        if (v != null && v.startsWith("c:")) return Integer.parseInt(v.substring(2));
        Xml x = Xml.load(id);
        // The last item of a list is the one for the normal state.
        if (x == null || !x.name.equals("selector") || x.children.isEmpty()) return other;
        return x.children.get(x.children.size() - 1).attrs.color("color", other);
    }

    private static Drawable content(Xml item) {
        if (!item.children.isEmpty()) return build(item.children.get(0));
        Drawable d = get(item.attrs, "drawable");
        return d != null ? d : new ColorDrawable(item.attrs.color("color", 0));
    }

    private static Drawable build(Xml x) {
        Attrs a = x.attrs;
        switch (x.name) {
            case "shape":
                return shape(x);
            case "color":
                return new ColorDrawable(a.color("color", 0));
            case "selector": {
                StateListDrawable s = new StateListDrawable();
                String[] names = {"state_pressed", "state_enabled", "state_checked", "state_focused", "state_selected"};
                int[] ids = {PRESSED, ENABLED, CHECKED, FOCUSED, SELECTED};
                for (Xml i : x.children) {
                    int[] when = new int[ids.length];
                    int n = 0;
                    for (int k = 0; k < ids.length; k++) if (i.attrs.has(names[k])) when[n++] = i.attrs.bool(names[k], true) ? ids[k] : -ids[k];
                    s.addState(java.util.Arrays.copyOf(when, n), content(i));
                }
                return s;
            }
            case "layer-list":
            case "ripple": {
                boolean ripple = x.name.equals("ripple");
                java.util.ArrayList<Drawable> l = new java.util.ArrayList<Drawable>();
                java.util.ArrayList<Attrs> in = new java.util.ArrayList<Attrs>();
                for (Xml i : x.children) {
                    // The mask only bounds the ripple.
                    if (ripple && i.attrs.ref("id") == 0x0102002e) continue;
                    l.add(content(i));
                    in.add(i.attrs);
                }
                if (ripple) {
                    StateListDrawable s = new StateListDrawable();
                    s.addState(new int[] {PRESSED}, new ColorDrawable(a.color("color", Theme.PRESS) & 0xffffff | 0x30000000));
                    l.add(s);
                }
                LayerDrawable d = new LayerDrawable(l.toArray(new Drawable[0]));
                for (int i = 0; i < in.size(); i++) {
                    Attrs n = in.get(i);
                    d.setLayerInset(i, n.px("left", 0), n.px("top", 0), n.px("right", 0), n.px("bottom", 0));
                }
                return d;
            }
            case "vector": {
                Vector v = new Vector(a.px("width", 0), a.px("height", 0), a.real("viewportWidth", 24), a.real("viewportHeight", 24));
                paths(x, v);
                return v;
            }
        }
        return null;
    }

    private static int fade(int color, float by) {
        return color & 0xffffff | Math.round((color >>> 24) * by) << 24;
    }

    private static void paths(Xml x, Vector v) {
        for (Xml i : x.children) {
            Attrs a = i.attrs;
            if (i.name.equals("group")) paths(i, v);
            if (!i.name.equals("path") || a.str("pathData") == null) continue;
            v.add(a.str("pathData"), fade(a.color("fillColor", 0), a.real("fillAlpha", 1)), fade(a.color("strokeColor", 0), a.real("strokeAlpha", 1)), a.real("strokeWidth", 0));
        }
    }

    private static Drawable shape(Xml x) {
        GradientDrawable d = new GradientDrawable();
        d.setShape(x.attrs.num("shape", 0));
        for (Xml i : x.children) {
            Attrs a = i.attrs;
            switch (i.name) {
                case "solid":
                    d.setColor(a.color("color", 0));
                    break;
                case "gradient":
                    if (a.has("centerColor")) d.setColor(a.color("centerColor", 0));
                    else d.setColors(new int[] {a.color("startColor", 0), a.color("endColor", 0)});
                    break;
                case "corners": {
                    float r = a.real("radius", 0);
                    for (String c : new String[] {"topLeftRadius", "topRightRadius", "bottomLeftRadius", "bottomRightRadius"}) r = Math.max(r, a.real(c, 0));
                    d.setCornerRadius(r);
                    break;
                }
                case "stroke":
                    d.setStroke(a.px("width", 0), a.color("color", 0));
                    break;
                case "size":
                    d.setSize(a.px("width", -1), a.px("height", -1));
                    break;
                case "padding":
                    d.setPadding(a.px("left", 0), a.px("top", 0), a.px("right", 0), a.px("bottom", 0));
                    break;
            }
        }
        return d;
    }
}
