package android.app;

import android.content.ComponentCallbacks2;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.IntentSender;
import android.content.SharedPreferences;
import android.content.pm.ActivityInfo;
import android.content.pm.PackageManager;
import android.content.res.Configuration;
import android.content.res.Resources;
import android.database.Cursor;
import android.graphics.drawable.Drawable;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.AttributeSet;
import android.util.SparseArray;
import android.view.ActionMode;
import android.view.ContextMenu;
import android.view.ContextThemeWrapper;
import android.view.KeyEvent;
import android.view.LayoutInflater;
import android.view.Menu;
import android.view.MenuInflater;
import android.view.MenuItem;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.view.accessibility.AccessibilityEvent;
import android.widget.Toolbar;
import java.util.ArrayList;
import opti.Bar;
import opti.Host;
import opti.Menus;

public class Activity extends ContextThemeWrapper implements LayoutInflater.Factory2, Window.Callback, KeyEvent.Callback, View.OnCreateContextMenuListener, ComponentCallbacks2 {
    public static final int RESULT_CANCELED = 0, RESULT_OK = -1, RESULT_FIRST_USER = 1;
    public static final int DEFAULT_KEYS_DISABLE = 0, DEFAULT_KEYS_DIALER = 1, DEFAULT_KEYS_SHORTCUT = 2, DEFAULT_KEYS_SEARCH_LOCAL = 3, DEFAULT_KEYS_SEARCH_GLOBAL = 4;
    protected static final int[] FOCUSED_STATE_SET = {android.R.attr.state_focused};
    private static final String VIEWS = "android:viewHierarchyState", FRAGMENTS = "android:fragments", DIALOGS = "android:savedDialogs";

    /** What the instance before this one kept; set by opti.Host while it makes a new one. */
    public static Object opti$kept;

    private static final class Keep {
        Object own;
        LoaderManagerImpl loaders;
    }

    private Intent intent;
    private Application app;
    private ActivityInfo info;
    private Window window;
    private Bar bar;
    private LayoutInflater inflater;
    private CharSequence title;
    private int titleColor;
    private boolean finishing, destroyed, moving, started, resumed, called, tracking, stale;
    private int result = RESULT_CANCELED, request = -1, orientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED;
    private Intent resultData, next;
    private Activity caller;
    private Fragment startedBy;
    private Keep kept;
    private Menus ownMenu;
    private final FragmentManagerImpl fragments = new FragmentManagerImpl(this, null);
    private LoaderManagerImpl loaders;
    private final Handler handler = new Handler(Looper.getMainLooper());

    /** Results that wait for this activity to be shown again. */
    private static final class Answer {
        int code, result;
        Intent data;
        Fragment to;
    }

    private final ArrayList<Answer> answers = new ArrayList<Answer>();

    // --- for opti.Host ---

    public final void opti$start(Context base, ActivityInfo i, Intent in, Activity from, int code, Bundle saved) {
        attachBaseContext(base);
        info = i;
        app = (Application) base.getApplicationContext();
        intent = in;
        caller = from;
        request = code;
        startedBy = from == null ? null : from.asking;
        if (from != null) from.asking = null;
        kept = (Keep) opti$kept;
        if (kept != null) loaders = kept.loaders;
        window = new Window(this);
        window.setCallback(this);
        setTheme(i.getThemeResource() != 0 ? i.getThemeResource() : opti.Themes.standard());
        title = i.loadLabel(getPackageManager());
        window.setTitle(title);
        fragments.state = Fragment.NEW;
        called = false;
        app.opti$tell(0, this, saved);
        onCreate(saved);
        check("onCreate");
        fragments.to(Fragment.CREATED);
        if (finishing) return;
        begin();
        if (saved != null) onRestoreInstanceState(saved);
        onPostCreate(saved);
    }

