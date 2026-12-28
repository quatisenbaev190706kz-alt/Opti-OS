package android.hardware;

import java.util.ArrayList;
import java.util.List;

/** Without drivers there are no sensors yet. */
public class SensorManager {
    public static final int SENSOR_DELAY_FASTEST = 0, SENSOR_DELAY_GAME = 1, SENSOR_DELAY_UI = 2, SENSOR_DELAY_NORMAL = 3, SENSOR_STATUS_ACCURACY_HIGH = 3, SENSOR_STATUS_UNRELIABLE = 0;
    public static final float GRAVITY_EARTH = 9.80665f, STANDARD_GRAVITY = 9.80665f;

    public List<Sensor> getSensorList(int type) {
        return new ArrayList<Sensor>();
    }

    public Sensor getDefaultSensor(int type) {
        return null;
    }

    public boolean registerListener(SensorEventListener l, Sensor s, int delay) {
        return false;
    }

    public boolean registerListener(SensorEventListener l, Sensor s, int delay, int latency) {
        return false;
    }

    public boolean registerListener(SensorEventListener l, Sensor s, int delay, android.os.Handler h) {
        return false;
    }

    public void unregisterListener(SensorEventListener l) {}
    public void unregisterListener(SensorEventListener l, Sensor s) {}
}
