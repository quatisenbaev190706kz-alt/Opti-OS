package android.animation;

import android.graphics.Path;
import android.util.Property;

public final class ObjectAnimator extends ValueAnimator {
    private Object target;
    private String name;
    private Property property;
    private boolean autoCancel;

    public ObjectAnimator() {}

    private static ObjectAnimator with(Object target, PropertyValuesHolder... l) {
        ObjectAnimator a = new ObjectAnimator();
        a.target = target;
        a.setValues(l);
        return a;
    }

    public static ObjectAnimator ofInt(Object o, String name, int... l) {
        return with(o, PropertyValuesHolder.ofInt(name, l));
    }

    public static <T> ObjectAnimator ofInt(T o, Property<T, Integer> p, int... l) {
        return with(o, PropertyValuesHolder.ofInt(p, l));
    }

    public static ObjectAnimator ofArgb(Object o, String name, int... l) {
        ObjectAnimator a = ofInt(o, name, l);
        a.setEvaluator(ArgbEvaluator.ONE);
        return a;
    }

    public static <T> ObjectAnimator ofArgb(T o, Property<T, Integer> p, int... l) {
        ObjectAnimator a = ofInt(o, p, l);
        a.setEvaluator(ArgbEvaluator.ONE);
        return a;
    }

    public static ObjectAnimator ofFloat(Object o, String name, float... l) {
        return with(o, PropertyValuesHolder.ofFloat(name, l));
    }

    public static <T> ObjectAnimator ofFloat(T o, Property<T, Float> p, float... l) {
        return with(o, PropertyValuesHolder.ofFloat(p, l));
    }

    private static PropertyValuesHolder along(PropertyValuesHolder h, Path path, boolean x, boolean whole) {
        Keyframe[] l = PropertyValuesHolder.along(path);
        for (Keyframe k : l) {
            float v = x ? ((android.graphics.PointF) k.value).x : ((android.graphics.PointF) k.value).y;
            k.value = whole ? (Object) Math.round(v) : (Object) v;
            k.type = whole ? int.class : float.class;
        }
        h.setKeyframes(l);
        return h;
    }

    public static ObjectAnimator ofFloat(Object o, String x, String y, Path p) {
        return with(o, along(PropertyValuesHolder.ofFloat(x, 0), p, true, false), along(PropertyValuesHolder.ofFloat(y, 0), p, false, false));
    }

    public static <T> ObjectAnimator ofFloat(T o, Property<T, Float> x, Property<T, Float> y, Path p) {
        return with(o, along(PropertyValuesHolder.ofFloat(x, 0), p, true, false), along(PropertyValuesHolder.ofFloat(y, 0), p, false, false));
    }

    public static ObjectAnimator ofInt(Object o, String x, String y, Path p) {
        return with(o, along(PropertyValuesHolder.ofInt(x, 0), p, true, true), along(PropertyValuesHolder.ofInt(y, 0), p, false, true));
    }

    public static ObjectAnimator ofObject(Object o, String name, TypeEvaluator e, Object... l) {
        return with(o, PropertyValuesHolder.ofObject(name, e, l));
    }

    public static <T, V> ObjectAnimator ofObject(T o, Property<T, V> p, TypeEvaluator<V> e, V... l) {
        return with(o, PropertyValuesHolder.ofObject(p, e, l));
    }

    public static ObjectAnimator ofObject(Object o, String name, TypeConverter<android.graphics.PointF, ?> c, Path path) {
        return with(o, PropertyValuesHolder.ofObject(name, c, path));
    }

    public static <T, V> ObjectAnimator ofObject(T o, Property<T, V> p, TypeConverter<android.graphics.PointF, V> c, Path path) {
        return with(o, PropertyValuesHolder.ofObject(p, c, path));
    }

    public static ObjectAnimator ofPropertyValuesHolder(Object o, PropertyValuesHolder... l) {
        return with(o, l);
    }

    public void setFloatValues(float... l) {
        if (values.length > 0) super.setFloatValues(l);
        else setValues(property != null ? PropertyValuesHolder.ofFloat(property, l) : PropertyValuesHolder.ofFloat(name, l));
    }

    public void setIntValues(int... l) {
        if (values.length > 0) super.setIntValues(l);
        else setValues(property != null ? PropertyValuesHolder.ofInt(property, l) : PropertyValuesHolder.ofInt(name, l));
    }

    public void setObjectValues(Object... l) {
        if (values.length > 0) super.setObjectValues(l);
        else setValues(PropertyValuesHolder.ofObject(name, null, l));
    }

    public void setPropertyName(String s) {
        name = s;
        if (values.length > 0) values[0].setPropertyName(s);
    }

    public String getPropertyName() {
        if (name != null) return name;
        StringBuilder b = new StringBuilder();
        for (PropertyValuesHolder h : values) b.append(b.length() > 0 ? "," : "").append(h.getPropertyName());
        return b.length() == 0 ? null : b.toString();
    }

    public void setProperty(Property p) {
        property = p;
        name = p.getName();
        if (values.length > 0) values[0].setProperty(p);
    }

    public void setAutoCancel(boolean on) {
        autoCancel = on;
    }

    public Object getTarget() {
        return target;
    }

    public void setTarget(Object o) {
        if (o == target) return;
        if (isStarted()) cancel();
        target = o;
        // What was taken from the old one is asked of the new one.
        setValues(values);
    }

    Object object() {
        return target;
    }

    public ObjectAnimator setDuration(long ms) {
        super.setDuration(ms);
        return this;
    }

    public void start() {
        // From where the object is by now.
        setValues(values);
        super.start();
    }

    void update() {
        for (PropertyValuesHolder h : values) h.put(target);
        super.update();
    }

    public ObjectAnimator clone() {
        return (ObjectAnimator) super.clone();
    }

    public String toString() {
        return "ObjectAnimator@" + Integer.toHexString(hashCode()) + ", target " + target;
    }
}