    private void begin() {
        fragments.unsaved();
        fragments.executePendingTransactions();
        fragments.to(Fragment.WITH_VIEW);
        called = false;
        onStart();
        check("onStart");
        started = true;
        fragments.to(Fragment.STARTED);
        getLoaderManagerImpl(false).start();
        app.opti$tell(1, this, null);
    }

    private void check(String what) {
        if (!called) throw new SuperNotCalledException("Activity " + getComponentName().toShortString() + " did not call through to super." + what + "()");
    }

    /** 0 resume, 1 pause, 2 stop, 3 destroy, 4 restart */
    public final void opti$step(int step) {
        switch (step) {
            case 0:
                if (resumed || finishing && !started) return;
                if (next != null) {
                    Intent i = next;
                    next = null;
                    opti$intent(i);
                }
                resumed = true;
                called = false;
                onResume();
                check("onResume");
                fragments.executePendingTransactions();
                fragments.to(Fragment.RESUMED);
                onPostResume();
                app.opti$tell(2, this, null);
                opti$menuStale();
                break;
            case 1:
                if (!resumed) return;
                resumed = false;
                fragments.to(Fragment.STARTED);
                called = false;
                onPause();
                check("onPause");
                app.opti$tell(3, this, null);
                break;
            case 2:
                if (!started) return;
                opti$step(1);
                started = false;
                fragments.to(Fragment.WITH_VIEW);
                called = false;
                onStop();
                check("onStop");
                app.opti$tell(4, this, null);
                break;
            case 3:
                if (destroyed) return;
                for (Dialog d : managed()) d.dismiss();
                window.closeAllPanels();
                if (loaders != null && !moving) loaders.destroy();
                fragments.destroy();
                called = false;
                onDestroy();
                check("onDestroy");
                destroyed = true;
                app.opti$tell(6, this, null);
                break;
            case 4:
                if (started) return;
                called = false;
                onRestart();
                check("onRestart");
                begin();
                break;
        }
    }

    public final void opti$intent(Intent i) {
        onNewIntent(i);
    }

    /** A new intent for when it is shown again. */
    public final void opti$later(Intent i) {
        next = i;
    }

    /** Hands over what the activities it started have answered. */
    public final void opti$result() {
        ArrayList<Answer> l = new ArrayList<Answer>(answers);
        answers.clear();
        for (Answer a : l) {
            fragments.unsaved();
            if (a.to != null) a.to.onActivityResult(a.code, a.result, a.data);
            else onActivityResult(a.code, a.result, a.data);
        }
    }

    public final Bundle opti$save() {
        Bundle b = new Bundle();
        onSaveInstanceState(b);
        app.opti$tell(5, this, b);
        return b;
    }

    /** What goes to the next instance as it is. */
    public final Object opti$keep() {
        moving = recreating;
        if (!moving) return null;
        Keep k = new Keep();
        k.own = onRetainNonConfigurationInstance();
        k.loaders = loaders;
        return k;
    }

    private boolean recreating;

    final boolean opti$moving() {
        return moving;
    }

    public final Activity opti$caller() {
        return caller;
    }

    public final void opti$caller(Activity old, Activity now) {
        if (caller == old) caller = now;
    }

    public final int opti$request() {
        return request;
    }

    /** The fragment whose startActivityForResult is on its way. */
    private Fragment asking;

    final void opti$startFor(Fragment f, Intent i, int code) {
        while (f.parent != null && code < 0) f = f.parent;
        asking = code < 0 ? null : f;
        Host.start(i, this, code);
    }

    final void opti$ask(final Fragment f, final String[] names, final int code) {
        final int[] r = new int[names.length];
        for (int i = 0; i < r.length; i++) r[i] = checkSelfPermission(names[i]);
        handler.post(new Runnable() {
            public void run() {
                if (f != null) f.onRequestPermissionsResult(code, names, r);
                else onRequestPermissionsResult(code, names, r);
            }
        });
    }

    // --- what apps override ---

