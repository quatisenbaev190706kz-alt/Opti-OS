package android.view;

import android.graphics.PixelFormat;

public interface WindowManager extends ViewManager {
    class BadTokenException extends RuntimeException {
        public BadTokenException() {}

        public BadTokenException(String s) {
            super(s);
        }
    }

    class InvalidDisplayException extends RuntimeException {
        public InvalidDisplayException() {}

        public InvalidDisplayException(String s) {
            super(s);
        }
    }

    Display getDefaultDisplay();
    void removeViewImmediate(View v);

    class LayoutParams extends ViewGroup.LayoutParams implements android.os.Parcelable {
        public static final int FLAG_ALLOW_LOCK_WHILE_SCREEN_ON = 1, FLAG_DIM_BEHIND = 2, FLAG_BLUR_BEHIND = 4, FLAG_NOT_FOCUSABLE = 8, FLAG_NOT_TOUCHABLE = 0x10, FLAG_NOT_TOUCH_MODAL = 0x20;
        public static final int FLAG_KEEP_SCREEN_ON = 0x80, FLAG_LAYOUT_IN_SCREEN = 0x100, FLAG_LAYOUT_NO_LIMITS = 0x200, FLAG_FULLSCREEN = 0x400, FLAG_FORCE_NOT_FULLSCREEN = 0x800;
        public static final int FLAG_SECURE = 0x2000, FLAG_SCALED = 0x4000, FLAG_IGNORE_CHEEK_PRESSES = 0x8000, FLAG_LAYOUT_INSET_DECOR = 0x10000, FLAG_ALT_FOCUSABLE_IM = 0x20000, FLAG_WATCH_OUTSIDE_TOUCH = 0x40000;
        public static final int FLAG_SHOW_WHEN_LOCKED = 0x80000, FLAG_SHOW_WALLPAPER = 0x100000, FLAG_TURN_SCREEN_ON = 0x200000, FLAG_DISMISS_KEYGUARD = 0x400000, FLAG_SPLIT_TOUCH = 0x800000;
        public static final int FLAG_HARDWARE_ACCELERATED = 0x1000000, FLAG_LAYOUT_IN_OVERSCAN = 0x2000000, FLAG_TRANSLUCENT_STATUS = 0x4000000, FLAG_TRANSLUCENT_NAVIGATION = 0x8000000;
        public static final int FLAG_LOCAL_FOCUS_MODE = 0x10000000, FLAG_LAYOUT_ATTACHED_IN_DECOR = 0x40000000, FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS = 0x80000000;
        public static final int SOFT_INPUT_STATE_UNSPECIFIED = 0, SOFT_INPUT_STATE_UNCHANGED = 1, SOFT_INPUT_STATE_HIDDEN = 2, SOFT_INPUT_STATE_ALWAYS_HIDDEN = 3, SOFT_INPUT_STATE_VISIBLE = 4, SOFT_INPUT_STATE_ALWAYS_VISIBLE = 5;
        public static final int SOFT_INPUT_MASK_STATE = 15, SOFT_INPUT_ADJUST_UNSPECIFIED = 0, SOFT_INPUT_ADJUST_RESIZE = 0x10, SOFT_INPUT_ADJUST_PAN = 0x20, SOFT_INPUT_ADJUST_NOTHING = 0x30, SOFT_INPUT_MASK_ADJUST = 0xf0, SOFT_INPUT_IS_FORWARD_NAVIGATION = 0x100;
        public static final int FIRST_APPLICATION_WINDOW = 1, TYPE_BASE_APPLICATION = 1, TYPE_APPLICATION = 2, TYPE_APPLICATION_STARTING = 3, LAST_APPLICATION_WINDOW = 99;
        public static final int FIRST_SUB_WINDOW = 1000, TYPE_APPLICATION_PANEL = 1000, TYPE_APPLICATION_MEDIA = 1001, TYPE_APPLICATION_SUB_PANEL = 1002, TYPE_APPLICATION_ATTACHED_DIALOG = 1003, LAST_SUB_WINDOW = 1999;
        public static final int FIRST_SYSTEM_WINDOW = 2000, TYPE_STATUS_BAR = 2000, TYPE_PHONE = 2002, TYPE_SYSTEM_ALERT = 2003, TYPE_TOAST = 2005, TYPE_SYSTEM_OVERLAY = 2006, TYPE_SYSTEM_DIALOG = 2008, TYPE_SYSTEM_ERROR = 2010, TYPE_INPUT_METHOD = 2011, LAST_SYSTEM_WINDOW = 2999;
        public static final float BRIGHTNESS_OVERRIDE_NONE = -1, BRIGHTNESS_OVERRIDE_OFF = 0, BRIGHTNESS_OVERRIDE_FULL = 1;
        public static final int ROTATION_ANIMATION_ROTATE = 0, ROTATION_ANIMATION_CROSSFADE = 1, ROTATION_ANIMATION_JUMPCUT = 2;
        public static final int LAYOUT_CHANGED = 1, TYPE_CHANGED = 2, FLAGS_CHANGED = 4, ALPHA_CHANGED = 0x80, DIM_AMOUNT_CHANGED = 0x20;

