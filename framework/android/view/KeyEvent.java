package android.view;

public class KeyEvent extends InputEvent {
    public static final int ACTION_DOWN = 0, ACTION_MULTIPLE = 2, ACTION_UP = 1, FLAG_CANCELED = 32, FLAG_CANCELED_LONG_PRESS = 256, FLAG_EDITOR_ACTION = 16, FLAG_FALLBACK = 1024;
    public static final int FLAG_FROM_SYSTEM = 8, FLAG_KEEP_TOUCH_MODE = 4, FLAG_LONG_PRESS = 128, FLAG_SOFT_KEYBOARD = 2, FLAG_TRACKING = 512, FLAG_VIRTUAL_HARD_KEY = 64, FLAG_WOKE_HERE = 1;
    public static final int KEYCODE_0 = 7, KEYCODE_1 = 8, KEYCODE_11 = 227, KEYCODE_12 = 228, KEYCODE_2 = 9, KEYCODE_3 = 10, KEYCODE_3D_MODE = 206;
    public static final int KEYCODE_4 = 11, KEYCODE_5 = 12, KEYCODE_6 = 13, KEYCODE_7 = 14, KEYCODE_8 = 15, KEYCODE_9 = 16, KEYCODE_A = 29;
    public static final int KEYCODE_ALT_LEFT = 57, KEYCODE_ALT_RIGHT = 58, KEYCODE_APOSTROPHE = 75, KEYCODE_APP_SWITCH = 187, KEYCODE_ASSIST = 219, KEYCODE_AT = 77, KEYCODE_AVR_INPUT = 182;
    public static final int KEYCODE_AVR_POWER = 181, KEYCODE_B = 30, KEYCODE_BACK = 4, KEYCODE_BACKSLASH = 73, KEYCODE_BOOKMARK = 174, KEYCODE_BREAK = 121, KEYCODE_BRIGHTNESS_DOWN = 220;
    public static final int KEYCODE_BRIGHTNESS_UP = 221, KEYCODE_BUTTON_1 = 188, KEYCODE_BUTTON_10 = 197, KEYCODE_BUTTON_11 = 198, KEYCODE_BUTTON_12 = 199, KEYCODE_BUTTON_13 = 200, KEYCODE_BUTTON_14 = 201;
    public static final int KEYCODE_BUTTON_15 = 202, KEYCODE_BUTTON_16 = 203, KEYCODE_BUTTON_2 = 189, KEYCODE_BUTTON_3 = 190, KEYCODE_BUTTON_4 = 191, KEYCODE_BUTTON_5 = 192, KEYCODE_BUTTON_6 = 193;
    public static final int KEYCODE_BUTTON_7 = 194, KEYCODE_BUTTON_8 = 195, KEYCODE_BUTTON_9 = 196, KEYCODE_BUTTON_A = 96, KEYCODE_BUTTON_B = 97, KEYCODE_BUTTON_C = 98, KEYCODE_BUTTON_L1 = 102;
    public static final int KEYCODE_BUTTON_L2 = 104, KEYCODE_BUTTON_MODE = 110, KEYCODE_BUTTON_R1 = 103, KEYCODE_BUTTON_R2 = 105, KEYCODE_BUTTON_SELECT = 109, KEYCODE_BUTTON_START = 108, KEYCODE_BUTTON_THUMBL = 106;
    public static final int KEYCODE_BUTTON_THUMBR = 107, KEYCODE_BUTTON_X = 99, KEYCODE_BUTTON_Y = 100, KEYCODE_BUTTON_Z = 101, KEYCODE_C = 31, KEYCODE_CALCULATOR = 210, KEYCODE_CALENDAR = 208;
    public static final int KEYCODE_CALL = 5, KEYCODE_CAMERA = 27, KEYCODE_CAPS_LOCK = 115, KEYCODE_CAPTIONS = 175, KEYCODE_CHANNEL_DOWN = 167, KEYCODE_CHANNEL_UP = 166, KEYCODE_CLEAR = 28;
    public static final int KEYCODE_COMMA = 55, KEYCODE_CONTACTS = 207, KEYCODE_CTRL_LEFT = 113, KEYCODE_CTRL_RIGHT = 114, KEYCODE_D = 32, KEYCODE_DEL = 67, KEYCODE_DPAD_CENTER = 23;
    public static final int KEYCODE_DPAD_DOWN = 20, KEYCODE_DPAD_LEFT = 21, KEYCODE_DPAD_RIGHT = 22, KEYCODE_DPAD_UP = 19, KEYCODE_DVR = 173, KEYCODE_E = 33, KEYCODE_EISU = 212;
    public static final int KEYCODE_ENDCALL = 6, KEYCODE_ENTER = 66, KEYCODE_ENVELOPE = 65, KEYCODE_EQUALS = 70, KEYCODE_ESCAPE = 111, KEYCODE_EXPLORER = 64, KEYCODE_F = 34;
    public static final int KEYCODE_F1 = 131, KEYCODE_F10 = 140, KEYCODE_F11 = 141, KEYCODE_F12 = 142, KEYCODE_F2 = 132, KEYCODE_F3 = 133, KEYCODE_F4 = 134;
    public static final int KEYCODE_F5 = 135, KEYCODE_F6 = 136, KEYCODE_F7 = 137, KEYCODE_F8 = 138, KEYCODE_F9 = 139, KEYCODE_FOCUS = 80, KEYCODE_FORWARD = 125;
    public static final int KEYCODE_FORWARD_DEL = 112, KEYCODE_FUNCTION = 119, KEYCODE_G = 35, KEYCODE_GRAVE = 68, KEYCODE_GUIDE = 172, KEYCODE_H = 36, KEYCODE_HEADSETHOOK = 79;
    public static final int KEYCODE_HELP = 259, KEYCODE_HENKAN = 214, KEYCODE_HOME = 3, KEYCODE_I = 37, KEYCODE_INFO = 165, KEYCODE_INSERT = 124, KEYCODE_J = 38;
    public static final int KEYCODE_K = 39, KEYCODE_KANA = 218, KEYCODE_KATAKANA_HIRAGANA = 215, KEYCODE_L = 40, KEYCODE_LANGUAGE_SWITCH = 204, KEYCODE_LAST_CHANNEL = 229, KEYCODE_LEFT_BRACKET = 71;
    public static final int KEYCODE_M = 41, KEYCODE_MANNER_MODE = 205, KEYCODE_MEDIA_AUDIO_TRACK = 222, KEYCODE_MEDIA_CLOSE = 128, KEYCODE_MEDIA_EJECT = 129, KEYCODE_MEDIA_FAST_FORWARD = 90, KEYCODE_MEDIA_NEXT = 87;
    public static final int KEYCODE_MEDIA_PAUSE = 127, KEYCODE_MEDIA_PLAY = 126, KEYCODE_MEDIA_PLAY_PAUSE = 85, KEYCODE_MEDIA_PREVIOUS = 88, KEYCODE_MEDIA_RECORD = 130, KEYCODE_MEDIA_REWIND = 89, KEYCODE_MEDIA_SKIP_BACKWARD = 273;
    public static final int KEYCODE_MEDIA_SKIP_FORWARD = 272, KEYCODE_MEDIA_STEP_BACKWARD = 275, KEYCODE_MEDIA_STEP_FORWARD = 274, KEYCODE_MEDIA_STOP = 86, KEYCODE_MEDIA_TOP_MENU = 226, KEYCODE_MENU = 82, KEYCODE_META_LEFT = 117;
    public static final int KEYCODE_META_RIGHT = 118, KEYCODE_MINUS = 69, KEYCODE_MOVE_END = 123, KEYCODE_MOVE_HOME = 122, KEYCODE_MUHENKAN = 213, KEYCODE_MUSIC = 209, KEYCODE_MUTE = 91;
    public static final int KEYCODE_N = 42, KEYCODE_NAVIGATE_IN = 262, KEYCODE_NAVIGATE_NEXT = 261, KEYCODE_NAVIGATE_OUT = 263, KEYCODE_NAVIGATE_PREVIOUS = 260, KEYCODE_NOTIFICATION = 83, KEYCODE_NUM = 78;
    public static final int KEYCODE_NUMPAD_0 = 144, KEYCODE_NUMPAD_1 = 145, KEYCODE_NUMPAD_2 = 146, KEYCODE_NUMPAD_3 = 147, KEYCODE_NUMPAD_4 = 148, KEYCODE_NUMPAD_5 = 149, KEYCODE_NUMPAD_6 = 150;
    public static final int KEYCODE_NUMPAD_7 = 151, KEYCODE_NUMPAD_8 = 152, KEYCODE_NUMPAD_9 = 153, KEYCODE_NUMPAD_ADD = 157, KEYCODE_NUMPAD_COMMA = 159, KEYCODE_NUMPAD_DIVIDE = 154, KEYCODE_NUMPAD_DOT = 158;
    public static final int KEYCODE_NUMPAD_ENTER = 160, KEYCODE_NUMPAD_EQUALS = 161, KEYCODE_NUMPAD_LEFT_PAREN = 162, KEYCODE_NUMPAD_MULTIPLY = 155, KEYCODE_NUMPAD_RIGHT_PAREN = 163, KEYCODE_NUMPAD_SUBTRACT = 156, KEYCODE_NUM_LOCK = 143;
    public static final int KEYCODE_O = 43, KEYCODE_P = 44, KEYCODE_PAGE_DOWN = 93, KEYCODE_PAGE_UP = 92, KEYCODE_PAIRING = 225, KEYCODE_PERIOD = 56, KEYCODE_PICTSYMBOLS = 94;
    public static final int KEYCODE_PLUS = 81, KEYCODE_POUND = 18, KEYCODE_POWER = 26, KEYCODE_PROG_BLUE = 186, KEYCODE_PROG_GREEN = 184, KEYCODE_PROG_RED = 183, KEYCODE_PROG_YELLOW = 185;
    public static final int KEYCODE_Q = 45, KEYCODE_R = 46, KEYCODE_RIGHT_BRACKET = 72, KEYCODE_RO = 217, KEYCODE_S = 47, KEYCODE_SCROLL_LOCK = 116, KEYCODE_SEARCH = 84;
    public static final int KEYCODE_SEMICOLON = 74, KEYCODE_SETTINGS = 176, KEYCODE_SHIFT_LEFT = 59, KEYCODE_SHIFT_RIGHT = 60, KEYCODE_SLASH = 76, KEYCODE_SLEEP = 223, KEYCODE_SOFT_LEFT = 1;
    public static final int KEYCODE_SOFT_RIGHT = 2, KEYCODE_SPACE = 62, KEYCODE_STAR = 17, KEYCODE_STB_INPUT = 180, KEYCODE_STB_POWER = 179, KEYCODE_SWITCH_CHARSET = 95, KEYCODE_SYM = 63;
    public static final int KEYCODE_SYSRQ = 120, KEYCODE_T = 48, KEYCODE_TAB = 61, KEYCODE_TV = 170, KEYCODE_TV_ANTENNA_CABLE = 242, KEYCODE_TV_AUDIO_DESCRIPTION = 252, KEYCODE_TV_AUDIO_DESCRIPTION_MIX_DOWN = 254;
    public static final int KEYCODE_TV_AUDIO_DESCRIPTION_MIX_UP = 253, KEYCODE_TV_CONTENTS_MENU = 256, KEYCODE_TV_DATA_SERVICE = 230, KEYCODE_TV_INPUT = 178, KEYCODE_TV_INPUT_COMPONENT_1 = 249, KEYCODE_TV_INPUT_COMPONENT_2 = 250, KEYCODE_TV_INPUT_COMPOSITE_1 = 247;
    public static final int KEYCODE_TV_INPUT_COMPOSITE_2 = 248, KEYCODE_TV_INPUT_HDMI_1 = 243, KEYCODE_TV_INPUT_HDMI_2 = 244, KEYCODE_TV_INPUT_HDMI_3 = 245, KEYCODE_TV_INPUT_HDMI_4 = 246, KEYCODE_TV_INPUT_VGA_1 = 251, KEYCODE_TV_MEDIA_CONTEXT_MENU = 257;
    public static final int KEYCODE_TV_NETWORK = 241, KEYCODE_TV_NUMBER_ENTRY = 234, KEYCODE_TV_POWER = 177, KEYCODE_TV_RADIO_SERVICE = 232, KEYCODE_TV_SATELLITE = 237, KEYCODE_TV_SATELLITE_BS = 238, KEYCODE_TV_SATELLITE_CS = 239;
    public static final int KEYCODE_TV_SATELLITE_SERVICE = 240, KEYCODE_TV_TELETEXT = 233, KEYCODE_TV_TERRESTRIAL_ANALOG = 235, KEYCODE_TV_TERRESTRIAL_DIGITAL = 236, KEYCODE_TV_TIMER_PROGRAMMING = 258, KEYCODE_TV_ZOOM_MODE = 255, KEYCODE_U = 49;
    public static final int KEYCODE_UNKNOWN = 0, KEYCODE_V = 50, KEYCODE_VOICE_ASSIST = 231, KEYCODE_VOLUME_DOWN = 25, KEYCODE_VOLUME_MUTE = 164, KEYCODE_VOLUME_UP = 24, KEYCODE_W = 51;
    public static final int KEYCODE_WAKEUP = 224, KEYCODE_WINDOW = 171, KEYCODE_X = 52, KEYCODE_Y = 53, KEYCODE_YEN = 216, KEYCODE_Z = 54, KEYCODE_ZENKAKU_HANKAKU = 211;
    public static final int KEYCODE_ZOOM_IN = 168, KEYCODE_ZOOM_OUT = 169, META_ALT_LEFT_ON = 16, META_ALT_MASK = 50, META_ALT_ON = 2, META_ALT_RIGHT_ON = 32, META_CAPS_LOCK_ON = 1048576;
    public static final int META_CTRL_LEFT_ON = 8192, META_CTRL_MASK = 28672, META_CTRL_ON = 4096, META_CTRL_RIGHT_ON = 16384, META_FUNCTION_ON = 8, META_META_LEFT_ON = 131072, META_META_MASK = 458752;
    public static final int META_META_ON = 65536, META_META_RIGHT_ON = 262144, META_NUM_LOCK_ON = 2097152, META_SCROLL_LOCK_ON = 4194304, META_SHIFT_LEFT_ON = 64, META_SHIFT_MASK = 193, META_SHIFT_ON = 1;
    public static final int META_SHIFT_RIGHT_ON = 128, META_SYM_ON = 4;

