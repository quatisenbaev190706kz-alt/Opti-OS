package java.lang.reflect;

import java.lang.annotation.Annotation;
import opti.Box;
import opti.Generic;
import opti.Mirror;
import opti.Note;

public final class Field extends AccessibleObject implements Member {
    private final Class<?> owner;
    private final String name, type;
    private final int slot, flags;
    private Class<?> resolved;

    /** Made by opti.Mirror. */
    public Field(Class<?> owner, String name, String type, int slot, int flags) {
        this.owner = owner;
        this.name = name;
        this.type = type;
        this.slot = slot;
        this.flags = flags;
    }

    public Class<?> getDeclaringClass() {
        return owner;
    }

    public String getName() {
        return name;
    }

    public int getModifiers() {
        return flags & 0xdf;
    }

    public boolean isEnumConstant() {
        return (flags & 0x4000) != 0;
    }

    public boolean isSynthetic() {
        return (flags & 0x1000) != 0;
    }

    public Class<?> getType() {
        return resolved != null ? resolved : (resolved = Mirror.type(type));
    }

    public Type getGenericType() {
        Generic g = Generic.of(this);
        return g.types.length > 0 ? g.types[0] : getType();
    }

    private boolean fixed() {
        return (flags & Modifier.STATIC) != 0;
    }

    private void target(Object o) throws IllegalAccessException {
        check(owner, flags);
        if (fixed()) return;
        if (o == null) throw new NullPointerException("null receiver");
        if (!owner.isInstance(o)) throw new IllegalArgumentException("Expected receiver of type " + owner.getName() + ", but got " + o.getClass().getName());
    }

    public Object get(Object o) throws IllegalAccessException {
        target(o);
        char k = type.charAt(0);
        return k == 'L' || k == '[' ? Mirror.ref(owner, fixed(), slot, o) : Box.wrap(k, Mirror.bits(owner, fixed(), slot, o));
    }

    public void set(Object o, Object v) throws IllegalAccessException {
        target(o);
        if ((flags & Modifier.FINAL) != 0 && (!open || fixed())) throw new IllegalAccessException("Cannot set " + (fixed() ? "static " : "") + "final field " + this);
        char k = type.charAt(0);
        if (k != 'L' && k != '[') {
            if (v == null) throw new NullPointerException("null for a field of type " + getType());
            Mirror.setBits(owner, fixed(), slot, o, Box.bits(k, v));
            return;
        }
        if (v != null && !getType().isInstance(v)) throw new IllegalArgumentException("field " + owner.getName() + "." + name + " has type " + getType().getName() + ", got " + v.getClass().getName());
        Mirror.setRef(owner, fixed(), slot, o, v);
    }

    private long number(Object o, char to) throws IllegalAccessException {
        target(o);
        char k = type.charAt(0);
        if (k == 'L' || k == '[') throw new IllegalArgumentException("Not a primitive field: " + this);
        return Box.bits(to, Box.wrap(k, Mirror.bits(owner, fixed(), slot, o)));
    }

    public boolean getBoolean(Object o) throws IllegalAccessException {
        return number(o, 'Z') != 0;
    }

    public byte getByte(Object o) throws IllegalAccessException {
        return (byte) number(o, 'B');
    }

    public char getChar(Object o) throws IllegalAccessException {
        return (char) number(o, 'C');
    }

    public short getShort(Object o) throws IllegalAccessException {
        return (short) number(o, 'S');
    }

    public int getInt(Object o) throws IllegalAccessException {
        return (int) number(o, 'I');
    }

    public long getLong(Object o) throws IllegalAccessException {
        return number(o, 'J');
    }

    public float getFloat(Object o) throws IllegalAccessException {
        return Float.intBitsToFloat((int) number(o, 'F'));
    }

    public double getDouble(Object o) throws IllegalAccessException {
        return Double.longBitsToDouble(number(o, 'D'));
    }

    public void setBoolean(Object o, boolean v) throws IllegalAccessException {
        set(o, v);
    }

    public void setByte(Object o, byte v) throws IllegalAccessException {
        set(o, v);
    }

    public void setChar(Object o, char v) throws IllegalAccessException {
        set(o, v);
    }

    public void setShort(Object o, short v) throws IllegalAccessException {
        set(o, v);
    }

    public void setInt(Object o, int v) throws IllegalAccessException {
        set(o, v);
    }

    public void setLong(Object o, long v) throws IllegalAccessException {
        set(o, v);
    }

    public void setFloat(Object o, float v) throws IllegalAccessException {
        set(o, v);
    }

    public void setDouble(Object o, double v) throws IllegalAccessException {
        set(o, v);
    }

    public Note[] opti$notes() {
        return Mirror.notes(owner, fixed() ? 4 : 0, slot);
    }

    public Annotation[] getDeclaredAnnotations() {
        return Note.visible(opti$notes());
    }

    public boolean equals(Object o) {
        return o instanceof Field && ((Field) o).owner == owner && ((Field) o).slot == slot && ((Field) o).name.equals(name);
    }

    public int hashCode() {
        return owner.getName().hashCode() ^ name.hashCode();
    }

    public String toGenericString() {
        return toString();
    }

    public String toString() {
        String m = Modifier.toString(getModifiers());
        return (m.isEmpty() ? "" : m + " ") + getType().getTypeName() + " " + owner.getName() + "." + name;
    }
}
