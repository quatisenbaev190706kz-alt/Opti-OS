package android.os;

public class UserManager {
    public boolean isUserUnlocked() {
        return true;
    }

    public boolean isSystemUser() {
        return true;
    }

    public boolean isUserAGoat() {
        return false;
    }

    public boolean hasUserRestriction(String k) {
        return false;
    }

    public Bundle getApplicationRestrictions(String pkg) {
        return new Bundle();
    }

    public static boolean supportsMultipleUsers() {
        return false;
    }
}