    public interface Callback {
        boolean onKeyDown(int code, KeyEvent e);
        boolean onKeyLongPress(int code, KeyEvent e);
        boolean onKeyUp(int code, KeyEvent e);
        boolean onKeyMultiple(int code, int n, KeyEvent e);
    }

    /** For long presses, which keys do not have here. */
    public static class DispatcherState {
        public void reset() {}
        public void reset(Object target) {}
        public void startTracking(KeyEvent e, Object target) {}

        public boolean isTracking(KeyEvent e) {
            return true;
        }

        public void performedLongPress(KeyEvent e) {}
        public void handleUpEvent(KeyEvent e) {}
    }

    private final int action, code, meta;
    private final long down, time;
    private boolean canceled;

    public KeyEvent(int action, int code) {
        this(android.os.SystemClock.uptimeMillis(), android.os.SystemClock.uptimeMillis(), action, code, 0);
    }

    public KeyEvent(long down, long time, int action, int code, int repeat) {
        this(down, time, action, code, repeat, 0);
    }

    public KeyEvent(long down, long time, int action, int code, int repeat, int meta) {
        this.down = down;
        this.time = time;
        this.action = action;
        this.code = code;
        this.meta = meta;
    }

    public KeyEvent(long down, long time, int action, int code, int repeat, int meta, int device, int scan) {
        this(down, time, action, code, repeat, meta);
    }

