package android.util;

import java.io.ByteArrayOutputStream;

public class Base64 {
    public static final int DEFAULT = 0, NO_PADDING = 1, NO_WRAP = 2, CRLF = 4, URL_SAFE = 8, NO_CLOSE = 16;
    private static final String LETTERS = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789";

    private Base64() {}

    public static String encodeToString(byte[] b, int flags) {
        return encodeToString(b, 0, b.length, flags);
    }

    public static byte[] encode(byte[] b, int flags) {
        return encodeToString(b, flags).getBytes();
    }

    public static byte[] encode(byte[] b, int off, int len, int flags) {
        return encodeToString(b, off, len, flags).getBytes();
    }

    public static String encodeToString(byte[] b, int off, int len, int flags) {
        String abc = LETTERS + ((flags & URL_SAFE) != 0 ? "-_" : "+/"), newline = (flags & CRLF) != 0 ? "\r\n" : "\n";
        StringBuilder s = new StringBuilder(len * 4 / 3 + 8);
        for (int i = 0; i < len; i += 3) {
            int n = Math.min(3, len - i), v = 0;
            for (int k = 0; k < 3; k++) v = v << 8 | (k < n ? b[off + i + k] & 255 : 0);
            for (int k = 0; k < 4; k++) {
                if (k <= n) s.append(abc.charAt(v >> 18 - 6 * k & 63));
                else if ((flags & NO_PADDING) == 0) s.append('=');
            }
            // Lines of 76 characters.
            if ((flags & NO_WRAP) == 0 && (i % 57 == 54 || i + 3 >= len)) s.append(newline);
        }
        return s.toString();
    }

    public static byte[] decode(String s, int flags) {
        return decode(s.getBytes(), flags);
    }

    public static byte[] decode(byte[] b, int flags) {
        return decode(b, 0, b.length, flags);
    }

    /** Skips blanks and everything else that is not a letter of the alphabet, as Android does with line breaks. */
    public static byte[] decode(byte[] b, int off, int len, int flags) {
        String abc = LETTERS + ((flags & URL_SAFE) != 0 ? "-_" : "+/");
        ByteArrayOutputStream out = new ByteArrayOutputStream(len * 3 / 4);
        int v = 0, n = 0, pads = 0;
        for (int i = off; i < off + len; i++) {
            char c = (char) (b[i] & 255);
            if (c == '=') {
                pads++;
                continue;
            }
            int d = abc.indexOf(c);
            if (d < 0) continue;
            if (pads > 0) throw new IllegalArgumentException("bad base-64");
            v = v << 6 | d;
            if (++n % 4 == 0) {
                out.write(v >> 16);
                out.write(v >> 8);
                out.write(v);
                v = 0;
            }
        }
        n %= 4;
        if (n == 1 || pads > 0 && (n + pads) % 4 != 0) throw new IllegalArgumentException("bad base-64");
        if (n >= 2) out.write(n == 2 ? v >> 4 : v >> 10);
        if (n == 3) out.write(v >> 2);
        return out.toByteArray();
    }
}
