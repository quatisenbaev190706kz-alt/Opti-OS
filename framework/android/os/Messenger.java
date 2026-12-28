package android.os;

public final class Messenger implements Parcelable {
    public static final Creator<Messenger> CREATOR = new Creator<Messenger>() {
        public Messenger createFromParcel(Parcel p) {
            IBinder b = p.readStrongBinder();
            return b == null ? null : new Messenger(b);
        }

        public Messenger[] newArray(int n) {
            return new Messenger[n];
        }
    };

    private static final class Door extends Binder {
        final Handler to;

        Door(Handler h) {
            to = h;
        }
    }

    private final IBinder door;

    public Messenger(Handler h) {
        door = new Door(h);
    }

    public Messenger(IBinder b) {
        door = b;
    }

    public void send(Message m) throws RemoteException {
        // The one who sends may use the message again.
        Message o = Message.obtain();
        o.copyFrom(m);
        ((Door) door).to.sendMessage(o);
    }

    public IBinder getBinder() {
        return door;
    }

    public boolean equals(Object o) {
        return o instanceof Messenger && ((Messenger) o).door == door;
    }

    public int hashCode() {
        return door.hashCode();
    }

    public int describeContents() {
        return 0;
    }

    public void writeToParcel(Parcel p, int flags) {
        p.writeStrongBinder(door);
    }
}
