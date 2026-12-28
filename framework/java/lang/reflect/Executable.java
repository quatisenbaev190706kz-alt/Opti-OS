package java.lang.reflect;

import java.lang.annotation.Annotation;
import opti.Box;
import opti.Generic;
import opti.Mirror;
import opti.Note;

/** What methods and constructors share. */
public abstract class Executable extends AccessibleObject implements Member, GenericDeclaration {
    final Class<?> owner;
    final String name, sig;
    /** Its number in the VM. */
    final int id, flags;
    private Class<?>[] types;

    Executable(Class<?> owner, String name, String sig, int id, int flags) {
        this.owner = owner;
        this.name = name;
        this.sig = sig;
        this.id = id;
        this.flags = flags;
    }

    public final String opti$signature() {
        return sig;
    }

    public Class<?> getDeclaringClass() {
        return owner;
    }

    public int getModifiers() {
        // 0x20000 is what DEX has for synchronized; bridges and varargs are none.
        return flags & 0xd3f | ((flags & 0x20000) != 0 ? Modifier.SYNCHRONIZED : 0);
    }

    public boolean isSynthetic() {
        return (flags & 0x1000) != 0;
    }

    public boolean isVarArgs() {
        return (flags & 0x80) != 0;
    }

    final Class<?>[] types() {
        return types != null ? types : (types = Mirror.parameters(sig));
    }

    public Class<?>[] getParameterTypes() {
        return types().clone();
    }

    public int getParameterCount() {
        return types().length;
    }

    public Type[] getGenericParameterTypes() {
        Type[] l = Generic.of(this).types;
        return l.length == types().length ? l : getParameterTypes();
    }

    public Class<?>[] getExceptionTypes() {
        for (Note n : opti$notes()) if (n.type.equals("Ldalvik/annotation/Throws;")) {
            Object[] l = (Object[]) n.get("value");
            java.util.ArrayList<Class<?>> r = new java.util.ArrayList<Class<?>>();
            for (Object o : l) if (o instanceof Class) r.add((Class<?>) o);
            return r.toArray(new Class<?>[0]);
        }
        return new Class<?>[0];
    }

    public Type[] getGenericExceptionTypes() {
        return getExceptionTypes();
    }

    public Note[] opti$notes() {
        return Mirror.notes(owner, 1, id);
    }

    public Annotation[] getDeclaredAnnotations() {
        return Note.visible(opti$notes());
    }

    public Annotation[][] getParameterAnnotations() {
        Object[] l = Mirror.parameterNotes(owner, id);
        Annotation[][] r = new Annotation[types().length][];
        // Those of parameters the compiler added are not listed.
        int skip = r.length - l.length;
        for (int i = 0; i < r.length; i++) r[i] = i < skip || l.length == 0 ? new Annotation[0] : Note.visible((Note[]) l[i - skip]);
        return r;
    }

    /** Has the arguments fit; returns the primitive ones, and l keeps the others. */
    final long[] bits(Object[] l) {
        Class<?>[] t = types();
        if (l.length != t.length) throw new IllegalArgumentException("Wrong number of arguments; expected " + t.length + ", got " + l.length);
        long[] r = new long[l.length];
        for (int i = 0; i < l.length; i++) {
            if (t[i].isPrimitive()) {
                if (l[i] == null) throw new IllegalArgumentException("method " + this + " argument " + (i + 1) + " has type " + t[i] + ", got null");
                r[i] = Box.bits(Box.letter(t[i]), l[i]);
            } else if (l[i] != null && !t[i].isInstance(l[i])) {
                throw new IllegalArgumentException("method " + this + " argument " + (i + 1) + " has type " + t[i].getName() + ", got " + l[i].getClass().getName());
            }
        }
        return r;
    }

    public boolean equals(Object o) {
        return o instanceof Executable && ((Executable) o).id == id;
    }

    public int hashCode() {
        return owner.getName().hashCode() ^ name.hashCode();
    }

    final String list() {
        StringBuilder b = new StringBuilder("(");
        for (Class<?> c : types()) b.append(b.length() > 1 ? "," : "").append(c.getTypeName());
        b.append(')');
        Class<?>[] l = getExceptionTypes();
        for (int i = 0; i < l.length; i++) b.append(i > 0 ? "," : " throws ").append(l[i].getName());
        return b.toString();
    }

    public String toGenericString() {
        return toString();
    }
}