    public KeyEvent(KeyEvent e) {
        this(e.down, e.time, e.action, e.code, 0, e.meta);
    }

    public static KeyEvent changeAction(KeyEvent e, int action) {
        return new KeyEvent(e.down, e.time, action, e.code, 0, e.meta);
    }

    public int getDeviceId() {
        return 1;
    }

    public int getSource() {
        return InputDevice.SOURCE_KEYBOARD;
    }

    public long getEventTime() {
        return time;
    }

    public long getDownTime() {
        return down;
    }

    public final int getAction() {
        return action;
    }

    public final int getKeyCode() {
        return code;
    }

    public int getScanCode() {
        return 0;
    }

    public final int getRepeatCount() {
        return 0;
    }

    public final int getMetaState() {
        return meta;
    }

    public final int getFlags() {
        return 0;
    }

    public final boolean isShiftPressed() {
        return (meta & META_SHIFT_ON) != 0;
    }

    public final boolean isAltPressed() {
        return (meta & META_ALT_ON) != 0;
    }

    public final boolean isCtrlPressed() {
        return (meta & META_CTRL_ON) != 0;
    }

    public final boolean isMetaPressed() {
        return (meta & META_META_ON) != 0;
    }

    public final boolean hasNoModifiers() {
        return meta == 0;
    }

