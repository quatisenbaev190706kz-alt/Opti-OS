package android.telephony;

public class TelephonyManager {
    public static final int PHONE_TYPE_NONE = 0, PHONE_TYPE_GSM = 1, SIM_STATE_ABSENT = 1, SIM_STATE_READY = 5, NETWORK_TYPE_UNKNOWN = 0, CALL_STATE_IDLE = 0, CALL_STATE_RINGING = 1, CALL_STATE_OFFHOOK = 2, DATA_DISCONNECTED = 0;

    public int getPhoneType() {
        return PHONE_TYPE_NONE;
    }

    public int getSimState() {
        return SIM_STATE_ABSENT;
    }

    public int getNetworkType() {
        return NETWORK_TYPE_UNKNOWN;
    }

    public int getCallState() {
        return CALL_STATE_IDLE;
    }

    public int getDataState() {
        return DATA_DISCONNECTED;
    }

    public String getNetworkOperator() {
        return "";
    }

    public String getNetworkOperatorName() {
        return "";
    }

    public String getNetworkCountryIso() {
        return "";
    }

    public String getSimCountryIso() {
        return "";
    }

    public String getSimOperator() {
        return "";
    }

    public String getSimOperatorName() {
        return "";
    }

    public boolean isNetworkRoaming() {
        return false;
    }

    public boolean isVoiceCapable() {
        return false;
    }

    public boolean isSmsCapable() {
        return false;
    }

    public String getDeviceId() {
        throw new SecurityException("getDeviceId: requires READ_PHONE_STATE");
    }

    public String getLine1Number() {
        throw new SecurityException("getLine1Number: requires READ_PHONE_STATE");
    }

    public String getSubscriberId() {
        throw new SecurityException("getSubscriberId: requires READ_PHONE_STATE");
    }

    public void listen(PhoneStateListener l, int what) {}
}
