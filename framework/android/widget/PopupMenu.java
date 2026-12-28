package android.widget;

import android.content.Context;
import android.view.Gravity;
import android.view.Menu;
import android.view.MenuInflater;
import android.view.MenuItem;
import android.view.MotionEvent;
import android.view.View;
import opti.Menus;

public class PopupMenu {
    public interface OnDismissListener {
        void onDismiss(PopupMenu m);
    }

    public interface OnMenuItemClickListener {
        boolean onMenuItemClick(MenuItem i);
    }

    private final Context context;
    private final View anchor;
    private final Menus menu;
    private int gravity;
    private PopupWindow window;
    private OnMenuItemClickListener onClick;
    private OnDismissListener onDismiss;

    public PopupMenu(Context c, View anchor) {
        this(c, anchor, Gravity.NO_GRAVITY);
    }

    public PopupMenu(Context c, View anchor, int gravity) {
        context = c;
        this.anchor = anchor;
        this.gravity = gravity;
        menu = new Menus(c, new Menus.Owner() {
            public boolean picked(MenuItem i) {
                return onClick != null && onClick.onMenuItemClick(i);
            }
        });
    }

    public PopupMenu(Context c, View anchor, int gravity, int attr, int style) {
        this(c, anchor, gravity);
    }

    public void setGravity(int g) {
        gravity = g;
    }

    public int getGravity() {
        return gravity;
    }

    public View.OnTouchListener getDragToOpenListener() {
        return new View.OnTouchListener() {
            public boolean onTouch(View v, MotionEvent e) {
                return false;
            }
        };
    }

    public Menu getMenu() {
        return menu;
    }

    public MenuInflater getMenuInflater() {
        return new MenuInflater(context);
    }

    public void inflate(int id) {
        getMenuInflater().inflate(id, menu);
    }

    public void show() {
        if (window != null) return;
        window = menu.popup(anchor, gravity, new Runnable() {
            public void run() {
                window = null;
                if (onDismiss != null) onDismiss.onDismiss(PopupMenu.this);
            }
        });
    }

    public void dismiss() {
        if (window != null) window.dismiss();
    }

    public void setOnMenuItemClickListener(OnMenuItemClickListener l) {
        onClick = l;
    }

    public void setOnDismissListener(OnDismissListener l) {
        onDismiss = l;
    }
}
