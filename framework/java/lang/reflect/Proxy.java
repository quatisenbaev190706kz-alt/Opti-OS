package java.lang.reflect;

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import opti.Box;
import opti.Mirror;

/** The VM makes the classes; their methods come in at opti$void and so on. */
public class Proxy implements java.io.Serializable {
    private static final HashMap<List<Class<?>>, Class<?>> classes = new HashMap<List<Class<?>>, Class<?>>();
    private static final HashMap<Integer, Method> methods = new HashMap<Integer, Method>();

    protected InvocationHandler h;

    protected Proxy(InvocationHandler h) {
        this.h = h;
    }

    public static synchronized Class<?> getProxyClass(ClassLoader l, Class<?>... interfaces) {
        List<Class<?>> k = Arrays.asList(interfaces.clone());
        Class<?> c = classes.get(k);
        if (c != null) return c;
        for (Class<?> i : interfaces) if (!i.isInterface()) throw new IllegalArgumentException(i + " is not an interface");
        c = Mirror.proxy("$Proxy" + classes.size(), interfaces);
        classes.put(k, c);
        return c;
    }

    public static Object newProxyInstance(ClassLoader l, Class<?>[] interfaces, InvocationHandler h) {
        if (h == null) throw new NullPointerException("h == null");
        try {
            Proxy p = (Proxy) Mirror.allocate(getProxyClass(l, interfaces));
            p.h = h;
            return p;
        } catch (InstantiationException e) {
            throw new RuntimeException(e);
        }
    }

    public static boolean isProxyClass(Class<?> c) {
        return Proxy.class.isAssignableFrom(c) && c != (Class<?>) Proxy.class;
    }

    public static InvocationHandler getInvocationHandler(Object o) {
        if (!(o instanceof Proxy)) throw new IllegalArgumentException("not a proxy instance");
        return ((Proxy) o).h;
    }

    private static Method method(int id) {
        synchronized (methods) {
            Method m = methods.get(id);
            if (m == null) methods.put(id, m = Mirror.method(id));
            return m;
        }
    }

    private static Object run(Proxy p, int id, long[] bits, Object[] refs) {
        Method m = method(id);
        Class<?>[] t = m.types();
        for (int i = 0; i < t.length; i++) if (t[i].isPrimitive()) refs[i] = Box.wrap(Box.letter(t[i]), bits[i]);
        Object r;
        try {
            r = p.h.invoke(p, m, t.length == 0 ? null : refs);
        } catch (RuntimeException e) {
            throw e;
        } catch (Error e) {
            throw e;
        } catch (Throwable e) {
            for (Class<?> c : m.getExceptionTypes()) if (c.isInstance(e)) Proxy.<RuntimeException>sneak(e);
            throw new UndeclaredThrowableException(e);
        }
        Class<?> c = m.getReturnType();
        if (c == void.class) return null;
        if (c.isPrimitive()) {
            if (r == null) throw new NullPointerException("null returned from " + m);
            if (Box.of(r) != Box.letter(c)) throw new ClassCastException(r.getClass().getName() + " cannot be cast to " + c.getName());
        } else if (r != null && !c.isInstance(r)) {
            throw new ClassCastException(r.getClass().getName() + " cannot be cast to " + c.getName());
        }
        return r;
    }

    @SuppressWarnings("unchecked")
    private static <T extends Throwable> void sneak(Throwable t) throws T {
        throw (T) t;
    }

    static void opti$void(Proxy p, int id, long[] bits, Object[] refs) {
        run(p, id, bits, refs);
    }

    static Object opti$ref(Proxy p, int id, long[] bits, Object[] refs) {
        return run(p, id, bits, refs);
    }

    static int opti$int(Proxy p, int id, long[] bits, Object[] refs) {
        Object r = run(p, id, bits, refs);
        return (int) Box.bits(Box.of(r), r);
    }

    static long opti$wide(Proxy p, int id, long[] bits, Object[] refs) {
        Object r = run(p, id, bits, refs);
        return Box.bits(Box.of(r), r);
    }
}
