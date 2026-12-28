package org.json;

/** Also takes what is not strictly JSON: comments, single quotes, names without quotes. */
public class JSONTokener {
    private final String in;
    private int pos;

    public JSONTokener(String s) {
        if (s != null && s.startsWith("\ufeff")) s = s.substring(1);
        in = s;
    }

    public Object nextValue() throws JSONException {
        int c = clean();
        switch (c) {
            case -1: throw syntaxError("End of input");
            case '{': return object();
            case '[': return array();
            case '\'':
            case '"': return nextString((char) c);
            default:
                pos--;
                return literal();
        }
    }

    private int clean() throws JSONException {
        while (pos < in.length()) {
            int c = in.charAt(pos++);
            switch (c) {
                case '\t':
                case ' ':
                case '\n':
                case '\r':
                    continue;
                case '/':
                    if (pos == in.length()) return c;
                    char next = in.charAt(pos);
                    if (next == '*') {
                        int end = in.indexOf("*/", ++pos);
                        if (end < 0) throw syntaxError("Unterminated comment");
                        pos = end + 2;
                    } else if (next == '/') {
                        pos++;
                        endOfLine();
                    } else {
                        return c;
                    }
                    continue;
                case '#':
                    endOfLine();
                    continue;
                default:
                    return c;
            }
        }
        return -1;
    }

    private void endOfLine() {
        while (pos < in.length()) {
            char c = in.charAt(pos++);
            if (c == '\r' || c == '\n') return;
        }
    }

    public String nextString(char quote) throws JSONException {
        StringBuilder b = null;
        int start = pos;
        while (pos < in.length()) {
            int c = in.charAt(pos++);
            if (c == quote) {
                String s = in.substring(start, pos - 1);
                return b == null ? s : b.append(s).toString();
            }
            if (c == '\\') {
                if (pos == in.length()) throw syntaxError("Unterminated escape sequence");
                if (b == null) b = new StringBuilder();
                b.append(in, start, pos - 1);
                b.append(escape());
                start = pos;
            }
        }
        throw syntaxError("Unterminated string");
    }

    private char escape() throws JSONException {
        char c = in.charAt(pos++);
        switch (c) {
            case 'u':
                if (pos + 4 > in.length()) throw syntaxError("Unterminated escape sequence");
                String hex = in.substring(pos, pos + 4);
                pos += 4;
                try {
                    return (char) Integer.parseInt(hex, 16);
                } catch (NumberFormatException e) {
                    throw syntaxError("Invalid escape sequence: " + hex);
                }
            case 't': return '\t';
            case 'b': return '\b';
            case 'n': return '\n';
            case 'r': return '\r';
            case 'f': return '\f';
            default: return c;
        }
    }

    private String until(String stops) {
        int start = pos;
        for (; pos < in.length(); pos++) {
            char c = in.charAt(pos);
            if (c == '\r' || c == '\n' || stops.indexOf(c) >= 0) break;
        }
        return in.substring(start, pos);
    }

    private Object literal() throws JSONException {
        String s = until("{}[]/\\:,=;# \t\f");
        if (s.isEmpty()) throw syntaxError("Expected literal value");
        if ("null".equalsIgnoreCase(s)) return JSONObject.NULL;
        if ("true".equalsIgnoreCase(s)) return Boolean.TRUE;
        if ("false".equalsIgnoreCase(s)) return Boolean.FALSE;
        if (s.indexOf('.') < 0) {
            int base = 10;
            String n = s;
            if (n.startsWith("0x") || n.startsWith("0X")) {
                n = n.substring(2);
                base = 16;
            } else if (n.startsWith("0") && n.length() > 1) {
                n = n.substring(1);
                base = 8;
            }
            try {
                long v = Long.parseLong(n, base);
                if (v == (int) v) return (int) v;
                return v;
            } catch (NumberFormatException e) {
                // Maybe too large or with an exponent.
            }
        }
        try {
            return Double.valueOf(s);
        } catch (NumberFormatException e) {
            return s;
        }
    }

    private JSONObject object() throws JSONException {
        JSONObject o = new JSONObject();
        int c = clean();
        if (c == '}') return o;
        if (c != -1) pos--;
        while (true) {
            Object name = nextValue();
            if (!(name instanceof String)) {
                throw syntaxError("Names must be strings, but " + name + " is of type " + name.getClass().getName());
            }
            c = clean();
            if (c != ':' && c != '=') throw syntaxError("Expected ':' after " + name);
            if (pos < in.length() && in.charAt(pos) == '>') pos++;
            o.put((String) name, nextValue());
            c = clean();
            if (c == '}') return o;
            if (c != ';' && c != ',') throw syntaxError("Unterminated object");
        }
    }

    private JSONArray array() throws JSONException {
        JSONArray a = new JSONArray();
        // A comma at the end or two in a row stand for a null.
        boolean comma = false;
        while (true) {
            int c = clean();
            switch (c) {
                case -1: throw syntaxError("Unterminated array");
                case ']':
                    if (comma) a.put((Object) null);
                    return a;
                case ',':
                case ';':
                    a.put((Object) null);
                    comma = true;
                    continue;
                default:
                    pos--;
            }
            a.put(nextValue());
            c = clean();
            if (c == ']') return a;
            if (c != ',' && c != ';') throw syntaxError("Unterminated array");
            comma = true;
        }
    }

    public JSONException syntaxError(String message) {
        return new JSONException(message + this);
    }

    public String toString() {
        return " at character " + pos + " of " + in;
    }

    public boolean more() {
        return pos < in.length();
    }

    public char next() {
        return pos < in.length() ? in.charAt(pos++) : '\0';
    }

    public char next(char c) throws JSONException {
        char r = next();
        if (r != c) throw syntaxError("Expected " + c + " but was " + r);
        return r;
    }

    public char nextClean() throws JSONException {
        int c = clean();
        return c < 0 ? '\0' : (char) c;
    }

    public String next(int n) throws JSONException {
        if (pos + n > in.length()) throw syntaxError(n + " is out of bounds");
        pos += n;
        return in.substring(pos - n, pos);
    }

    public String nextTo(String stops) {
        return until(stops).trim();
    }

    public String nextTo(char stop) {
        return until(String.valueOf(stop)).trim();
    }

    public void skipPast(String s) {
        int i = in.indexOf(s, pos);
        pos = i < 0 ? in.length() : i + s.length();
    }

    public char skipTo(char to) {
        int i = in.indexOf(to, pos);
        if (i < 0) return '\0';
        pos = i;
        return to;
    }

    public void back() {
        if (--pos < 0) pos = 0;
    }
}
