package opti;

import android.content.res.ColorStateList;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Matrix;
import android.graphics.PorterDuff;
import android.graphics.Shader;
import android.graphics.drawable.*;
import android.util.Log;
import android.view.Gravity;
import java.util.ArrayList;
import java.util.HashMap;

/** Drawables and colours from resources. */
public final class Drawables {
    // android.R.attr
    public static final int PRESSED = 0x010100a7, ENABLED = 0x0101009e, CHECKED = 0x010100a0, FOCUSED = 0x0101009c, SELECTED = 0x010100a1;

    private static final PorterDuff.Mode[] MODES = new PorterDuff.Mode[17];

    static {
        MODES[3] = PorterDuff.Mode.SRC_OVER;
        MODES[5] = PorterDuff.Mode.SRC_IN;
        MODES[9] = PorterDuff.Mode.SRC_ATOP;
        MODES[14] = PorterDuff.Mode.MULTIPLY;
        MODES[15] = PorterDuff.Mode.SCREEN;
        MODES[16] = PorterDuff.Mode.ADD;
    }

    /** Decoded pictures, as rows of a list tend to show the same ones. */
    private static final HashMap<Integer, Bitmap> pictures = new HashMap<Integer, Bitmap>();
    private static int pixels;

    private Drawables() {}

    /** Null if the resource is something this system cannot show. */
    public static Drawable load(final int id, final int theme) {
        Drawable d = make(id, theme);
        if (d != null) {
            d.opti$source(new Drawable.ConstantState() {
                public Drawable newDrawable() {
                    return load(id, theme);
                }
            });
        }
        return d;
    }

    private static Drawable make(int id, int theme) {
        String v = Native.resource(id);
        if (v == null) {
            String n = id >>> 24 == 1 ? Native.resourceName(id) : null;
            return n == null || !n.startsWith("drawable/") ? null : Stock.make(n.substring(9), Theme.of(theme));
        }
        if (Attrs.is(v, "c")) return new ColorDrawable(Integer.parseInt(Attrs.body(v)));
        if (Attrs.is(v, "r") && Attrs.source(v) != id) return Attrs.source(v) == 0 ? null : load(Attrs.source(v), theme);
        if (Attrs.is(v, "a")) return of(Native.themeAttr(theme, Integer.parseInt(Attrs.body(v))), theme);
        Xml x = Xml.load(id, theme);
        if (x != null) return build(x, theme);
        Bitmap b = picture(id);
        return b == null ? null : picture(b);
    }

    private static Bitmap picture(int id) {
        Bitmap b = pictures.get(id);
        if (b != null && !b.isRecycled()) return b;
        b = BitmapFactory.decodeResource(android.content.res.Resources.getSystem(), id);
        if (b == null) return null;
        int n = b.getWidth() * b.getHeight();
        if (pixels + n > 4000000) forget();
        if (n < 2000000) {
            pixels += n;
            pictures.put(id, b);
        }
        return b;
    }

    static void forget() {
        pictures.clear();
        pixels = 0;
    }

    private static Drawable picture(Bitmap b) {
        return b.opti$nine() == null ? new BitmapDrawable(b) : new NinePatchDrawable(b, null, null, null);
    }

    /** What a value such as that of an attribute stands for. */
    public static Drawable of(String v, int theme) {
        if (v == null || v.equals("r:0")) return null;
        if (Attrs.is(v, "r")) return load(Attrs.source(v), theme);
        return Attrs.is(v, "c") ? new ColorDrawable(Integer.parseInt(Attrs.body(v))) : null;
    }

    /** What an attribute such as android:background holds. */
    public static Drawable get(Attrs a, String name) {
        return of(a.raw(name), a.theme);
    }

    /** What a theme says; null if it says nothing. */
    public static Drawable attr(android.content.Context c, int attr) {
        int t = c.getTheme().opti$id();
        String v = Native.themeAttr(t, attr);
        return v == null ? null : of(v, t);
    }

    /** One of the system's own. */
    public static Drawable stock(String name, Theme t) {
        return Stock.make(name, t);
    }

    private static boolean colour(String v) {
        return Attrs.is(v, "ci");
    }

    static int color(int id, int theme, int other) {
        String v = Native.resource(id);
        if (colour(v)) return Integer.parseInt(Attrs.body(v));
        ColorStateList l = colors(id, theme);
        return l == null ? other : l.getDefaultColor();
    }

