package android.net.wifi;

public class ScanResult implements android.os.Parcelable {
    public String SSID, BSSID, capabilities;
    public int level, frequency;
}
