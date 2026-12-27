package android.view;

public interface WindowManager extends ViewManager {
    Display getDefaultDisplay();

    class LayoutParams extends ViewGroup.LayoutParams {
        public static final int FLAG_FULLSCREEN = 0x400, FLAG_KEEP_SCREEN_ON = 0x80, FLAG_NOT_FOCUSABLE = 8;
        public static final int FLAG_TRANSLUCENT_STATUS = 0x4000000, FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS = 0x80000000;
        public static final int SOFT_INPUT_ADJUST_RESIZE = 0x10, SOFT_INPUT_ADJUST_PAN = 0x20, SOFT_INPUT_STATE_HIDDEN = 2;

        public int gravity, flags, x, y;

        public LayoutParams() {
            super(MATCH_PARENT, MATCH_PARENT);
        }
    }
}