    /** Null if there is no such thing. */
    public static ColorStateList colors(int id, int theme) {
        String v = Native.resource(id);
        if (colour(v)) return ColorStateList.valueOf(Integer.parseInt(Attrs.body(v)));
        if (v == null) return null;
        if (Attrs.is(v, "a")) {
            v = Native.themeAttr(theme, Integer.parseInt(Attrs.body(v)));
            return colour(v) ? ColorStateList.valueOf(Integer.parseInt(Attrs.body(v))) : v == null || Attrs.source(v) == 0 ? null : colors(Attrs.source(v), theme);
        }
        Xml x = Xml.load(id, theme);
        return x == null ? null : colors(x);
    }

    public static ColorStateList colors(Xml x) {
        if (!x.name.equals("selector")) return null;
        int n = x.children.size();
        int[][] states = new int[n][];
        int[] colors = new int[n];
        for (int i = 0; i < n; i++) {
            Attrs a = x.children.get(i).attrs;
            states[i] = states(a);
            colors[i] = fade(a.color("color", 0xffff00ff), a.real("alpha", 1));
        }
        return new ColorStateList(states, colors);
    }

    private static int[] states(Attrs a) {
        int[] v = new int[a.getAttributeCount()];
        int n = 0;
        for (int i = 0; i < v.length; i++) {
            if (!a.getAttributeName(i).startsWith("state_")) continue;
            int id = a.getAttributeNameResource(i);
            v[n++] = a.getAttributeBooleanValue(i, true) ? id : -id;
        }
        return java.util.Arrays.copyOf(v, n);
    }

    public static Drawable read(org.xmlpull.v1.XmlPullParser p) {
        if (!(p instanceof XmlReader)) return null;
        XmlReader r = (XmlReader) p;
        while (r.getEventType() != XmlReader.START_TAG && r.getEventType() != XmlReader.END_DOCUMENT) r.next();
        if (r.getEventType() == XmlReader.END_DOCUMENT) return null;
        Drawable d = build(r.element(), r.attrs().theme);
        r.skip();
        return d;
    }

    /** What an element shows: its attribute, or else the element inside. */
    private static Drawable content(Xml i, int theme) {
        Drawable d = get(i.attrs, "drawable");
        if (d != null) return d;
        for (Xml c : i.children) if (!c.name.startsWith("#")) return build(c, theme);
        return i.attrs.has("color") ? new ColorDrawable(i.attrs.color("color", 0)) : null;
    }

    private static Drawable build(Xml x, int theme) {
        Drawable d = kind(x, theme);
        Attrs a = x.attrs;
        if (d == null) return null;
        ColorStateList t = a.colors("tint");
        if (t != null) {
            PorterDuff.Mode m = mode(a.num("tintMode", 5));
            d.setTintMode(m);
            d.setTintList(t);
        }
        return d;
    }

    /** By the number it has in an attribute. */
    public static PorterDuff.Mode mode(int i) {
        return i < 0 || i >= MODES.length || MODES[i] == null ? PorterDuff.Mode.SRC_IN : MODES[i];
    }

    private static Shader.TileMode tile(int i) {
        return i == 0 ? Shader.TileMode.CLAMP : i == 1 ? Shader.TileMode.REPEAT : i == 2 ? Shader.TileMode.MIRROR : null;
    }

