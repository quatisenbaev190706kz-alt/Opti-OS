package org.json;

import java.util.ArrayList;
import java.util.Collection;

public class JSONArray {
    private final ArrayList<Object> values = new ArrayList<Object>();

    public JSONArray() {}

    public JSONArray(Collection<?> c) {
        if (c != null) for (Object o : c) values.add(JSONObject.wrap(o));
    }

    public JSONArray(JSONTokener from) throws JSONException {
        Object o = from.nextValue();
        if (!(o instanceof JSONArray)) throw JSON.mismatch(o, "JSONArray");
        values.addAll(((JSONArray) o).values);
    }

    public JSONArray(String json) throws JSONException {
        this(new JSONTokener(json));
    }

    public JSONArray(Object array) throws JSONException {
        if (array == null || !array.getClass().getName().startsWith("[")) {
            throw new JSONException("Not a primitive array: " + (array == null ? null : array.getClass()));
        }
        if (array instanceof int[]) for (int v : (int[]) array) values.add(v);
        else if (array instanceof long[]) for (long v : (long[]) array) values.add(v);
        else if (array instanceof double[]) for (double v : (double[]) array) values.add(v);
        else if (array instanceof float[]) for (float v : (float[]) array) values.add(v);
        else if (array instanceof boolean[]) for (boolean v : (boolean[]) array) values.add(v);
        else if (array instanceof byte[]) for (byte v : (byte[]) array) values.add(v);
        else if (array instanceof short[]) for (short v : (short[]) array) values.add(v);
        else if (array instanceof char[]) for (char v : (char[]) array) values.add(v);
        else for (Object v : (Object[]) array) values.add(JSONObject.wrap(v));
    }

    public int length() {
        return values.size();
    }

    void opti$add(Object v) throws JSONException {
        if (v instanceof Number) JSON.check(((Number) v).doubleValue());
        values.add(v);
    }

    public JSONArray put(boolean v) {
        values.add(v);
        return this;
    }

    public JSONArray put(double v) throws JSONException {
        values.add(JSON.check(v));
        return this;
    }

    public JSONArray put(int v) {
        values.add(v);
        return this;
    }

    public JSONArray put(long v) {
        values.add(v);
        return this;
    }

    public JSONArray put(Object v) {
        values.add(v);
        return this;
    }

    public JSONArray put(int i, boolean v) throws JSONException {
        return put(i, (Boolean) v);
    }

    public JSONArray put(int i, double v) throws JSONException {
        return put(i, (Double) v);
    }

    public JSONArray put(int i, int v) throws JSONException {
        return put(i, (Integer) v);
    }

    public JSONArray put(int i, long v) throws JSONException {
        return put(i, (Long) v);
    }

    /** Fills the gap up to i with null. */
    public JSONArray put(int i, Object v) throws JSONException {
        if (v instanceof Number) JSON.check(((Number) v).doubleValue());
        while (values.size() <= i) values.add(null);
        values.set(i, v);
        return this;
    }

    public boolean isNull(int i) {
        Object v = opt(i);
        return v == null || v == JSONObject.NULL;
    }

    public Object get(int i) throws JSONException {
        if (i < 0 || i >= values.size()) throw new JSONException("Index " + i + " out of range [0.." + values.size() + ")");
        Object v = values.get(i);
        if (v == null) throw new JSONException("Value at " + i + " is null.");
        return v;
    }

    public Object opt(int i) {
        return i < 0 || i >= values.size() ? null : values.get(i);
    }

    public Object remove(int i) {
        return i < 0 || i >= values.size() ? null : values.remove(i);
    }

    public boolean getBoolean(int i) throws JSONException {
        Object v = get(i);
        Boolean r = JSON.toBoolean(v);
        if (r == null) throw JSON.mismatch(i, v, "boolean");
        return r;
    }

    public boolean optBoolean(int i) {
        return optBoolean(i, false);
    }

    public boolean optBoolean(int i, boolean other) {
        Boolean r = JSON.toBoolean(opt(i));
        return r != null ? r : other;
    }

    public double getDouble(int i) throws JSONException {
        Object v = get(i);
        Double r = JSON.toDouble(v);
        if (r == null) throw JSON.mismatch(i, v, "double");
        return r;
    }

    public double optDouble(int i) {
        return optDouble(i, Double.NaN);
    }

    public double optDouble(int i, double other) {
        Double r = JSON.toDouble(opt(i));
        return r != null ? r : other;
    }

    public int getInt(int i) throws JSONException {
        Object v = get(i);
        Integer r = JSON.toInteger(v);
        if (r == null) throw JSON.mismatch(i, v, "int");
        return r;
    }

    public int optInt(int i) {
        return optInt(i, 0);
    }

    public int optInt(int i, int other) {
        Integer r = JSON.toInteger(opt(i));
        return r != null ? r : other;
    }

    public long getLong(int i) throws JSONException {
        Object v = get(i);
        Long r = JSON.toLong(v);
        if (r == null) throw JSON.mismatch(i, v, "long");
        return r;
    }

    public long optLong(int i) {
        return optLong(i, 0L);
    }

    public long optLong(int i, long other) {
        Long r = JSON.toLong(opt(i));
        return r != null ? r : other;
    }

    public String getString(int i) throws JSONException {
        return JSON.toString(get(i));
    }

    public String optString(int i) {
        return optString(i, "");
    }

    public String optString(int i, String other) {
        String r = JSON.toString(opt(i));
        return r != null ? r : other;
    }

    public JSONArray getJSONArray(int i) throws JSONException {
        Object v = get(i);
        if (!(v instanceof JSONArray)) throw JSON.mismatch(i, v, "JSONArray");
        return (JSONArray) v;
    }

    public JSONArray optJSONArray(int i) {
        Object v = opt(i);
        return v instanceof JSONArray ? (JSONArray) v : null;
    }

    public JSONObject getJSONObject(int i) throws JSONException {
        Object v = get(i);
        if (!(v instanceof JSONObject)) throw JSON.mismatch(i, v, "JSONObject");
        return (JSONObject) v;
    }

    public JSONObject optJSONObject(int i) {
        Object v = opt(i);
        return v instanceof JSONObject ? (JSONObject) v : null;
    }

    public JSONObject toJSONObject(JSONArray names) throws JSONException {
        int n = names == null ? 0 : Math.min(names.length(), values.size());
        if (n == 0) return null;
        JSONObject o = new JSONObject();
        for (int i = 0; i < n; i++) o.put(JSON.toString(names.opt(i)), opt(i));
        return o;
    }

    public String join(String separator) throws JSONException {
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < values.size(); i++) {
            if (i > 0) b.append(separator);
            Object v = values.get(i);
            JSONStringer s = new JSONStringer();
            s.opti$bare(v);
            b.append(s);
        }
        return b.toString();
    }

    void opti$write(JSONStringer s) throws JSONException {
        s.array();
        for (Object v : values) s.value(v);
        s.endArray();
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

    public boolean equals(Object o) {
        return o instanceof JSONArray && ((JSONArray) o).values.equals(values);
    }

    public int hashCode() {
        return values.hashCode();
    }
}
