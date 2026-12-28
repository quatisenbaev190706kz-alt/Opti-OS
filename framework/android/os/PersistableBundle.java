package android.os;

public final class PersistableBundle extends BaseBundle implements Parcelable, Cloneable {
    public static final PersistableBundle EMPTY = new PersistableBundle();

    public PersistableBundle() {}

    public PersistableBundle(int size) {}

    public PersistableBundle(PersistableBundle b) {
        putAll(b);
    }

    public void putAll(PersistableBundle b) {
        map.putAll(b.map);
    }

    public void putPersistableBundle(String k, PersistableBundle v) {
        map.put(k, v);
    }

    public PersistableBundle getPersistableBundle(String k) {
        return (PersistableBundle) map.get(k);
    }

    public Object clone() {
        return new PersistableBundle(this);
    }

    public int describeContents() {
        return 0;
    }

    public void writeToParcel(Parcel p, int flags) {
        p.writeValue(this);
    }
}
