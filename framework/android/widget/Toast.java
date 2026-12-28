package android.widget;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import opti.Host;
import opti.Layer;
import opti.Theme;

/** Text goes to the system, which shows it above everything; a view of the application's own stays in its window. */
public class Toast {
    public static final int LENGTH_SHORT = 0, LENGTH_LONG = 1;

    private static final Handler handler = new Handler(Looper.getMainLooper());
    private final Context context;
    private CharSequence text;
    private View view;
    private int length, gravity = Gravity.CENTER_HORIZONTAL | Gravity.BOTTOM, x, y = Theme.px(64);
    private float marginX, marginY;
    private Layer layer;
    private final Runnable end = new Runnable() {
        public void run() {
            if (layer != null) Host.close(layer);
            layer = null;
        }
    };

    public Toast(Context c) {
        context = c;
    }

    public static Toast makeText(Context c, CharSequence s, int length) {
        Toast t = new Toast(c);
        t.text = s;
        t.length = length;
        return t;
    }

    public static Toast makeText(Context c, int id, int length) {
        return makeText(c, c.getText(id), length);
    }

    public void setText(CharSequence s) {
        if (view != null) throw new RuntimeException("This Toast was not created with Toast.makeText()");
        text = s;
    }

    public void setText(int id) {
        setText(context.getText(id));
    }

    public void setView(View v) {
        view = v;
    }

    /** For those who change what makeText() made. */
    public View getView() {
        if (view != null || text == null) return view;
        TextView t = new TextView(context);
        t.setId(android.R.id.message);
        t.setText(text);
        t.setTextColor(0xffffffff);
        android.graphics.drawable.GradientDrawable d = new android.graphics.drawable.GradientDrawable();
        d.setColor(0xe6303338);
        d.setCornerRadius(Theme.dp(20));
        LinearLayout box = new LinearLayout(context);
        box.setBackground(d);
        box.setPadding(Theme.px(20), Theme.px(12), Theme.px(20), Theme.px(12));
        box.addView(t);
        return view = box;
    }

    public void setDuration(int length) {
        this.length = length;
    }

    public int getDuration() {
        return length;
    }

    public void setMargin(float x, float y) {
        marginX = x;
        marginY = y;
    }

    public float getHorizontalMargin() {
        return marginX;
    }

    public float getVerticalMargin() {
        return marginY;
    }

    public void setGravity(int g, int x, int y) {
        gravity = g;
        this.x = x;
        this.y = y;
    }

    public int getGravity() {
        return gravity;
    }

    public int getXOffset() {
        return x;
    }

    public int getYOffset() {
        return y;
    }

    public void cancel() {
        handler.post(end);
    }

    public void show() {
        if (view == null) {
            if (text == null) throw new RuntimeException("setView must have been called");
            opti.Native.toast(text.toString());
            return;
        }
        handler.post(new Runnable() {
            public void run() {
                handler.removeCallbacks(end);
                end.run();
                // Without an activity there is nowhere to show it.
                if (Host.shown() == null || view.getParent() != null) return;
                WindowManager.LayoutParams p = new WindowManager.LayoutParams();
                p.width = p.height = WindowManager.LayoutParams.WRAP_CONTENT;
                p.flags = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE;
                p.gravity = gravity;
                p.x = x;
                p.y = y;
                p.horizontalMargin = marginX;
                p.verticalMargin = marginY;
                layer = new Layer(view, p);
                Host.open(layer);
                handler.postDelayed(end, length == LENGTH_SHORT ? 2000 : length == LENGTH_LONG ? 3500 : length);
            }
        });
    }
}
