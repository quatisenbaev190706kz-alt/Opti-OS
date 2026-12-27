package android.app;

import android.content.Context;
import android.content.DialogInterface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.FrameLayout;
import opti.Host;
import opti.Theme;

public class Dialog implements DialogInterface {
    private final Context context;
    private final FrameLayout screen;
    private final FrameLayout card;
    private final Window window;
    private boolean showing, cancelable = true, created, outside = true;
    private OnCancelListener onCancel;
    private OnDismissListener onDismiss;
    private OnShowListener onShow;

    public Dialog(Context c) {
        this(c, 0);
    }

    public Dialog(Context c, int theme) {
        context = c;
        screen = new FrameLayout(c) {
            public boolean onTouchEvent(MotionEvent e) {
                boolean in = e.getX() >= card.getLeft() && e.getX() < card.getRight() && e.getY() >= card.getTop() && e.getY() < card.getBottom();
                if (e.getAction() == MotionEvent.ACTION_UP && cancelable && outside && !in) cancel();
                return true;
            }
        };
        screen.setBackgroundColor(0x80000000);
        card = new FrameLayout(c);
        GradientDrawable d = new GradientDrawable();
        d.setColor(Theme.CARD);
        d.setCornerRadius(Theme.dp(20));
        card.setBackground(d);
        FrameLayout.LayoutParams p = new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER);
        p.setMargins(Theme.px(28), Theme.px(28), Theme.px(28), Theme.px(28));
        screen.addView(card, p);
        window = new Window(card);
    }

    protected void onCreate(android.os.Bundle saved) {}
    protected void onStart() {}
    protected void onStop() {}

    public final Context getContext() {
        return context;
    }

    public Window getWindow() {
        return window;
    }

    public LayoutInflater getLayoutInflater() {
        return LayoutInflater.from(context);
    }

    public final boolean requestWindowFeature(int f) {
        return true;
    }

    public void setContentView(int layout) {
        card.removeAllViews();
        getLayoutInflater().inflate(layout, card);
    }

    public void setContentView(View v) {
        setContentView(v, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
    }

    public void setContentView(View v, ViewGroup.LayoutParams p) {
        card.removeAllViews();
        card.addView(v, p);
    }

    public View findViewById(int id) {
        return screen.findViewById(id);
    }

    public void setTitle(CharSequence t) {}

    public void setCancelable(boolean on) {
        cancelable = on;
    }

    public void setCanceledOnTouchOutside(boolean on) {
        outside = on;
    }

    public void setOnCancelListener(OnCancelListener l) {
        onCancel = l;
    }

    public void setOnDismissListener(OnDismissListener l) {
        onDismiss = l;
    }

    public void setOnShowListener(OnShowListener l) {
        onShow = l;
    }

    public boolean isShowing() {
        return showing;
    }

    public void show() {
        if (showing) return;
        if (!created) onCreate(null);
        created = true;
        showing = true;
        Host.open(this, screen);
        onStart();
        if (onShow != null) onShow.onShow(this);
    }

    public void hide() {
        screen.setVisibility(View.GONE);
    }

    public void dismiss() {
        if (!showing) return;
        showing = false;
        Host.close(screen);
        onStop();
        if (onDismiss != null) onDismiss.onDismiss(this);
    }

    public void cancel() {
        if (showing && onCancel != null) onCancel.onCancel(this);
        dismiss();
    }

    public void onBackPressed() {
        if (cancelable) cancel();
    }
}
