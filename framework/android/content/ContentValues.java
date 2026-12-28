package android.content;

import android.os.Parcel;
import android.os.Parcelable;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;

public final class ContentValues implements Parcelable {
    public static final String TAG = "ContentValues";
    public static final Creator<ContentValues> CREATOR = new Creator<ContentValues>() {
        public ContentValues createFromParcel(Parcel p) {
            ContentValues v = new ContentValues();
            p.readMap(v.map, null);
            return v;
        }

        public ContentValues[] newArray(int n) {
            return new ContentValues[n];
        }
    };

    private final HashMap<String, Object> map = new HashMap<String, Object>();

    public ContentValues() {}

    public ContentValues(int size) {}

    public ContentValues(ContentValues v) {
        putAll(v);
    }

    public void put(String k, String v) {
        map.put(k, v);
    }

    public void put(String k, Byte v) {
        map.put(k, v);
    }

    public void put(String k, Short v) {
        map.put(k, v);
    }

    public void put(String k, Integer v) {
        map.put(k, v);
    }

    public void put(String k, Long v) {
        map.put(k, v);
    }

    public void put(String k, Float v) {
        map.put(k, v);
    }

    public void put(String k, Double v) {
        map.put(k, v);
    }

    public void put(String k, Boolean v) {
        map.put(k, v);
    }

    public void put(String k, byte[] v) {
        map.put(k, v);
    }

    public void putNull(String k) {
        map.put(k, null);
    }

    public void putAll(ContentValues v) {
        map.putAll(v.map);
    }

    public int size() {
        return map.size();
    }

    public void remove(String k) {
        map.remove(k);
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

    public String getAsString(String k) {
        Object o = map.get(k);
        return o == null ? null : o.toString();
    }

    private Number number(String k) {
        Object o = map.get(k);
        if (o instanceof Number || o == null) return (Number) o;
        if (o instanceof CharSequence) try {
            return Double.valueOf(o.toString());
        } catch (NumberFormatException e) {}
        return null;
    }

    public Long getAsLong(String k) {
        Object o = map.get(k);
        if (o instanceof CharSequence) try {
            return Long.valueOf(o.toString());
        } catch (NumberFormatException e) {
            return null;
        }
        Number n = number(k);
        return n == null ? null : (Long) n.longValue();
    }

    public Integer getAsInteger(String k) {
        Long n = getAsLong(k);
        return n == null ? null : (Integer) n.intValue();
    }

    public Short getAsShort(String k) {
        Long n = getAsLong(k);
        return n == null ? null : (Short) n.shortValue();
    }

    public Byte getAsByte(String k) {
        Long n = getAsLong(k);
        return n == null ? null : (Byte) n.byteValue();
    }

    public Double getAsDouble(String k) {
        Number n = number(k);
        return n == null ? null : (Double) n.doubleValue();
    }

    public Float getAsFloat(String k) {
        Number n = number(k);
        return n == null ? null : (Float) n.floatValue();
    }

    public Boolean getAsBoolean(String k) {
        Object o = map.get(k);
        if (o instanceof Boolean || o == null) return (Boolean) o;
        if (o instanceof CharSequence) return "true".equalsIgnoreCase(o.toString()) || "1".equals(o.toString());
        return o instanceof Number ? (Boolean) (((Number) o).intValue() != 0) : null;
    }

    public byte[] getAsByteArray(String k) {
        Object o = map.get(k);
        return o instanceof byte[] ? (byte[]) o : null;
    }

    public Set<Map.Entry<String, Object>> valueSet() {
        return map.entrySet();
    }

    public Set<String> keySet() {
        return map.keySet();
    }

    public int describeContents() {
        return 0;
    }

    public void writeToParcel(Parcel p, int flags) {
        p.writeMap(map);
    }

    @Deprecated
    public void putStringArrayList(String k, ArrayList<String> v) {
        map.put(k, v);
    }

    @SuppressWarnings("unchecked")
    @Deprecated
    public ArrayList<String> getStringArrayList(String k) {
        return (ArrayList<String>) map.get(k);
    }

    public boolean equals(Object o) {
        return o instanceof ContentValues && map.equals(((ContentValues) o).map);
    }

    public int hashCode() {
        return map.hashCode();
    }

    public String toString() {
        StringBuilder b = new StringBuilder();
        for (String k : map.keySet()) b.append(b.length() > 0 ? " " : "").append(k).append('=').append(getAsString(k));
        return b.toString();
    }
}
