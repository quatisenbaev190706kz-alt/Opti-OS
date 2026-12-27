package opti;

import java.util.ArrayList;

/** String.format and String.split. */
public final class Format {
    private Format() {}

    public static String format(String f, Object... args) {
        StringBuilder out = new StringBuilder();
        int next = 0, n = f.length();
        for (int i = 0; i < n; ) {
            char c = f.charAt(i++);
            if (c != '%') {
                out.append(c);
                continue;
            }
            // %[index$][flags][width][.precision]conversion
            int start = i, num = 0, index = -1;
            while (i < n && Character.isDigit(f.charAt(i))) num = num * 10 + f.charAt(i++) - '0';
            if (i < n && i > start && f.charAt(i) == '$') {
                index = num - 1;
                i++;
            } else {
                i = start;
            }
            boolean left = false, zero = false, plus = false, comma = false, space = false;
            for (; i < n && "-0+, #".indexOf(f.charAt(i)) >= 0; i++) {
                char g = f.charAt(i);
                left |= g == '-';
                zero |= g == '0';
                plus |= g == '+';
                comma |= g == ',';
                space |= g == ' ';
            }
            int width = 0, precision = -1;
            while (i < n && Character.isDigit(f.charAt(i))) width = width * 10 + f.charAt(i++) - '0';
            if (i < n && f.charAt(i) == '.') {
                precision = 0;
                for (i++; i < n && Character.isDigit(f.charAt(i)); i++) precision = precision * 10 + f.charAt(i) - '0';
            }
            if (i >= n) throw new IllegalArgumentException("Unfinished conversion in \"" + f + "\"");
            char conv = f.charAt(i++);
            if (conv == 'n' || conv == '%') {
                out.append(conv == 'n' ? '\n' : '%');
                continue;
            }
            int at = index >= 0 ? index : next++;
            if (args == null || at >= args.length) throw new IllegalArgumentException("Format specifier '%" + conv + "'");
            Object a = args[at];
            String s;
            boolean number = false;
            switch (conv) {
                case 'd':
                    s = a == null ? "null" : String.valueOf(((Number) a).longValue());
                    number = a != null;
                    break;
                case 'f':
                    s = a == null ? "null" : Double.fixed(((Number) a).doubleValue(), precision < 0 ? 6 : precision);
                    number = a != null;
                    break;
                case 'x':
                case 'X':
                    s = a instanceof Long ? Long.toHexString((Long) a) : Integer.toHexString(((Number) a).intValue());
                    if (conv == 'X') s = s.toUpperCase();
                    break;
                case 'c':
                    s = a instanceof Integer ? String.valueOf((char) (int) (Integer) a) : String.valueOf(a);
                    break;
                case 'b':
                    s = String.valueOf(a instanceof Boolean ? (Boolean) a : a != null);
                    break;
                case 's':
                case 'S':
                    s = String.valueOf(a);
                    if (precision >= 0 && precision < s.length()) s = s.substring(0, precision);
                    if (conv == 'S') s = s.toUpperCase();
                    break;
                default:
                    throw new IllegalArgumentException("Unknown conversion '" + conv + "'");
            }
            if (number) {
                boolean neg = s.startsWith("-");
                if (neg) s = s.substring(1);
                if (comma) {
                    int end = s.indexOf('.') < 0 ? s.length() : s.indexOf('.');
                    StringBuilder b = new StringBuilder(s);
                    for (int k = end - 3; k > 0; k -= 3) b.insert(k, ',');
                    s = b.toString();
                }
                String sign = neg ? "-" : plus ? "+" : space ? " " : "";
                if (zero) while (s.length() + sign.length() < width) s = "0" + s;
                s = sign + s;
            }
            StringBuilder b = new StringBuilder(s);
            while (b.length() < width) {
                if (left) b.append(' ');
                else b.insert(0, zero && !number ? '0' : ' ');
            }
            out.append(b);
        }
        return out.toString();
    }

    private static boolean space(char c) {
        return c == ' ' || c >= '\t' && c <= '\r';
    }

    public static String[] split(String s, String regex, int limit) {
        // A character class ("\\s" or "[,;]"), a plain string, or either with a plus.
        String chars = null, plain = "";
        boolean ws = false, many = regex.length() > 1 && regex.endsWith("+") && !regex.endsWith("\\+");
        String r = many ? regex.substring(0, regex.length() - 1) : regex;
        if (r.equals("\\s")) {
            ws = true;
        } else if (r.length() > 2 && r.startsWith("[") && r.indexOf("]") == r.length() - 1 && r.charAt(1) != '^' && r.indexOf("-") < 0) {
            chars = r.substring(1, r.length() - 1);
            ws = chars.contains("\\s");
            chars = chars.replace("\\s", "").replace("\\", "");
        } else {
            StringBuilder b = new StringBuilder();
            for (int i = 0; i < r.length(); i++) {
                char c = r.charAt(i);
                if (c == '\\' && i + 1 < r.length() && !Character.isLetterOrDigit(r.charAt(i + 1))) c = r.charAt(++i);
                else if ("\\[](){}.*+?^$|".indexOf(c) >= 0) throw new UnsupportedOperationException("split by the pattern " + regex);
                b.append(c);
            }
            plain = b.toString();
            if (many) {
                if (plain.length() != 1) throw new UnsupportedOperationException("split by the pattern " + regex);
                chars = plain;
            }
        }
        boolean set = ws || chars != null;
        ArrayList<String> out = new ArrayList<String>();
        int from = 0;
        for (int i = 0; i < s.length() && (limit <= 0 || out.size() < limit - 1); ) {
            int len = 0;
            if (set) {
                while (i + len < s.length() && (many || len == 0)) {
                    char c = s.charAt(i + len);
                    if (!(ws && space(c)) && (chars == null || chars.indexOf(c) < 0)) break;
                    len++;
                }
            } else if (plain.isEmpty()) {
                // Between every two characters.
                if (i > 0) {
                    out.add(s.substring(from, i));
                    from = i;
                }
                i++;
                continue;
            } else if (s.startsWith(plain, i)) {
                len = plain.length();
            }
            if (len == 0) {
                i++;
                continue;
            }
            out.add(s.substring(from, i));
            i += len;
            from = i;
        }
        if (from == 0 && out.isEmpty()) return new String[] {s};
        out.add(s.substring(from));
        if (limit == 0) while (!out.isEmpty() && out.get(out.size() - 1).isEmpty()) out.remove(out.size() - 1);
        return out.toArray(new String[0]);
    }
}
