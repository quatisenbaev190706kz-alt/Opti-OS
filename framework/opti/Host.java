package opti;

import android.app.Activity;
import android.app.Application;
import android.content.ActivityNotFoundException;
import android.content.ComponentName;
import android.content.Context;
import android.content.ContextWrapper;
import android.content.Intent;
import android.content.pm.ActivityInfo;
import android.graphics.Canvas;
import android.graphics.Rect;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import java.util.ArrayList;

/** What crates/dexvm/src/host.rs calls: starts activities and passes them frames and input. */
public final class Host {
    private static final int[] KEYS = {
        KeyEvent.KEYCODE_ENTER, KeyEvent.KEYCODE_DEL, KeyEvent.KEYCODE_FORWARD_DEL, KeyEvent.KEYCODE_DPAD_LEFT, KeyEvent.KEYCODE_DPAD_RIGHT,
        KeyEvent.KEYCODE_DPAD_UP, KeyEvent.KEYCODE_DPAD_DOWN, KeyEvent.KEYCODE_TAB, KeyEvent.KEYCODE_ESCAPE};

    /** An activity and what lies above it; its own window comes first. */
    private static final class Shown {
        final Activity activity;
        final String name;
        final ArrayList<Layer> layers = new ArrayList<Layer>();

        Shown(Activity a, String name) {
            activity = a;
            this.name = name;
        }
    }

    public static int width, height;
    /** Whether the finger was used last, not the keys. */
    public static boolean touching = true;
    private static final ArrayList<Shown> stack = new ArrayList<Shown>();
    private static final Canvas canvas = new Canvas();
    private static final Handler handler = new Handler(Looper.getMainLooper());
    private static Application app;
    private static View focus;
    private static Layer front, touched;
    private static boolean layout = true, dirty, keyboard, visible = true, placing, dark;
    private static final ArrayList<View> late = new ArrayList<View>();
    private static String language;
    private static long downTime;

    private Host() {}

    static Application app() {
        return app;
    }

    // --- from the system ---

