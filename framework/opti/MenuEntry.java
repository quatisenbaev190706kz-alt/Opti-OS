package opti;

import android.content.Intent;
import android.graphics.drawable.Drawable;
import android.view.ActionProvider;
import android.view.CollapsibleActionView;
import android.view.ContextMenu;
import android.view.LayoutInflater;
import android.view.MenuItem;
import android.view.SubMenu;
import android.view.View;

final class MenuEntry implements MenuItem {
    final Menus menu;
    final int group, id, order;
    Menus sub;
    int how;
    boolean exclusive;
    private CharSequence title, condensed;
    private Drawable icon;
    private Intent intent;
    private char number, letter;
    private boolean checkable, checked, visible = true, enabled = true, expanded;
    private OnMenuItemClickListener listener;
    private OnActionExpandListener onExpand;
    private View action;
    private ActionProvider provider;

    MenuEntry(Menus m, int group, int id, int order, CharSequence title) {
        menu = m;
        this.group = group;
        this.id = id;
        this.order = order;
        this.title = title;
    }

    /** Whether it was taken care of. */
    boolean pick() {
        if (!enabled) return false;
        if (listener != null && listener.onMenuItemClick(this)) return true;
        if (menu.top().picked(this)) return true;
        if (provider != null && provider.onPerformDefaultAction()) return true;
        if (intent == null) return false;
        menu.context.startActivity(intent);
        return true;
    }

    private MenuItem changed() {
        menu.changed();
        return this;
    }

    public int getItemId() {
        return id;
    }

    public int getGroupId() {
        return group;
    }

    public int getOrder() {
        return order;
    }

    public MenuItem setTitle(CharSequence s) {
        title = s;
        return changed();
    }

    public MenuItem setTitle(int id) {
        return setTitle(menu.context.getString(id));
    }

    public CharSequence getTitle() {
        return title;
    }

    public MenuItem setTitleCondensed(CharSequence s) {
        condensed = s;
        return changed();
    }

    public CharSequence getTitleCondensed() {
        return condensed == null ? title : condensed;
    }

    public MenuItem setIcon(Drawable d) {
        icon = d;
        return changed();
    }

    public MenuItem setIcon(int id) {
        return setIcon(id == 0 ? null : menu.context.getDrawable(id));
    }

    public Drawable getIcon() {
        return icon;
    }

    public MenuItem setIntent(Intent i) {
        intent = i;
        return this;
    }

    public Intent getIntent() {
        return intent;
    }

    public MenuItem setShortcut(char number, char letter) {
        this.number = number;
        return setAlphabeticShortcut(letter);
    }

    public MenuItem setNumericShortcut(char c) {
        number = c;
        return this;
    }

    public char getNumericShortcut() {
        return number;
    }

    public MenuItem setAlphabeticShortcut(char c) {
        letter = Character.toLowerCase(c);
        return this;
    }

    public char getAlphabeticShortcut() {
        return letter;
    }

    public MenuItem setCheckable(boolean on) {
        checkable = on;
        return changed();
    }

    public boolean isCheckable() {
        return checkable;
    }

    public MenuItem setChecked(boolean on) {
        if (exclusive && on) for (MenuEntry i : menu.items) if (i.group == group) i.checked = false;
        checked = on;
        return changed();
    }

    public boolean isChecked() {
        return checked;
    }

    public MenuItem setVisible(boolean on) {
        if (visible == on) return this;
        visible = on;
        return changed();
    }

    public boolean isVisible() {
        return visible && (provider == null || !provider.overridesItemVisibility() || provider.isVisible());
    }

    public MenuItem setEnabled(boolean on) {
        if (enabled == on) return this;
        enabled = on;
        return changed();
    }

    public boolean isEnabled() {
        return enabled;
    }

    public boolean hasSubMenu() {
        return sub != null;
    }

    public SubMenu getSubMenu() {
        return sub;
    }

    public MenuItem setOnMenuItemClickListener(OnMenuItemClickListener l) {
        listener = l;
        return this;
    }

    public ContextMenu.ContextMenuInfo getMenuInfo() {
        return menu.top().info;
    }

    public void setShowAsAction(int how) {
        this.how = how;
        changed();
    }

    public MenuItem setShowAsActionFlags(int how) {
        setShowAsAction(how);
        return this;
    }

    public MenuItem setActionView(View v) {
        action = v;
        if (v != null && v.getId() == View.NO_ID && id > 0) v.setId(id);
        return changed();
    }

    public MenuItem setActionView(int layout) {
        return setActionView(LayoutInflater.from(menu.context).inflate(layout, new android.widget.LinearLayout(menu.context), false));
    }

    public View getActionView() {
        if (action == null && provider != null) action = provider.onCreateActionView(this);
        return action;
    }

    public MenuItem setActionProvider(ActionProvider p) {
        provider = p;
        action = null;
        if (p != null) {
            p.setVisibilityListener(new ActionProvider.VisibilityListener() {
                public void onActionProviderVisibilityChanged(boolean on) {
                    changed();
                }
            });
        }
        return changed();
    }

    public ActionProvider getActionProvider() {
        return provider;
    }

    boolean collapses() {
        return (how & SHOW_AS_ACTION_COLLAPSE_ACTION_VIEW) != 0 && getActionView() != null;
    }

    public boolean expandActionView() {
        if (expanded || !collapses() || onExpand != null && !onExpand.onMenuItemActionExpand(this)) return false;
        for (MenuEntry i : menu.items) i.collapseActionView();
        expanded = true;
        if (action instanceof CollapsibleActionView) ((CollapsibleActionView) action).onActionViewExpanded();
        changed();
        return true;
    }

    public boolean collapseActionView() {
        if (!expanded || onExpand != null && !onExpand.onMenuItemActionCollapse(this)) return false;
        expanded = false;
        if (action instanceof CollapsibleActionView) ((CollapsibleActionView) action).onActionViewCollapsed();
        changed();
        return true;
    }

    public boolean isActionViewExpanded() {
        return expanded;
    }

    public MenuItem setOnActionExpandListener(OnActionExpandListener l) {
        onExpand = l;
        return this;
    }

    public String toString() {
        return title == null ? "" : title.toString();
    }
}