    protected void onCreate(Bundle saved) {
        called = true;
        if (saved != null) fragments.restore(saved.getParcelable(FRAGMENTS));
        fragments.to(Fragment.CREATED);
    }

    public void onCreate(Bundle saved, android.os.PersistableBundle b) {
        onCreate(saved);
    }

    protected void onPostCreate(Bundle saved) {}

    protected void onStart() {
        called = true;
    }

    protected void onRestart() {
        called = true;
    }

    protected void onResume() {
        called = true;
    }

    protected void onPostResume() {}

    protected void onPause() {
        called = true;
    }

    protected void onUserLeaveHint() {}

    protected void onStop() {
        called = true;
    }

    protected void onDestroy() {
        called = true;
    }

    protected void onSaveInstanceState(Bundle out) {
        out.putBundle(VIEWS, window.saveHierarchyState());
        android.os.Parcelable f = fragments.save();
        if (f != null) out.putParcelable(FRAGMENTS, f);
        saveDialogs(out);
    }

    protected void onRestoreInstanceState(Bundle saved) {
        window.restoreHierarchyState(saved.getBundle(VIEWS));
        restoreDialogs(saved);
    }

    protected void onNewIntent(Intent i) {}
    protected void onActivityResult(int request, int result, Intent data) {}
    public void onActivityReenter(int result, Intent data) {}
    public void onRequestPermissionsResult(int code, String[] names, int[] results) {}
    public void onAttachFragment(Fragment f) {}
    public void onConfigurationChanged(Configuration c) {}
    public void onLowMemory() {}
    public void onTrimMemory(int level) {}
    public void onUserInteraction() {}
    public void onContentChanged() {}
    public void onWindowAttributesChanged(WindowManager.LayoutParams p) {}
    public void onWindowFocusChanged(boolean on) {}
    public void onAttachedToWindow() {}
    public void onDetachedFromWindow() {}
    public void onEnterAnimationComplete() {}
    public void onMultiWindowModeChanged(boolean on) {}
    public void onPictureInPictureModeChanged(boolean on) {}
    protected void onTitleChanged(CharSequence s, int color) {}
    protected void onChildTitleChanged(Activity a, CharSequence s) {}

    public CharSequence onCreateDescription() {
        return null;
    }

    public void onProvideAssistData(Bundle b) {}

    public Object onRetainNonConfigurationInstance() {
        return null;
    }

    public Object getLastNonConfigurationInstance() {
        return kept == null ? null : kept.own;
    }

    // --- keys and touches ---

    public void onBackPressed() {
        if (bar != null && bar.toolbar().hasExpandedActionView()) bar.toolbar().collapseActionView();
        else if (!fragments.back()) finish();
    }

    public boolean onTouchEvent(MotionEvent e) {
        if (!finishThroughOutside || !window.opti$outside(e)) return false;
        finish();
        return true;
    }

    private boolean finishThroughOutside;

    public void setFinishOnTouchOutside(boolean on) {
        finishThroughOutside = on;
    }

    public boolean dispatchTouchEvent(MotionEvent e) {
        return window.superDispatchTouchEvent(e) || onTouchEvent(e);
    }

    public boolean dispatchKeyEvent(KeyEvent e) {
        if (e.getKeyCode() == KeyEvent.KEYCODE_BACK && e.getAction() == KeyEvent.ACTION_UP && window.opti$endMode()) return true;
        return window.superDispatchKeyEvent(e) || e.dispatch(this);
    }

