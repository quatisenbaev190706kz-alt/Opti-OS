package android.os;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Set;

public class BaseBundle {
    final HashMap<String, Object> map = new HashMap<String, Object>();

    BaseBundle() {}

    public int size() {
        return map.size();
    }

    public boolean isEmpty() {
        return map.isEmpty();
    }

    public void clear() {
        map.clear();
    }

    public boolean containsKey(String k) {
        return map.containsKey(k);
    }

    public Object get(String k) {
        return map.get(k);
    }

    public void remove(String k) {
        map.remove(k);
    }

    public Set<String> keySet() {
        return map.keySet();
    }

    public void putInt(String k, int v) {
        map.put(k, v);
    }

    public int getInt(String k) {
        return getInt(k, 0);
    }

    public int getInt(String k, int other) {
        Object v = map.get(k);
        return v instanceof Integer ? (Integer) v : other;
    }

    public void putLong(String k, long v) {
        map.put(k, v);
    }

    public long getLong(String k) {
        return getLong(k, 0);
    }

    public long getLong(String k, long other) {
        Object v = map.get(k);
        return v instanceof Long ? (Long) v : other;
    }

    public void putDouble(String k, double v) {
        map.put(k, v);
    }

    public double getDouble(String k) {
        return getDouble(k, 0);
    }

    public double getDouble(String k, double other) {
        Object v = map.get(k);
        return v instanceof Double ? (Double) v : other;
    }

    public void putBoolean(String k, boolean v) {
        map.put(k, v);
    }

    public boolean getBoolean(String k) {
        return getBoolean(k, false);
    }

    public boolean getBoolean(String k, boolean other) {
        Object v = map.get(k);
        return v instanceof Boolean ? (Boolean) v : other;
    }

    public void putString(String k, String v) {
        map.put(k, v);
    }

    public String getString(String k) {
        return getString(k, null);
    }

    public String getString(String k, String other) {
        Object v = map.get(k);
        return v instanceof String ? (String) v : other;
    }

    public void putIntArray(String k, int[] v) {
        map.put(k, v);
    }

    public int[] getIntArray(String k) {
        Object v = map.get(k);
        return v instanceof int[] ? (int[]) v : null;
    }

    public void putLongArray(String k, long[] v) {
        map.put(k, v);
    }

    public long[] getLongArray(String k) {
        Object v = map.get(k);
        return v instanceof long[] ? (long[]) v : null;
    }

    public void putBooleanArray(String k, boolean[] v) {
        map.put(k, v);
    }

    public boolean[] getBooleanArray(String k) {
        Object v = map.get(k);
        return v instanceof boolean[] ? (boolean[]) v : null;
    }

    public void putStringArray(String k, String[] v) {
        map.put(k, v);
    }

    public String[] getStringArray(String k) {
        Object v = map.get(k);
        return v instanceof String[] ? (String[]) v : null;
    }

    public String toString() {
        return "Bundle[" + map + "]";
    }

    public void putDoubleArray(String k, double[] v) {
        map.put(k, v);
    }

    public double[] getDoubleArray(String k) {
        Object v = map.get(k);
        return v instanceof double[] ? (double[]) v : null;
    }
}
