package android.content;

import android.os.IBinder;

public interface ServiceConnection {
    void onServiceConnected(ComponentName c, IBinder b);
    void onServiceDisconnected(ComponentName c);

    default void onBindingDied(ComponentName c) {}
    default void onNullBinding(ComponentName c) {}
}
