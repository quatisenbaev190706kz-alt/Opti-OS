package org.json;

import java.util.Collection;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

public class JSONObject {
    public static final Object NULL = new Object() {
        public boolean equals(Object o) {
            return o == this || o == null;
        }

        public int hashCode() {
            return 0;
        }

        public String toString() {
            return "null";
        }
    };

    private final LinkedHashMap<String, Object> map = new LinkedHashMap<String, Object>();

    public JSONObject() {}

    public JSONObject(Map<?, ?> m) {
        for (Map.Entry<?, ?> e : m.entrySet()) {
            String k = (String) e.getKey();
            if (k == null) throw new NullPointerException("key == null");
            map.put(k, wrap(e.getValue()));
        }
    }

    public JSONObject(JSONTokener from) throws JSONException {
        Object o = from.nextValue();
        if (!(o instanceof JSONObject)) throw JSON.mismatch(o, "JSONObject");
        map.putAll(((JSONObject) o).map);
    }

    public JSONObject(String json) throws JSONException {
        this(new JSONTokener(json));
    }

    public JSONObject(JSONObject from, String[] names) throws JSONException {
        for (String n : names) {
            Object v = from.opt(n);
            if (v != null) map.put(n, v);
        }
    }

    public int length() {
        return map.size();
    }

    private static String name(String s) throws JSONException {
        if (s == null) throw new JSONException("Names must be non-null");
        return s;
    }

    public JSONObject put(String name, boolean v) throws JSONException {
        map.put(name(name), v);
        return this;
    }

    public JSONObject put(String name, double v) throws JSONException {
        map.put(name(name), JSON.check(v));
        return this;
    }

    public JSONObject put(String name, int v) throws JSONException {
        map.put(name(name), v);
        return this;
    }

    public JSONObject put(String name, long v) throws JSONException {
        map.put(name(name), v);
        return this;
    }

    /** Null removes the name; for a null in the text there is NULL. */
    public JSONObject put(String name, Object v) throws JSONException {
        if (v == null) {
            map.remove(name);
            return this;
        }
        if (v instanceof Number) JSON.check(((Number) v).doubleValue());
        map.put(name(name), v);
        return this;
    }

    public JSONObject putOpt(String name, Object v) throws JSONException {
        return name == null || v == null ? this : put(name, v);
    }

    public JSONObject accumulate(String name, Object v) throws JSONException {
        Object now = map.get(name(name));
        if (now == null) return put(name, v);
        if (now instanceof JSONArray) {
            ((JSONArray) now).opti$add(v);
        } else {
            JSONArray a = new JSONArray();
            a.opti$add(now);
            a.opti$add(v);
            map.put(name, a);
        }
        return this;
    }

    public Object remove(String name) {
        return map.remove(name);
    }

    public boolean isNull(String name) {
        Object v = map.get(name);
        return v == null || v == NULL;
    }

    public boolean has(String name) {
        return map.containsKey(name);
    }

    public Object get(String name) throws JSONException {
        Object v = map.get(name);
        if (v == null) throw new JSONException("No value for " + name);
        return v;
    }

    public Object opt(String name) {
        return map.get(name);
    }

    public boolean getBoolean(String name) throws JSONException {
        Object v = get(name);
        Boolean r = JSON.toBoolean(v);
        if (r == null) throw JSON.mismatch(name, v, "boolean");
        return r;
    }

    public boolean optBoolean(String name) {
        return optBoolean(name, false);
    }

    public boolean optBoolean(String name, boolean other) {
        Boolean r = JSON.toBoolean(opt(name));
        return r != null ? r : other;
    }

    public double getDouble(String name) throws JSONException {
        Object v = get(name);
        Double r = JSON.toDouble(v);
        if (r == null) throw JSON.mismatch(name, v, "double");
        return r;
    }

    public double optDouble(String name) {
        return optDouble(name, Double.NaN);
    }

    public double optDouble(String name, double other) {
        Double r = JSON.toDouble(opt(name));
        return r != null ? r : other;
    }

