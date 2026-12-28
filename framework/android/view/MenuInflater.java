package android.view;

import android.content.Context;
import opti.Attrs;
import opti.Drawables;
import opti.Xml;

public class MenuInflater {
    private final Context context;

    public MenuInflater(Context c) {
        context = c;
    }

    public void inflate(int id, Menu m) {
        Xml x = Xml.load(id, context.getTheme().opti$id());
        if (x == null) throw new android.content.res.Resources.NotFoundException("Menu #0x" + Integer.toHexString(id));
        fill(x, m, null);
    }

    private void fill(Xml x, Menu m, Attrs group) {
        for (Xml i : x.children) {
            if (i.name.equals("group")) fill(i, m, i.attrs);
            else if (i.name.equals("item")) item(i, m, group);
        }
        if (group != null && group.num("checkableBehavior", 0) != 0) m.setGroupCheckable(group.ref("id"), true, group.num("checkableBehavior", 0) == 2);
    }

    private void item(Xml x, Menu m, Attrs g) {
        Attrs a = x.attrs;
        int group = g == null ? 0 : g.ref("id"), id = a.ref("id");
        int order = a.num("menuCategory", g == null ? 0 : g.num("menuCategory", 0)) & 0xffff0000 | a.num("orderInCategory", g == null ? 0 : g.num("orderInCategory", 0)) & 0xffff;
        // The resources give the text itself, a style in it included.
        CharSequence title = opti.Spans.of(a.str("title"));
        Xml sub = x.child("menu");
        MenuItem i = sub == null ? m.add(group, id, order, title) : m.addSubMenu(group, id, order, title).getItem();
        if (sub != null) fill(sub, i.getSubMenu(), null);
        if (a.has("icon")) i.setIcon(Drawables.get(a, "icon"));
        if (a.has("titleCondensed")) i.setTitleCondensed(a.str("titleCondensed"));
        i.setVisible(a.bool("visible", g == null || g.bool("visible", true)));
        i.setEnabled(a.bool("enabled", g == null || g.bool("enabled", true)));
        if (a.bool("checkable", false)) i.setCheckable(true);
        if (a.bool("checked", false)) i.setChecked(true);
        // AppCompat has attributes of its own for these three; it reads them itself.
        if (a.has("showAsAction")) i.setShowAsAction(a.num("showAsAction", 0));
        if (a.ref("actionLayout") != 0) i.setActionView(a.ref("actionLayout"));
        if (a.str("alphabeticShortcut") != null) i.setAlphabeticShortcut(a.str("alphabeticShortcut").charAt(0));
        if (a.str("numericShortcut") != null) i.setNumericShortcut(a.str("numericShortcut").charAt(0));
        try {
            if (a.str("actionViewClass") != null) i.setActionView((View) opti.Native.create(Class.forName(a.str("actionViewClass")), context, null));
            if (a.str("actionProviderClass") != null) i.setActionProvider((ActionProvider) opti.Native.create(Class.forName(a.str("actionProviderClass")), context, null));
        } catch (ClassNotFoundException e) {
            android.util.Log.w("MenuInflater", "Cannot instantiate class: " + e.getMessage());
        }
        final String click = a.str("onClick");
        if (click == null) return;
        i.setOnMenuItemClickListener(new MenuItem.OnMenuItemClickListener() {
            public boolean onMenuItemClick(MenuItem i) {
                opti.Mirror.call(opti.Host.activity(context), click, MenuItem.class, i);
                return true;
            }
        });
    }
}
