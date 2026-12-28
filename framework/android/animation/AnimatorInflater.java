package android.animation;

import android.content.Context;
import android.content.res.Resources;
import android.view.animation.AnimationUtils;
import java.util.ArrayList;
import opti.Attrs;
import opti.Drawables;
import opti.Xml;

public class AnimatorInflater {
    /** What valueType says; a colour is found out without it. */
    private static final int FLOAT = 0, INT = 1, PATH = 2, COLOR = 3, UNKNOWN = 4;

    private static Xml load(Context c, int id) {
        Xml x = Xml.load(id, c.getTheme().opti$id());
        if (x == null) throw new Resources.NotFoundException("Can't load animation resource ID #0x" + Integer.toHexString(id));
        return x;
    }

    public static Animator loadAnimator(Context c, int id) throws Resources.NotFoundException {
        return read(c, load(c, id));
    }

    public static StateListAnimator loadStateListAnimator(Context c, int id) throws Resources.NotFoundException {
        StateListAnimator s = new StateListAnimator();
        for (Xml x : load(c, id).children) {
            int r = x.attrs.ref("animation");
            Animator a = r != 0 ? loadAnimator(c, r) : x.children.isEmpty() ? null : read(c, x.children.get(0));
            if (a != null) s.addState(Drawables.states(x.attrs), a);
        }
        return s;
    }

    private static Animator read(Context c, Xml x) {
        Attrs a = x.attrs;
        if (x.name.equals("set")) {
            AnimatorSet s = new AnimatorSet();
            ArrayList<Animator> l = new ArrayList<Animator>();
            for (Xml i : x.children) l.add(read(c, i));
            if (a.num("ordering", 0) == 1) s.playSequentially(l);
            else s.playTogether(l);
            return s;
        }
        boolean object = x.name.equals("objectAnimator");
        if (!object && !x.name.equals("animator")) throw new RuntimeException("Unknown animator name: " + x.name);
        ValueAnimator v = object ? new ObjectAnimator() : new ValueAnimator();
        ArrayList<PropertyValuesHolder> l = new ArrayList<PropertyValuesHolder>();
        if (a.str("pathData") != null) {
            for (PropertyValuesHolder h : ObjectAnimator.ofFloat(null, a.str("propertyXName"), a.str("propertyYName"), opti.Vector.parse(a.str("pathData"))).values) l.add(h);
        } else if (a.has("valueTo") || a.has("valueFrom")) l.add(values(a));
        for (Xml p : x.children) l.add(p.children.isEmpty() ? values(p.attrs) : frames(c, p));
        v.setValues(l.toArray(new PropertyValuesHolder[0]));
        v.setDuration(a.num("duration", 300));
        v.setStartDelay(a.num("startOffset", 0));
        v.setRepeatCount(a.num("repeatCount", 0));
        v.setRepeatMode(a.num("repeatMode", ValueAnimator.RESTART));
        if (a.ref("interpolator") != 0) v.setInterpolator(AnimationUtils.loadInterpolator(c, a.ref("interpolator")));
        return v;
    }

    private static PropertyValuesHolder frames(Context c, Xml x) {
        int n = x.children.size(), kind = x.attrs.num("valueType", UNKNOWN);
        Keyframe[] l = new Keyframe[n];
        for (int i = 0; i < n; i++) {
            Attrs k = x.children.get(i).attrs;
            int what = kind == UNKNOWN ? kind(k, "value") : kind;
            if (what == COLOR) kind = COLOR;
            l[i] = new Keyframe(k.real("fraction", n == 1 ? 1 : i / (float) (n - 1)), k.has("value") ? value(k, "value", what) : null, what == FLOAT ? float.class : int.class);
            if (k.ref("interpolator") != 0) l[i].setInterpolator(AnimationUtils.loadInterpolator(c, k.ref("interpolator")));
        }
        PropertyValuesHolder h = PropertyValuesHolder.ofKeyframe(x.attrs.str("propertyName"), l);
        if (kind == COLOR) h.setEvaluator(ArgbEvaluator.ONE);
        return h;
    }

    private static int kind(Attrs a, String name) {
        String s = a.raw(name);
        return s != null && (s.charAt(0) == 'c' || a.ref(name) != 0) ? COLOR : FLOAT;
    }

    private static Object value(Attrs a, String name, int kind) {
        if (kind == COLOR) return a.color(name, 0);
        return kind == INT ? (Object) a.px(name, 0) : (Object) a.real(name, 0);
    }

    private static PropertyValuesHolder values(Attrs a) {
        String name = a.str("propertyName"), last = a.has("valueTo") ? "valueTo" : "valueFrom";
        int kind = a.num("valueType", UNKNOWN);
        if (kind == PATH) return PropertyValuesHolder.ofObject(name, null, a.str("valueFrom"), a.str("valueTo"));
        if (kind > COLOR || kind(a, last) == COLOR) kind = kind(a, last);
        Object to = value(a, last, kind), from = a.has("valueFrom") && last.equals("valueTo") ? value(a, "valueFrom", kind) : null;
        PropertyValuesHolder h;
        if (kind == FLOAT) h = from == null ? PropertyValuesHolder.ofFloat(name, (Float) to) : PropertyValuesHolder.ofFloat(name, (Float) from, (Float) to);
        else h = from == null ? PropertyValuesHolder.ofInt(name, (Integer) to) : PropertyValuesHolder.ofInt(name, (Integer) from, (Integer) to);
        if (kind == COLOR) h.setEvaluator(ArgbEvaluator.ONE);
        return h;
    }
}
