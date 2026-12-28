package android.content.pm;

public final class ProviderInfo extends ComponentInfo implements android.os.Parcelable {
    public String authority, readPermission, writePermission;
    public boolean grantUriPermissions, multiprocess, isSyncable;
    public int initOrder, flags;
}
