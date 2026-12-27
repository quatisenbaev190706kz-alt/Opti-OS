package android.os;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Set;

public final class Bundle implements Parcelable, Cloneable {
    private final HashMap<String, Object> map = new HashMap<String, Object>();

    public Bundle() {}

    public Bundle(Bundle b) {
        putAll(b);
    }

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

    public void putAll(Bundle b) {
        map.putAll(b.map);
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

    public void putFloat(String k, float v) {
        map.put(k, v);
    }

    public float getFloat(String k) {
        return getFloat(k, 0);
    }

    public float getFloat(String k, float other) {
        Object v = map.get(k);
        return v instanceof Float ? (Float) v : other;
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

    public void putCharSequence(String k, CharSequence v) {
        map.put(k, v);
    }

    public CharSequence getCharSequence(String k) {
        return getCharSequence(k, null);
    }

    public CharSequence getCharSequence(String k, CharSequence other) {
        Object v = map.get(k);
        return v instanceof CharSequence ? (CharSequence) v : other;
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

    public void putFloatArray(String k, float[] v) {
        map.put(k, v);
    }

    public float[] getFloatArray(String k) {
        Object v = map.get(k);
        return v instanceof float[] ? (float[]) v : null;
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

    public void putBundle(String k, Bundle v) {
        map.put(k, v);
    }

    public Bundle getBundle(String k) {
        Object v = map.get(k);
        return v instanceof Bundle ? (Bundle) v : null;
    }

    public void putSerializable(String k, Serializable v) {
        map.put(k, v);
    }

    public Serializable getSerializable(String k) {
        Object v = map.get(k);
        return v instanceof Serializable ? (Serializable) v : null;
    }

    public void putStringArrayList(String k, ArrayList<String> v) {
        map.put(k, v);
    }

    @SuppressWarnings("unchecked")
    public ArrayList<String> getStringArrayList(String k) {
        return (ArrayList<String>) map.get(k);
    }

    public void putIntegerArrayList(String k, ArrayList<Integer> v) {
        map.put(k, v);
    }

    @SuppressWarnings("unchecked")
    public ArrayList<Integer> getIntegerArrayList(String k) {
        return (ArrayList<Integer>) map.get(k);
    }

    public String toString() {
        return "Bundle[" + map + "]";
    }
}
