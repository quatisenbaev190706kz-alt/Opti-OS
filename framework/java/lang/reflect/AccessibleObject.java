package java.lang.reflect;

import java.lang.annotation.Annotation;

public class AccessibleObject implements AnnotatedElement {
    boolean open;

    protected AccessibleObject() {}

    public boolean isAccessible() {
        return open;
    }

    public void setAccessible(boolean on) {
        open = on;
    }

    public static void setAccessible(AccessibleObject[] l, boolean on) {
        for (AccessibleObject o : l) o.open = on;
    }

    /** Not public means closed here, unless it was opened. */
    final void check(Class<?> c, int flags) throws IllegalAccessException {
        if (!open && Modifier.isPrivate(flags)) throw new IllegalAccessException("Class cannot access a private member of class " + c.getName());
    }

    public Annotation[] getDeclaredAnnotations() {
        throw new UnsupportedOperationException();
    }

    public Annotation[] getAnnotations() {
        return getDeclaredAnnotations();
    }

    public <A extends Annotation> A getAnnotation(Class<A> type) {
        if (type == null) throw new NullPointerException("annotationClass == null");
        return opti.Note.find(getDeclaredAnnotations(), type);
    }

    public boolean isAnnotationPresent(Class<? extends Annotation> type) {
        return getAnnotation(type) != null;
    }
}
