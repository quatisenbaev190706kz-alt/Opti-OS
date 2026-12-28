package android.os;

/** Every part of an app is in one process, so calls are calls. */
public class Binder implements IBinder {
    private IInterface owner;
    private String name;

    public void attachInterface(IInterface i, String name) {
        owner = i;
        this.name = name;
    }

    public String getInterfaceDescriptor() {
        return name;
    }

    public boolean pingBinder() {
        return true;
    }

    public boolean isBinderAlive() {
        return true;
    }

    public IInterface queryLocalInterface(String n) {
        return name != null && name.equals(n) ? owner : null;
    }

    protected boolean onTransact(int code, Parcel in, Parcel out, int flags) throws RemoteException {
        if (code != INTERFACE_TRANSACTION) return false;
        out.writeString(name);
        return true;
    }

    public final boolean transact(int code, Parcel in, Parcel out, int flags) throws RemoteException {
        if (in != null) in.setDataPosition(0);
        boolean r = onTransact(code, in, out, flags);
        if (out != null) out.setDataPosition(0);
        return r;
    }

    public void linkToDeath(DeathRecipient r, int flags) {}

    public boolean unlinkToDeath(DeathRecipient r, int flags) {
        return true;
    }

    public static final int getCallingPid() {
        return Process.myPid();
    }

    public static final int getCallingUid() {
        return Process.myUid();
    }

    public static final long clearCallingIdentity() {
        return 0;
    }

    public static final void restoreCallingIdentity(long token) {}
    public static final void flushPendingCommands() {}
}
