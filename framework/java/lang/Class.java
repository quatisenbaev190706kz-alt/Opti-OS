package java.lang;

import java.io.InputStream;
import java.lang.annotation.Annotation;
import java.lang.reflect.AnnotatedElement;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.GenericDeclaration;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.lang.reflect.Type;
import java.lang.reflect.TypeVariable;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import opti.Generic;
import opti.Mirror;
import opti.Note;

public final class Class<T> implements GenericDeclaration, Type, AnnotatedElement, java.io.Serializable {
    private Class() {}

    public native String getName();
    private static native Class<?> find(String name) throws ClassNotFoundException;
    /** Throws a NoClassDefFoundError if there is none. */
    static native Class<?> of(String descriptor);
    native String descriptor();
    native void initialize();
    native int flags();
    /** 0 a class of the system, 1 one of the app, 2 neither. */
    native int origin();
    public native T newInstance() throws InstantiationException, IllegalAccessException;
    public native boolean isInstance(Object o);
    public native boolean isAssignableFrom(Class<?> c);
    public native Class<? super T> getSuperclass();
    public native Class<?>[] getInterfaces();
    /** For an array class: a new array of the same type. */
    public native Object[] arrayOf(int length);

    public native Class<?> getComponentType();
    /** A new array of this type. */
    public native Object newArray(int length);
    /** By its letter in type descriptors: "I" is int. */
    static native Class<?> primitive(String letter);

    public static Class<?> forName(String name) throws ClassNotFoundException {
        return forName(name, true, null);
    }

    public static Class<?> forName(String name, boolean initialize, ClassLoader l) throws ClassNotFoundException {
        if (l != null && l != ClassLoader.getSystemClassLoader()) return l.loadClass(name);
        Class<?> c = find(name);
        if (initialize) c.initialize();
        return c;
    }

    // --- what it is ---

    private Note system(String type) {
        for (Note n : Mirror.notes(this, -1, 0)) if (n.type.equals("Ldalvik/annotation/" + type + ";")) return n;
        return null;
    }

    public int getModifiers() {
        if (isArray()) return getComponentType().getModifiers() & 7 | Modifier.FINAL | Modifier.ABSTRACT;
        Note n = system("InnerClass");
        int f = n == null ? flags() : (Integer) n.get("accessFlags");
        // Without ACC_SUPER, which is no modifier.
        return f & 0xffff & ~0x20;
    }

    public boolean isInterface() {
        return (flags() & Modifier.INTERFACE) != 0;
    }

    public boolean isAnnotation() {
        return (flags() & 0x2000) != 0;
    }

    public boolean isEnum() {
        return (flags() & 0x4000) != 0 && getSuperclass() == (Class<?>) Enum.class;
    }

    public boolean isSynthetic() {
        return (flags() & 0x1000) != 0;
    }

    public boolean isArray() {
        return getComponentType() != null;
    }

    public boolean isPrimitive() {
        return descriptor().length() == 1;
    }

    public boolean isAnonymousClass() {
        Note n = system("InnerClass");
        return n != null && n.get("name") == null;
    }

    public boolean isMemberClass() {
        return system("EnclosingClass") != null && !isAnonymousClass();
    }

    public boolean isLocalClass() {
        return system("EnclosingMethod") != null && !isAnonymousClass();
    }

    public Class<?> getDeclaringClass() {
        return isMemberClass() ? getEnclosingClass() : null;
    }

    public Class<?> getEnclosingClass() {
        Note n = system("EnclosingClass");
        if (n != null && n.get("value") instanceof Class) return (Class<?>) n.get("value");
        Method m = getEnclosingMethod();
        if (m != null) return m.getDeclaringClass();
        Constructor<?> c = getEnclosingConstructor();
        return c == null ? null : c.getDeclaringClass();
    }

    private String enclosing() {
        Note n = system("EnclosingMethod");
        return n == null ? null : (String) n.get("value");
    }

