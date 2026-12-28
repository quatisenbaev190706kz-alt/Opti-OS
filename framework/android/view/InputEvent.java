package android.view;

public abstract class InputEvent implements android.os.Parcelable {
    public abstract int getDeviceId();
    public abstract int getSource();
    public abstract long getEventTime();

    public final InputDevice getDevice() {
        return InputDevice.getDevice(getDeviceId());
    }

    public boolean isFromSource(int s) {
        return (getSource() & s) == s;
    }
}
