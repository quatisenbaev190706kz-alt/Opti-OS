package java.lang.reflect;

import opti.Generic;
import opti.Mirror;

public final class Constructor<T> extends Executable {
    /** Made by opti.Mirror. */
    public Constructor(Class<T> owner, String sig, int id, int flags) {
        super(owner, "<init>", sig, id, flags);
    }

    public String getName() {
        return owner.getName();
    }

    @SuppressWarnings("unchecked")
    public Class<T> getDeclaringClass() {
        return (Class<T>) owner;
    }

    @SuppressWarnings("unchecked")
    public TypeVariable<Constructor<T>>[] getTypeParameters() {
        return (TypeVariable<Constructor<T>>[]) (Object) Generic.of(this).variables;
    }

    @SuppressWarnings("unchecked")
    public T newInstance(Object... args) throws InstantiationException, IllegalAccessException, InvocationTargetException {
        check(owner, flags);
        if (owner.isEnum()) throw new IllegalArgumentException("Cannot create an enum " + owner);
        if (args == null) args = new Object[0];
        long[] bits = bits(args);
        // Strings and builders are made by the VM itself.
        if (owner == (Class<?>) String.class) return (T) string(args);
        Object o = Mirror.allocate(owner);
        try {
            Mirror.callVoid(id, o, bits, args);
        } catch (Throwable t) {
            throw new InvocationTargetException(t);
        }
        return (T) o;
    }

    private Object string(Object[] l) throws InvocationTargetException {
        try {
            if (l.length == 0) return "";
            if (l[0] instanceof String) return l[0].toString();
            if (l.length == 1 && l[0] instanceof char[]) return new String((char[]) l[0]);
            if (l.length == 1 && l[0] instanceof byte[]) return new String((byte[]) l[0]);
            if (l.length == 2 && l[0] instanceof byte[] && l[1] instanceof String) return new String((byte[]) l[0], (String) l[1]);
            if (l.length == 1) return l[0].toString();
        } catch (Exception e) {
            throw new InvocationTargetException(e);
        }
        throw new UnsupportedOperationException("new String" + sig);
    }

    public String toString() {
        String m = Modifier.toString(getModifiers());
        return (m.isEmpty() ? "" : m + " ") + owner.getName() + list();
    }
}
