package android.os;

import android.util.SparseArray;
import java.io.Serializable;
import java.util.ArrayList;

public final class Bundle extends BaseBundle implements Parcelable, Cloneable {
    public static final Bundle EMPTY = new Bundle();

    public static final Parcelable.Creator<Bundle> CREATOR = new Parcelable.Creator<Bundle>() {
        public Bundle createFromParcel(Parcel p) {
            return p.readBundle();
        }

        public Bundle[] newArray(int n) {
            return new Bundle[n];
        }
    };

    public Bundle() {}

    public Bundle(Bundle b) {
        putAll(b);
    }

    public void putAll(Bundle b) {
        map.putAll(b.map);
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

    public void putFloatArray(String k, float[] v) {
        map.put(k, v);
    }

    public float[] getFloatArray(String k) {
        Object v = map.get(k);
        return v instanceof float[] ? (float[]) v : null;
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

    public Bundle(ClassLoader l) {}
    public Bundle(int size) {}

    public Bundle(PersistableBundle b) {
        map.putAll(b.map);
    }

    public Object clone() {
        return new Bundle(this);
    }

    public Bundle deepCopy() {
        Bundle b = new Bundle(this);
        for (String k : keySet()) if (map.get(k) instanceof Bundle) b.map.put(k, ((Bundle) map.get(k)).deepCopy());
        return b;
    }

    public void setClassLoader(ClassLoader l) {}

    public ClassLoader getClassLoader() {
        return getClass().getClassLoader();
    }

    public boolean hasFileDescriptors() {
        return false;
    }

    public void putByte(String k, byte v) {
        map.put(k, v);
    }

    public byte getByte(String k) {
        return getByte(k, (byte) 0);
    }

    public Byte getByte(String k, byte other) {
        Object v = map.get(k);
        return v instanceof Byte ? (Byte) v : (Byte) other;
    }

    public void putChar(String k, char v) {
        map.put(k, v);
    }

    public char getChar(String k) {
        return getChar(k, (char) 0);
    }

    public char getChar(String k, char other) {
        Object v = map.get(k);
        return v instanceof Character ? (Character) v : other;
    }

    public void putShort(String k, short v) {
        map.put(k, v);
    }

    public short getShort(String k) {
        return getShort(k, (short) 0);
    }

    public short getShort(String k, short other) {
        Object v = map.get(k);
        return v instanceof Short ? (Short) v : other;
    }

    public void putByteArray(String k, byte[] v) {
        map.put(k, v);
    }

    public byte[] getByteArray(String k) {
        Object v = map.get(k);
        return v instanceof byte[] ? (byte[]) v : null;
    }

    public void putCharArray(String k, char[] v) {
        map.put(k, v);
    }

    public char[] getCharArray(String k) {
        Object v = map.get(k);
        return v instanceof char[] ? (char[]) v : null;
    }

    public void putShortArray(String k, short[] v) {
        map.put(k, v);
    }

    public short[] getShortArray(String k) {
        Object v = map.get(k);
        return v instanceof short[] ? (short[]) v : null;
    }

    public void putCharSequenceArray(String k, CharSequence[] v) {
        map.put(k, v);
    }

    public CharSequence[] getCharSequenceArray(String k) {
        Object v = map.get(k);
        return v instanceof CharSequence[] ? (CharSequence[]) v : null;
    }

    public void putCharSequenceArrayList(String k, ArrayList<CharSequence> v) {
        map.put(k, v);
    }

    @SuppressWarnings("unchecked")
    public ArrayList<CharSequence> getCharSequenceArrayList(String k) {
        return (ArrayList<CharSequence>) map.get(k);
    }

    public void putParcelable(String k, Parcelable v) {
        map.put(k, v);
    }

    @SuppressWarnings("unchecked")
    public <T extends Parcelable> T getParcelable(String k) {
        return (T) map.get(k);
    }

    public void putParcelableArray(String k, Parcelable[] v) {
        map.put(k, v);
    }

    public Parcelable[] getParcelableArray(String k) {
        return (Parcelable[]) map.get(k);
    }

    public void putParcelableArrayList(String k, ArrayList<? extends Parcelable> v) {
        map.put(k, v);
    }

    @SuppressWarnings("unchecked")
    public <T extends Parcelable> ArrayList<T> getParcelableArrayList(String k) {
        return (ArrayList<T>) map.get(k);
    }

    public void putSparseParcelableArray(String k, SparseArray<? extends Parcelable> v) {
        map.put(k, v);
    }

    @SuppressWarnings("unchecked")
    public <T extends Parcelable> SparseArray<T> getSparseParcelableArray(String k) {
        return (SparseArray<T>) map.get(k);
    }

    public void putBinder(String k, IBinder v) {
        map.put(k, v);
    }

    public IBinder getBinder(String k) {
        return (IBinder) map.get(k);
    }

    public int describeContents() {
        return 0;
    }

    public void writeToParcel(Parcel p, int flags) {
        p.writeBundle(this);
    }

    public void readFromParcel(Parcel p) {
        putAll(p.readBundle());
    }
}
