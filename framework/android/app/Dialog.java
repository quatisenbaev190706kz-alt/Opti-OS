package android.app;

import android.content.ComponentName;
import android.content.Context;
import android.content.DialogInterface;
import android.graphics.drawable.Drawable;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.Message;
import android.view.ActionMode;
import android.view.ContextMenu;
import android.view.ContextThemeWrapper;
import android.view.KeyEvent;
import android.view.LayoutInflater;
import android.view.Menu;
import android.view.MenuItem;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.view.accessibility.AccessibilityEvent;
import opti.Host;
import opti.Theme;

public class Dialog implements DialogInterface, Window.Callback, KeyEvent.Callback, View.OnCreateContextMenuListener {
    private final Context context;
    private final Window window;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private Activity owner;
    private boolean showing, created, hidden, canceled, tracking, cancelable = true, outside;
    private OnCancelListener onCancel;
    private OnDismissListener onDismiss;
    private OnShowListener onShow;
    private OnKeyListener onKey;
    private Message cancelMessage, dismissMessage;

    public Dialog(Context c) {
        this(c, 0);
    }

    public Dialog(Context c, int theme) {
        this(c, theme, android.R.attr.dialogTheme);
    }

    protected Dialog(Context c, boolean cancelable, OnCancelListener l) {
        this(c, 0);
        this.cancelable = cancelable;
        onCancel = l;
    }

    Dialog(Context c, int theme, int attr) {
        context = new ContextThemeWrapper(c, theme != 0 ? theme : opti.Themes.dialog(c, attr));
        window = new Window(context, true);
        window.setCallback(this);
        outside = Theme.flag(context, android.R.attr.windowCloseOnTouchOutside, true);
    }

    public final Context getContext() {
        return context;
    }

    public ActionBar getActionBar() {
        return window.opti$bar();
    }

    public final void setOwnerActivity(Activity a) {
        owner = a;
    }

    public final Activity getOwnerActivity() {
        return owner;
    }

    public Window getWindow() {
        return window;
    }

    public boolean isShowing() {
        return showing && !hidden;
    }

    public void create() {
        if (created) return;
        created = true;
        onCreate(null);
    }

    public void show() {
        if (showing) {
            if (!hidden) return;
            hidden = false;
            window.getDecorView().setVisibility(View.VISIBLE);
            Host.front();
            return;
        }
        canceled = false;
        create();
        onStart();
        Host.open(window.opti$layer(), context);
        showing = true;
        if (onShow != null) {
            // Those that listen expect to be called after show() has returned.
            handler.post(new Runnable() {
                public void run() {
                    if (onShow != null) onShow.onShow(Dialog.this);
                }
            });
        }
    }

    public void hide() {
        if (!showing) return;
        hidden = true;
        window.getDecorView().setVisibility(View.GONE);
        Host.front();
    }

    public void dismiss() {
        if (Looper.getMainLooper().isCurrentThread()) {
            end();
            return;
        }
        handler.post(new Runnable() {
            public void run() {
                end();
            }
        });
    }

    private void end() {
        if (!showing) return;
        showing = false;
        Host.close(window.opti$layer());
        if (hidden) window.getDecorView().setVisibility(View.VISIBLE);
        hidden = false;
        window.opti$endMode();
        onStop();
        handler.post(new Runnable() {
            public void run() {
                if (onDismiss != null) onDismiss.onDismiss(Dialog.this);
                if (dismissMessage != null) Message.obtain(dismissMessage).sendToTarget();
            }
        });
    }

    public void cancel() {
        if (!canceled) {
            canceled = true;
            handler.post(new Runnable() {
                public void run() {
                    if (onCancel != null) onCancel.onCancel(Dialog.this);
                    if (cancelMessage != null) Message.obtain(cancelMessage).sendToTarget();
                }
            });
        }
        dismiss();
    }

    protected void onCreate(Bundle saved) {}
    protected void onStart() {}
    protected void onStop() {}

    public Bundle onSaveInstanceState() {
        Bundle b = new Bundle();
        b.putBoolean("android:dialogShowing", showing);
        if (created) b.putBundle("android:dialogHierarchy", window.saveHierarchyState());
        return b;
    }

    public void onRestoreInstanceState(Bundle saved) {
        Bundle b = saved.getBundle("android:dialogHierarchy");
        if (b == null) return;
        create();
        window.restoreHierarchyState(b);
        if (saved.getBoolean("android:dialogShowing")) show();
    }

    // --- content ---

    public View getCurrentFocus() {
        return window.getCurrentFocus();
    }

    public View findViewById(int id) {
        return window.findViewById(id);
    }

    public final View requireViewById(int id) {
        View v = findViewById(id);
        if (v == null) throw new IllegalArgumentException("ID does not reference a View inside this Dialog");
        return v;
    }

    public void setContentView(int layout) {
        window.setContentView(layout);
    }

    public void setContentView(View v) {
        window.setContentView(v);
    }

    public void setContentView(View v, ViewGroup.LayoutParams p) {
        window.setContentView(v, p);
    }

    public void addContentView(View v, ViewGroup.LayoutParams p) {
        window.addContentView(v, p);
    }

    public LayoutInflater getLayoutInflater() {
        return window.getLayoutInflater();
    }

    public void setTitle(CharSequence t) {
        window.setTitle(t);
    }

    public void setTitle(int id) {
        setTitle(context.getText(id));
    }

    public final boolean requestWindowFeature(int f) {
        return window.requestFeature(f);
    }

