package java.lang;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.URL;
import java.util.Collections;
import java.util.Enumeration;

/** All classes come from the framework and the APK; there are only two loaders. */
public abstract class ClassLoader {
    private static final ClassLoader BOOT = new Fixed(null), SYSTEM = new Fixed(BOOT);

    private static final class Fixed extends ClassLoader {
        Fixed(ClassLoader parent) {
            super(parent, 0);
        }

        protected Class<?> findClass(String name) throws ClassNotFoundException {
            return Class.forName(name, false, null);
        }

        public String toString() {
            return "dalvik.system.PathClassLoader";
        }
    }

    private final ClassLoader parent;

    protected ClassLoader() {
        this(SYSTEM, 0);
    }

    protected ClassLoader(ClassLoader parent) {
        this(parent, 0);
    }

    private ClassLoader(ClassLoader parent, int unused) {
        this.parent = parent;
    }

    public static ClassLoader getSystemClassLoader() {
        return SYSTEM;
    }

    public final ClassLoader getParent() {
        return parent;
    }

    public Class<?> loadClass(String name) throws ClassNotFoundException {
        return loadClass(name, false);
    }

    protected Class<?> loadClass(String name, boolean resolve) throws ClassNotFoundException {
        if (this instanceof Fixed) return findClass(name);
        Class<?> c = findLoadedClass(name);
        if (c != null) return c;
        try {
            return (parent == null ? BOOT : parent).loadClass(name);
        } catch (ClassNotFoundException e) {
            return findClass(name);
        }
    }

    protected Class<?> findClass(String name) throws ClassNotFoundException {
        throw new ClassNotFoundException(name);
    }

    protected final Class<?> findLoadedClass(String name) {
        return null;
    }

    protected final Class<?> findSystemClass(String name) throws ClassNotFoundException {
        return Class.forName(name, false, null);
    }

    protected final Class<?> defineClass(String name, byte[] b, int off, int len) {
        throw new UnsupportedOperationException("can't load this type of class file");
    }

    protected final void resolveClass(Class<?> c) {}

    public URL getResource(String name) {
        return null;
    }

    public Enumeration<URL> getResources(String name) throws IOException {
        return Collections.emptyEnumeration();
    }

    public InputStream getResourceAsStream(String name) {
        byte[] b = opti.Native.zipRead(name);
        return b == null ? null : new ByteArrayInputStream(b);
    }

    public static URL getSystemResource(String name) {
        return null;
    }

    public static InputStream getSystemResourceAsStream(String name) {
        return SYSTEM.getResourceAsStream(name);
    }

    protected Package getPackage(String name) {
        return Package.getPackage(name);
    }

    protected String findLibrary(String name) {
        return null;
    }

    public void setDefaultAssertionStatus(boolean on) {}
    public void setClassAssertionStatus(String c, boolean on) {}
    public void setPackageAssertionStatus(String p, boolean on) {}
    public void clearAssertionStatus() {}
}