    static void launch(String name, int w, int h) {
        width = w;
        height = h;
        dark = Native.dark();
        language = Native.language();
        String own = Native.application();
        app = own == null ? new Application() : (Application) make(own);
        app.opti$attach(new Base(null));
        Parts.providers();
        app.onCreate();
        push(name, new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER).setComponent(new ComponentName(Native.packageName(), name)), null, -1, null);
    }

    static int frame(int w, int h) {
        if (w != width || h != height) {
            width = w;
            height = h;
            layout = true;
            for (Shown s : stack) for (Layer l : s.layers) l.view.requestLayout();
        }
        if (dark != Native.dark() || !language.equals(Native.language())) changed();
        Looper.run();
        if (stack.isEmpty()) return -1;
        // The ones below show through.
        int from = stack.size() - 1;
        while (from > 0 && stack.get(from).activity.getWindow().opti$clear()) from--;
        // Layout may ask for layout again; a few rounds settle everything reasonable.
        for (int i = 0; i < 4 && layout; i++) {
            layout = false;
            placing = true;
            for (int k = from; k < stack.size(); k++) for (Layer l : new ArrayList<Layer>(stack.get(k).layers)) place(l);
            placing = false;
            ArrayList<View> again = new ArrayList<View>(late);
            late.clear();
            for (View v : again) v.requestLayout();
            for (Layer l : new ArrayList<Layer>(stack.get(stack.size() - 1).layers)) l.view.getViewTreeObserver().dispatchOnGlobalLayout();
            if (stack.isEmpty()) return -1;
        }
        settle();
        dirty = false;
        boolean wait = false;
        for (int k = Math.min(from, stack.size() - 1); k < stack.size(); k++) for (Layer l : new ArrayList<Layer>(stack.get(k).layers)) wait |= l.view.getViewTreeObserver().dispatchOnPreDraw();
        canvas.opti$begin(w, h);
        for (int k = Math.min(from, stack.size() - 1); k >= 0 && k < stack.size(); k++) {
            for (Layer l : new ArrayList<Layer>(stack.get(k).layers)) {
                if (l.view.getVisibility() != View.VISIBLE) continue;
                if (l.has(WindowManager.LayoutParams.FLAG_DIM_BEHIND)) canvas.drawColor((int) (l.params.dimAmount * 255) << 24);
                l.view.opti$render(canvas);
                l.view.getViewTreeObserver().dispatchOnDraw();
            }
        }
        int idle = Looper.idle();
        return wait || dirty || layout ? idle < 0 ? 16 : Math.min(16, idle) : idle;
    }

    /** Where the first focus of a new window goes, and the keyboard with it. */
    private static void settle() {
        Layer l = front;
        if (l == null || l.settled) return;
        l.settled = true;
        if (focus == null) l.view.requestFocus();
        int state = l.params.softInputMode & WindowManager.LayoutParams.SOFT_INPUT_MASK_STATE;
        if (state >= WindowManager.LayoutParams.SOFT_INPUT_STATE_VISIBLE) keyboard(true);
    }

    private static int spec(int size, int room) {
        return size == WindowManager.LayoutParams.WRAP_CONTENT ? View.MeasureSpec.makeMeasureSpec(room, View.MeasureSpec.AT_MOST)
            : View.MeasureSpec.makeMeasureSpec(size == WindowManager.LayoutParams.MATCH_PARENT ? room : size, View.MeasureSpec.EXACTLY);
    }

    private static void place(Layer l) {
        WindowManager.LayoutParams p = l.params;
        if (l.view.getVisibility() == View.GONE) return;
        l.view.measure(spec(p.width, width), spec(p.height, height));
        Rect r = new Rect();
        int w = l.view.getMeasuredWidth(), h = l.view.getMeasuredHeight();
        Gravity.apply(p.gravity, w, h, new Rect(0, 0, width, height), p.x + (int) (p.horizontalMargin * width), p.y + (int) (p.verticalMargin * height), r);
        if (!l.has(WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS)) r.offsetTo(Math.max(0, Math.min(r.left, width - w)), Math.max(0, Math.min(r.top, height - h)));
        l.view.layout(r.left, r.top, r.right, r.bottom);
    }

    /** The colours or the language of the system are not what they were. */
    private static void changed() {
        dark = Native.dark();
        language = Native.language();
        Theme.forget();
        Xml.forget();
        Drawables.forget();
        java.util.Locale.setDefault(new java.util.Locale(language));
        android.content.res.Configuration c = new android.content.res.Configuration(app.getResources().getConfiguration());
        app.onConfigurationChanged(c);
        for (Shown s : new ArrayList<Shown>(stack)) recreate(s.activity);
    }

    static void touch(int action, float x, float y) {
        long now = SystemClock.uptimeMillis();
        touching = true;
        Shown s = top();
        if (s == null) return;
        if (action == MotionEvent.ACTION_DOWN) {
            downTime = now;
            touched = null;
            s.activity.onUserInteraction();
            for (int i = s.layers.size() - 1; i >= 0 && touched == null; i--) {
                Layer l = s.layers.get(i);
                if (l.has(WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE) || l.view.getVisibility() != View.VISIBLE) continue;
                boolean in = x >= l.view.getLeft() && x < l.view.getRight() && y >= l.view.getTop() && y < l.view.getBottom();
                // One that takes the focus takes all touches, too, unless it says otherwise.
                if (in || !l.has(WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL | WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE)) touched = l;
                else if (l.has(WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH)) send(l, MotionEvent.ACTION_OUTSIDE, now, x, y);
            }
        }
        Layer l = touched;
        if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) touched = null;
        if (l != null) send(l, action, now, x, y);
    }

    private static void send(Layer l, int action, long now, float x, float y) {
        MotionEvent e = MotionEvent.obtain(downTime, now, action, x, y, 0);
        e.offsetLocation(-l.view.getLeft(), -l.view.getTop());
        l.touch(e);
    }

    static void text(String s) {
        if (focus != null && focus.opti$typed(s)) return;
        for (int i = 0; i < s.length(); i++) {
            char c = Character.toUpperCase(s.charAt(i));
            int code = c >= 'A' && c <= 'Z' ? 29 + c - 'A' : c >= '0' && c <= '9' ? 7 + c - '0' : c == ' ' ? KeyEvent.KEYCODE_SPACE : 0;
            if (code != 0) press(code);
        }
    }

    static void key(int k) {
        press(KEYS[k]);
    }

    /** Pressed and let go, as the front window sees it. */
    private static void press(int code) {
        Layer l = front;
        if (l == null) return;
        long now = SystemClock.uptimeMillis();
        if (focus != null && focus.dispatchKeyEventPreIme(new KeyEvent(now, now, KeyEvent.ACTION_DOWN, code, 0))) return;
        for (int action = 0; action < 2 && (front == l || action == 0); action++) {
            boolean done = l.key(new KeyEvent(now, now, action, code, 0));
            if (done || action == 1) continue;
            int d = code == KeyEvent.KEYCODE_DPAD_DOWN ? View.FOCUS_DOWN : code == KeyEvent.KEYCODE_DPAD_UP ? View.FOCUS_UP : code == KeyEvent.KEYCODE_DPAD_LEFT ? View.FOCUS_LEFT
                : code == KeyEvent.KEYCODE_DPAD_RIGHT ? View.FOCUS_RIGHT : code == KeyEvent.KEYCODE_TAB ? View.FOCUS_FORWARD : 0;
            if (d == 0) continue;
            touching = false;
            View v = focus == null ? null : focus.focusSearch(d);
            if (v != null) v.requestFocus(d);
            else if (focus == null) l.view.requestFocus(d);
            return;
        }
    }

    static void back() {
        press(KeyEvent.KEYCODE_BACK);
    }

    static void resume() {
        if (visible || stack.isEmpty()) return;
        visible = true;
        Activity a = top().activity;
        a.opti$step(4);
        a.opti$step(0);
        front();
        dirty = true;
    }

    static void pause() {
        if (!visible || stack.isEmpty()) return;
        visible = false;
        front();
        Activity a = top().activity;
        a.opti$step(1);
        a.opti$step(2);
        app.onTrimMemory(android.content.ComponentCallbacks2.TRIM_MEMORY_UI_HIDDEN);
    }

    // --- activities ---

    private static Shown top() {
        return stack.isEmpty() ? null : stack.get(stack.size() - 1);
    }

    private static Shown of(Activity a) {
        for (Shown s : stack) if (s.activity == a) return s;
        return null;
    }

    public static ComponentName shown() {
        return stack.isEmpty() ? null : top().activity.getComponentName();
    }

    public static ArrayList<ComponentName> services() {
        ArrayList<ComponentName> l = new ArrayList<ComponentName>();
        for (String s : Parts.running()) l.add(new ComponentName(Native.packageName(), s));
        return l;
    }

    /** The activity a context belongs to, or null. */
    public static Activity activity(Context c) {
        while (c instanceof ContextWrapper) {
            if (c instanceof Activity) return (Activity) c;
            c = ((ContextWrapper) c).getBaseContext();
        }
        return null;
    }

    static Object make(String name) {
        try {
            return Class.forName(name).newInstance();
        } catch (ReflectiveOperationException e) {
            throw new RuntimeException("Unable to instantiate " + name, e);
        }
    }

    /** What an application gets that asks for no theme. */
    static int defaultTheme(int own) {
        if (own != 0) return own;
        int sdk = Packages.app().targetSdkVersion;
        return sdk < 11 ? android.R.style.Theme : sdk < 14 ? android.R.style.Theme_Holo : Native.dark() ? android.R.style.Theme_DeviceDefault : android.R.style.Theme_DeviceDefault_Light_DarkActionBar;
    }

    private static ActivityInfo info(String name) {
        Packages.Part p = Packages.find("activity", name);
        if (p != null) return (ActivityInfo) p.info;
        ActivityInfo i = new ActivityInfo();
        i.packageName = Native.packageName();
        i.name = name;
        i.applicationInfo = Packages.app();
        return i;
    }

    private static void push(String name, Intent i, Activity from, int code, Bundle saved) {
        Shown old = top();
        if (old != null && visible) old.activity.opti$step(1);
        open(name, i, from, code, saved, stack.size());
        if (old != null && visible && stack.contains(old) && old != top()) {
            old.activity.opti$step(2);
            // As with FLAG_ACTIVITY_NO_HISTORY.
            if ((old.activity.getIntent().getFlags() & Intent.FLAG_ACTIVITY_NO_HISTORY) != 0) old.activity.finish();
        }
    }

    /** Makes an activity and shows it at a place in the stack. */
    private static Shown open(String name, Intent i, Activity from, int code, Bundle saved, int at) {
        ActivityInfo info = info(name);
        Activity a = (Activity) make(info.targetActivity != null ? info.targetActivity : name);
        Shown s = new Shown(a, name);
        stack.add(at, s);
        a.opti$start(new Base(a), info, i, from, code, saved);
        layout = true;
        // onCreate may already have finished it.
        if (a.isFinishing()) return s;
        Layer l = a.getWindow().opti$layer();
        l.owner = a;
        l.params.softInputMode |= info.softInputMode;
        s.layers.add(0, l);
        if (at == stack.size() - 1 && visible) a.opti$step(0);
        l.view.opti$attached(true);
        front();
        return s;
    }

    public static void start(Intent i, final Activity from, final int code) {
        if (Intent.ACTION_CHOOSER.equals(i.getAction())) i = i.getParcelableExtra(Intent.EXTRA_INTENT);
        ArrayList<Packages.Match> l = Packages.match("activity", i, true);
        if (l.isEmpty()) {
            throw new ActivityNotFoundException(i.getComponent() == null ? "No Activity found to handle " + i
                : "Unable to find explicit activity class " + i.getComponent().toShortString() + "; have you declared this activity in your AndroidManifest.xml?");
        }
        final String name = l.get(0).part.name;
        final Intent to = new Intent(i);
        if (to.getComponent() == null) to.setComponent(new ComponentName(Native.packageName(), name));
        final int mode = info(name).launchMode;
        handler.post(new Runnable() {
            public void run() {
                if (!again(name, to, from, code, mode)) push(name, to, from, code, null);
            }
        });
    }

    /** Uses the instance that is there, if the intent or the manifest wants that. */
    private static boolean again(String name, Intent i, Activity from, int code, int mode) {
        boolean single = mode >= ActivityInfo.LAUNCH_SINGLE_TASK, clear = single || (i.getFlags() & Intent.FLAG_ACTIVITY_CLEAR_TOP) != 0;
        boolean top = mode != ActivityInfo.LAUNCH_MULTIPLE || (i.getFlags() & Intent.FLAG_ACTIVITY_SINGLE_TOP) != 0;
        if ((i.getFlags() & Intent.FLAG_ACTIVITY_CLEAR_TASK) != 0) {
            ArrayList<Shown> old = new ArrayList<Shown>(stack);
            push(name, i, null, code, null);
            for (Shown s : old) s.activity.finish();
            return true;
        }
        for (int k = stack.size() - 1; k >= 0; k--) {
            Shown s = stack.get(k);
            if (!s.name.equals(name) || s.activity.isFinishing()) continue;
            boolean first = k == stack.size() - 1;
            if ((i.getFlags() & Intent.FLAG_ACTIVITY_REORDER_TO_FRONT) != 0 && !first) {
                top().activity.opti$step(1);
                Shown old = top();
                stack.remove(s);
                stack.add(s);
                renew(s, i);
                old.activity.opti$step(2);
                return true;
            }
            if (first && top) {
                s.activity.opti$step(1);
                s.activity.opti$intent(i);
                s.activity.opti$step(0);
                return true;
            }
            if (!clear) return false;
            for (int n = stack.size() - 1; n > k; n--) stack.get(n).activity.finish();
            if (!top) {
                s.activity.finish();
                return false;
            }
            s.activity.opti$later(i);
            return true;
        }
        return false;
    }

    private static void renew(Shown s, Intent i) {
        s.activity.opti$intent(i);
        s.activity.opti$step(4);
        s.activity.opti$step(0);
        layout = true;
        front();
    }

    public static void finish(final Activity a) {
        handler.post(new Runnable() {
            public void run() {
                Shown s = of(a);
                if (s == null) return;
                boolean top = s == top();
                if (top && visible) a.opti$step(1);
                stack.remove(s);
                if (stack.isEmpty()) {
                    Native.finish();
                } else if (top) {
                    Activity b = top().activity;
                    if (visible) b.opti$step(4);
                    b.opti$result();
                    if (visible) b.opti$step(0);
                }
                end(s);
                front();
                layout = true;
            }
        });
        dirty = true;
    }

    private static void end(Shown s) {
        for (Layer l : new ArrayList<Layer>(s.layers)) l.view.opti$attached(false);
        s.layers.clear();
        s.activity.opti$step(2);
        s.activity.opti$step(3);
        Parts.drop(s.activity);
    }

    /** A new instance in the place of this one, with its state. */
    public static void recreate(Activity a) {
        Shown s = of(a);
        if (s == null || a.isFinishing()) return;
        int at = stack.indexOf(s);
        if (s == top() && visible) a.opti$step(1);
        Bundle b = a.opti$save();
        a.opti$recreating();
        Object kept = a.opti$keep();
        stack.remove(s);
        end(s);
        Activity.opti$kept = kept;
        Shown n = open(s.name, a.getIntent(), a.opti$caller(), a.opti$request(), b, at);
        Activity.opti$kept = null;
        // What was started by the old one answers to the new one.
        for (Shown o : stack) o.activity.opti$caller(a, n.activity);
        if (at < stack.size() - 1) n.activity.opti$step(2);
    }

    // --- layers ---

    public static void open(Layer l) {
        Shown s = l.owner == null ? null : of(l.owner);
        if (s == null) s = top();
        if (s == null || l.owner != null && l.owner.isFinishing()) throw new WindowManager.BadTokenException("Unable to add window -- is your activity running?");
        l.owner = s.activity;
        s.layers.add(l);
        l.view.requestLayout();
        l.view.opti$attached(true);
        front();
        layout = dirty = true;
    }

    /** Above the activity that a context belongs to. */
    public static void open(Layer l, Context c) {
        l.owner = activity(c);
        open(l);
    }

    public static void close(Layer l) {
        Shown s = l.owner == null ? null : of(l.owner);
        if (s == null || !s.layers.remove(l)) return;
        if (touched == l) touched = null;
        l.view.opti$attached(false);
        front();
        layout = dirty = true;
    }

    static Layer layer(View v) {
        for (Shown s : stack) for (Layer l : s.layers) if (l.view == v) return l;
        return null;
    }

    /** Whether v is the root of something on the screen. */
    public static boolean shows(View v) {
        return layer(v) != null;
    }

    /** Whether v is the root of what gets the keys. */
    public static boolean isFront(View v) {
        return front != null && front.view == v;
    }

    /** Finds out who gets the keys now. */
    public static void front() {
        Layer now = null;
        Shown s = visible ? top() : null;
        if (s != null) for (Layer l : s.layers) if (l.focusable()) now = l;
        if (now == front) return;
        Layer old = front;
        View kept = focus;
        front = now;
        if (old != null) {
            setFocus(null);
            old.focus = kept;
            old.view.opti$windowFocus(false);
            old.view.getViewTreeObserver().opti$window(false);
            if (old.events != null) old.events.focus(false);
        }
        if (now == null || now != front) return;
        View f = now.focus;
        now.focus = null;
        if (f != null && f.getRootView() == now.view) setFocus(f);
        now.view.opti$windowFocus(true);
        now.view.getViewTreeObserver().opti$window(true);
        if (now.events != null) now.events.focus(true);
    }

    // --- from the views ---

    public static void invalidate() {
        dirty = true;
        if (!Looper.getMainLooper().isCurrentThread()) Native.wake();
    }

    public static void requestLayout(View v) {
        if (!Looper.getMainLooper().isCurrentThread()) {
            if (shows(v.getRootView())) throw new CalledFromWrongThreadException("Only the original thread that created a view hierarchy can touch its views.");
            return;
        }
        if (placing) late.add(v);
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
        if (v != null && focus == v) v.opti$focusChanged(true);
        if (v != null && focus == v && v.getParent() != null) v.getParent().requestChildFocus(v, v);
        if (focus == null || !focus.onCheckIsTextEditor()) keyboard(false);
        View any = v != null ? v : old;
        if (any.isAttachedToWindow()) any.getViewTreeObserver().opti$focus(old, v);
    }

    public static boolean keyboardShown() {
        return keyboard;
    }

    public static void keyboard(boolean on) {
        on &= focus != null && focus.onCheckIsTextEditor();
        if (on != keyboard) Native.keyboard(on);
        keyboard = on;
    }
}
