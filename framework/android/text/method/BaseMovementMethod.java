package android.text.method;

import android.text.Spannable;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.widget.TextView;

public class BaseMovementMethod implements MovementMethod {
    public void initialize(TextView v, Spannable s) {}

    public boolean onKeyDown(TextView v, Spannable s, int code, KeyEvent e) {
        return false;
    }

    public boolean onKeyUp(TextView v, Spannable s, int code, KeyEvent e) {
        return false;
    }

    public boolean onTouchEvent(TextView v, Spannable s, MotionEvent e) {
        return false;
    }

    public boolean onKeyOther(TextView v, Spannable s, KeyEvent e) {
        return false;
    }

    public void onTakeFocus(TextView v, Spannable s, int direction) {}

    public boolean onTrackballEvent(TextView v, Spannable s, MotionEvent e) {
        return false;
    }

    public boolean onGenericMotionEvent(TextView v, Spannable s, MotionEvent e) {
        return false;
    }

    public boolean canSelectArbitrarily() {
        return false;
    }
}
