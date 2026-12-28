package android.location;

import android.os.Bundle;

public interface LocationListener {
    void onLocationChanged(Location l);
    default void onStatusChanged(String provider, int status, Bundle b) {}
    default void onProviderEnabled(String provider) {}
    default void onProviderDisabled(String provider) {}
}