    private static Drawable kind(Xml x, int theme) {
        Attrs a = x.attrs;
        switch (x.name) {
            case "shape":
                return shape(x);
            case "color":
                return new ColorDrawable(a.color("color", 0));
            case "selector":
            case "animated-selector": {
                StateListDrawable s = x.name.equals("selector") ? new StateListDrawable() : new AnimatedStateListDrawable();
                s.opti$same(a.bool("variablePadding", false) ? false : a.has("variablePadding"), a.bool("constantSize", false));
                for (Xml i : x.children) if (i.name.equals("item")) s.addState(states(i.attrs), content(i, theme));
                return s;
            }
            case "layer-list":
            case "transition":
            case "ripple": {
                boolean ripple = x.name.equals("ripple");
                ArrayList<Drawable> l = new ArrayList<Drawable>();
                ArrayList<Attrs> in = new ArrayList<Attrs>();
                Drawable mask = null;
                for (Xml i : x.children) {
                    Drawable d = content(i, theme);
                    if (ripple && i.attrs.ref("id") == android.R.id.mask) {
                        mask = d;
                    } else if (d != null) {
                        l.add(d);
                        in.add(i.attrs);
                    }
                }
                Drawable[] v = l.toArray(new Drawable[0]);
                LayerDrawable d;
                if (ripple) {
                    ColorStateList c = a.colors("color");
                    d = new RippleDrawable(c == null ? ColorStateList.valueOf(Theme.of(theme).press) : c, null, mask);
                    for (Drawable i : v) d.addLayer(i);
                    ((RippleDrawable) d).setRadius(a.px("radius", -1));
                } else {
                    d = x.name.equals("transition") ? new TransitionDrawable(v) : new LayerDrawable(v);
                }
                d.setPaddingMode(a.num("paddingMode", 0));
                for (int i = 0; i < v.length; i++) {
                    Attrs n = in.get(i);
                    d.setId(i, n.ref("id") == 0 ? -1 : n.ref("id"));
                    d.setLayerSize(i, n.px("width", -1), n.px("height", -1));
                    d.setLayerGravity(i, n.num("gravity", 0));
                    d.setLayerInset(i, n.px("left", n.px("start", 0)), n.px("top", 0), n.px("right", n.px("end", 0)), n.px("bottom", 0));
                }
                return d;
            }
            case "level-list": {
                LevelListDrawable d = new LevelListDrawable();
                for (Xml i : x.children) d.addLevel(i.attrs.num("minLevel", 0), i.attrs.num("maxLevel", 0), content(i, theme));
                return d;
            }
            case "animation-list": {
                AnimationDrawable d = new AnimationDrawable();
                d.setOneShot(a.bool("oneshot", false));
                for (Xml i : x.children) {
                    Drawable f = content(i, theme);
                    if (f != null) d.addFrame(f, i.attrs.num("duration", 100));
                }
                return d;
            }
            case "bitmap":
            case "nine-patch": {
                Bitmap b = picture(a.ref("src"));
                if (b == null) return null;
                Drawable d = picture(b);
                if (d instanceof BitmapDrawable) {
                    int t = a.num("tileMode", -1);
                    ((BitmapDrawable) d).setGravity(a.num("gravity", Gravity.FILL));
                    ((BitmapDrawable) d).setTileModeXY(tile(a.num("tileModeX", t)), tile(a.num("tileModeY", t)));
                }
                if (a.has("alpha")) d.setAlpha(Math.round(255 * a.real("alpha", 1)));
                return d;
            }
            case "inset": {
                int all = a.px("inset", 0);
                return new InsetDrawable(content(x, theme), a.px("insetLeft", all), a.px("insetTop", all), a.px("insetRight", all), a.px("insetBottom", all));
            }
            case "clip":
                return new ClipDrawable(content(x, theme), a.num("gravity", Gravity.LEFT), a.num("clipOrientation", ClipDrawable.HORIZONTAL));
            case "scale":
                return new ScaleDrawable(content(x, theme), a.num("scaleGravity", Gravity.LEFT), part(a, "scaleWidth"), part(a, "scaleHeight"));
            case "rotate":
            case "animated-rotate": {
                RotateDrawable d = x.name.equals("rotate") ? new RotateDrawable() : new AnimatedRotateDrawable();
                d.setDrawable(content(x, theme));
                d.setFromDegrees(a.real("fromDegrees", 0));
                d.setToDegrees(a.real("toDegrees", 360));
                d.setPivotX(a.real("pivotX", 0.5f));
                d.setPivotY(a.real("pivotY", 0.5f));
                return d;
            }
            case "vector": {
                Vector v = new Vector(a.px("width", 0), a.px("height", 0), a.real("viewportWidth", 24), a.real("viewportHeight", 24));
                paths(x, v, null);
                if (a.has("alpha")) v.setAlpha(Math.round(255 * a.real("alpha", 1)));
                return v;
            }
            case "animated-vector":
                return new AnimatedVectorDrawable(content(x, theme));
            case "adaptive-icon": {
                ArrayList<Drawable> l = new ArrayList<Drawable>();
                for (Xml i : x.children) {
                    Drawable d = i.name.equals("monochrome") ? null : content(i, theme);
                    if (d != null) l.add(d);
                }
                LayerDrawable d = new LayerDrawable(l.toArray(new Drawable[0]));
                // Only the middle 72 of 108 are meant to be seen.
                for (int i = 0; i < l.size(); i++) {
                    int o = -Theme.px(12);
                    d.setLayerInset(i, o, o, o, o);
                    d.setLayerSize(i, Theme.px(72), Theme.px(72));
                }
                return d;
            }
        }
        Log.w("Drawables", "cannot draw <" + x.name + ">");
        return null;
    }