    public Method getEnclosingMethod() {
        String s = enclosing();
        if (s == null || s.startsWith("<")) return null;
        for (Method m : outer().getDeclaredMethods()) if (Mirror.key(m).equals(s)) return m;
        return null;
    }

    public Constructor<?> getEnclosingConstructor() {
        String s = enclosing();
        if (s == null || !s.startsWith("<init>")) return null;
        for (Constructor<?> c : outer().getDeclaredConstructors()) if (Mirror.key(c).equals(s)) return c;
        return null;
    }

    private Class<?> outer() {
        String n = getName();
        return of("L" + n.substring(0, n.lastIndexOf('$')).replace('.', '/') + ";");
    }

    public Class<?>[] getDeclaredClasses() {
        Note n = system("MemberClasses");
        if (n == null) return new Class<?>[0];
        Object[] l = (Object[]) n.get("value");
        ArrayList<Class<?>> r = new ArrayList<Class<?>>();
        for (Object o : l) if (o instanceof Class) r.add((Class<?>) o);
        return r.toArray(new Class<?>[0]);
    }

    public Class<?>[] getClasses() {
        ArrayList<Class<?>> r = new ArrayList<Class<?>>();
        for (Class<?> c = this; c != null; c = c.getSuperclass()) for (Class<?> i : c.getDeclaredClasses()) if (Modifier.isPublic(i.getModifiers())) r.add(i);
        return r.toArray(new Class<?>[0]);
    }

    public ClassLoader getClassLoader() {
        if (isArray()) return getComponentType().getClassLoader();
        // The classes of the system have the loader above that of the app.
        return origin() == 0 || isPrimitive() ? isPrimitive() ? null : ClassLoader.getSystemClassLoader().getParent() : ClassLoader.getSystemClassLoader();
    }

    public Package getPackage() {
        String n = getName();
        int dot = n.lastIndexOf('.');
        return isArray() || isPrimitive() || dot < 0 ? null : new Package(n.substring(0, dot));
    }

    public java.net.URL getResource(String name) {
        return null;
    }

    /** From the APK; relative to the package unless it begins with a slash. */
    public InputStream getResourceAsStream(String name) {
        if (name.startsWith("/")) name = name.substring(1);
        else {
            Package p = getPackage();
            if (p != null) name = p.getName().replace('.', '/') + "/" + name;
        }
        return ClassLoader.getSystemClassLoader().getResourceAsStream(name);
    }

    @SuppressWarnings("unchecked")
    public T[] getEnumConstants() {
        return isEnum() ? (T[]) opti.Native.enumValues(this) : null;
    }

    @SuppressWarnings("unchecked")
    public <U> Class<? extends U> asSubclass(Class<U> c) {
        if (!c.isAssignableFrom(this)) throw new ClassCastException(getName() + " cannot be cast to " + c.getName());
        return (Class<? extends U>) this;
    }

    public String getSimpleName() {
        if (isArray()) return getComponentType().getSimpleName() + "[]";
        Note m = system("InnerClass");
        if (m != null) return m.get("name") == null ? "" : (String) m.get("name");
        String n = getName();
        n = n.substring(n.lastIndexOf(".") + 1);
        int i = n.lastIndexOf("$") + 1;
        while (i < n.length() && Character.isDigit(n.charAt(i))) i++;
        return n.substring(i);
    }

    public String getCanonicalName() {
        if (isArray()) {
            String s = getComponentType().getCanonicalName();
            return s == null ? null : s + "[]";
        }
        if (isAnonymousClass() || isLocalClass()) return null;
        Class<?> c = getDeclaringClass();
        return c == null ? getName() : c.getCanonicalName() + "." + getSimpleName();
    }

    // --- members ---

    public Field[] getDeclaredFields() {
        ArrayList<Field> r = new ArrayList<Field>();
        Mirror.fields(this, r);
        return r.toArray(new Field[0]);
    }

