package android.net.wifi;

public class WifiInfo implements android.os.Parcelable {
    public String getSSID() {
        return "<unknown ssid>";
    }

    public String getBSSID() {
        return null;
    }

    public String getMacAddress() {
        return "02:00:00:00:00:00";
    }

    public int getIpAddress() {
        return 0;
    }

    public int getRssi() {
        return -127;
    }

    public int getLinkSpeed() {
        return -1;
    }

    public int getNetworkId() {
        return -1;
    }
}
