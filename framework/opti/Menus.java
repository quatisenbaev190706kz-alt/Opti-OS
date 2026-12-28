package opti;

import android.app.Dialog;
import android.content.ComponentName;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.drawable.Drawable;
import android.view.ContextMenu;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.LayoutInflater;
import android.view.Menu;
import android.view.MenuItem;
import android.view.SubMenu;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.BaseAdapter;
import android.widget.CheckBox;
import android.widget.CompoundButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.PopupWindow;
import android.widget.RadioButton;
import android.widget.TextView;
import java.util.ArrayList;
import java.util.List;

/** A menu of any kind. */
public class Menus implements ContextMenu, SubMenu {
    /** Who hears of what was picked. */
    public interface Owner {
        boolean picked(MenuItem i);
    }

    final Context context;
    final ArrayList<MenuEntry> items = new ArrayList<MenuEntry>();
    public ContextMenuInfo info;
    private final Owner owner;
    /** For a submenu, the item it hangs on. */
    private final MenuEntry at;
    /** Called after changes to what it shows. */
    public Runnable onChange;
    private Runnable closer;
    CharSequence header;
    private Drawable headerIcon;
    private View headerView;

    public Menus(Context c, Owner o) {
        this(c, o, null);
    }

    private Menus(Context c, Owner o, MenuEntry at) {
        context = c;
        owner = o;
        this.at = at;
    }

    Menus top() {
        return at == null ? this : at.menu.top();
    }

    boolean picked(MenuItem i) {
        return owner != null && owner.picked(i);
    }

    void changed() {
        Menus t = top();
        if (t.onChange != null) t.onChange.run();
    }

    private MenuEntry insert(int group, int id, int order, CharSequence title) {
        MenuEntry e = new MenuEntry(this, group, id, order, title);
        int i = items.size();
        // The upper half of the order is the category; equal ones stay in the order they came.
        while (i > 0 && items.get(i - 1).order > order) i--;
        items.add(i, e);
        changed();
        return e;
    }

    private CharSequence text(int id) {
        return id == 0 ? null : context.getText(id);
    }

    public MenuItem add(CharSequence title) {
        return insert(0, 0, 0, title);
    }

    public MenuItem add(int title) {
        return add(text(title));
    }

    public MenuItem add(int group, int id, int order, CharSequence title) {
        return insert(group, id, order, title);
    }

    public MenuItem add(int group, int id, int order, int title) {
        return insert(group, id, order, text(title));
    }

    public SubMenu addSubMenu(int group, int id, int order, CharSequence title) {
        MenuEntry e = insert(group, id, order, title);
        e.sub = new Menus(context, null, e);
        e.sub.header = title;
        return e.sub;
    }

    public SubMenu addSubMenu(int group, int id, int order, int title) {
        return addSubMenu(group, id, order, text(title));
    }

    public SubMenu addSubMenu(CharSequence title) {
        return addSubMenu(0, 0, 0, title);
    }

    public SubMenu addSubMenu(int title) {
        return addSubMenu(text(title));
    }

    public int addIntentOptions(int group, int id, int order, ComponentName from, Intent[] first, Intent i, int flags, MenuItem[] out) {
        PackageManager m = context.getPackageManager();
        List<ResolveInfo> l = m.queryIntentActivityOptions(from, first, i, 0);
        if ((flags & FLAG_APPEND_TO_GROUP) == 0) removeGroup(group);
        for (int k = 0; k < l.size(); k++) {
            ResolveInfo r = l.get(k);
            MenuItem e = add(group, id, order, r.loadLabel(m)).setIcon(r.loadIcon(m)).setIntent(new Intent(i).setComponent(new ComponentName(r.activityInfo.packageName, r.activityInfo.name)));
            if (out != null && k < out.length) out[k] = e;
        }
        return l.size();
    }

    public void removeItem(int id) {
        MenuItem i = findItem(id);
        if (i == null) return;
        ((MenuEntry) i).menu.items.remove(i);
        changed();
    }

    public void removeGroup(int group) {
        for (int i = items.size() - 1; i >= 0; i--) if (items.get(i).group == group) items.remove(i);
        changed();
    }

    public void clear() {
        items.clear();
        changed();
    }

