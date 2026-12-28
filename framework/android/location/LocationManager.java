package android.location;

import java.util.ArrayList;
import java.util.List;

/** Without drivers nobody knows where the device is. */
public class LocationManager {
    public static final String GPS_PROVIDER = "gps", NETWORK_PROVIDER = "network", PASSIVE_PROVIDER = "passive";

    public List<String> getAllProviders() {
        return new ArrayList<String>();
    }

    public List<String> getProviders(boolean enabled) {
        return new ArrayList<String>();
    }

    public boolean isProviderEnabled(String p) {
        return false;
    }

    public Location getLastKnownLocation(String p) {
        return null;
    }

    public void requestLocationUpdates(String p, long ms, float m, LocationListener l) {}
    public void requestLocationUpdates(String p, long ms, float m, LocationListener l, android.os.Looper on) {}
    public void removeUpdates(LocationListener l) {}
}
