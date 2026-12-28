package android.view;

/** The screen, and the keyboard if there is one. */
public final class InputDevice implements android.os.Parcelable {
    public static final int SOURCE_CLASS_BUTTON = 1, SOURCE_CLASS_POINTER = 2, SOURCE_CLASS_TRACKBALL = 4, SOURCE_CLASS_JOYSTICK = 16, SOURCE_CLASS_MASK = 0xff;
    public static final int SOURCE_UNKNOWN = 0, SOURCE_KEYBOARD = 0x101, SOURCE_DPAD = 0x201, SOURCE_GAMEPAD = 0x401, SOURCE_TOUCHSCREEN = 0x1002, SOURCE_MOUSE = 0x2002;
    public static final int SOURCE_STYLUS = 0x4002, SOURCE_TRACKBALL = 0x10004, SOURCE_TOUCHPAD = 0x100008, SOURCE_JOYSTICK = 0x1000010, SOURCE_ANY = 0xffffff00;

    private final int id;

    private InputDevice(int id) {
        this.id = id;
    }

    public static int[] getDeviceIds() {
        return new int[] {0, 1};
    }

    public static InputDevice getDevice(int id) {
        return id == 0 || id == 1 ? new InputDevice(id) : null;
    }

    public int getId() {
        return id;
    }

    public String getName() {
        return id == 0 ? "touchscreen" : "keyboard";
    }

    public String getDescriptor() {
        return getName();
    }

    public int getSources() {
        return id == 0 ? SOURCE_TOUCHSCREEN : SOURCE_KEYBOARD;
    }

    public boolean isVirtual() {
        return false;
    }

    public android.os.Vibrator getVibrator() {
        return new android.os.Vibrator();
    }

    public java.util.List<MotionRange> getMotionRanges() {
        return new java.util.ArrayList<MotionRange>();
    }

    public MotionRange getMotionRange(int axis) {
        return null;
    }

    public MotionRange getMotionRange(int axis, int source) {
        return null;
    }

    public static final class MotionRange {
        public float getMin() {
            return 0;
        }

        public float getMax() {
            return 0;
        }

        public float getFlat() {
            return 0;
        }

        public int getAxis() {
            return 0;
        }
    }
}