    private void all(ArrayList<Field> r) {
        ArrayList<Field> own = new ArrayList<Field>();
        Mirror.fields(this, own);
        for (Field f : own) if (Modifier.isPublic(f.getModifiers())) r.add(f);
        for (Class<?> i : getInterfaces()) i.all(r);
        if (getSuperclass() != null) getSuperclass().all(r);
    }

    public Field[] getFields() {
        ArrayList<Field> r = new ArrayList<Field>();
        all(r);
        return r.toArray(new Field[0]);
    }

    public Field getDeclaredField(String name) throws NoSuchFieldException {
        if (name == null) throw new NullPointerException("name == null");
        for (Field f : getDeclaredFields()) if (f.getName().equals(name)) return f;
        throw new NoSuchFieldException("No field " + name + " in class " + this);
    }

    public Field getField(String name) throws NoSuchFieldException {
        if (name == null) throw new NullPointerException("name == null");
        for (Field f : getFields()) if (f.getName().equals(name)) return f;
        throw new NoSuchFieldException("No field " + name + " in class " + this);
    }

    public Method[] getDeclaredMethods() {
        ArrayList<Method> r = new ArrayList<Method>();
        Mirror.methods(this, r);
        return r.toArray(new Method[0]);
    }

    private void all(LinkedHashMap<String, Method> r) {
        for (Method m : getDeclaredMethods()) {
            String k = Mirror.key(m);
            Method had = r.get(k);
            // Something from an interface gives way to one with code.
            if (Modifier.isPublic(m.getModifiers()) && (had == null || had.getDeclaringClass().isInterface() && !isInterface())) r.put(k, m);
        }
        if (getSuperclass() != null) getSuperclass().all(r);
        for (Class<?> i : getInterfaces()) i.all(r);
    }

    public Method[] getMethods() {
        LinkedHashMap<String, Method> r = new LinkedHashMap<String, Method>();
        all(r);
        return r.values().toArray(new Method[0]);
    }

    private static Method pick(Iterable<Method> l, String name, Class<?>[] types) {
        Method best = null;
        for (Method m : l) {
            if (!m.getName().equals(name) || !Mirror.same(m.getParameterTypes(), types)) continue;
            // Of several that differ in what they return the narrowest is the real one.
            if (best == null || best.getReturnType().isAssignableFrom(m.getReturnType()) && best.getReturnType() != m.getReturnType()) best = m;
        }
        return best;
    }

    private String wanted(String name, Class<?>[] types) {
        StringBuilder b = new StringBuilder(getName()).append('.').append(name).append(" [");
        for (int i = 0; types != null && i < types.length; i++) b.append(i > 0 ? ", " : "").append(types[i]);
        return b.append(']').toString();
    }

    public Method getDeclaredMethod(String name, Class<?>... types) throws NoSuchMethodException {
        if (name == null) throw new NullPointerException("name == null");
        Method m = pick(java.util.Arrays.asList(getDeclaredMethods()), name, types);
        if (m == null) throw new NoSuchMethodException(wanted(name, types));
        return m;
    }

    public Method getMethod(String name, Class<?>... types) throws NoSuchMethodException {
        if (name == null) throw new NullPointerException("name == null");
        // The class itself first, then upwards, then the interfaces.
        Method m = null;
        for (Class<?> c = this; m == null && c != null; c = c.getSuperclass()) {
            ArrayList<Method> l = new ArrayList<Method>();
            for (Method x : c.getDeclaredMethods()) if (Modifier.isPublic(x.getModifiers())) l.add(x);
            m = pick(l, name, types);
        }
        if (m == null) m = pick(java.util.Arrays.asList(getMethods()), name, types);
        if (m == null) throw new NoSuchMethodException(wanted(name, types));
        return m;
    }

    public Constructor<?>[] getDeclaredConstructors() {
        ArrayList<Constructor<?>> r = new ArrayList<Constructor<?>>();
        Mirror.constructors(this, r);
        return r.toArray(new Constructor<?>[0]);
    }

