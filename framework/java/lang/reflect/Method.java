package java.lang.reflect;

import opti.Box;
import opti.Generic;
import opti.Mirror;
import opti.Note;

public final class Method extends Executable {
    private Class<?> result;

    /** Made by opti.Mirror. */
    public Method(Class<?> owner, String name, String sig, int id, int flags) {
        super(owner, name, sig, id, flags);
    }

    public String getName() {
        return name;
    }

    public boolean isBridge() {
        return (flags & 0x40) != 0;
    }

    public boolean isDefault() {
        return owner.isInterface() && (flags & (Modifier.ABSTRACT | Modifier.STATIC)) == 0;
    }

    public Class<?> getReturnType() {
        return result != null ? result : (result = Mirror.type(sig.substring(sig.indexOf(')') + 1)));
    }

    public Type getGenericReturnType() {
        Type t = Generic.of(this).result;
        return t != null ? t : getReturnType();
    }

    @SuppressWarnings("unchecked")
    public TypeVariable<Method>[] getTypeParameters() {
        return (TypeVariable<Method>[]) (Object) Generic.of(this).variables;
    }

    /** For a method of an annotation. */
    public Object getDefaultValue() {
        for (Note n : Mirror.notes(owner, -1, 0)) {
            if (!n.type.equals("Ldalvik/annotation/AnnotationDefault;")) continue;
            Object o = ((Note) n.get("value")).get(name);
            return o == null ? null : Note.fit(o, getReturnType());
        }
        return null;
    }

    public Object invoke(Object o, Object... args) throws IllegalAccessException, InvocationTargetException {
        check(owner, flags);
        if ((flags & Modifier.STATIC) == 0) {
            if (o == null) throw new NullPointerException("null receiver");
            if (!owner.isInstance(o)) throw new IllegalArgumentException("Expected receiver of type " + owner.getName() + ", but got " + o.getClass().getName());
        }
        if (args == null) args = new Object[0];
        long[] bits = bits(args);
        char k = sig.charAt(sig.indexOf(')') + 1);
        try {
            if (k == 'L' || k == '[') return Mirror.callRef(id, o, bits, args);
            if (k == 'J' || k == 'D') return Box.wrap(k, Mirror.callWide(id, o, bits, args));
            if (k != 'V') return Box.wrap(k, Mirror.callInt(id, o, bits, args));
            Mirror.callVoid(id, o, bits, args);
            return null;
        } catch (Throwable t) {
            throw new InvocationTargetException(t);
        }
    }

    public String toString() {
        String m = Modifier.toString(getModifiers());
        return (m.isEmpty() ? "" : m + " ") + getReturnType().getTypeName() + " " + owner.getName() + "." + name + list();
    }
}
