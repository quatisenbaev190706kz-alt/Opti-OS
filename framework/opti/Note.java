package opti;

import java.lang.annotation.Annotation;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Map;

/** An annotation as it is in the DEX file; made by the VM. */
public final class Note {
    /** 1 if the app may see it. */
    public int visibility;
    /** The descriptor of its class. */
    public String type;
    /** Name, value, and so on; arrays are Object[] and annotations are Notes. */
    Object[] values;

    public Object get(String name) {
        for (int i = 0; i < values.length; i += 2) if (values[i].equals(name)) return values[i + 1];
        return null;
    }

    public static Annotation[] visible(Note[] l) {
        ArrayList<Annotation> r = new ArrayList<Annotation>();
        for (Note n : l) if (n.visibility == 1) try {
            r.add(n.annotation());
        } catch (NoClassDefFoundError e) {
            // As on Android: what is not there is not seen.
        }
        return r.toArray(new Annotation[0]);
    }

    @SuppressWarnings("unchecked")
    public static <A extends Annotation> A find(Annotation[] l, Class<A> type) {
        for (Annotation a : l) if (a.annotationType() == type) return (A) a;
        return null;
    }

    public Annotation annotation() {
        Class<?> c = Mirror.type(type);
        return (Annotation) Proxy.newProxyInstance(null, new Class<?>[] {c}, new Handler(c, this));
    }

    /** A value in the shape the method of the annotation returns. */
    public static Object fit(Object o, Class<?> to) {
        if (o instanceof Note) return ((Note) o).annotation();
        if (!(o instanceof Object[])) return o;
        Object[] l = (Object[]) o;
        Class<?> c = to.getComponentType();
        Object r = c.newArray(l.length);
        for (int i = 0; i < l.length; i++) {
            Object v = fit(l[i], c);
            if (r instanceof int[]) ((int[]) r)[i] = (Integer) v;
            else if (r instanceof long[]) ((long[]) r)[i] = (Long) v;
            else if (r instanceof boolean[]) ((boolean[]) r)[i] = (Boolean) v;
            else if (r instanceof float[]) ((float[]) r)[i] = (Float) v;
            else if (r instanceof double[]) ((double[]) r)[i] = (Double) v;
            else if (r instanceof char[]) ((char[]) r)[i] = (Character) v;
            else if (r instanceof byte[]) ((byte[]) r)[i] = (Byte) v;
            else if (r instanceof short[]) ((short[]) r)[i] = (Short) v;
            else ((Object[]) r)[i] = v;
        }
        return r;
    }

    private static boolean same(Object a, Object b) {
        return Arrays.deepEquals(new Object[] {a}, new Object[] {b});
    }

    private static int hash(Object o) {
        return o.getClass().isArray() ? Arrays.deepHashCode(new Object[] {o}) - 31 : o.hashCode();
    }

    private static final class Handler implements InvocationHandler {
        private final Class<?> type;
        private final LinkedHashMap<String, Object> values = new LinkedHashMap<String, Object>();

        Handler(Class<?> c, Note n) {
            type = c;
            for (Method m : c.getDeclaredMethods()) {
                Object v = n.get(m.getName());
                v = v == null ? m.getDefaultValue() : fit(v, m.getReturnType());
                if (v != null) values.put(m.getName(), v);
            }
        }

        public Object invoke(Object self, Method m, Object[] args) throws Throwable {
            String n = m.getName();
            if (args != null) return n.equals("equals") && equal(args[0]);
            if (values.containsKey(n)) {
                Object v = values.get(n);
                // Nobody may change what the others get.
                return v instanceof Object[] ? ((Object[]) v).clone() : v;
            }
            if (n.equals("annotationType")) return type;
            if (n.equals("hashCode")) {
                int h = 0;
                for (Map.Entry<String, Object> e : values.entrySet()) h += 127 * e.getKey().hashCode() ^ hash(e.getValue());
                return h;
            }
            if (n.equals("toString")) {
                StringBuilder b = new StringBuilder("@").append(type.getName()).append('(');
                String sep = "";
                for (Map.Entry<String, Object> e : values.entrySet()) {
                    String v = Arrays.deepToString(new Object[] {e.getValue()});
                    b.append(sep).append(e.getKey()).append('=').append(v, 1, v.length() - 1);
                    sep = ", ";
                }
                return b.append(')').toString();
            }
            throw new java.lang.annotation.IncompleteAnnotationException(type.asSubclass(Annotation.class), n);
        }

        private boolean equal(Object o) throws Exception {
            if (!type.isInstance(o)) return false;
            for (Method m : type.getDeclaredMethods()) if (!same(values.get(m.getName()), m.invoke(o))) return false;
            return true;
        }
    }
}