    public void setGroupCheckable(int group, boolean on, boolean one) {
        for (MenuEntry i : items) {
            if (i.group != group) continue;
            i.exclusive = one;
            i.setCheckable(on);
        }
    }

    public void setGroupVisible(int group, boolean on) {
        for (MenuEntry i : items) if (i.group == group) i.setVisible(on);
    }

    public void setGroupEnabled(int group, boolean on) {
        for (MenuEntry i : items) if (i.group == group) i.setEnabled(on);
    }

    public boolean hasVisibleItems() {
        for (MenuEntry i : items) if (i.isVisible()) return true;
        return false;
    }

    public MenuItem findItem(int id) {
        for (MenuEntry i : items) {
            if (i.id == id) return i;
            MenuItem r = i.sub == null ? null : i.sub.findItem(id);
            if (r != null) return r;
        }
        return null;
    }

    public int size() {
        return items.size();
    }

    public MenuItem getItem(int i) {
        return items.get(i);
    }

    public MenuItem getItem() {
        return at;
    }

    public void close() {
        if (closer != null) closer.run();
    }

    public boolean performShortcut(int code, KeyEvent e, int flags) {
        for (MenuEntry i : items) if (shortcut(i, code)) return i.pick();
        return false;
    }

    public boolean isShortcutKey(int code, KeyEvent e) {
        for (MenuEntry i : items) if (shortcut(i, code)) return true;
        return false;
    }

    private static boolean shortcut(MenuEntry i, int code) {
        char c = i.getAlphabeticShortcut(), n = i.getNumericShortcut();
        return c >= 'a' && c <= 'z' && code == KeyEvent.KEYCODE_A + c - 'a' || n >= '0' && n <= '9' && code == KeyEvent.KEYCODE_0 + n - '0';
    }

    public boolean performIdentifierAction(int id, int flags) {
        MenuItem i = findItem(id);
        return i != null && ((MenuEntry) i).pick();
    }

    public void setQwertyMode(boolean on) {}

    public Menus setHeaderTitle(CharSequence s) {
        header = s;
        return this;
    }

    public Menus setHeaderTitle(int id) {
        return setHeaderTitle(context.getText(id));
    }

    public Menus setHeaderIcon(Drawable d) {
        headerIcon = d;
        return this;
    }

    public Menus setHeaderIcon(int id) {
        return setHeaderIcon(context.getDrawable(id));
    }

    public Menus setHeaderView(View v) {
        headerView = v;
        return this;
    }

    public void clearHeader() {
        header = null;
        headerIcon = null;
        headerView = null;
    }

    public Menus setIcon(Drawable d) {
        at.setIcon(d);
        return this;
    }

    public Menus setIcon(int id) {
        at.setIcon(id);
        return this;
    }

    // --- on the screen ---

    /** Picks an item or opens the submenu behind it. */
    void choose(MenuEntry i, View from) {
        if (i.sub == null || !i.sub.hasVisibleItems()) {
            i.pick();
        } else {
            if (i.getActionProvider() != null) i.getActionProvider().onPrepareSubMenu(i.sub);
            // The application may want to hear of the submenu, too.
            if (!i.pick()) i.sub.popup(from, Gravity.NO_GRAVITY, null);
        }
    }

    ArrayList<MenuEntry> visible() {
        ArrayList<MenuEntry> l = new ArrayList<MenuEntry>();
        for (MenuEntry i : items) if (i.isVisible()) l.add(i);
        return l;
    }

    private static class Rows extends BaseAdapter {
        final List<MenuEntry> items;
        final Context context;
        final boolean icons;

        Rows(Context c, List<MenuEntry> l, boolean icons) {
            context = c;
            items = l;
            this.icons = icons;
        }

        public int getCount() {
            return items.size();
        }

        public Object getItem(int i) {
            return items.get(i);
        }

        public long getItemId(int i) {
            return i;
        }

        public boolean areAllItemsEnabled() {
            return false;
        }

        public boolean isEnabled(int i) {
            return items.get(i).isEnabled();
        }