    public final boolean hasModifiers(int m) {
        return (meta & m) == m;
    }

    public static boolean metaStateHasNoModifiers(int m) {
        return m == 0;
    }

    public final boolean isCanceled() {
        return canceled;
    }

    public final void cancel() {
        canceled = true;
    }

    public final void startTracking() {}

    public final boolean isTracking() {
        return true;
    }

    public final boolean isLongPress() {
        return false;
    }

    public final boolean isSystem() {
        return code == KEYCODE_BACK || code == KEYCODE_MENU || code == KEYCODE_HOME;
    }

    public boolean isPrintingKey() {
        return getUnicodeChar() != 0;
    }

    public int getUnicodeChar() {
        return getUnicodeChar(meta);
    }

    public int getUnicodeChar(int meta) {
        boolean up = (meta & (META_SHIFT_ON | META_CAPS_LOCK_ON)) != 0;
        if (code >= KEYCODE_A && code <= KEYCODE_Z) return (up ? 'A' : 'a') + code - KEYCODE_A;
        if (code >= KEYCODE_0 && code <= KEYCODE_9) return '0' + code - KEYCODE_0;
        return code == KEYCODE_SPACE ? ' ' : code == KEYCODE_ENTER ? '\n' : 0;
    }

    public char getNumber() {
        return code >= KEYCODE_0 && code <= KEYCODE_9 ? (char) ('0' + code - KEYCODE_0) : 0;
    }

