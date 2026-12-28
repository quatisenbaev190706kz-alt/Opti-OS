package android.os;

public interface IBinder {
    int FIRST_CALL_TRANSACTION = 1, LAST_CALL_TRANSACTION = 0xffffff, INTERFACE_TRANSACTION = 0x5f4e5446, PING_TRANSACTION = 0x5f504e47, FLAG_ONEWAY = 1;

    interface DeathRecipient {
        void binderDied();
    }

    String getInterfaceDescriptor() throws RemoteException;
    boolean pingBinder();
    boolean isBinderAlive();
    IInterface queryLocalInterface(String name);
    boolean transact(int code, Parcel in, Parcel out, int flags) throws RemoteException;
    void linkToDeath(DeathRecipient r, int flags) throws RemoteException;
    boolean unlinkToDeath(DeathRecipient r, int flags);
}
