package opti;

import android.content.Context;
import android.view.ActionMode;
import android.view.Menu;
import android.view.MenuInflater;
import android.view.MenuItem;
import android.view.View;
import android.widget.Toolbar;

/** The bar of actions for what is selected. */
public final class Mode extends ActionMode {
    private final Context context;
    private final Callback callback;
    private final Toolbar bar;
    private View custom;
    private boolean over;
    public Runnable onEnd;

    public Mode(Context c, Callback cb) {
        context = c;
        callback = cb;
        bar = new Toolbar(c);
        Theme t = Theme.of(c);
        bar.setBackgroundColor(t.button);
        bar.setNavigationIcon(Stock.icon("close", t.text, 24));
        bar.setNavigationOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                finish();
            }
        });
        bar.setOnMenuItemClickListener(new Toolbar.OnMenuItemClickListener() {
            public boolean onMenuItemClick(MenuItem i) {
                return !over && callback.onActionItemClicked(Mode.this, i);
            }
        });
    }

    public View view() {
        return bar;
    }

    public void setTitle(CharSequence s) {
        bar.setTitle(s);
    }

    public void setTitle(int id) {
        setTitle(context.getText(id));
    }

    public void setSubtitle(CharSequence s) {
        bar.setSubtitle(s);
    }

    public void setSubtitle(int id) {
        setSubtitle(context.getText(id));
    }

    public CharSequence getTitle() {
        return bar.getTitle();
    }

    public CharSequence getSubtitle() {
        return bar.getSubtitle();
    }

    public void setCustomView(View v) {
        if (custom != null) bar.removeView(custom);
        custom = v;
        if (v != null) bar.addView(v);
    }

    public View getCustomView() {
        return custom;
    }

    public Menu getMenu() {
        return bar.getMenu();
    }

    public MenuInflater getMenuInflater() {
        return new MenuInflater(context);
    }

    public void invalidate() {
        callback.onPrepareActionMode(this, getMenu());
    }

    public void finish() {
        if (over) return;
        over = true;
        callback.onDestroyActionMode(this);
        if (onEnd != null) onEnd.run();
    }
}
