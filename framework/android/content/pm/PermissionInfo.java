package android.content.pm;

public class PermissionInfo extends PackageItemInfo implements android.os.Parcelable {
    public static final int PROTECTION_NORMAL = 0, PROTECTION_DANGEROUS = 1, PROTECTION_SIGNATURE = 2;

    public String group;
    public int protectionLevel, descriptionRes;
    public CharSequence nonLocalizedDescription;

    public CharSequence loadDescription(PackageManager m) {
        return nonLocalizedDescription;
    }
}
