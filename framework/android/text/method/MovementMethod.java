package android.text.method;

import android.text.Spannable;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.widget.TextView;

public interface MovementMethod {
    void initialize(TextView v, Spannable s);
    boolean onKeyDown(TextView v, Spannable s, int code, KeyEvent e);
    boolean onKeyUp(TextView v, Spannable s, int code, KeyEvent e);
    boolean onKeyOther(TextView v, Spannable s, KeyEvent e);
    void onTakeFocus(TextView v, Spannable s, int direction);
    boolean onTrackballEvent(TextView v, Spannable s, MotionEvent e);
    boolean onTouchEvent(TextView v, Spannable s, MotionEvent e);
    boolean onGenericMotionEvent(TextView v, Spannable s, MotionEvent e);
    boolean canSelectArbitrarily();
}
