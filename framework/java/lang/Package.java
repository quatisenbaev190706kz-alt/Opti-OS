package java.lang;

import java.lang.annotation.Annotation;

public class Package implements java.lang.reflect.AnnotatedElement {
    private final String name;

    Package(String name) {
        this.name = name;
    }

    public static Package getPackage(String name) {
        return new Package(name);
    }

    public static Package[] getPackages() {
        return new Package[0];
    }

    public String getName() {
        return name;
    }

    private Class<?> info() {
        try {
            return Class.forName(name + ".package-info");
        } catch (ClassNotFoundException e) {
            return null;
        }
    }

    public Annotation[] getAnnotations() {
        Class<?> c = info();
        return c == null ? new Annotation[0] : c.getAnnotations();
    }

    public Annotation[] getDeclaredAnnotations() {
        return getAnnotations();
    }

    public <A extends Annotation> A getAnnotation(Class<A> type) {
        Class<?> c = info();
        return c == null ? null : c.getAnnotation(type);
    }

    public boolean isAnnotationPresent(Class<? extends Annotation> type) {
        return getAnnotation(type) != null;
    }

    public String getSpecificationTitle() {
        return null;
    }

    public String getSpecificationVersion() {
        return null;
    }

    public String getSpecificationVendor() {
        return null;
    }

    public String getImplementationTitle() {
        return null;
    }

    public String getImplementationVersion() {
        return null;
    }

    public String getImplementationVendor() {
        return null;
    }

    public boolean isSealed() {
        return false;
    }

    public boolean equals(Object o) {
        return o instanceof Package && ((Package) o).name.equals(name);
    }

    public int hashCode() {
        return name.hashCode();
    }

    public String toString() {
        return "package " + name;
    }
}