    public Constructor<?>[] getConstructors() {
        ArrayList<Constructor<?>> r = new ArrayList<Constructor<?>>();
        for (Constructor<?> c : getDeclaredConstructors()) if (Modifier.isPublic(c.getModifiers())) r.add(c);
        return r.toArray(new Constructor<?>[0]);
    }

    @SuppressWarnings("unchecked")
    public Constructor<T> getDeclaredConstructor(Class<?>... types) throws NoSuchMethodException {
        for (Constructor<?> c : getDeclaredConstructors()) if (Mirror.same(c.getParameterTypes(), types)) return (Constructor<T>) c;
        throw new NoSuchMethodException(wanted("<init>", types));
    }

    public Constructor<T> getConstructor(Class<?>... types) throws NoSuchMethodException {
        Constructor<T> c = getDeclaredConstructor(types);
        if (!Modifier.isPublic(c.getModifiers())) throw new NoSuchMethodException(wanted("<init>", types));
        return c;
    }

    // --- type parameters ---

    @SuppressWarnings("unchecked")
    public TypeVariable<Class<T>>[] getTypeParameters() {
        return (TypeVariable<Class<T>>[]) (Object) Generic.of(this).variables;
    }

    public Type getGenericSuperclass() {
        Generic g = Generic.of(this);
        return g.types.length > 0 && !isInterface() ? g.types[0] : getSuperclass();
    }

    public Type[] getGenericInterfaces() {
        Generic g = Generic.of(this);
        if (g.types.length == 0) return getInterfaces();
        return java.util.Arrays.copyOfRange(g.types, 1, g.types.length);
    }

    // --- annotations ---

    public Annotation[] getDeclaredAnnotations() {
        return Note.visible(Mirror.notes(this, -1, 0));
    }

    public Annotation[] getAnnotations() {
        ArrayList<Annotation> r = new ArrayList<Annotation>(java.util.Arrays.asList(getDeclaredAnnotations()));
        for (Class<?> c = getSuperclass(); c != null; c = c.getSuperclass()) for (Annotation a : c.getDeclaredAnnotations()) {
            boolean here = !a.annotationType().isAnnotationPresent(java.lang.annotation.Inherited.class);
            for (Annotation b : r) here |= b.annotationType() == a.annotationType();
            if (!here) r.add(a);
        }
        return r.toArray(new Annotation[0]);
    }

    public <A extends Annotation> A getAnnotation(Class<A> type) {
        if (type == null) throw new NullPointerException("annotationClass == null");
        // Not through all others: this is asked often and mostly for nothing.
        for (Class<?> c = this; c != null; c = c.getSuperclass()) {
            for (Note n : Mirror.notes(c, -1, 0)) {
                if (n.visibility != 1 || !n.type.equals(type.descriptor())) continue;
                return c == this || type.isAnnotationPresent(java.lang.annotation.Inherited.class) ? type.cast(n.annotation()) : null;
            }
        }
        return null;
    }

    public <A extends Annotation> A getDeclaredAnnotation(Class<A> type) {
        return Note.find(getDeclaredAnnotations(), type);
    }

    public boolean isAnnotationPresent(Class<? extends Annotation> type) {
        return getAnnotation(type) != null;
    }

    public java.security.ProtectionDomain getProtectionDomain() {
        return null;
    }

    public Object[] getSigners() {
        return null;
    }

    @SuppressWarnings("unchecked")
    public T cast(Object o) {
        if (o != null && !isInstance(o)) throw new ClassCastException(o.getClass().getName() + " cannot be cast to " + getName());
        return (T) o;
    }

    public boolean desiredAssertionStatus() {
        return false;
    }

    public String toGenericString() {
        return toString();
    }

    public String getTypeName() {
        return isArray() ? getComponentType().getTypeName() + "[]" : getName();
    }

    public String toString() {
        return isPrimitive() ? getName() : (isInterface() ? "interface " : "class ") + getName();
    }
}
