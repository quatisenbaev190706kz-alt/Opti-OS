package android.animation;

/** A value at a time; without a value it takes the one the object has. */
public class Keyframe implements Cloneable {
    float at;
    Object value;
    Class<?> type;
    private TimeInterpolator curve;
    /** The value is from the object, and has to be asked for again. */
    boolean taken;

    Keyframe(float at, Object v, Class<?> type) {
        this.at = at;
        value = v;
        this.type = type;
    }

    public static Keyframe ofInt(float at, int v) {
        return new Keyframe(at, v, int.class);
    }

    public static Keyframe ofInt(float at) {
        return new Keyframe(at, null, int.class);
    }

    public static Keyframe ofFloat(float at, float v) {
        return new Keyframe(at, v, float.class);
    }

    public static Keyframe ofFloat(float at) {
        return new Keyframe(at, null, float.class);
    }

    public static Keyframe ofObject(float at, Object v) {
        return new Keyframe(at, v, v == null ? Object.class : v.getClass());
    }

    public static Keyframe ofObject(float at) {
        return new Keyframe(at, null, Object.class);
    }

    public boolean hasValue() {
        return value != null;
    }

    public Object getValue() {
        return value;
    }

    public void setValue(Object v) {
        value = v;
    }

    public float getFraction() {
        return at;
    }

    public void setFraction(float f) {
        at = f;
    }

    public TimeInterpolator getInterpolator() {
        return curve;
    }

    public void setInterpolator(TimeInterpolator i) {
        curve = i;
    }

    public Class getType() {
        return type;
    }

    public Keyframe clone() {
        try {
            return (Keyframe) super.clone();
        } catch (CloneNotSupportedException e) {
            throw new AssertionError(e);
        }
    }
}
