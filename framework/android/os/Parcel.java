package android.os;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** A list of values: they never leave the process, so nothing becomes bytes. */
public final class Parcel {
    public static final Parcelable.Creator<String> STRING_CREATOR = new Parcelable.Creator<String>() {
        public String createFromParcel(Parcel p) {
            return p.readString();
        }

        public String[] newArray(int n) {
            return new String[n];
        }
    };

    private final ArrayList<Object> v = new ArrayList<Object>();
    private int at;

    private Parcel() {}

    public static Parcel obtain() {
        return new Parcel();
    }

    public final void recycle() {
        v.clear();
        at = 0;
    }

    private void put(Object o) {
        if (at < v.size()) v.set(at, o);
        else v.add(o);
        at++;
    }

    private Object next() {
        return at < v.size() ? v.get(at++) : null;
    }

    public final int dataPosition() {
        return at;
    }

    public final void setDataPosition(int p) {
        at = p;
    }

    public final int dataSize() {
        return v.size();
    }

    public final int dataAvail() {
        return v.size() - at;
    }

    public final int dataCapacity() {
        return v.size();
    }

    public final void setDataSize(int n) {
        while (v.size() > n) v.remove(v.size() - 1);
    }

    public final boolean hasFileDescriptors() {
        return false;
    }

    public final void appendFrom(Parcel p, int off, int n) {
        for (int i = 0; i < n; i++) put(p.v.get(off + i));
    }

    public final void enforceInterface(String s) {}
    public final void writeInterfaceToken(String s) {}
    public final void writeNoException() {}
    public final void readException() {}

    public final void writeInt(int v) {
        put(v);
    }

    public final int readInt() {
        Object o = next();
        return o instanceof Integer ? (Integer) o : 0;
    }

    public final void writeLong(long v) {
        put(v);
    }

    public final long readLong() {
        Object o = next();
        return o instanceof Long ? (Long) o : 0;
    }

    public final void writeFloat(float v) {
        put(v);
    }

    public final float readFloat() {
        Object o = next();
        return o instanceof Float ? (Float) o : 0;
    }

    public final void writeDouble(double v) {
        put(v);
    }

    public final double readDouble() {
        Object o = next();
        return o instanceof Double ? (Double) o : 0;
    }

    public final void writeByte(byte v) {
        put(v);
    }

    public final byte readByte() {
        Object o = next();
        return o instanceof Byte ? (Byte) o : (byte) 0;
    }

    public final void writeIntArray(int[] v) {
        put(v == null ? null : v.clone());
    }

    public final int[] createIntArray() {
        int[] v = (int[]) next();
        return v == null ? null : v.clone();
    }

    public final void readIntArray(int[] out) {
        int[] v = (int[]) next();
        System.arraycopy(v, 0, out, 0, v.length);
    }

    public final void writeLongArray(long[] v) {
        put(v == null ? null : v.clone());
    }

    public final long[] createLongArray() {
        long[] v = (long[]) next();
        return v == null ? null : v.clone();
    }

    public final void readLongArray(long[] out) {
        long[] v = (long[]) next();
        System.arraycopy(v, 0, out, 0, v.length);
    }

    public final void writeFloatArray(float[] v) {
        put(v == null ? null : v.clone());
    }

    public final float[] createFloatArray() {
        float[] v = (float[]) next();
        return v == null ? null : v.clone();
    }

    public final void readFloatArray(float[] out) {
        float[] v = (float[]) next();
        System.arraycopy(v, 0, out, 0, v.length);
    }

    public final void writeDoubleArray(double[] v) {
        put(v == null ? null : v.clone());
    }

    public final double[] createDoubleArray() {
        double[] v = (double[]) next();
        return v == null ? null : v.clone();
    }

    public final void readDoubleArray(double[] out) {
        double[] v = (double[]) next();
        System.arraycopy(v, 0, out, 0, v.length);
    }

    public final void writeByteArray(byte[] v) {
        put(v == null ? null : v.clone());
    }

    public final byte[] createByteArray() {
        byte[] v = (byte[]) next();
        return v == null ? null : v.clone();
    }

    public final void readByteArray(byte[] out) {
        byte[] v = (byte[]) next();
        System.arraycopy(v, 0, out, 0, v.length);
    }

    public final void writeBooleanArray(boolean[] v) {
        put(v == null ? null : v.clone());
    }

    public final boolean[] createBooleanArray() {
        boolean[] v = (boolean[]) next();
        return v == null ? null : v.clone();
    }

    public final void readBooleanArray(boolean[] out) {
        boolean[] v = (boolean[]) next();
        System.arraycopy(v, 0, out, 0, v.length);
    }

    public final void writeCharArray(char[] v) {
        put(v == null ? null : v.clone());
    }

    public final char[] createCharArray() {
        char[] v = (char[]) next();
        return v == null ? null : v.clone();
    }

    public final void readCharArray(char[] out) {
        char[] v = (char[]) next();
        System.arraycopy(v, 0, out, 0, v.length);
    }

