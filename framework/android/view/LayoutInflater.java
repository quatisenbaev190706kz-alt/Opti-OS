package android.view;

import android.content.Context;
import android.util.AttributeSet;
import opti.Attrs;
import opti.Stocks;
import opti.Xml;
import org.xmlpull.v1.XmlPullParser;

public class LayoutInflater {
    public interface Factory {
        View onCreateView(String name, Context c, AttributeSet a);
    }

    public interface Factory2 extends Factory {
        View onCreateView(View parent, String name, Context c, AttributeSet a);
    }

    public interface Filter {
        boolean onLoadClass(Class c);
    }

    private final Context context;
    private Factory factory;

    protected LayoutInflater(Context c) {
        context = c;
    }

    protected LayoutInflater(LayoutInflater l, Context c) {
        context = c;
        factory = l.factory;
    }

    /** An activity has one that knows about its fragments. */
    public static LayoutInflater from(Context c) {
        Context i = c;
        while (!(i instanceof android.app.Activity) && i instanceof android.content.ContextWrapper) i = ((android.content.ContextWrapper) i).getBaseContext();
        LayoutInflater own = i instanceof android.app.Activity ? ((android.app.Activity) i).opti$inflater() : null;
        return own == null ? new LayoutInflater(c) : c == i ? own : new LayoutInflater(own, c);
    }

    public LayoutInflater cloneInContext(Context c) {
        return new LayoutInflater(this, c);
    }

    public Context getContext() {
        return context;
    }

    public void setFactory(Factory f) {
        if (f == null) throw new NullPointerException("Given factory can not be null");
        factory = f;
    }

    public void setFactory2(Factory2 f) {
        setFactory(f);
    }

    public final Factory getFactory() {
        return factory;
    }

    public final Factory2 getFactory2() {
        return factory instanceof Factory2 ? (Factory2) factory : null;
    }

    public void setFilter(Filter f) {}

    public Filter getFilter() {
        return null;
    }

    public View inflate(int layout, ViewGroup root) {
        return inflate(layout, root, root != null);
    }

    public View inflate(int layout, ViewGroup root, boolean attach) {
        if (layout >>> 24 == 1) {
            View v = Stocks.layout(context, layout, root);
            if (root == null) return v;
            if (v.getLayoutParams() == null) v.setLayoutParams(root.generateDefaultLayoutParams());
            if (!attach) return v;
            root.addView(v);
            return root;
        }
        Xml x = Xml.load(layout, context.getTheme().opti$id());
        if (x == null) throw new android.content.res.Resources.NotFoundException("Layout #0x" + Integer.toHexString(layout));
        return inflate(x, root, attach);
    }

    public View inflate(XmlPullParser p, ViewGroup root) {
        return inflate(p, root, root != null);
    }

    public View inflate(XmlPullParser p, ViewGroup root, boolean attach) {
        if (!(p instanceof opti.XmlReader)) throw new InflateException("only layouts from the resources can be inflated");
        opti.XmlReader r = (opti.XmlReader) p;
        while (r.getEventType() == XmlPullParser.START_DOCUMENT) r.next();
        return inflate(r.element(), root, attach);
    }

    private View inflate(Xml x, ViewGroup root, boolean attach) {
        if (x.name.equals("merge")) {
            if (root == null || !attach) throw new InflateException("<merge /> can be used only with a valid ViewGroup root and attachToRoot=true");
            for (Xml i : x.children) build(i, root, context);
            root.inflated();
            return root;
        }
        Context c = themed(x, context);
        View v = create(x, root, c);
        ViewGroup.LayoutParams p = root == null ? null : root.generateLayoutParams(x.attrs);
        fill(x, v, c);
        if (attach && root != null) {
            root.addView(v, p);
            return root;
        }
        if (p != null) v.setLayoutParams(p);
        return v;
    }

