package java.lang;

public final class Character implements Comparable<Character>, java.io.Serializable {
    @SuppressWarnings("unchecked")
    public static final Class<Character> TYPE = (Class<Character>) Class.primitive("C");
    public static final char MIN_VALUE = 0;
    public static final char MAX_VALUE = 0xffff;

    private final char value;

    public Character(char value) {
        this.value = value;
    }

    public static Character valueOf(char v) {
        return new Character(v);
    }

    public static native boolean isLetter(char c);
    public static native char toUpperCase(char c);
    public static native char toLowerCase(char c);

    public static boolean isDigit(char c) {
        return c >= '0' && c <= '9';
    }

    public static boolean isLetterOrDigit(char c) {
        return isDigit(c) || isLetter(c);
    }

    public static boolean isWhitespace(char c) {
        return c == ' ' || c >= 9 && c <= 13 || c >= 0x1c && c <= 0x1f || c == 0x2028 || c == 0x2029 || c == 0x3000;
    }

    public static boolean isUpperCase(char c) {
        return toLowerCase(c) != c;
    }

    public static boolean isLowerCase(char c) {
        return toUpperCase(c) != c;
    }

    public static boolean isHighSurrogate(char c) {
        return c >= 0xd800 && c < 0xdc00;
    }

    public static boolean isLowSurrogate(char c) {
        return c >= 0xdc00 && c < 0xe000;
    }

    public static int charCount(int codePoint) {
        return codePoint >= 0x10000 ? 2 : 1;
    }

    public static int digit(char c, int radix) {
        int d = c >= '0' && c <= '9' ? c - '0' : c >= 'a' && c <= 'z' ? c - 'a' + 10 : c >= 'A' && c <= 'Z' ? c - 'A' + 10 : -1;
        return d < radix ? d : -1;
    }

    public static int getNumericValue(char c) {
        return digit(c, 36);
    }

    public static char forDigit(int d, int radix) {
        return d < 0 || d >= radix ? 0 : (char) (d < 10 ? '0' + d : 'a' + d - 10);
    }

    public static String toString(char c) {
        return new StringBuilder().append(c).toString();
    }

    public static int compare(char a, char b) {
        return a - b;
    }

    public static int hashCode(char c) {
        return c;
    }

    public char charValue() {
        return value;
    }

    public int compareTo(Character o) {
        return value - o.value;
    }

    public int hashCode() {
        return value;
    }

    public boolean equals(Object o) {
        return o instanceof Character && ((Character) o).value == value;
    }

    public String toString() {
        return toString(value);
    }
}
