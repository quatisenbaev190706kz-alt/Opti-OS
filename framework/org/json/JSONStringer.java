package org.json;

import java.util.ArrayList;

public class JSONStringer {
    /** What the text is in: containers without and with contents, a name without its value. */
    private enum In { ARRAY, FULL_ARRAY, OBJECT, KEY, FULL_OBJECT }

    private final StringBuilder out = new StringBuilder();
    private final ArrayList<In> stack = new ArrayList<In>();
    private final int indent;

    public JSONStringer() {
        this(0);
    }

    JSONStringer(int indent) {
        this.indent = indent;
    }

    private In now() throws JSONException {
        if (stack.isEmpty()) throw new JSONException("Nesting problem");
        return stack.get(stack.size() - 1);
    }

    private void now(In i) {
        stack.set(stack.size() - 1, i);
    }

    private void newline() {
        if (indent == 0) return;
        out.append('\n');
        for (int i = stack.size() * indent; i > 0; i--) out.append(' ');
    }

    private void beforeValue() throws JSONException {
        if (stack.isEmpty()) return;
        switch (now()) {
            case ARRAY:
                now(In.FULL_ARRAY);
                newline();
                break;
            case FULL_ARRAY:
                out.append(',');
                newline();
                break;
            case KEY:
                out.append(indent == 0 ? ":" : ": ");
                now(In.FULL_OBJECT);
                break;
            default:
                throw new JSONException("Nesting problem");
        }
    }

    private JSONStringer open(In i, char c) throws JSONException {
        if (stack.isEmpty() && out.length() > 0) throw new JSONException("Nesting problem: multiple top-level roots");
        beforeValue();
        stack.add(i);
        out.append(c);
        return this;
    }

    private JSONStringer close(In empty, In full, char c) throws JSONException {
        In i = now();
        if (i != empty && i != full) throw new JSONException("Nesting problem");
        stack.remove(stack.size() - 1);
        if (i == full) newline();
        out.append(c);
        return this;
    }

    public JSONStringer array() throws JSONException {
        return open(In.ARRAY, '[');
    }

    public JSONStringer endArray() throws JSONException {
        return close(In.ARRAY, In.FULL_ARRAY, ']');
    }

    public JSONStringer object() throws JSONException {
        return open(In.OBJECT, '{');
    }

    public JSONStringer endObject() throws JSONException {
        return close(In.OBJECT, In.FULL_OBJECT, '}');
    }

    public JSONStringer key(String name) throws JSONException {
        if (name == null) throw new JSONException("Names must be non-null");
        In i = now();
        if (i == In.FULL_OBJECT) out.append(',');
        else if (i != In.OBJECT) throw new JSONException("Nesting problem");
        newline();
        now(In.KEY);
        opti$string(name);
        return this;
    }

    public JSONStringer value(boolean v) throws JSONException {
        return value((Object) v);
    }

    public JSONStringer value(double v) throws JSONException {
        return value((Object) v);
    }

    public JSONStringer value(long v) throws JSONException {
        return value((Object) v);
    }

    public JSONStringer value(Object v) throws JSONException {
        if (stack.isEmpty()) throw new JSONException("Nesting problem");
        if (v instanceof JSONArray) {
            ((JSONArray) v).opti$write(this);
        } else if (v instanceof JSONObject) {
            ((JSONObject) v).opti$write(this);
        } else {
            beforeValue();
            opti$bare(v);
        }
        return this;
    }

    void opti$bare(Object v) throws JSONException {
        if (v instanceof JSONArray) ((JSONArray) v).opti$write(this);
        else if (v instanceof JSONObject) ((JSONObject) v).opti$write(this);
        else if (v == null || v instanceof Boolean || v == JSONObject.NULL) out.append(v);
        else if (v instanceof Number) out.append(JSONObject.numberToString((Number) v));
        else opti$string(v.toString());
    }

    void opti$string(String s) throws JSONException {
        out.append('"');
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            switch (c) {
                case '"':
                case '\\':
                case '/': out.append('\\').append(c); break;
                case '\t': out.append("\\t"); break;
                case '\b': out.append("\\b"); break;
                case '\n': out.append("\\n"); break;
                case '\r': out.append("\\r"); break;
                case '\f': out.append("\\f"); break;
                default:
                    if (c < 32) out.append(c < 16 ? "\\u000" : "\\u00").append(Integer.toHexString(c));
                    else out.append(c);
            }
        }
        out.append('"');
    }

    public String toString() {
        return out.length() == 0 ? null : out.toString();
    }
}
