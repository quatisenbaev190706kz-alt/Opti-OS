package opti;

import android.app.Activity;
import android.app.Application;
import android.app.Dialog;
import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.res.Resources;
import android.graphics.Canvas;
import android.os.Handler;
import android.os.Looper;
import android.os.Looper;
import android.os.SystemClock;
import android.os.Vibrator;
import android.view.Display;
import android.view.KeyEvent;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.view.inputmethod.InputMethodManager;
import java.util.ArrayList;

/** What crates/dexvm/src/host.rs calls: starts activities and passes them frames and input. */
public final class Host {
    private static final int[] KEYS = {
        KeyEvent.KEYCODE_ENTER, KeyEvent.KEYCODE_DEL, KeyEvent.KEYCODE_FORWARD_DEL, KeyEvent.KEYCODE_DPAD_LEFT, KeyEvent.KEYCODE_DPAD_RIGHT,
        KeyEvent.KEYCODE_DPAD_UP, KeyEvent.KEYCODE_DPAD_DOWN, KeyEvent.KEYCODE_TAB, KeyEvent.KEYCODE_ESCAPE};

    private static class Shown {
        final Activity owner;
        final Dialog dialog;
        final View view;

        Shown(Activity owner, Dialog dialog, View view) {
            this.owner = owner;
            this.dialog = dialog;
            this.view = view;
        }
    }

    public static int width, height;
    private static final ArrayList<Activity> stack = new ArrayList<Activity>();
    private static final ArrayList<Shown> dialogs = new ArrayList<Shown>();
    private static final Canvas canvas = new Canvas();
    private static final Handler handler = new Handler(Looper.getMainLooper());
    private static Application app;
    private static View focus, touched;
    private static boolean layout = true, dirty, keyboard, visible = true;
    private static long downTime;

    private Host() {}

    // --- from the system ---

    static void launch(String name, int w, int h) {
        width = w;
        height = h;
        String own = Native.application();
        app = own == null ? new Application() : (Application) make(own);
        app.opti$attach(new Base());
        app.onCreate();
        Intent i = new Intent(Intent.ACTION_MAIN);
        push(name, i, null, -1);
    }

    static int frame(int w, int h) {
        if (w != width || h != height) {
            width = w;
            height = h;
            layout = true;
        }
        Looper.run();
        Activity a = top();
        if (a == null) return -1;
        // Layout may ask for layout again; two rounds settle everything reasonable.
        for (int i = 0; i < 2 && layout; i++) {
            layout = false;
            place(root(a));
            for (Shown d : dialogs) if (d.owner == a) place(d.view);
            root(a).getViewTreeObserver().dispatchOnGlobalLayout();
        }
        dirty = false;
        canvas.opti$begin(w, h);
        root(a).opti$render(canvas);
        for (Shown d : new ArrayList<Shown>(dialogs)) if (d.owner == a) d.view.opti$render(canvas);
        int idle = Looper.idle();
        return dirty || layout ? idle < 0 ? 16 : Math.min(16, idle) : idle;
    }

    private static void place(View v) {
        v.measure(View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(height, View.MeasureSpec.EXACTLY));
        v.layout(0, 0, width, height);
    }

    static void touch(int action, float x, float y) {
        long now = SystemClock.uptimeMillis();
        if (action == MotionEvent.ACTION_DOWN) {
            downTime = now;
            View d = dialog();
            touched = d;
        }
        MotionEvent e = MotionEvent.obtain(downTime, now, action, x, y, 0);
        if (touched != null) touched.dispatchTouchEvent(e);
        else if (top() != null) top().dispatchTouchEvent(e);
    }

    static void text(String s) {
        if (focus != null && focus.opti$typed(s)) return;
        Activity a = top();
        for (int i = 0; a != null && i < s.length(); i++) {
            char c = Character.toUpperCase(s.charAt(i));
            int code = c >= 'A' && c <= 'Z' ? 29 + c - 'A' : c >= '0' && c <= '9' ? 7 + c - '0' : c == ' ' ? KeyEvent.KEYCODE_SPACE : 0;
            if (code != 0) press(code);
        }
    }

    static void key(int k) {
        press(KEYS[k]);
    }

    private static void press(int code) {
        for (int action = 0; action < 2; action++) {
            KeyEvent e = new KeyEvent(action, code);
            Activity a = top();
            boolean done = false;
            for (View v = focus; v != null && !done; v = (View) v.getParent()) done = v.dispatchKeyEvent(e);
            if (done || a == null) continue;
            if (action == 0) a.onKeyDown(code, e);
            else a.onKeyUp(code, e);
        }
    }

    static void back() {
        for (int i = dialogs.size() - 1; i >= 0; i--) {
            if (dialogs.get(i).owner != top()) continue;
            dialogs.get(i).dialog.onBackPressed();
            return;
        }
        Activity a = top();
        if (a != null) a.onBackPressed();
    }

    static void resume() {
        if (visible || top() == null) return;
        visible = true;
        top().opti$step(4);
        top().opti$step(0);
        dirty = true;
    }

