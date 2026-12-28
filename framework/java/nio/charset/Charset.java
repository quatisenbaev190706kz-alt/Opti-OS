package java.nio.charset;

import java.io.UnsupportedEncodingException;
import java.util.Locale;

public class Charset implements Comparable<Charset> {
    private static final int UTF_8 = 0, UTF_16BE = 3, UTF_16LE = 4, UTF_16 = 6;
    // The numbers are those of streams.rs; UTF-16 looks for the byte order itself.
    private static final Charset[] ALL = {
        new Charset(UTF_8, "UTF-8", "utf8"),
        new Charset(1, "US-ASCII", "ascii", "us"),
        new Charset(2, "ISO-8859-1", "iso8859-1", "iso8859_1", "latin1", "l1"),
        new Charset(UTF_16BE, "UTF-16BE", "utf-16be"),
        new Charset(UTF_16LE, "UTF-16LE", "utf-16le"),
        new Charset(5, "windows-1251", "cp1251"),
        new Charset(UTF_16, "UTF-16", "utf16"),
    };

    public final int opti$id;
    private final String name;
    private final String[] aliases;

    private Charset(int id, String name, String... aliases) {
        opti$id = id;
        this.name = name;
        this.aliases = aliases;
    }

    private static Charset find(String name) {
        if (name == null) throw new IllegalArgumentException("charset name is null");
        for (Charset c : ALL) {
            if (c.name.equalsIgnoreCase(name)) return c;
            for (String a : c.aliases) if (a.equalsIgnoreCase(name)) return c;
        }
        return null;
    }

    public static Charset forName(String name) {
        Charset c = find(name);
        if (c == null) throw new UnsupportedCharsetException(name);
        return c;
    }

    /** For the old methods that throw a checked exception. */
    public static Charset opti$named(String name) throws UnsupportedEncodingException {
        if (name == null) throw new NullPointerException("charsetName");
        Charset c = find(name);
        if (c == null) throw new UnsupportedEncodingException(name);
        return c;
    }

    public static boolean isSupported(String name) {
        return find(name) != null;
    }

    public static Charset defaultCharset() {
        return ALL[0];
    }

    public final String name() {
        return name;
    }

    public String displayName() {
        return name;
    }

    public String displayName(Locale l) {
        return name;
    }

    /** How many of the first n bytes make up whole characters. */
    public int opti$whole(byte[] b, int n) {
        if (opti$id == UTF_8) {
            // Look back at most three bytes for the start of a character that goes on.
            for (int i = n - 1; i >= 0 && i >= n - 3; i--) {
                int c = b[i] & 255;
                if ((c & 0xc0) == 0x80) continue;
                int len = c >= 0xf0 ? 4 : c >= 0xe0 ? 3 : c >= 0xc0 ? 2 : 1;
                return i + len > n ? i : n;
            }
            return n;
        }
        return opti$id == UTF_16BE || opti$id == UTF_16LE || opti$id == UTF_16 ? n & ~1 : n;
    }

    public String opti$decode(byte[] b, int off, int len) {
        int id = opti$id;
        if (id == UTF_16) {
            id = UTF_16BE;
            if (len >= 2 && off >= 0 && off + len <= b.length) {
                int mark = (b[off] & 255) << 8 | b[off + 1] & 255;
                if (mark == 0xfffe) id = UTF_16LE;
                if (mark == 0xfffe || mark == 0xfeff) {
                    off += 2;
                    len -= 2;
                }
            }
        }
        return opti.Native.decode(b, off, len, id);
    }

    public byte[] opti$encode(String s) {
        return opti$id == UTF_16 ? opti.Native.encode('\ufeff' + s, UTF_16BE) : opti.Native.encode(s, opti$id);
    }

    public int compareTo(Charset c) {
        return name.toLowerCase().compareTo(c.name.toLowerCase());
    }

    public String toString() {
        return name;
    }
}