    public int getInt(String name) throws JSONException {
        Object v = get(name);
        Integer r = JSON.toInteger(v);
        if (r == null) throw JSON.mismatch(name, v, "int");
        return r;
    }

    public int optInt(String name) {
        return optInt(name, 0);
    }

    public int optInt(String name, int other) {
        Integer r = JSON.toInteger(opt(name));
        return r != null ? r : other;
    }

    public long getLong(String name) throws JSONException {
        Object v = get(name);
        Long r = JSON.toLong(v);
        if (r == null) throw JSON.mismatch(name, v, "long");
        return r;
    }

    public long optLong(String name) {
        return optLong(name, 0L);
    }

    public long optLong(String name, long other) {
        Long r = JSON.toLong(opt(name));
        return r != null ? r : other;
    }

    public String getString(String name) throws JSONException {
        return JSON.toString(get(name));
    }

    public String optString(String name) {
        return optString(name, "");
    }

    public String optString(String name, String other) {
        String r = JSON.toString(opt(name));
        return r != null ? r : other;
    }

    public JSONArray getJSONArray(String name) throws JSONException {
        Object v = get(name);
        if (!(v instanceof JSONArray)) throw JSON.mismatch(name, v, "JSONArray");
        return (JSONArray) v;
    }

    public JSONArray optJSONArray(String name) {
        Object v = opt(name);
        return v instanceof JSONArray ? (JSONArray) v : null;
    }

    public JSONObject getJSONObject(String name) throws JSONException {
        Object v = get(name);
        if (!(v instanceof JSONObject)) throw JSON.mismatch(name, v, "JSONObject");
        return (JSONObject) v;
    }

    public JSONObject optJSONObject(String name) {
        Object v = opt(name);
        return v instanceof JSONObject ? (JSONObject) v : null;
    }

    public JSONArray toJSONArray(JSONArray names) throws JSONException {
        if (names == null || names.length() == 0) return null;
        JSONArray r = new JSONArray();
        for (int i = 0; i < names.length(); i++) r.put(opt(JSON.toString(names.opt(i))));
        return r;
    }

    public Iterator<String> keys() {
        return map.keySet().iterator();
    }

    public Set<String> keySet() {
        return map.keySet();
    }

    public JSONArray names() {
        return map.isEmpty() ? null : new JSONArray(map.keySet());
    }

    void opti$write(JSONStringer s) throws JSONException {
        s.object();
        for (Map.Entry<String, Object> e : map.entrySet()) s.key(e.getKey()).value(e.getValue());
        s.endObject();
    }

    public String toString() {
        try {
            JSONStringer s = new JSONStringer();
            opti$write(s);
            return s.toString();
        } catch (JSONException e) {
            return null;
        }
    }

    public String toString(int indent) throws JSONException {
        JSONStringer s = new JSONStringer(indent);
        opti$write(s);
        return s.toString();
    }

    public static String numberToString(Number n) throws JSONException {
        if (n == null) throw new JSONException("Number must be non-null");
        double d = JSON.check(n.doubleValue());
        // The sign of zero would get lost below.
        if (n.equals(-0d)) return "-0";
        long l = n.longValue();
        return d == (double) l ? Long.toString(l) : n.toString();
    }

    public static String quote(String s) {
        try {
            JSONStringer j = new JSONStringer();
            j.opti$string(s == null ? "" : s);
            return j.toString();
        } catch (JSONException e) {
            throw new AssertionError();
        }
    }

    /** Collections, arrays and maps as JSON; null for what JSON has no place for. */
    public static Object wrap(Object o) {
        if (o == null) return NULL;
        if (o instanceof JSONArray || o instanceof JSONObject || o.equals(NULL)) return o;
        try {
            if (o instanceof Collection) return new JSONArray((Collection<?>) o);
            if (o.getClass().getName().startsWith("[")) return new JSONArray(o);
            if (o instanceof Map) return new JSONObject((Map<?, ?>) o);
        } catch (Exception e) {
            return null;
        }
        if (o instanceof Boolean || o instanceof Character || o instanceof Number || o instanceof String) return o;
        return o.getClass().getName().startsWith("java.") ? o.toString() : null;
    }
}