        public int gravity, flags, type = TYPE_APPLICATION, x, y, softInputMode, format = PixelFormat.OPAQUE, windowAnimations, screenOrientation = -1, systemUiVisibility, preferredDisplayModeId, rotationAnimation;
        public int memoryType;
        public float alpha = 1, dimAmount = 1, screenBrightness = -1, buttonBrightness = -1, horizontalMargin, verticalMargin, horizontalWeight, verticalWeight, preferredRefreshRate;
        public android.os.IBinder token;
        public String packageName;
        private CharSequence title = "";

        public LayoutParams() {
            super(MATCH_PARENT, MATCH_PARENT);
        }

        public LayoutParams(int type) {
            this();
            this.type = type;
        }

        public LayoutParams(int type, int flags) {
            this(type);
            this.flags = flags;
        }

        public LayoutParams(int type, int flags, int format) {
            this(type, flags);
            this.format = format;
        }

        public LayoutParams(int w, int h, int type, int flags, int format) {
            super(w, h);
            this.type = type;
            this.flags = flags;
            this.format = format;
        }

        public LayoutParams(int w, int h, int x, int y, int type, int flags, int format) {
            this(w, h, type, flags, format);
            this.x = x;
            this.y = y;
        }

        public final void setTitle(CharSequence s) {
            title = s == null ? "" : s;
        }

        public final CharSequence getTitle() {
            return title;
        }

        public final int copyFrom(LayoutParams o) {
            int r = (width != o.width || height != o.height || x != o.x || y != o.y || gravity != o.gravity ? LAYOUT_CHANGED : 0)
                | (type != o.type ? TYPE_CHANGED : 0) | (flags != o.flags ? FLAGS_CHANGED : 0) | (alpha != o.alpha ? ALPHA_CHANGED : 0) | (dimAmount != o.dimAmount ? DIM_AMOUNT_CHANGED : 0);
            width = o.width;
            height = o.height;
            x = o.x;
            y = o.y;
            gravity = o.gravity;
            type = o.type;
            flags = o.flags;
            alpha = o.alpha;
            dimAmount = o.dimAmount;
            format = o.format;
            softInputMode = o.softInputMode;
            windowAnimations = o.windowAnimations;
            screenBrightness = o.screenBrightness;
            screenOrientation = o.screenOrientation;
            horizontalMargin = o.horizontalMargin;
            verticalMargin = o.verticalMargin;
            systemUiVisibility = o.systemUiVisibility;
            return r;
        }

        public static boolean mayUseInputMethod(int flags) {
            return (flags & (FLAG_NOT_FOCUSABLE | FLAG_ALT_FOCUSABLE_IM)) == 0;
        }
    }
}
