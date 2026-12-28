package opti;

import java.lang.reflect.Constructor;
import java.lang.reflect.Executable;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;

/** Reflection in the VM, see crates/dexvm/src/reflect.rs. */
public final class Mirror {
    private Mirror() {}

    /** Name, type, {number, flags} of each: 0 fields, 1 methods, 2 constructors. */
    private static native Object[] members(Class<?> c, int kind);
    /** Its class, then the same. */
    private static native Object[] method(int id, Object unused);
    private static native Object[] notes(Class<?> c, int kind, int id, Object unused);
    public static native Object allocate(Class<?> c) throws InstantiationException;
    public static native Class<?> proxy(String name, Class<?>[] interfaces);
    public static native long bits(Class<?> c, boolean fixed, int slot, Object o);
    public static native Object ref(Class<?> c, boolean fixed, int slot, Object o);
    public static native void setBits(Class<?> c, boolean fixed, int slot, Object o, long v);
    public static native void setRef(Class<?> c, boolean fixed, int slot, Object o, Object v);
    /** Floats are ints and doubles longs here. */
    public static native void callVoid(int id, Object o, long[] bits, Object[] refs);
    public static native int callInt(int id, Object o, long[] bits, Object[] refs);
    public static native long callWide(int id, Object o, long[] bits, Object[] refs);
    public static native Object callRef(int id, Object o, long[] bits, Object[] refs);

    public static Note[] notes(Class<?> c, int kind, int id) {
        return (Note[]) notes(c, kind, id, null);
    }

    public static Object[] parameterNotes(Class<?> c, int id) {
        return notes(c, 3, id, null);
    }

    public static void fields(Class<?> c, ArrayList<Field> to) {
        Object[] l = members(c, 0);
        for (int i = 0; i < l.length; i += 3) to.add(new Field(c, (String) l[i], (String) l[i + 1], ((int[]) l[i + 2])[0], ((int[]) l[i + 2])[1]));
    }

    public static void methods(Class<?> c, ArrayList<Method> to) {
        Object[] l = members(c, 1);
        for (int i = 0; i < l.length; i += 3) to.add(new Method(c, (String) l[i], (String) l[i + 1], ((int[]) l[i + 2])[0], ((int[]) l[i + 2])[1]));
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    public static void constructors(Class<?> c, ArrayList<Constructor<?>> to) {
        Object[] l = members(c, 2);
        for (int i = 0; i < l.length; i += 3) to.add(new Constructor(c, (String) l[i + 1], ((int[]) l[i + 2])[0], ((int[]) l[i + 2])[1]));
    }

    public static Method method(int id) {
        Object[] l = method(id, null);
        return new Method((Class<?>) l[0], (String) l[1], (String) l[2], id, ((int[]) l[3])[1]);
    }

    /** The class of a descriptor. */
    public static native Class<?> type(String s);

    public static Class<?>[] parameters(String sig) {
        ArrayList<Class<?>> r = new ArrayList<Class<?>>();
        for (int i = 1; sig.charAt(i) != ')'; ) {
            int from = i;
            while (sig.charAt(i) == '[') i++;
            i = sig.charAt(i) == 'L' ? sig.indexOf(';', i) + 1 : i + 1;
            r.add(type(sig.substring(from, i)));
        }
        return r.toArray(new Class<?>[0]);
    }

    /** Name and signature, as the VM tells methods apart. */
    public static String key(Executable e) {
        return (e instanceof Method ? e.getName() : "<init>") + e.opti$signature();
    }

    /** o.name(v), for what a layout or a menu says to do on a click. */
    public static void call(Object o, String name, Class<?> type, Object v) {
        try {
            Method m = o.getClass().getMethod(name, type);
            m.setAccessible(true);
            m.invoke(o, v);
        } catch (NoSuchMethodException e) {
            throw new IllegalStateException("Could not find method " + name + "(" + type.getSimpleName() + ") in " + o.getClass().getName() + " for android:onClick", e);
        } catch (IllegalAccessException e) {
            throw new IllegalStateException("Could not execute non-public method for android:onClick", e);
        } catch (java.lang.reflect.InvocationTargetException e) {
            throw new IllegalStateException("Could not execute method for android:onClick", e.getCause());
        }
    }

    public static boolean same(Class<?>[] a, Class<?>[] b) {
        int n = b == null ? 0 : b.length;
        if (a.length != n) return false;
        for (int i = 0; i < n; i++) if (a[i] != b[i]) return false;
        return true;
    }
}
