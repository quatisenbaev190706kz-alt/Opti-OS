package java.net;

/** Host names in other alphabets, RFC 3492. */
public final class IDN {
    private IDN() {}

    public static String toASCII(String name) {
        StringBuilder b = new StringBuilder();
        for (String part : name.replace('\u3002', '.').split("\\.", -1)) {
            if (b.length() > 0) b.append('.');
            boolean ascii = true;
            for (int i = 0; i < part.length(); i++) ascii &= part.charAt(i) < 128;
            b.append(ascii ? part : "xn--" + encode(part.toLowerCase()));
        }
        return b.toString();
    }

    private static char digit(int d) {
        return (char) (d < 26 ? 'a' + d : '0' + d - 26);
    }

    private static String encode(String s) {
        StringBuilder out = new StringBuilder();
        int[] in = new int[s.length()];
        int len = 0;
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            boolean pair = Character.isHighSurrogate(c) && i + 1 < s.length();
            in[len++] = pair ? ((c & 0x3ff) << 10 | s.charAt(++i) & 0x3ff) + 0x10000 : c;
            if (c < 128) out.append(c);
        }
        int basic = out.length(), done = basic, n = 128, delta = 0, bias = 72;
        if (basic > 0) out.append('-');
        while (done < len) {
            int next = Integer.MAX_VALUE;
            for (int i = 0; i < len; i++) if (in[i] >= n && in[i] < next) next = in[i];
            delta += (next - n) * (done + 1);
            n = next;
            for (int i = 0; i < len; i++) {
                if (in[i] < n) delta++;
                if (in[i] != n) continue;
                int q = delta;
                for (int k = 36; ; k += 36) {
                    int t = Math.max(1, Math.min(26, k - bias));
                    if (q < t) break;
                    out.append(digit(t + (q - t) % (36 - t)));
                    q = (q - t) / (36 - t);
                }
                out.append(digit(q));
                // The next step gets a width that fits numbers of this size.
                int d = done == basic ? delta / 700 : delta / 2, k = 0;
                d += d / (done + 1);
                for (; d > 455; k += 36) d /= 35;
                bias = k + 36 * d / (d + 38);
                delta = 0;
                done++;
            }
            delta++;
            n++;
        }
        return out.toString();
    }
}
