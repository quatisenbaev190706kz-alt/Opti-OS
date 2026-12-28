package android.app;

public class KeyguardManager {
    public class KeyguardLock {
        public void disableKeyguard() {}
        public void reenableKeyguard() {}
    }

    public KeyguardLock newKeyguardLock(String tag) {
        return new KeyguardLock();
    }

    public boolean isKeyguardLocked() {
        return false;
    }

    public boolean isKeyguardSecure() {
        return false;
    }

    public boolean isDeviceLocked() {
        return false;
    }

    public boolean isDeviceSecure() {
        return false;
    }

    public boolean inKeyguardRestrictedInputMode() {
        return false;
    }

    public android.content.Intent createConfirmDeviceCredentialIntent(CharSequence title, CharSequence text) {
        return null;
    }
}
