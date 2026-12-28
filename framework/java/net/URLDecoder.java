package java.net;

import java.io.UnsupportedEncodingException;
import java.nio.charset.Charset;

public class URLDecoder {
    public static String decode(String s) {
        return URI.opti$unescape(s, true);
    }

    public static String decode(String s, String charset) throws UnsupportedEncodingException {
        Charset c = Charset.opti$named(charset);
        if (c == Charset.defaultCharset()) return decode(s);
        // Byte by byte: every escape is one byte of the other encoding.
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < s.length(); ) {
            if (s.charAt(i) != '%') {
                b.append(s.charAt(i) == '+' ? ' ' : s.charAt(i));
                i++;
                continue;
            }
            java.io.ByteArrayOutputStream v = new java.io.ByteArrayOutputStream();
            while (i < s.length() && s.charAt(i) == '%') {
                if (i + 2 >= s.length()) throw new IllegalArgumentException("Incomplete % sequence at " + i + ": " + s);
                v.write(Integer.parseInt(s.substring(i + 1, i + 3), 16));
                i += 3;
            }
            b.append(new String(v.toByteArray(), c));
        }
        return b.toString();
    }
}