    public boolean dispatchKeyShortcutEvent(KeyEvent e) {
        return onKeyShortcut(e.getKeyCode(), e);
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

    public boolean onTrackballEvent(MotionEvent e) {
        return false;
    }

    public boolean onGenericMotionEvent(MotionEvent e) {
        return false;
    }

    public boolean onKeyShortcut(int code, KeyEvent e) {
        return false;
    }

    public boolean onKeyDown(int code, KeyEvent e) {
        tracking = code == KeyEvent.KEYCODE_BACK;
        return tracking;
    }

    public boolean onKeyLongPress(int code, KeyEvent e) {
        return false;
    }

    public boolean onKeyMultiple(int code, int n, KeyEvent e) {
        return false;
    }

    public boolean onKeyUp(int code, KeyEvent e) {
        // Only if the key went down here, too.
        boolean back = code == KeyEvent.KEYCODE_BACK && tracking;
        tracking = false;
        if (back) onBackPressed();
        if (code == KeyEvent.KEYCODE_MENU) openOptionsMenu();
        return back || code == KeyEvent.KEYCODE_MENU;
    }

    public final void setDefaultKeyMode(int mode) {}
    public void takeKeyEvents(boolean on) {}

    // --- content ---

    public void setContentView(int layout) {
        window.setContentView(layout);
        ready();
    }

    public void setContentView(View v) {
        window.setContentView(v);
        ready();
    }

    public void setContentView(View v, ViewGroup.LayoutParams p) {
        window.setContentView(v, p);
        ready();
    }

    public void addContentView(View v, ViewGroup.LayoutParams p) {
        window.addContentView(v, p);
        ready();
    }

    /** The action bar comes with the content. */
    private void ready() {
        if (bar != null || window.opti$bar() == null) return;
        use(window.opti$bar());
        if (info.parentActivityName != null) bar.setDisplayHomeAsUpEnabled(true);
        opti$menuStale();
    }

    private void use(Bar b) {
        bar = b;
        b.owner(new Menus.Owner() {
            public boolean picked(MenuItem i) {
                return onMenuItemSelected(Window.FEATURE_OPTIONS_PANEL, i);
            }
        });
        b.onUp = new Runnable() {
            public void run() {
                onMenuItemSelected(Window.FEATURE_OPTIONS_PANEL, new Menus(Activity.this, null).add(0, android.R.id.home, 0, ""));
            }
        };
    }

    public View findViewById(int id) {
        return window.findViewById(id);
    }

    public final View requireViewById(int id) {
        View v = findViewById(id);
        if (v == null) throw new IllegalArgumentException("ID does not reference a View inside this Activity");
        return v;
    }

    /** One for all, as an activity may set a factory of its own on it. */
    public final LayoutInflater opti$inflater() {
        if (inflater == null) {
            inflater = new LayoutInflater(this) {
                protected View opti$fallback(View parent, String name, Context c, AttributeSet a) {
                    View v = Activity.this.onCreateView(parent, name, c, a);
                    return v != null ? v : name.equals("fragment") ? fragments.inflate(c, a, parent) : null;
                }

                public LayoutInflater cloneInContext(Context c) {
                    return new LayoutInflater(this, c) {
                        protected View opti$fallback(View parent, String name, Context c, AttributeSet a) {
                            View v = Activity.this.onCreateView(parent, name, c, a);
                            return v != null ? v : name.equals("fragment") ? fragments.inflate(c, a, parent) : null;
                        }
                    };
                }
            };
        }
        return inflater;
    }

    public View onCreateView(String name, Context c, AttributeSet a) {
        return null;
    }

    public View onCreateView(View parent, String name, Context c, AttributeSet a) {
        return onCreateView(name, c, a);
    }

    public LayoutInflater getLayoutInflater() {
        return opti$inflater();
    }

    public Window getWindow() {
        return window;
    }

    public WindowManager getWindowManager() {
        return (WindowManager) getSystemService(WINDOW_SERVICE);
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
    public final void setProgressBarVisibility(boolean on) {}
    public final void setProgressBarIndeterminateVisibility(boolean on) {}
    public final void setProgressBarIndeterminate(boolean on) {}
    public final void setProgress(int v) {}
    public final void setSecondaryProgress(int v) {}

    public View getCurrentFocus() {
        return window.getCurrentFocus();
    }

    public void setTitle(CharSequence t) {
        title = t;
        window.setTitle(t);
        if (bar != null) bar.setTitle(t);
        onTitleChanged(t, titleColor);
    }

    public void setTitle(int id) {
        setTitle(getText(id));
    }

    public void setTitleColor(int c) {
        titleColor = c;
        window.setTitleColor(c);
    }

    public final int getTitleColor() {
        return titleColor;
    }

    public final CharSequence getTitle() {
        return title;
    }

    protected void onApplyThemeResource(Resources.Theme t, int id, boolean first) {
        super.onApplyThemeResource(t, id, first);
    }

    // The screen stays upright.
    public void setRequestedOrientation(int o) {
        orientation = o;
    }

    public int getRequestedOrientation() {
        return orientation;
    }

    public void setVisible(boolean on) {
        window.getDecorView().setVisibility(on ? View.VISIBLE : View.INVISIBLE);
    }

    public boolean hasWindowFocus() {
        return window.getDecorView().hasWindowFocus();
    }

    // --- action bar and menus ---

    public ActionBar getActionBar() {
        if (bar == null) ready();
        return bar;
    }

    public void setActionBar(Toolbar t) {
        if (window.opti$bar() != null) throw new IllegalStateException("This Activity already has an action bar supplied by the window decor.");
        if (t == null) {
            bar = null;
            return;
        }
        Bar b = new Bar(this, t);
        if (b.getTitle() == null) b.setTitle(title);
        use(b);
        opti$menuStale();
    }

    public MenuInflater getMenuInflater() {
        return new MenuInflater(bar != null ? bar.getThemedContext() : this);
    }

    public void invalidateOptionsMenu() {
        opti$menuStale();
    }

    /** Fills the menu once what is going on is over. */
    final void opti$menuStale() {
        if (stale || !resumed) return;
        stale = true;
        handler.post(new Runnable() {
            public void run() {
                stale = false;
                if (destroyed || bar == null) return;
                Menu m = bar.menu();
                m.clear();
                if (onCreatePanelMenu(Window.FEATURE_OPTIONS_PANEL, m)) onPreparePanel(Window.FEATURE_OPTIONS_PANEL, null, m);
                else m.clear();
            }
        });
    }

    public View onCreatePanelView(int feature) {
        return null;
    }

    public boolean onCreatePanelMenu(int feature, Menu m) {
        if (feature != Window.FEATURE_OPTIONS_PANEL) return false;
        boolean on = onCreateOptionsMenu(m);
        fragments.createMenu(m, getMenuInflater());
        return on || m.size() > 0;
    }

    public boolean onPreparePanel(int feature, View v, Menu m) {
        if (feature != Window.FEATURE_OPTIONS_PANEL || m == null) return true;
        boolean on = onPrepareOptionsMenu(m);
        fragments.prepareMenu(m);
        return on;
    }

    public boolean onMenuOpened(int feature, Menu m) {
        return true;
    }

    public boolean onMenuItemSelected(int feature, MenuItem i) {
        if (feature == Window.FEATURE_CONTEXT_MENU) return onContextItemSelected(i) || fragments.picked(i, true);
        if (onOptionsItemSelected(i) || fragments.picked(i, false)) return true;
        return i.getItemId() == android.R.id.home && info.parentActivityName != null && onNavigateUp();
    }

    public void onPanelClosed(int feature, Menu m) {
        if (feature == Window.FEATURE_CONTEXT_MENU) onContextMenuClosed(m);
        else if (feature == Window.FEATURE_OPTIONS_PANEL) onOptionsMenuClosed(m);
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

    public void openOptionsMenu() {
        if (bar != null) {
            bar.toolbar().showOverflowMenu();
            return;
        }
        // Without a bar the menu shows in the middle.
        ownMenu = new Menus(this, new Menus.Owner() {
            public boolean picked(MenuItem i) {
                return onMenuItemSelected(Window.FEATURE_OPTIONS_PANEL, i);
            }
        });
        if (!onCreatePanelMenu(Window.FEATURE_OPTIONS_PANEL, ownMenu) || !onPreparePanel(Window.FEATURE_OPTIONS_PANEL, null, ownMenu) || !ownMenu.hasVisibleItems()) return;
        final Menus m = ownMenu;
        m.dialog(new Runnable() {
            public void run() {
                onPanelClosed(Window.FEATURE_OPTIONS_PANEL, m);
            }
        });
    }

    public void closeOptionsMenu() {
        if (bar != null) bar.toolbar().hideOverflowMenu();
        if (ownMenu != null) ownMenu.close();
    }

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

    public void closeContextMenu() {}

    public boolean onContextItemSelected(MenuItem i) {
        return false;
    }

    public void onContextMenuClosed(Menu m) {}

    public ActionMode startActionMode(ActionMode.Callback c) {
        ActionMode m = onWindowStartingActionMode(c);
        return m != null ? m : window.opti$mode(c);
    }

    public ActionMode startActionMode(ActionMode.Callback c, int type) {
        return startActionMode(c);
    }

    public ActionMode onWindowStartingActionMode(ActionMode.Callback c) {
        return null;
    }

    public void onActionModeStarted(ActionMode m) {}
    public void onActionModeFinished(ActionMode m) {}

    public boolean onSearchRequested() {
        return false;
    }

    public void startSearch(String query, boolean select, Bundle data, boolean global) {}
    public void triggerSearch(String query, Bundle data) {}

    public boolean onNavigateUp() {
        Intent up = getParentActivityIntent();
        if (up == null) return false;
        if (shouldUpRecreateTask(up)) startActivity(up);
        finish();
        return true;
    }

    public Intent getParentActivityIntent() {
        return info.parentActivityName == null ? null : new Intent().setClassName(this, info.parentActivityName);
    }

    /** Whether the parent is not below this one. */
    public boolean shouldUpRecreateTask(Intent up) {
        return caller == null;
    }

    public boolean navigateUpTo(Intent up) {
        startActivity(up.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP));
        finish();
        return true;
    }

    // --- dialogs by number ---

    private static final class Managed {
        Dialog dialog;
        Bundle args;
    }

    private SparseArray<Managed> dialogs;

    private ArrayList<Dialog> managed() {
        ArrayList<Dialog> l = new ArrayList<Dialog>();
        for (int i = 0; dialogs != null && i < dialogs.size(); i++) l.add(dialogs.valueAt(i).dialog);
        return l;
    }

    @Deprecated
    protected Dialog onCreateDialog(int id) {
        return null;
    }

    @Deprecated
    protected Dialog onCreateDialog(int id, Bundle args) {
        return onCreateDialog(id);
    }

    @Deprecated
    protected void onPrepareDialog(int id, Dialog d) {
        d.setOwnerActivity(this);
    }

    @Deprecated
    protected void onPrepareDialog(int id, Dialog d, Bundle args) {
        onPrepareDialog(id, d);
    }

    public final void showDialog(int id) {
        showDialog(id, null);
    }

    public final boolean showDialog(int id, Bundle args) {
        if (dialogs == null) dialogs = new SparseArray<Managed>();
        Managed m = dialogs.get(id);
        if (m == null) {
            m = new Managed();
            m.dialog = onCreateDialog(id, args);
            if (m.dialog == null) return false;
            dialogs.put(id, m);
        }
        m.args = args;
        onPrepareDialog(id, m.dialog, args);
        m.dialog.show();
        return true;
    }

    public final void dismissDialog(int id) {
        Managed m = dialogs == null ? null : dialogs.get(id);
        if (m == null) throw new IllegalArgumentException("no dialog with id " + id + " was ever shown via Activity#showDialog");
        m.dialog.dismiss();
    }

    public final void removeDialog(int id) {
        Managed m = dialogs == null ? null : dialogs.get(id);
        if (m == null) return;
        m.dialog.dismiss();
        dialogs.remove(id);
    }

    private void saveDialogs(Bundle out) {
        if (dialogs == null || dialogs.size() == 0) return;
        int[] ids = new int[dialogs.size()];
        Bundle b = new Bundle();
        for (int i = 0; i < ids.length; i++) {
            Managed m = dialogs.valueAt(i);
            ids[i] = dialogs.keyAt(i);
            b.putBundle("state" + ids[i], m.dialog.onSaveInstanceState());
            b.putBundle("args" + ids[i], m.args);
        }
        b.putIntArray("ids", ids);
        out.putBundle(DIALOGS, b);
    }

    private void restoreDialogs(Bundle saved) {
        Bundle b = saved.getBundle(DIALOGS);
        if (b == null) return;
        dialogs = new SparseArray<Managed>();
        for (int id : b.getIntArray("ids")) {
            Managed m = new Managed();
            m.args = b.getBundle("args" + id);
            m.dialog = onCreateDialog(id, m.args);
            if (m.dialog == null) continue;
            dialogs.put(id, m);
            onPrepareDialog(id, m.dialog, m.args);
            m.dialog.onRestoreInstanceState(b.getBundle("state" + id));
        }
    }

    // --- parts ---

    public FragmentManager getFragmentManager() {
        return fragments;
    }

    private LoaderManagerImpl getLoaderManagerImpl(boolean on) {
        if (loaders == null) loaders = new LoaderManagerImpl(on);
        return loaders;
    }

    public LoaderManager getLoaderManager() {
        return getLoaderManagerImpl(started);
    }

    public final Cursor managedQuery(Uri u, String[] columns, String where, String[] args, String order) {
        Cursor c = getContentResolver().query(u, columns, where, args, order);
        if (c != null) startManagingCursor(c);
        return c;
    }

    @Deprecated
    public void startManagingCursor(Cursor c) {}

    @Deprecated
    public void stopManagingCursor(Cursor c) {}

    // --- life ---

    public Intent getIntent() {
        return intent;
    }

    public void setIntent(Intent i) {
        intent = i;
    }

    public final Application getApplication() {
        return app;
    }

    public final boolean isChild() {
        return false;
    }

    public final Activity getParent() {
        return null;
    }

    public ComponentName getComponentName() {
        return new ComponentName(getPackageName(), info == null ? getClass().getName() : info.name);
    }

    public String getLocalClassName() {
        String n = getComponentName().getClassName(), p = getPackageName();
        return n.startsWith(p + ".") ? n.substring(p.length() + 1) : n;
    }

    public ComponentName getCallingActivity() {
        return caller == null || request < 0 ? null : caller.getComponentName();
    }

    public String getCallingPackage() {
        return caller == null || request < 0 ? null : getPackageName();
    }

    public Uri getReferrer() {
        return null;
    }

    public SharedPreferences getPreferences(int mode) {
        return getSharedPreferences(getLocalClassName(), mode);
    }

    public void startActivity(Intent i) {
        startActivity(i, null);
    }

    public void startActivity(Intent i, Bundle options) {
        if (options != null) startActivityForResult(i, -1, options);
        else startActivityForResult(i, -1);
    }

    public void startActivityForResult(Intent i, int code) {
        startActivityForResult(i, code, null);
    }

    public void startActivityForResult(Intent i, int code, Bundle options) {
        asking = null;
        Host.start(i, this, code);
    }

    public boolean startActivityIfNeeded(Intent i, int code) {
        startActivityForResult(i, code);
        return true;
    }

    public boolean startNextMatchingActivity(Intent i) {
        return false;
    }

    public void startActivityFromFragment(Fragment f, Intent i, int code) {
        opti$startFor(f, i, code);
    }

    public void startIntentSenderForResult(IntentSender s, int code, Intent i, int mask, int values, int extra) throws IntentSender.SendIntentException {
        s.sendIntent(this, code, i, null, null);
    }

    public void startIntentSenderForResult(IntentSender s, int code, Intent i, int mask, int values, int extra, Bundle options) throws IntentSender.SendIntentException {
        s.sendIntent(this, code, i, null, null);
    }

    public PendingIntent createPendingResult(int code, Intent i, int flags) {
        return null;
    }

    public final void requestPermissions(String[] names, int code) {
        opti$ask(null, names, code);
    }

    public boolean shouldShowRequestPermissionRationale(String name) {
        return false;
    }

    public final void setResult(int r) {
        setResult(r, null);
    }

    public final void setResult(int r, Intent data) {
        result = r;
        resultData = data;
    }

    public void finish() {
        if (finishing) return;
        finishing = true;
        if (request >= 0 && caller != null) {
            Answer a = new Answer();
            a.code = request;
            a.result = result;
            a.data = resultData;
            a.to = startedBy;
            caller.answers.add(a);
        }
        Host.finish(this);
    }

    public void finishActivity(int code) {}

    public void finishAffinity() {
        opti.Native.finish();
    }

    public void finishAfterTransition() {
        finish();
    }

    public void finishAndRemoveTask() {
        finishAffinity();
    }

    public boolean isFinishing() {
        return finishing;
    }

    public boolean isDestroyed() {
        return destroyed;
    }

    public boolean isChangingConfigurations() {
        return moving;
    }

    public int getChangingConfigurations() {
        return 0;
    }

    public void recreate() {
        handler.post(new Runnable() {
            public void run() {
                Host.recreate(Activity.this);
            }
        });
    }

    /** From opti.Host, before it asks what to keep. */
    public final void opti$recreating() {
        recreating = true;
    }

    public boolean isTaskRoot() {
        return caller == null;
    }

    public int getTaskId() {
        return 1;
    }

    public boolean moveTaskToBack(boolean any) {
        opti.Native.finish();
        return true;
    }

    public void setTaskDescription(ActivityManager.TaskDescription d) {}
    public void overridePendingTransition(int in, int out) {}
    public void reportFullyDrawn() {}
    public void setImmersive(boolean on) {}
    public final void setVolumeControlStream(int s) {}
    public final void setMediaController(android.media.session.MediaController c) {}
    public void postponeEnterTransition() {}
    public void startPostponedEnterTransition() {}
    public void setEnterSharedElementCallback(SharedElementCallback c) {}
    public void setExitSharedElementCallback(SharedElementCallback c) {}
    public void startLockTask() {}
    public void stopLockTask() {}
    public void setShowWhenLocked(boolean on) {}
    public void setTurnScreenOn(boolean on) {}
    public void enterPictureInPictureMode() {}
    public void showLockTaskEscapeMessage() {}

    public boolean isImmersive() {
        return false;
    }

    public final int getVolumeControlStream() {
        return android.media.AudioManager.USE_DEFAULT_STREAM_TYPE;
    }

    public boolean isInMultiWindowMode() {
        return false;
    }

    public boolean isInPictureInPictureMode() {
        return false;
    }

    public boolean isVoiceInteraction() {
        return false;
    }

    public boolean showAssist(Bundle b) {
        return false;
    }

    public boolean requestVisibleBehind(boolean on) {
        return false;
    }

    public Object getSystemService(String name) {
        return name.equals(LAYOUT_INFLATER_SERVICE) ? opti$inflater() : super.getSystemService(name);
    }

    public final void runOnUiThread(Runnable r) {
        if (Looper.getMainLooper().isCurrentThread()) r.run();
        else handler.post(r);
    }

    public void dump(String prefix, java.io.FileDescriptor f, java.io.PrintWriter w, String[] args) {}
}
