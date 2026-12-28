package android.view;

public abstract class ActionMode {
    public static final int TYPE_PRIMARY = 0, TYPE_FLOATING = 1, DEFAULT_HIDE_DURATION = -1;

    public interface Callback {
        boolean onCreateActionMode(ActionMode m, Menu menu);
        boolean onPrepareActionMode(ActionMode m, Menu menu);
        boolean onActionItemClicked(ActionMode m, MenuItem i);
        void onDestroyActionMode(ActionMode m);
    }

    public abstract static class Callback2 implements Callback {
        public void onGetContentRect(ActionMode m, View v, android.graphics.Rect out) {
            out.set(0, 0, v.getWidth(), v.getHeight());
        }
    }

    private Object tag;
    private boolean optional;
    private int type;

    public void setTag(Object t) {
        tag = t;
    }

    public Object getTag() {
        return tag;
    }

    public abstract void setTitle(CharSequence s);
    public abstract void setTitle(int id);
    public abstract void setSubtitle(CharSequence s);
    public abstract void setSubtitle(int id);
    public abstract void setCustomView(View v);
    public abstract void invalidate();
    public abstract void finish();
    public abstract Menu getMenu();
    public abstract CharSequence getTitle();
    public abstract CharSequence getSubtitle();
    public abstract View getCustomView();
    public abstract MenuInflater getMenuInflater();

    public void setTitleOptionalHint(boolean on) {
        optional = on;
    }

    public boolean getTitleOptionalHint() {
        return optional;
    }

    public boolean isTitleOptional() {
        return optional;
    }

    public void setType(int t) {
        type = t;
    }

    public int getType() {
        return type;
    }

    public void invalidateContentRect() {}
    public void hide(long ms) {}
    public void onWindowFocusChanged(boolean on) {}
}