    public char getDisplayLabel() {
        return (char) getUnicodeChar(META_SHIFT_ON);
    }

    public final boolean dispatch(Callback c) {
        return dispatch(c, null, null);
    }

    public final boolean dispatch(Callback c, DispatcherState s, Object target) {
        return action == ACTION_DOWN ? c.onKeyDown(code, this) : action == ACTION_UP ? c.onKeyUp(code, this) : c.onKeyMultiple(code, 0, this);
    }

    public static boolean isGamepadButton(int code) {
        return code >= KEYCODE_BUTTON_A && code <= KEYCODE_BUTTON_MODE;
    }

    public static boolean isModifierKey(int code) {
        return code >= KEYCODE_ALT_LEFT && code <= KEYCODE_SHIFT_RIGHT;
    }

    public static int getMaxKeyCode() {
        return KEYCODE_HELP;
    }

    public static String keyCodeToString(int code) {
        return code >= KEYCODE_A && code <= KEYCODE_Z ? "KEYCODE_" + (char) ('A' + code - KEYCODE_A) : String.valueOf(code);
    }

    public String toString() {
        return "KeyEvent { action=" + (action == 0 ? "ACTION_DOWN" : "ACTION_UP") + ", keyCode=" + keyCodeToString(code) + " }";
    }
}