        public View getView(int at, View old, ViewGroup parent) {
            MenuEntry e = items.get(at);
            Theme t = Theme.of(context);
            LinearLayout row = new LinearLayout(context);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setMinimumHeight(Theme.px(48));
            row.setPadding(Theme.px(16), 0, Theme.px(16), 0);
            if (icons && e.getIcon() != null) {
                ImageView v = new ImageView(context);
                v.setImageDrawable(e.getIcon());
                LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(Theme.px(24), Theme.px(24));
                p.rightMargin = Theme.px(16);
                row.addView(v, p);
            }
            TextView v = new TextView(context);
            v.setText(e.getTitle());
            v.setTextSize(16);
            v.setTextColor(e.isEnabled() ? t.text : t.text & 0xffffff | 0x60000000);
            v.setSingleLine(true);
            row.addView(v, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
            if (e.isCheckable()) {
                CompoundButton b = e.exclusive ? new RadioButton(context) : new CheckBox(context);
                b.setChecked(e.isChecked());
                b.setEnabled(e.isEnabled());
                b.setClickable(false);
                b.setFocusable(false);
                row.addView(b);
            }
            if (e.sub != null) {
                ImageView more = new ImageView(context);
                more.setImageDrawable(Stock.icon("opti_sub", t.faint, 24));
                row.addView(more);
            }
            return row;
        }
    }

    /** Beside a view; `done` runs when it is gone. */
    public PopupWindow popup(View anchor, int gravity, Runnable done) {
        return popup(anchor, gravity, visible(), done);
    }

    PopupWindow popup(final View anchor, int gravity, final ArrayList<MenuEntry> l, final Runnable done) {
        ListView v = new ListView(context);
        v.setDivider(null);
        v.setPadding(0, Theme.px(8), 0, Theme.px(8));
        v.setAdapter(new Rows(context, l, true));
        final PopupWindow p = new PopupWindow(v, width(v), ViewGroup.LayoutParams.WRAP_CONTENT, true);
        p.setBackgroundDrawable(Stock.make("opti_card", Theme.of(context)));
        v.setOnItemClickListener(new AdapterView.OnItemClickListener() {
            public void onItemClick(AdapterView<?> parent, View row, int i, long id) {
                p.dismiss();
                choose(l.get(i), anchor);
            }
        });
        p.setOnDismissListener(new PopupWindow.OnDismissListener() {
            public void onDismiss() {
                closer = null;
                if (done != null) done.run();
            }
        });
        closer = new Runnable() {
            public void run() {
                p.dismiss();
            }
        };
        p.showAsDropDown(anchor, 0, 0, gravity);
        return p;
    }

    /** As wide as the widest row, within reason. */
    public static int width(ListView v) {
        int w = 0, any = View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED);
        for (int i = 0; i < Math.min(50, v.getAdapter().getCount()); i++) {
            View row = v.getAdapter().getView(i, null, v);
            if (row.getLayoutParams() == null) row.setLayoutParams(new ViewGroup.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
            row.measure(any, any);
            w = Math.max(w, row.getMeasuredWidth());
        }
        return Math.min(Host.width - Theme.px(32), Math.max(Theme.px(160), w + v.getPaddingLeft() + v.getPaddingRight() + Theme.px(8)));
    }

    /** In the middle of the screen, as context menus are; `done` runs when it is gone. */
    public void dialog(final Runnable done) {
        final ArrayList<MenuEntry> l = visible();
        android.app.AlertDialog.Builder b = new android.app.AlertDialog.Builder(context);
        if (headerView != null) b.setCustomTitle(headerView);
        else if (header != null) b.setTitle(header);
        if (headerIcon != null) b.setIcon(headerIcon);
        b.setAdapter(new Rows(context, l, false), new DialogInterface.OnClickListener() {
            public void onClick(DialogInterface d, int i) {
                MenuEntry e = l.get(i);
                if (e.sub != null && e.sub.hasVisibleItems()) e.sub.dialog(null);
                else e.pick();
            }
        });
        final Dialog d = b.create();
        d.setOnDismissListener(new DialogInterface.OnDismissListener() {
            public void onDismiss(DialogInterface x) {
                closer = null;
                if (done != null) done.run();
            }
        });
        closer = new Runnable() {
            public void run() {
                d.dismiss();
            }
        };
        d.show();
    }
}
