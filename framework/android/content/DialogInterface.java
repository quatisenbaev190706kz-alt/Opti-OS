package android.content;

public interface DialogInterface {
    int BUTTON_POSITIVE = -1;
    int BUTTON_NEGATIVE = -2;
    int BUTTON_NEUTRAL = -3;

    @Deprecated int BUTTON1 = BUTTON_POSITIVE;
    @Deprecated int BUTTON2 = BUTTON_NEGATIVE;
    @Deprecated int BUTTON3 = BUTTON_NEUTRAL;

    void cancel();
    void dismiss();

    interface OnClickListener {
        void onClick(DialogInterface d, int which);
    }

    interface OnCancelListener {
        void onCancel(DialogInterface d);
    }

    interface OnDismissListener {
        void onDismiss(DialogInterface d);
    }

    interface OnShowListener {
        void onShow(DialogInterface d);
    }

    interface OnMultiChoiceClickListener {
        void onClick(DialogInterface d, int which, boolean checked);
    }

    interface OnKeyListener {
        boolean onKey(DialogInterface d, int code, android.view.KeyEvent e);
    }
}
