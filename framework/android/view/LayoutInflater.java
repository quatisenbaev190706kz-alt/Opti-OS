package android.view;

import android.content.Context;
import opti.Theme;
import opti.Xml;

public class LayoutInflater {
    private final Context context;

    private LayoutInflater(Context c) {
        context = c;
    }

    public static LayoutInflater from(Context c) {
        return new LayoutInflater(c);
    }

    public Context getContext() {
        return context;
    }

    public View inflate(int layout, ViewGroup root) {
        return inflate(layout, root, root != null);
    }

    public View inflate(int layout, ViewGroup root, boolean attach) {
        // android.R.layout.simple_list_item_1 and its relatives
        if (layout >>> 24 == 1) return row();
        Xml x = Xml.load(layout);
        if (x == null) throw new android.content.res.Resources.NotFoundException("Layout #0x" + Integer.toHexString(layout));
        if (x.name.equals("merge")) {
            if (root == null || !attach) throw new InflateException("<merge /> can be used only with a valid ViewGroup root and attachToRoot=true");
            for (Xml i : x.children) build(i, root);
            return root;
        }
        View v = create(x);
        ViewGroup.LayoutParams p = root == null ? null : root.generateLayoutParams(x.attrs);
        fill(x, v);
        if (attach) {
            root.addView(v, p);
            return root;
        }
        if (p != null) v.setLayoutParams(p);
        return v;
    }

    private View row() {
        android.widget.TextView t = new android.widget.TextView(context);
        t.setId(android.R.id.text1);
        t.setTextSize(16);
        t.setGravity(Gravity.CENTER_VERTICAL);
        t.setMinimumHeight(Theme.px(48));
        t.setPadding(Theme.px(16), 0, Theme.px(16), 0);
        return t;
    }

    private void build(Xml x, ViewGroup into) {
        if (x.name.equals("requestFocus")) {
            into.requestFocus();
            return;
        }
        if (x.name.equals("include")) {
            int before = into.getChildCount();
            inflate(x.attrs.ref("layout"), into, true);
            View v = into.getChildAt(before);
            if (v == null) return;
            if (x.attrs.ref("id") != 0) v.setId(x.attrs.ref("id"));
            if (x.attrs.has("layout_width") && x.attrs.has("layout_height")) v.setLayoutParams(into.generateLayoutParams(x.attrs));
            return;
        }
        View v = create(x);
        ViewGroup.LayoutParams p = into.generateLayoutParams(x.attrs);
        fill(x, v);
        into.addView(v, p);
    }

    private void fill(Xml x, View v) {
        for (Xml i : x.children) {
            if (i.name.equals("requestFocus")) v.requestFocus();
            else if (v instanceof ViewGroup) build(i, (ViewGroup) v);
        }
        v.inflated();
    }

    private View create(Xml x) {
        String n = x.name.equals("view") ? x.attrs.str("class") : x.name;
        try {
            Class<?> c;
            if (n.indexOf('.') >= 0) {
                c = Class.forName(n);
            } else {
                try {
                    c = Class.forName("android.widget." + n);
                } catch (ClassNotFoundException e) {
                    c = Class.forName("android.view." + n);
                }
            }
            return (View) opti.Native.create(c, context, x.attrs);
        } catch (ClassNotFoundException e) {
            throw new InflateException("No view called " + n, e);
        }
    }
}
