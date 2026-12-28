package android.os;

public class BatteryManager {
    public static final int BATTERY_STATUS_UNKNOWN = 1, BATTERY_STATUS_CHARGING = 2, BATTERY_STATUS_DISCHARGING = 3, BATTERY_STATUS_NOT_CHARGING = 4, BATTERY_STATUS_FULL = 5;
    public static final int BATTERY_HEALTH_UNKNOWN = 1, BATTERY_HEALTH_GOOD = 2, BATTERY_PLUGGED_AC = 1, BATTERY_PLUGGED_USB = 2, BATTERY_PLUGGED_WIRELESS = 4, BATTERY_PROPERTY_CAPACITY = 4;
    public static final String EXTRA_STATUS = "status", EXTRA_HEALTH = "health", EXTRA_PRESENT = "present", EXTRA_LEVEL = "level", EXTRA_SCALE = "scale", EXTRA_PLUGGED = "plugged", EXTRA_VOLTAGE = "voltage", EXTRA_TEMPERATURE = "temperature", EXTRA_TECHNOLOGY = "technology";

    public boolean isCharging() {
        return true;
    }

    public int getIntProperty(int id) {
        return id == BATTERY_PROPERTY_CAPACITY ? 100 : Integer.MIN_VALUE;
    }

    public long getLongProperty(int id) {
        return Long.MIN_VALUE;
    }
}
