package android.location;

public class Location implements android.os.Parcelable {
    private String provider;
    private double latitude, longitude, altitude;
    private float accuracy, speed, bearing;
    private long time;

    public Location(String provider) {
        this.provider = provider;
    }

    public Location(Location o) {
        this(o.provider);
        latitude = o.latitude;
        longitude = o.longitude;
        altitude = o.altitude;
        accuracy = o.accuracy;
        time = o.time;
    }

    public String getProvider() {
        return provider;
    }

    public double getLatitude() {
        return latitude;
    }

    public void setLatitude(double v) {
        latitude = v;
    }

    public double getLongitude() {
        return longitude;
    }

    public void setLongitude(double v) {
        longitude = v;
    }

    public double getAltitude() {
        return altitude;
    }

    public void setAltitude(double v) {
        altitude = v;
    }

    public float getAccuracy() {
        return accuracy;
    }

    public void setAccuracy(float v) {
        accuracy = v;
    }

    public float getSpeed() {
        return speed;
    }

    public void setSpeed(float v) {
        speed = v;
    }

    public float getBearing() {
        return bearing;
    }

    public void setBearing(float v) {
        bearing = v;
    }

    public long getTime() {
        return time;
    }

    public void setTime(long ms) {
        time = ms;
    }

    public float distanceTo(Location o) {
        float[] r = new float[1];
        distanceBetween(latitude, longitude, o.latitude, o.longitude, r);
        return r[0];
    }

    /** On a sphere. */
    public static void distanceBetween(double a, double b, double c, double d, float[] out) {
        double x = Math.toRadians(a), y = Math.toRadians(c), l = Math.toRadians(d - b);
        double h = Math.pow(Math.sin((y - x) / 2), 2) + Math.cos(x) * Math.cos(y) * Math.pow(Math.sin(l / 2), 2);
        out[0] = (float) (2 * 6371008.8 * Math.asin(Math.sqrt(h)));
        if (out.length > 1) out[1] = (float) Math.toDegrees(Math.atan2(Math.sin(l) * Math.cos(y), Math.cos(x) * Math.sin(y) - Math.sin(x) * Math.cos(y) * Math.cos(l)));
    }
}