    /** android:theme on a view counts for it and for what is inside. */
    private static Context themed(Xml x, Context c) {
        int t = x.attrs.ref("theme");
        return t == 0 ? c : new ContextThemeWrapper(c, t);
    }

    private void build(Xml x, ViewGroup into, Context c) {
        if (x.name.startsWith("#")) return;
        if (x.name.equals("requestFocus")) {
            into.requestFocus();
            return;
        }
        if (x.name.equals("tag")) {
            tag(x, into);
            return;
        }
        c = themed(x, c);
        if (x.name.equals("include")) {
            include(x, into, c);
            return;
        }
        View v = x.name.equals("blink") ? new android.widget.FrameLayout(c, x.attrs) : create(x, into, c);
        ViewGroup.LayoutParams p = into.generateLayoutParams(x.attrs);
        fill(x, v, c);
        into.addView(v, p);
    }

    private void include(Xml x, ViewGroup into, Context c) {
        int before = into.getChildCount(), layout = x.attrs.ref("layout");
        if (layout == 0) throw new InflateException("You must specify a layout in the include tag: <include layout=\"@layout/layoutID\" />");
        new LayoutInflater(this, c).inflate(layout, into, true);
        View v = into.getChildAt(before);
        if (v == null || into.getChildCount() > before + 1) return;
        if (x.attrs.ref("id") != 0) v.setId(x.attrs.ref("id"));
        if (x.attrs.has("visibility")) v.setVisibility(x.attrs.num("visibility", 0) * 4);
        if (x.attrs.has("layout_width") && x.attrs.has("layout_height")) v.setLayoutParams(into.generateLayoutParams(x.attrs));
    }

    private static void tag(Xml x, View v) {
        if (x.attrs.ref("id") != 0) v.setTag(x.attrs.ref("id"), x.attrs.str("value"));
    }

    private void fill(Xml x, View v, Context c) {
        for (Xml i : x.children) {
            if (i.name.equals("requestFocus")) v.requestFocus();
            else if (i.name.equals("tag")) tag(i, v);
            else if (v instanceof ViewGroup) build(i, (ViewGroup) v, c);
        }
        v.inflated();
    }

    private View create(Xml x, View parent, Context c) {
        String n = x.name.equals("view") ? x.attrs.str("class") : x.name;
        try {
            View v = factory instanceof Factory2 ? ((Factory2) factory).onCreateView(parent, n, c, x.attrs) : factory != null ? factory.onCreateView(n, c, x.attrs) : null;
            if (v == null) v = opti$fallback(parent, n, c, x.attrs);
            if (v != null) return v;
            return n.indexOf('.') < 0 ? onCreateView(parent, n, x.attrs, c) : createView(n, null, x.attrs, c);
        } catch (ClassNotFoundException e) {
            throw new InflateException("Error inflating class " + n, e);
        }
    }

    /** For the fragments of an activity. */
    protected View opti$fallback(View parent, String name, Context c, AttributeSet a) {
        return null;
    }

    protected View onCreateView(String name, AttributeSet a) throws ClassNotFoundException {
        return onCreateView(null, name, a, context);
    }

    protected View onCreateView(View parent, String name, AttributeSet a) throws ClassNotFoundException {
        return onCreateView(name, a);
    }

    private View onCreateView(View parent, String n, AttributeSet a, Context c) throws ClassNotFoundException {
        for (String in : new String[] {"android.widget.", "android.view.", "android.webkit.", "android.app."}) {
            try {
                return createView(n, in, a, c);
            } catch (ClassNotFoundException e) {
                // the next one then
            }
        }
        throw new ClassNotFoundException(n);
    }

    public final View createView(String n, String prefix, AttributeSet a) throws ClassNotFoundException {
        return createView(n, prefix, a, context);
    }

    private static View createView(String n, String prefix, AttributeSet a, Context c) throws ClassNotFoundException {
        Class<?> k = Class.forName(prefix == null ? n : prefix + n);
        return (View) opti.Native.create(k, c, Attrs.from(a));
    }
}
