package android.animation;

import android.graphics.Path;
import android.graphics.PathMeasure;
import android.graphics.PointF;
import android.util.Property;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;

/** The name of something and the values it takes in the course of an animation. */
public class PropertyValuesHolder implements Cloneable {
    private String name;
    private Property property;
    Keyframe[] frames;
    private TypeEvaluator evaluator;
    private TypeConverter converter;
    private Object now;
    private Method set, get;
    private Class<?> found;

    private PropertyValuesHolder(String name, Property p, Keyframe... l) {
        this.name = name;
        property = p;
        frames = l;
    }

    /** One value is where it ends; it begins where the object is then. */
    private static Keyframe[] spread(Object[] l, Class<?> type) {
        if (l.length == 1) return new Keyframe[] {new Keyframe(0, null, type), new Keyframe(1, l[0], type)};
        Keyframe[] r = new Keyframe[l.length];
        for (int i = 0; i < r.length; i++) r[i] = new Keyframe(i / (float) (r.length - 1), l[i], type);
        return r;
    }

    private static Keyframe[] spread(int[] l) {
        Object[] o = new Object[l.length];
        for (int i = 0; i < l.length; i++) o[i] = l[i];
        return spread(o, int.class);
    }

    private static Keyframe[] spread(float[] l) {
        Object[] o = new Object[l.length];
        for (int i = 0; i < l.length; i++) o[i] = l[i];
        return spread(o, float.class);
    }

    private static Class<?> type(Object[] l) {
        for (Object o : l) if (o != null) return o.getClass();
        return Object.class;
    }

    public static PropertyValuesHolder ofInt(String name, int... l) {
        return new PropertyValuesHolder(name, null, spread(l));
    }

    public static PropertyValuesHolder ofInt(Property<?, Integer> p, int... l) {
        return new PropertyValuesHolder(p.getName(), p, spread(l));
    }

    public static PropertyValuesHolder ofFloat(String name, float... l) {
        return new PropertyValuesHolder(name, null, spread(l));
    }

    public static PropertyValuesHolder ofFloat(Property<?, Float> p, float... l) {
        return new PropertyValuesHolder(p.getName(), p, spread(l));
    }

    public static PropertyValuesHolder ofObject(String name, TypeEvaluator e, Object... l) {
        PropertyValuesHolder h = new PropertyValuesHolder(name, null, spread(l, type(l)));
        h.evaluator = e;
        return h;
    }

    public static <V> PropertyValuesHolder ofObject(Property p, TypeEvaluator<V> e, V... l) {
        PropertyValuesHolder h = new PropertyValuesHolder(p.getName(), p, spread(l, type(l)));
        h.evaluator = e;
        return h;
    }

    public static <T, V> PropertyValuesHolder ofObject(Property<?, V> p, TypeConverter<T, V> c, TypeEvaluator<T> e, T... l) {
        PropertyValuesHolder h = new PropertyValuesHolder(p.getName(), p, spread(l, type(l)));
        h.evaluator = e;
        h.converter = c;
        return h;
    }

    public static PropertyValuesHolder ofObject(String name, TypeConverter<PointF, ?> c, Path path) {
        PropertyValuesHolder h = new PropertyValuesHolder(name, null, along(path));
        h.evaluator = new PointFEvaluator();
        h.converter = c;
        return h;
    }

    public static <V> PropertyValuesHolder ofObject(Property<?, V> p, TypeConverter<PointF, V> c, Path path) {
        PropertyValuesHolder h = new PropertyValuesHolder(p == null ? null : p.getName(), p, along(path));
        h.evaluator = new PointFEvaluator();
        h.converter = c;
        return h;
    }

    static Keyframe[] along(Path path) {
        PathMeasure m = new PathMeasure(path, false);
        int n = Math.max(2, Math.min(200, (int) (m.getLength() / 8) + 2));
        Object[] l = new Object[n];
        float[] at = new float[2];
        for (int i = 0; i < n; i++) {
            m.getPosTan(m.getLength() * i / (n - 1), at, null);
            l[i] = new PointF(at[0], at[1]);
        }
        return spread(l, PointF.class);
    }

    public static PropertyValuesHolder ofKeyframe(String name, Keyframe... l) {
        return new PropertyValuesHolder(name, null, sorted(l));
    }

    public static PropertyValuesHolder ofKeyframe(Property p, Keyframe... l) {
        return new PropertyValuesHolder(p.getName(), p, sorted(l));
    }

    private static Keyframe[] sorted(Keyframe[] l) {
        java.util.ArrayList<Keyframe> r = new java.util.ArrayList<Keyframe>(java.util.Arrays.asList(l));
        if (r.get(0).at > 0) {
            Keyframe k = r.get(0).clone();
            k.at = 0;
            r.add(0, k);
        }
        if (r.get(r.size() - 1).at < 1) {
            Keyframe k = r.get(r.size() - 1).clone();
            k.at = 1;
            r.add(k);
        }
        return r.toArray(new Keyframe[0]);
    }

    public void setIntValues(int... l) {
        frames = spread(l);
    }

    public void setFloatValues(float... l) {
        frames = spread(l);
    }

    public void setObjectValues(Object... l) {
        frames = spread(l, type(l));
    }

