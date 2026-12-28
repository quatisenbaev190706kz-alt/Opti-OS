package java.lang;

/** Only a name in signatures: classes come from the APK. */
public abstract class ClassLoader {
    protected ClassLoader() {}

    public Class<?> loadClass(String name) throws ClassNotFoundException {
        return Class.forName(name);
    }
}
