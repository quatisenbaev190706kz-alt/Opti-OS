package android.net.wifi;

/** There is no driver for Wi-Fi yet. */
public class WifiManager {
    public static final int WIFI_STATE_DISABLED = 1, WIFI_STATE_ENABLED = 3, WIFI_MODE_FULL = 1, WIFI_MODE_FULL_HIGH_PERF = 3;

    public class WifiLock {
        private boolean held;

        public void acquire() {
            held = true;
        }

        public void release() {
            held = false;
        }

        public boolean isHeld() {
            return held;
        }

        public void setReferenceCounted(boolean on) {}
    }

    public class MulticastLock extends WifiLock {}

    public boolean isWifiEnabled() {
        return false;
    }

    public boolean setWifiEnabled(boolean on) {
        return false;
    }

    public int getWifiState() {
        return WIFI_STATE_DISABLED;
    }

    public WifiInfo getConnectionInfo() {
        return new WifiInfo();
    }

    public java.util.List<ScanResult> getScanResults() {
        return new java.util.ArrayList<ScanResult>();
    }

    public boolean startScan() {
        return false;
    }

    public WifiLock createWifiLock(String tag) {
        return new WifiLock();
    }

    public WifiLock createWifiLock(int mode, String tag) {
        return new WifiLock();
    }

    public MulticastLock createMulticastLock(String tag) {
        return new MulticastLock();
    }

    public static int calculateSignalLevel(int rssi, int levels) {
        return 0;
    }
}
