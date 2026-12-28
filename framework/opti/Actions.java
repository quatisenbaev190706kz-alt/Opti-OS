package opti;

import android.content.Context;
import android.graphics.drawable.Drawable;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.PopupWindow;
import android.widget.TextView;
import java.util.ArrayList;

/** The items of a menu as buttons in a bar; those there is no room for are behind the last one. */
public final class Actions extends LinearLayout {
    public final Menus menu;
    private final Theme theme;
    private final ImageButton more;
    private PopupWindow popup;
    private boolean stale;
    /** Before the menu opens. */
    Runnable prepare;

    public Actions(Context c, Menus.Owner o) {
        super(c);
        theme = Theme.of(c);
        setGravity(Gravity.CENTER_VERTICAL);
        menu = new Menus(c, o);
        more = button(Stock.icon("more", theme.text, 24));
        more.setMinimumWidth(Theme.px(40));
        more.setOnClickListener(new OnClickListener() {
            public void onClick(View v) {
                more();
            }
        });
        menu.onChange = new Runnable() {
            public void run() {
                // Menus are filled item by item.
                if (stale) return;
                stale = true;
                new Handler(Looper.getMainLooper()).postAtFrontOfQueue(new Runnable() {
                    public void run() {
                        fill();
                    }
                });
            }
        };
    }

    private ImageButton button(Drawable d) {
        ImageButton b = new ImageButton(getContext());
        b.setImageDrawable(d);
        b.setScaleType(ImageView.ScaleType.CENTER);
        b.setBackground(Stock.make("opti_press_round", theme));
        b.setPadding(0, 0, 0, 0);
        b.setMinimumWidth(Theme.px(48));
        b.setMinimumHeight(Theme.px(48));
        return b;
    }

    MenuEntry expanded() {
        for (MenuEntry i : menu.items) if (i.isActionViewExpanded()) return i;
        return null;
    }

    private ArrayList<MenuEntry> rest = new ArrayList<MenuEntry>();

    private void fill() {
        stale = false;
        removeAllViews();
        rest = new ArrayList<MenuEntry>();
        MenuEntry open = expanded();
        if (open != null) {
            put(open.getActionView());
            return;
        }
        // As many as a phone shows upright.
        int room = 2;
        ArrayList<MenuEntry> l = menu.visible();
        for (MenuEntry i : l) if ((i.how & MenuItem.SHOW_AS_ACTION_ALWAYS) != 0) room--;
        for (final MenuEntry i : l) {
            boolean always = (i.how & MenuItem.SHOW_AS_ACTION_ALWAYS) != 0, may = always || (i.how & MenuItem.SHOW_AS_ACTION_IF_ROOM) != 0 && room-- > 0;
            if (!may) {
                rest.add(i);
                continue;
            }
            View v = i.collapses() ? null : i.getActionView();
            if (v == null) v = action(i);
            put(v);
        }
        if (!rest.isEmpty()) addView(more);
    }

    private void put(View v) {
        if (v.getParent() != null) ((ViewGroup) v.getParent()).removeView(v);
        addView(v);
    }

    private View action(final MenuEntry i) {
        View v;
        if (i.getIcon() != null) {
            v = button(i.getIcon());
            v.setAlpha(i.isEnabled() ? 1 : 0.4f);
        } else {
            TextView t = new TextView(getContext());
            t.setText(i.getTitleCondensed());
            t.setTextColor(i.isEnabled() ? theme.text : theme.faint);
            t.setTextSize(14);
            t.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
            t.setGravity(Gravity.CENTER);
            t.setMinimumHeight(Theme.px(48));
            t.setPadding(Theme.px(12), 0, Theme.px(12), 0);
            t.setBackground(Stock.make("opti_press", theme));
            v = t;
        }
        v.setEnabled(i.isEnabled());
        if (i.id > 0) v.setId(i.id);
        v.setContentDescription(i.getTitle());
        v.setOnClickListener(new OnClickListener() {
            public void onClick(View b) {
                if (i.collapses()) i.expandActionView();
                else menu.choose(i, b);
            }
        });
        return v;
    }

    boolean open() {
        return popup != null;
    }

    public Drawable moreIcon() {
        return more.getDrawable();
    }

    public void moreIcon(Drawable d) {
        more.setImageDrawable(d);
    }

    /** Opens the menu of those without a button. */
    public boolean more() {
        if (popup != null) return false;
        if (prepare != null) prepare.run();
        if (stale) fill();
        if (rest.isEmpty()) return false;
        popup = menu.popup(more, Gravity.RIGHT, rest, new Runnable() {
            public void run() {
                popup = null;
            }
        });
        return true;
    }
}
