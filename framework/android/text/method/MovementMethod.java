package android.text.method;

import android.text.Spannable;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.widget.TextView;

public interface MovementMethod {
    void initialize(TextView v, Spannable s);
    boolean onKeyDown(TextView v, Spannable s, int code, KeyEvent e);
    boolean onKeyUp(TextView v, Spannable s, int code, KeyEvent e);
    boolean onTouchEvent(TextView v, Spannable s, MotionEvent e);
    boolean canSelectArbitrarily();
}
