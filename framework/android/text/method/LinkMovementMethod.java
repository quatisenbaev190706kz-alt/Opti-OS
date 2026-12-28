package android.text.method;

import android.text.Layout;
import android.text.Spannable;
import android.text.style.ClickableSpan;
import android.view.MotionEvent;
import android.widget.TextView;

public class LinkMovementMethod extends ScrollingMovementMethod {
    private static final LinkMovementMethod INSTANCE = new LinkMovementMethod();

    public static MovementMethod getInstance() {
        return INSTANCE;
    }

    public boolean onTouchEvent(TextView v, Spannable s, MotionEvent e) {
        Layout l = v.getLayout();
        if (l == null || e.getAction() != MotionEvent.ACTION_UP && e.getAction() != MotionEvent.ACTION_DOWN) return false;
        float x = e.getX() - v.getTotalPaddingLeft() + v.getScrollX();
        int y = (int) e.getY() - v.getTotalPaddingTop() + v.getScrollY(), line = l.getLineForVertical(y);
        if (y < 0 || y > l.getHeight() || x < l.getLineLeft(line) || x > l.getLineRight(line)) return false;
        int at = l.getOffsetForHorizontal(line, x);
        ClickableSpan[] links = s.getSpans(at, at, ClickableSpan.class);
        if (links.length == 0) return false;
        if (e.getAction() == MotionEvent.ACTION_UP) links[0].onClick(v);
        return true;
    }
}
