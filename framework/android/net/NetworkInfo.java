package android.net;

public class NetworkInfo {
    public enum State { CONNECTING, CONNECTED, SUSPENDED, DISCONNECTING, DISCONNECTED, UNKNOWN }

    public enum DetailedState {
        IDLE, SCANNING, CONNECTING, AUTHENTICATING, OBTAINING_IPADDR, CONNECTED, SUSPENDED,
        DISCONNECTING, DISCONNECTED, FAILED, BLOCKED, VERIFYING_POOR_LINK, CAPTIVE_PORTAL_CHECK
    }

    private final int type;
    private final State state;
    private final DetailedState detail;

    NetworkInfo(int type, State state, DetailedState detail) {
        this.type = type;
        this.state = state;
        this.detail = detail;
    }

    public int getType() {
        return type;
    }

    public String getTypeName() {
        return type == ConnectivityManager.TYPE_WIFI ? "WIFI" : type == ConnectivityManager.TYPE_MOBILE ? "MOBILE" : "Ethernet";
    }

    public int getSubtype() {
        return 0;
    }

    public String getSubtypeName() {
        return "";
    }

    public boolean isConnected() {
        return state == State.CONNECTED;
    }

    public boolean isConnectedOrConnecting() {
        return state == State.CONNECTED || state == State.CONNECTING;
    }

    public boolean isAvailable() {
        return detail != DetailedState.BLOCKED;
    }

    public boolean isRoaming() {
        return false;
    }

    public State getState() {
        return state;
    }

    public DetailedState getDetailedState() {
        return detail;
    }

    public String getExtraInfo() {
        return null;
    }

    public String toString() {
        return "[type: " + getTypeName() + ", state: " + state + "/" + detail + "]";
    }
}
