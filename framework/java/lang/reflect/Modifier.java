package java.lang.reflect;

public class Modifier {
    public static final int PUBLIC = 1, PRIVATE = 2, PROTECTED = 4, STATIC = 8, FINAL = 16, SYNCHRONIZED = 32, VOLATILE = 64, TRANSIENT = 128, NATIVE = 256, INTERFACE = 512, ABSTRACT = 1024, STRICT = 2048;

    public static boolean isPublic(int m) {
        return (m & PUBLIC) != 0;
    }

    public static boolean isPrivate(int m) {
        return (m & PRIVATE) != 0;
    }

    public static boolean isProtected(int m) {
        return (m & PROTECTED) != 0;
    }

    public static boolean isStatic(int m) {
        return (m & STATIC) != 0;
    }

    public static boolean isFinal(int m) {
        return (m & FINAL) != 0;
    }

    public static boolean isSynchronized(int m) {
        return (m & SYNCHRONIZED) != 0;
    }

    public static boolean isVolatile(int m) {
        return (m & VOLATILE) != 0;
    }

    public static boolean isTransient(int m) {
        return (m & TRANSIENT) != 0;
    }

    public static boolean isNative(int m) {
        return (m & NATIVE) != 0;
    }

    public static boolean isInterface(int m) {
        return (m & INTERFACE) != 0;
    }

    public static boolean isAbstract(int m) {
        return (m & ABSTRACT) != 0;
    }

    public static boolean isStrict(int m) {
        return (m & STRICT) != 0;
    }

    public static int classModifiers() {
        return PUBLIC | PROTECTED | PRIVATE | ABSTRACT | STATIC | FINAL | STRICT;
    }

    public static int fieldModifiers() {
        return PUBLIC | PROTECTED | PRIVATE | STATIC | FINAL | TRANSIENT | VOLATILE;
    }

    public static int methodModifiers() {
        return PUBLIC | PROTECTED | PRIVATE | ABSTRACT | STATIC | FINAL | SYNCHRONIZED | NATIVE | STRICT;
    }

    public static int constructorModifiers() {
        return PUBLIC | PROTECTED | PRIVATE;
    }

    public static String toString(int m) {
        int[] bits = {PUBLIC, PROTECTED, PRIVATE, ABSTRACT, STATIC, FINAL, TRANSIENT, VOLATILE, SYNCHRONIZED, NATIVE, STRICT, INTERFACE};
        String[] names = {"public", "protected", "private", "abstract", "static", "final", "transient", "volatile", "synchronized", "native", "strictfp", "interface"};
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < bits.length; i++) if ((m & bits[i]) != 0) b.append(b.length() > 0 ? " " : "").append(names[i]);
        return b.toString();
    }
}
