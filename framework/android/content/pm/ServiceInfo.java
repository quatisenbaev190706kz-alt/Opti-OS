package android.content.pm;

public class ServiceInfo extends ComponentInfo implements android.os.Parcelable {
    public static final int FLAG_STOP_WITH_TASK = 1;

    public int flags;
    public String permission;
}