    /** "50%" as 0.5 */
    private static float part(Attrs a, String name) {
        String s = a.str(name);
        return s != null && s.endsWith("%") ? Float.parseFloat(s.substring(0, s.length() - 1)) / 100 : a.real(name, 0);
    }

    static int fade(int color, float by) {
        return color & 0xffffff | Math.round((color >>> 24) * by) << 24;
    }

    private static void paths(Xml x, Vector v, Matrix m) {
        for (Xml i : x.children) {
            Attrs a = i.attrs;
            if (i.name.equals("group")) {
                float px = a.real("pivotX", 0), py = a.real("pivotY", 0);
                Matrix n = new Matrix();
                n.postTranslate(-px, -py);
                n.postScale(a.real("scaleX", 1), a.real("scaleY", 1));
                n.postRotate(a.real("rotation", 0));
                n.postTranslate(a.real("translateX", 0) + px, a.real("translateY", 0) + py);
                if (m != null) n.postConcat(m);
                paths(i, v, n);
            }
            if (!i.name.equals("path") || a.str("pathData") == null) continue;
            v.add(a.str("pathData"), fill(i, "fillColor", "fillAlpha"), fill(i, "strokeColor", "strokeAlpha"), a.real("strokeWidth", 0), m);
        }
    }

    private static int fill(Xml path, String color, String alpha) {
        Attrs a = path.attrs;
        int c = a.color(color, 0), r = a.ref(color);
        // Of a gradient the colour it begins with.
        Xml x = c != 0 || r == 0 ? null : Xml.load(r, a.theme);
        if (x != null && x.name.equals("gradient")) c = x.attrs.color("startColor", x.children.isEmpty() ? 0 : x.children.get(0).attrs.color("color", 0));
        return fade(c, a.real(alpha, 1));
    }

    private static Drawable shape(Xml x) {
        GradientDrawable d = new GradientDrawable();
        Attrs s = x.attrs;
        d.setShape(s.num("shape", 0));
        d.setUseLevel(s.num("shape", 0) == GradientDrawable.RING && s.bool("useLevel", true));
        d.opti$ring(s.px("innerRadius", -1), s.px("thickness", -1), s.real("innerRadiusRatio", 3), s.real("thicknessRatio", 9));
        for (Xml i : x.children) {
            Attrs a = i.attrs;
            switch (i.name) {
                case "solid":
                    d.setColor(a.colors("color"));
                    break;
                case "gradient": {
                    int from = a.color("startColor", 0), to = a.color("endColor", 0);
                    d.setColors(a.has("centerColor") ? new int[] {from, a.color("centerColor", 0), to} : new int[] {from, to});
                    d.setGradientType(a.num("type", 0));
                    int turn = (((int) a.real("angle", 0)) % 360 + 360) % 360 / 45;
                    d.setOrientation(GradientDrawable.Orientation.values()[(14 - turn) % 8]);
                    d.setGradientCenter(a.real("centerX", 0.5f), a.real("centerY", 0.5f));
                    d.setUseLevel(a.bool("useLevel", false));
                    String r = a.raw("gradientRadius");
                    if (Attrs.is(r, "p")) d.opti$gradientPart(a.real("gradientRadius", 0.5f) % 1000);
                    else if (r != null) d.setGradientRadius(a.real("gradientRadius", 0));
                    break;
                }
                case "corners": {
                    float r = a.real("radius", 0);
                    d.setCornerRadius(r);
                    String[] names = {"topLeftRadius", "topRightRadius", "bottomRightRadius", "bottomLeftRadius"};
                    float[] v = new float[8];
                    boolean own = false;
                    for (int k = 0; k < 4; k++) {
                        own |= a.has(names[k]);
                        v[2 * k] = v[2 * k + 1] = a.real(names[k], r);
                    }
                    if (own) d.setCornerRadii(v);
                    break;
                }
                case "stroke":
                    d.setStroke(a.px("width", 0), a.colors("color"), a.real("dashWidth", 0), a.real("dashGap", 0));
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
