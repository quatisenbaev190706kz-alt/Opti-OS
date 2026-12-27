package android.text;

public class TextUtils {
    private TextUtils() {}

    public enum TruncateAt { START, MIDDLE, END, MARQUEE }

    public static boolean isEmpty(CharSequence s) {
        return s == null || s.length() == 0;
    }

    public static boolean equals(CharSequence a, CharSequence b) {
        return a == b || a != null && b != null && a.toString().equals(b.toString());
    }

    public static boolean isDigitsOnly(CharSequence s) {
        for (int i = 0; i < s.length(); i++) if (!Character.isDigit(s.charAt(i))) return false;
        return true;
    }

    public static String join(CharSequence sep, Iterable<?> parts) {
        StringBuilder b = new StringBuilder();
        for (Object o : parts) b.append(b.length() == 0 ? "" : sep).append(o);
        return b.toString();
    }

    public static String join(CharSequence sep, Object[] parts) {
        return join(sep, java.util.Arrays.asList(parts));
    }
}
