package java.net;

import java.io.UnsupportedEncodingException;
import java.nio.charset.Charset;

public class URLEncoder {
    private URLEncoder() {}

    public static String encode(String s) {
        return encode(s, Charset.defaultCharset());
    }

    public static String encode(String s, String charset) throws UnsupportedEncodingException {
        return encode(s, Charset.opti$named(charset));
    }

    public static String encode(String s, Charset c) {
        return opti$escape(s, c, ".-*_", true);
    }

    /** Escapes everything but Latin letters, digits and the characters in keep. */
    public static String opti$escape(String s, Charset c, String keep, boolean form) {
        StringBuilder b = new StringBuilder(s.length() + 16);
        for (int i = 0; i < s.length(); ) {
            int from = i;
            while (i < s.length() && !plain(s.charAt(i), keep) && !(form && s.charAt(i) == ' ')) i++;
            if (i > from) {
                for (byte v : s.substring(from, i).getBytes(c)) {
                    b.append('%').append("0123456789ABCDEF".charAt(v >> 4 & 15)).append("0123456789ABCDEF".charAt(v & 15));
                }
            } else {
                char k = s.charAt(i++);
                b.append(form && k == ' ' ? '+' : k);
            }
        }
        return b.toString();
    }

    private static boolean plain(char c, String keep) {
        return c >= 'a' && c <= 'z' || c >= 'A' && c <= 'Z' || c >= '0' && c <= '9' || keep.indexOf(c) >= 0;
    }
}