    static void pause() {
        if (!visible || top() == null) return;
        visible = false;
        top().opti$step(1);
        top().opti$step(2);
    }

    // --- activities ---

    private static Activity top() {
        return stack.isEmpty() ? null : stack.get(stack.size() - 1);
    }

    private static View root(Activity a) {
        return a.getWindow().getDecorView();
    }

    private static Object make(String name) {
        try {
            return Class.forName(name).newInstance();
        } catch (ReflectiveOperationException e) {
            throw new RuntimeException("Unable to instantiate " + name, e);
        }
    }

    private static void push(String name, Intent i, Activity from, int code) {
        Activity a = (Activity) make(name), old = top();
        if (old != null) old.opti$step(1);
        setFocus(null);
        stack.add(a);
        a.opti$start(app, i, from, code);
        // onCreate may already have finished it.
        if (a.isFinishing()) return;
        root(a).opti$attached(true);
        a.opti$step(0);
        if (old != null) old.opti$step(2);
        layout = true;
    }

    public static void start(final Intent i, final Activity from, final int code) {
        if (i.getComponent() == null) throw new ActivityNotFoundException("No Activity found to handle Intent { act=" + i.getAction() + " }");
        final String name = i.getComponent().getClassName();
        handler.post(new Runnable() {
            public void run() {
                push(name, i, from, code);
            }
        });
    }

    public static void finish(final Activity a) {
        handler.post(new Runnable() {
            public void run() {
                boolean top = a == top();
                if (top) a.opti$step(1);
                stack.remove(a);
                for (int i = dialogs.size() - 1; i >= 0; i--) if (dialogs.get(i).owner == a) dialogs.remove(i);
                root(a).opti$attached(false);
                a.opti$step(2);
                a.opti$step(3);
                if (stack.isEmpty()) {
                    Native.finish();
                } else if (top) {
                    setFocus(null);
                    top().opti$step(4);
                    top().opti$step(0);
                }
                layout = true;
            }
        });
        dirty = true;
    }

    // --- dialogs ---

    private static View dialog() {
        for (int i = dialogs.size() - 1; i >= 0; i--) if (dialogs.get(i).owner == top()) return dialogs.get(i).view;
        return null;
    }

    public static void open(Dialog d, View v) {
        setFocus(null);
        dialogs.add(new Shown(top(), d, v));
        v.opti$attached(true);
        layout = true;
    }

    public static void close(View v) {
        for (int i = dialogs.size() - 1; i >= 0; i--) if (dialogs.get(i).view == v) dialogs.remove(i);
        v.opti$attached(false);
        setFocus(null);
        layout = true;
    }

    /** Whether v is the root of something on the screen. */
    public static boolean shows(View v) {
        for (Activity a : stack) if (a.getWindow() != null && root(a) == v) return true;
        for (Shown d : dialogs) if (d.view == v) return true;
        return false;
    }

    // --- from the views ---

    public static void invalidate() {
        dirty = true;
        if (!Looper.getMainLooper().isCurrentThread()) Native.wake();
    }

    public static void requestLayout(View v) {
        if (!Looper.getMainLooper().isCurrentThread() && shows(v.getRootView())) {
            throw new CalledFromWrongThreadException("Only the original thread that created a view hierarchy can touch its views.");
        }
        layout = dirty = true;
    }

    public static boolean layoutRequested() {
        return layout;
    }

    public static View focus() {
        return focus;
    }

    public static void setFocus(View v) {
        if (v == focus) return;
        View old = focus;
        focus = v;
        if (old != null) old.opti$focusChanged(false);
        if (v != null) v.opti$focusChanged(true);
        if (v == null) keyboard(false);
    }

    public static void keyboard(boolean on) {
        on &= focus != null && focus.onCheckIsTextEditor();
        if (on != keyboard) Native.keyboard(on);
        keyboard = on;
    }

    // --- the context below every activity ---

    private static class Base extends Context {
        private final Resources resources = Resources.getSystem();

        public Resources getResources() {
            return resources;
        }

        public String getPackageName() {
            return Native.packageName();
        }

        public Context getApplicationContext() {
            return app;
        }

        public SharedPreferences getSharedPreferences(String name, int mode) {
            return Prefs.open(name);
        }

        public void startActivity(Intent i) {
            start(i, top(), -1);
        }

        public Object getSystemService(String name) {
            switch (name) {
                case LAYOUT_INFLATER_SERVICE: return LayoutInflater.from(this);
                case VIBRATOR_SERVICE: return new Vibrator();
                case INPUT_METHOD_SERVICE: return new InputMethodManager();
                case CONNECTIVITY_SERVICE: return new android.net.ConnectivityManager();
                case WINDOW_SERVICE: return new Windows();
            }
            return null;
        }
    }

    private static class Windows implements WindowManager {
        public Display getDefaultDisplay() {
            return new Display();
        }

        public void addView(View v, ViewGroup.LayoutParams p) {
            throw new UnsupportedOperationException("windows of their own");
        }

        public void updateViewLayout(View v, ViewGroup.LayoutParams p) {}
        public void removeView(View v) {}
    }
}