    public void setKeyframes(Keyframe... l) {
        frames = sorted(l);
    }

    public void setEvaluator(TypeEvaluator e) {
        evaluator = e;
    }

    public void setConverter(TypeConverter c) {
        converter = c;
    }

    public void setPropertyName(String s) {
        name = s;
    }

    public void setProperty(Property p) {
        property = p;
    }

    public String getPropertyName() {
        return name;
    }

    // --- the object ---

    private String method(String prefix) {
        return prefix + Character.toUpperCase(name.charAt(0)) + name.substring(1);
    }

    private static Method find(Class<?> c, String name, Class<?> arg) {
        for (; c != null; c = c.getSuperclass()) for (Method m : c.getDeclaredMethods()) {
            if (!m.getName().equals(name)) continue;
            Class<?>[] t = m.getParameterTypes();
            if (arg == null ? t.length != 0 : t.length != 1 || !fits(t[0], arg)) continue;
            m.setAccessible(true);
            return m;
        }
        return null;
    }

    private static boolean fits(Class<?> to, Class<?> from) {
        if (to.isAssignableFrom(from) || to == float.class && (from == Float.class || from == int.class) || to == int.class && from == Integer.class) return true;
        return to == Float.class && from == float.class || to == Integer.class && from == int.class || to == double.class && from == float.class || to == Object.class;
    }

    private void look(Object o) {
        if (found == o.getClass()) return;
        found = o.getClass();
        Class<?> t = Object.class;
        for (Keyframe k : frames) if (k.type != Object.class) t = k.type;
        if (converter != null) t = converter.to;
        set = find(found, method("set"), t);
        get = find(found, method("get"), null);
        if (get == null) get = find(found, name, null);
        if (set == null) android.util.Log.w("PropertyValuesHolder", "Method " + method("set") + "() with type " + t + " not found on target class " + found);
    }

    @SuppressWarnings("unchecked")
    private Object read(Object o) {
        try {
            if (property != null) return property.get(o);
            if (get != null) return get.invoke(o);
        } catch (IllegalAccessException e) {
        } catch (InvocationTargetException e) {}
        android.util.Log.w("PropertyValuesHolder", "Method " + method("get") + "() not found on target class " + o.getClass());
        return null;
    }

    @SuppressWarnings("unchecked")
    void begin(Object o) {
        if (o == null) return;
        if (property == null) look(o);
        for (int i = 0; i < frames.length; i++) {
            Keyframe k = frames[i];
            if (k.value != null && !k.taken) continue;
            Object v = read(o);
            if (v != null && converter instanceof BidirectionalTypeConverter) v = ((BidirectionalTypeConverter) converter).convertBack(v);
            if (v == null) v = k.type == int.class ? (Object) 0 : k.type == float.class ? (Object) 0f : frames[frames.length - 1].value;
            k.value = v;
            k.taken = true;
        }
    }

    @SuppressWarnings("unchecked")
    void put(Object o) {
        if (o == null || name == null && property == null) return;
        if (property != null) {
            property.set(o, now);
            return;
        }
        if (set == null) return;
        try {
            set.invoke(o, now);
        } catch (IllegalAccessException e) {
            android.util.Log.e("PropertyValuesHolder", e.toString());
        } catch (InvocationTargetException e) {
            if (e.getCause() instanceof RuntimeException) throw (RuntimeException) e.getCause();
            if (e.getCause() instanceof Error) throw (Error) e.getCause();
            android.util.Log.e("PropertyValuesHolder", e.getCause().toString());
        }
    }

    @SuppressWarnings("unchecked")
    void at(float f) {
        int i = 1;
        while (i < frames.length - 1 && f >= frames[i].at) i++;
        Keyframe a = frames[i - 1], b = frames[i];
        float span = b.at - a.at, t = span == 0 ? 1 : (f - a.at) / span;
        if (b.getInterpolator() != null) t = b.getInterpolator().getInterpolation(t);
        Object x = a.value, y = b.value;
        if (evaluator != null) now = evaluator.evaluate(t, x, y);
        else if (x instanceof Float && y instanceof Number) now = (Float) x + t * (((Number) y).floatValue() - (Float) x);
        else if (x instanceof Integer && y instanceof Number) now = (Integer) x + (int) (t * (((Number) y).intValue() - (Integer) x));
        else if (x instanceof Number && y instanceof Number) now = ((Number) x).floatValue() + t * (((Number) y).floatValue() - ((Number) x).floatValue());
        else now = t < 1 ? x : y;
        if (converter != null) now = converter.convert(now);
    }

    Object value() {
        return now;
    }

    public PropertyValuesHolder clone() {
        try {
            PropertyValuesHolder h = (PropertyValuesHolder) super.clone();
            h.frames = new Keyframe[frames.length];
            for (int i = 0; i < frames.length; i++) h.frames[i] = frames[i].clone();
            return h;
        } catch (CloneNotSupportedException e) {
            throw new AssertionError(e);
        }
    }

    public String toString() {
        StringBuilder b = new StringBuilder(String.valueOf(name)).append(':');
        for (Keyframe k : frames) b.append("  ").append(k.value);
        return b.toString();
    }
}