    public final void setFeatureDrawableResource(int f, int id) {
        window.setFeatureDrawableResource(f, id);
    }

    public final void setFeatureDrawable(int f, Drawable d) {
        window.setFeatureDrawable(f, d);
    }

    public final void setFeatureDrawableUri(int f, Uri u) {}
    public final void setFeatureDrawableAlpha(int f, int alpha) {}
    public final void setVolumeControlStream(int s) {}

    public final int getVolumeControlStream() {
        return android.media.AudioManager.USE_DEFAULT_STREAM_TYPE;
    }

    // --- input ---

    public void setCancelable(boolean on) {
        cancelable = on;
    }

    public void setCanceledOnTouchOutside(boolean on) {
        if (on) cancelable = true;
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

    public void setOnKeyListener(OnKeyListener l) {
        onKey = l;
    }

    public void setCancelMessage(Message m) {
        cancelMessage = m;
    }

    public void setDismissMessage(Message m) {
        dismissMessage = m;
    }

    public void takeKeyEvents(boolean on) {}

    public void onBackPressed() {
        if (cancelable) cancel();
    }

    public boolean onKeyDown(int code, KeyEvent e) {
        tracking = code == KeyEvent.KEYCODE_BACK;
        return tracking;
    }

    public boolean onKeyLongPress(int code, KeyEvent e) {
        return false;
    }

    public boolean onKeyUp(int code, KeyEvent e) {
        boolean back = code == KeyEvent.KEYCODE_BACK && tracking;
        tracking = false;
        if (back) onBackPressed();
        return back;
    }

    public boolean onKeyMultiple(int code, int n, KeyEvent e) {
        return false;
    }

    public boolean onKeyShortcut(int code, KeyEvent e) {
        return false;
    }

    public boolean onTouchEvent(MotionEvent e) {
        if (!cancelable || !outside || !showing || !window.opti$outside(e)) return false;
        cancel();
        return true;
    }

    public boolean onTrackballEvent(MotionEvent e) {
        return false;
    }

    public boolean onGenericMotionEvent(MotionEvent e) {
        return false;
    }

    public boolean dispatchKeyEvent(KeyEvent e) {
        if (onKey != null && onKey.onKey(this, e.getKeyCode(), e)) return true;
        if (e.getKeyCode() == KeyEvent.KEYCODE_BACK && e.getAction() == KeyEvent.ACTION_UP && window.opti$endMode()) return true;
        return window.superDispatchKeyEvent(e) || e.dispatch(this);
    }

    public boolean dispatchKeyShortcutEvent(KeyEvent e) {
        return onKeyShortcut(e.getKeyCode(), e);
    }

    public boolean dispatchTouchEvent(MotionEvent e) {
        return window.superDispatchTouchEvent(e) || onTouchEvent(e);
    }

    public boolean dispatchTrackballEvent(MotionEvent e) {
        return onTrackballEvent(e);
    }

    public boolean dispatchGenericMotionEvent(MotionEvent e) {
        return onGenericMotionEvent(e);
    }

    public boolean dispatchPopulateAccessibilityEvent(AccessibilityEvent e) {
        return false;
    }

    // --- from the window ---

    public void onWindowAttributesChanged(WindowManager.LayoutParams p) {}
    public void onContentChanged() {}
    public void onWindowFocusChanged(boolean on) {}
    public void onAttachedToWindow() {}
    public void onDetachedFromWindow() {}
    public void onPanelClosed(int feature, Menu m) {}
    public void onActionModeStarted(ActionMode m) {}
    public void onActionModeFinished(ActionMode m) {}

    public View onCreatePanelView(int feature) {
        return null;
    }

    public boolean onCreatePanelMenu(int feature, Menu m) {
        return feature == Window.FEATURE_OPTIONS_PANEL && onCreateOptionsMenu(m);
    }

    public boolean onPreparePanel(int feature, View v, Menu m) {
        return feature != Window.FEATURE_OPTIONS_PANEL || onPrepareOptionsMenu(m) && m.hasVisibleItems();
    }

    public boolean onMenuOpened(int feature, Menu m) {
        return true;
    }

    public boolean onMenuItemSelected(int feature, MenuItem i) {
        return feature == Window.FEATURE_CONTEXT_MENU ? onContextItemSelected(i) : onOptionsItemSelected(i);
    }

    public boolean onCreateOptionsMenu(Menu m) {
        return true;
    }

    public boolean onPrepareOptionsMenu(Menu m) {
        return true;
    }

    public boolean onOptionsItemSelected(MenuItem i) {
        return false;
    }

    public void onOptionsMenuClosed(Menu m) {}
    public void openOptionsMenu() {}
    public void closeOptionsMenu() {}
    public void invalidateOptionsMenu() {}
    public void onCreateContextMenu(ContextMenu m, View v, ContextMenu.ContextMenuInfo i) {}

    public void registerForContextMenu(View v) {
        v.setOnCreateContextMenuListener(this);
    }

    public void unregisterForContextMenu(View v) {
        v.setOnCreateContextMenuListener(null);
    }

    public void openContextMenu(View v) {
        v.showContextMenu();
    }

    public boolean onContextItemSelected(MenuItem i) {
        return false;
    }

    public void onContextMenuClosed(Menu m) {}

    public boolean onSearchRequested() {
        return false;
    }

    public ActionMode onWindowStartingActionMode(ActionMode.Callback c) {
        return null;
    }
}