    public final void writeStringArray(String[] v) {
        put(v == null ? null : v.clone());
    }

    public final String[] createStringArray() {
        String[] v = (String[]) next();
        return v == null ? null : v.clone();
    }

    public final void readStringArray(String[] out) {
        String[] v = (String[]) next();
        System.arraycopy(v, 0, out, 0, v.length);
    }

    public final void writeBoolean(boolean b) {
        put(b);
    }

    public final boolean readBoolean() {
        Object o = next();
        return o instanceof Boolean && (Boolean) o;
    }

    public final void writeString(String s) {
        put(s);
    }

    public final String readString() {
        Object o = next();
        return o == null ? null : o.toString();
    }

    public final void writeCharSequence(CharSequence s) {
        put(s);
    }

    public final CharSequence readCharSequence() {
        return (CharSequence) next();
    }

    public final void writeValue(Object o) {
        put(o);
    }

    public final Object readValue(ClassLoader l) {
        return next();
    }

    public final void writeStrongBinder(IBinder b) {
        put(b);
    }

    public final IBinder readStrongBinder() {
        return (IBinder) next();
    }

    public final void writeSerializable(Serializable s) {
        put(s);
    }

    public final Serializable readSerializable() {
        return (Serializable) next();
    }

    public final void writeParcelable(Parcelable p, int flags) {
        put(p);
    }

    @SuppressWarnings("unchecked")
    public final <T extends Parcelable> T readParcelable(ClassLoader l) {
        return (T) next();
    }

    public final void writeBundle(Bundle b) {
        put(b);
    }

    public final Bundle readBundle() {
        return (Bundle) next();
    }

    public final Bundle readBundle(ClassLoader l) {
        return (Bundle) next();
    }

    public final <T extends Parcelable> void writeTypedObject(T v, int flags) {
        put(v);
    }

    @SuppressWarnings("unchecked")
    public final <T> T readTypedObject(Parcelable.Creator<T> c) {
        return (T) next();
    }

    public final <T extends Parcelable> void writeTypedArray(T[] a, int flags) {
        put(a);
    }

    public final <T extends Parcelable> void writeParcelableArray(T[] a, int flags) {
        put(a);
    }

    @SuppressWarnings("unchecked")
    public final <T> T[] createTypedArray(Parcelable.Creator<T> c) {
        return (T[]) next();
    }

    public final <T> void readTypedArray(T[] out, Parcelable.Creator<T> c) {
        T[] a = createTypedArray(c);
        System.arraycopy(a, 0, out, 0, a.length);
    }

    public final Parcelable[] readParcelableArray(ClassLoader l) {
        return (Parcelable[]) next();
    }

    private void putList(List<?> l) {
        put(l == null ? null : new ArrayList<Object>(l));
    }

    @SuppressWarnings("unchecked")
    private <T> ArrayList<T> nextList() {
        ArrayList<T> l = (ArrayList<T>) next();
        return l == null ? null : new ArrayList<T>(l);
    }

    private <T> void nextList(List<T> out) {
        out.clear();
        ArrayList<T> l = nextList();
        if (l != null) out.addAll(l);
    }

    public final void writeList(@SuppressWarnings("rawtypes") List l) {
        putList(l);
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    public final void readList(List out, ClassLoader l) {
        ArrayList<Object> v = nextList();
        if (v != null) out.addAll(v);
    }

    @SuppressWarnings("rawtypes")
    public final ArrayList readArrayList(ClassLoader l) {
        return nextList();
    }

    public final void writeStringList(List<String> l) {
        putList(l);
    }

    public final ArrayList<String> createStringArrayList() {
        return nextList();
    }

    public final void readStringList(List<String> out) {
        nextList(out);
    }

    public final <T extends Parcelable> void writeTypedList(List<T> l) {
        putList(l);
    }

    public final <T> ArrayList<T> createTypedArrayList(Parcelable.Creator<T> c) {
        return nextList();
    }

    public final <T> void readTypedList(List<T> out, Parcelable.Creator<T> c) {
        nextList(out);
    }

    public final void writeMap(@SuppressWarnings("rawtypes") Map m) {
        put(m);
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    public final void readMap(Map out, ClassLoader l) {
        Map m = (Map) next();
        if (m != null) out.putAll(m);
    }

    @SuppressWarnings("rawtypes")
    public final HashMap readHashMap(ClassLoader l) {
        return (HashMap) next();
    }

    public final void writeArray(Object[] a) {
        put(a);
    }

    public final Object[] readArray(ClassLoader l) {
        return (Object[]) next();
    }

    public final void writeSparseArray(android.util.SparseArray<Object> a) {
        put(a);
    }

    @SuppressWarnings("rawtypes")
    public final android.util.SparseArray readSparseArray(ClassLoader l) {
        return (android.util.SparseArray) next();
    }

    public final byte[] marshall() {
        throw new UnsupportedOperationException("a parcel has no bytes here");
    }

    public final void unmarshall(byte[] b, int off, int n) {
        throw new UnsupportedOperationException("a parcel has no bytes here");
    }
}
