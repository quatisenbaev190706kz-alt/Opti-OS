package android.view;

import android.content.Context;
import android.content.res.TypedArray;
import android.graphics.Rect;
import android.graphics.drawable.Drawable;
import android.net.Uri;
import android.os.Bundle;
import android.view.accessibility.AccessibilityEvent;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import opti.Host;
import opti.Layer;
import opti.Theme;

/** What an activity or a dialog draws into. The bars belong to the system and lie outside. */
public class Window {
    public static final int FEATURE_OPTIONS_PANEL = 0, FEATURE_NO_TITLE = 1, FEATURE_PROGRESS = 2, FEATURE_LEFT_ICON = 3, FEATURE_RIGHT_ICON = 4, FEATURE_INDETERMINATE_PROGRESS = 5, FEATURE_CONTEXT_MENU = 6;
    public static final int FEATURE_CUSTOM_TITLE = 7, FEATURE_ACTION_BAR = 8, FEATURE_ACTION_BAR_OVERLAY = 9, FEATURE_ACTION_MODE_OVERLAY = 10, FEATURE_SWIPE_TO_DISMISS = 11, FEATURE_CONTENT_TRANSITIONS = 12, FEATURE_ACTIVITY_TRANSITIONS = 13;
    public static final int ID_ANDROID_CONTENT = android.R.id.content, PROGRESS_START = 0, PROGRESS_END = 10000, PROGRESS_VISIBILITY_ON = -1, PROGRESS_VISIBILITY_OFF = -2, PROGRESS_INDETERMINATE_ON = -3, PROGRESS_INDETERMINATE_OFF = -4;
    public static final String NAVIGATION_BAR_BACKGROUND_TRANSITION_NAME = "android:navigation:background", STATUS_BAR_BACKGROUND_TRANSITION_NAME = "android:status:background";

    public interface Callback {
        boolean dispatchKeyEvent(KeyEvent e);
        boolean dispatchKeyShortcutEvent(KeyEvent e);
        boolean dispatchTouchEvent(MotionEvent e);
        boolean dispatchTrackballEvent(MotionEvent e);
        boolean dispatchGenericMotionEvent(MotionEvent e);
        boolean dispatchPopulateAccessibilityEvent(AccessibilityEvent e);
        View onCreatePanelView(int feature);
        boolean onCreatePanelMenu(int feature, Menu m);
        boolean onPreparePanel(int feature, View v, Menu m);
        boolean onMenuOpened(int feature, Menu m);
        boolean onMenuItemSelected(int feature, MenuItem i);
        void onWindowAttributesChanged(WindowManager.LayoutParams p);
        void onContentChanged();
        void onWindowFocusChanged(boolean on);
        void onAttachedToWindow();
        void onDetachedFromWindow();
        void onPanelClosed(int feature, Menu m);
        boolean onSearchRequested();
        ActionMode onWindowStartingActionMode(ActionMode.Callback c);
        void onActionModeStarted(ActionMode m);
        void onActionModeFinished(ActionMode m);

        default boolean onSearchRequested(SearchEvent e) {
            return onSearchRequested();
        }

        default ActionMode onWindowStartingActionMode(ActionMode.Callback c, int type) {
            return onWindowStartingActionMode(c);
        }
    }

    /** The root of everything in the window. */
    private final class Decor extends FrameLayout {
        Decor(Context c) {
            super(c);
        }

        public boolean dispatchTouchEvent(MotionEvent e) {
            return callback != null ? callback.dispatchTouchEvent(e) : super.dispatchTouchEvent(e);
        }

        boolean touch(MotionEvent e) {
            return super.dispatchTouchEvent(e);
        }

        public boolean dispatchKeyEvent(KeyEvent e) {
            return callback != null ? callback.dispatchKeyEvent(e) : super.dispatchKeyEvent(e);
        }

        boolean key(KeyEvent e) {
            return super.dispatchKeyEvent(e);
        }

        public void opti$attached(boolean on) {
            super.opti$attached(on);
            if (callback == null) return;
            if (on) callback.onAttachedToWindow();
            else callback.onDetachedFromWindow();
        }

        protected void onMeasure(int w, int h) {
            super.onMeasure(w, h);
            // A dialog that is only as wide as it needs to be still has to look like one.
            int least = Host.width * 9 / 10;
            if (floating && MeasureSpec.getMode(w) == MeasureSpec.AT_MOST && getMeasuredWidth() < least) super.onMeasure(MeasureSpec.makeMeasureSpec(least, MeasureSpec.EXACTLY), h);
        }

        public boolean showContextMenuForChild(View v) {
            final opti.Menus m = new opti.Menus(v.getContext(), new opti.Menus.Owner() {
                public boolean picked(MenuItem i) {
                    return callback != null && callback.onMenuItemSelected(FEATURE_CONTEXT_MENU, i);
                }
            });
            v.createContextMenu(m);
            if (!m.hasVisibleItems()) return false;
            m.dialog(new Runnable() {
                public void run() {
                    if (callback != null) callback.onPanelClosed(FEATURE_CONTEXT_MENU, m);
                }
            });
            return true;
        }

        public ActionMode startActionModeForChild(View v, ActionMode.Callback c) {
            ActionMode m = callback == null ? null : callback.onWindowStartingActionMode(c);
            return m != null ? m : opti$mode(c);
        }
    }

    private final Context context;
    private final boolean dialog;
    private final WindowManager.LayoutParams params = new WindowManager.LayoutParams();
    private Callback callback;
    private Decor decor;
    private Layer layer;
    private LinearLayout column;
    private FrameLayout content;
    private TextView title;
    private opti.Bar bar;
    private opti.Mode mode;
    private int features;
    private boolean floating, sized;
    private CharSequence text = "";
    private Drawable background;
    private boolean ownBackground;

    public Window(Context c) {
        this(c, false);
    }

    /** For Activity and Dialog. */
    public Window(Context c, boolean dialog) {
        context = c;
        this.dialog = dialog;
    }

    // --- for the framework ---

    public Layer opti$layer() {
        if (layer != null) return layer;
        getDecorView();
        layer = new Layer(decor, params, new Layer.Events() {
            public boolean touch(MotionEvent e) {
                return decor.dispatchTouchEvent(e);
            }

            public boolean key(KeyEvent e) {
                return decor.dispatchKeyEvent(e);
            }

            public void focus(boolean on) {
                if (callback != null) callback.onWindowFocusChanged(on);
            }
        });
        return layer;
    }

    /** Whether what is below has to be drawn, too. */
    public boolean opti$clear() {
        return Theme.flag(context, android.R.attr.windowIsTranslucent, false) || Theme.flag(context, android.R.attr.windowIsFloating, false);
    }

    /** The action bar, or null. */
    public opti.Bar opti$bar() {
        getDecorView();
        return bar;
    }

    /** A bar of actions in place of the usual one. */
    public ActionMode opti$mode(ActionMode.Callback c) {
        getDecorView();
        if (mode != null) mode.finish();
        final opti.Mode m = new opti.Mode(context, c);
        if (!c.onCreateActionMode(m, m.getMenu())) return null;
        mode = m;
        column.addView(m.view(), 0);
        if (bar != null) bar.opti$covered(true);
        m.onEnd = new Runnable() {
            public void run() {
                mode = null;
                column.removeView(m.view());
                if (bar != null) bar.opti$covered(false);
                if (callback != null) callback.onActionModeFinished(m);
            }
        };
        m.invalidate();
        if (callback != null) callback.onActionModeStarted(m);
        return m;
    }

    /** Whether there was a mode for the back key to end. */
    public boolean opti$endMode() {
        if (mode == null) return false;
        mode.finish();
        return true;
    }

    private boolean has(int feature) {
        return (features & 1 << feature) != 0;
    }

    private void install() {
        if (decor != null) return;
        floating = Theme.flag(context, android.R.attr.windowIsFloating, false);
        boolean bare = has(FEATURE_NO_TITLE) || Theme.flag(context, android.R.attr.windowNoTitle, false);
        boolean withBar = !bare && !floating && (has(FEATURE_ACTION_BAR) || has(FEATURE_ACTION_BAR_OVERLAY) || Theme.flag(context, android.R.attr.windowActionBar, false));
        boolean over = has(FEATURE_ACTION_BAR_OVERLAY) || Theme.flag(context, android.R.attr.windowActionBarOverlay, false);
        decor = new Decor(context);
        column = new LinearLayout(context);
        column.setOrientation(LinearLayout.VERTICAL);
        content = new FrameLayout(context);
        content.setId(android.R.id.content);
        int tall = floating ? ViewGroup.LayoutParams.WRAP_CONTENT : ViewGroup.LayoutParams.MATCH_PARENT;
        if (withBar) {
            bar = new opti.Bar(context);
            bar.setTitle(text);
            column.addView(bar.view());
        } else if (!bare) {
            title = new TextView(context);
            Theme t = Theme.of(context);
            title.setText(text);
            title.setSingleLine(true);
            title.setEllipsize(android.text.TextUtils.TruncateAt.END);
            title.setTextColor(t.text);
            title.setTextSize(floating ? 20 : 14);
            title.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
            int side = Theme.px(floating ? 24 : 8), high = Theme.px(floating ? 18 : 4);
            title.setPadding(side, high, side, floating ? 0 : high);
            if (!floating) title.setBackgroundColor(t.button);
            if (floating && text.length() == 0) title.setVisibility(View.GONE);
            column.addView(title, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        }
        if (withBar && over) {
            decor.addView(content, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, tall));
            decor.addView(column, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        } else {
            column.addView(content, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, floating ? tall : 0, 1));
            decor.addView(column, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, tall));
        }
        if (!ownBackground) background = opti.Drawables.attr(context, android.R.attr.windowBackground);
        decor.setBackground(background);
        if (floating && !sized) params.width = params.height = ViewGroup.LayoutParams.WRAP_CONTENT;
        if (floating && params.gravity == 0) params.gravity = Gravity.CENTER;
        if (Theme.flag(context, android.R.attr.backgroundDimEnabled, floating && dialog)) {
            params.flags |= WindowManager.LayoutParams.FLAG_DIM_BEHIND;
            if (params.dimAmount == 1) params.dimAmount = 0.6f;
        }
        if (Theme.flag(context, android.R.attr.windowFullscreen, false)) params.flags |= WindowManager.LayoutParams.FLAG_FULLSCREEN;
    }

    // --- content ---

    public final Context getContext() {
        return context;
    }

    public final Callback getCallback() {
        return callback;
    }

    public void setCallback(Callback c) {
        callback = c;
    }

    public final TypedArray getWindowStyle() {
        return context.obtainStyledAttributes(new int[0]);
    }

    public View getDecorView() {
        install();
        return decor;
    }

    public final View peekDecorView() {
        return decor;
    }

    public View getCurrentFocus() {
        return decor == null ? null : decor.findFocus();
    }

    public LayoutInflater getLayoutInflater() {
        return LayoutInflater.from(context);
    }

    public View findViewById(int id) {
        return getDecorView().findViewById(id);
    }

    public void setContentView(int layout) {
        install();
        content.removeAllViews();
        LayoutInflater.from(context).inflate(layout, content);
        if (callback != null) callback.onContentChanged();
    }

    public void setContentView(View v) {
        setContentView(v, new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
    }

    public void setContentView(View v, ViewGroup.LayoutParams p) {
        install();
        content.removeAllViews();
        content.addView(v, p);
        if (callback != null) callback.onContentChanged();
    }

    public void addContentView(View v, ViewGroup.LayoutParams p) {
        install();
        content.addView(v, p);
        if (callback != null) callback.onContentChanged();
    }

    public boolean superDispatchTouchEvent(MotionEvent e) {
        return decor.touch(e);
    }

    public boolean superDispatchKeyEvent(KeyEvent e) {
        return decor.key(e);
    }

    public boolean superDispatchKeyShortcutEvent(KeyEvent e) {
        return false;
    }

    public boolean superDispatchTrackballEvent(MotionEvent e) {
        return false;
    }

    public boolean superDispatchGenericMotionEvent(MotionEvent e) {
        return false;
    }

    public final boolean isActive() {
        return decor != null && Host.isFront(decor);
    }

    public boolean isFloating() {
        return Theme.flag(context, android.R.attr.windowIsFloating, false);
    }

    public Bundle saveHierarchyState() {
        android.util.SparseArray<android.os.Parcelable> s = new android.util.SparseArray<android.os.Parcelable>();
        if (content != null) content.saveHierarchyState(s);
        Bundle b = new Bundle();
        b.putSparseParcelableArray("android:views", s);
        return b;
    }

    public void restoreHierarchyState(Bundle b) {
        android.util.SparseArray<android.os.Parcelable> s = b == null ? null : b.<android.os.Parcelable>getSparseParcelableArray("android:views");
        if (s != null && content != null) content.restoreHierarchyState(s);
    }

    public void closeAllPanels() {}

    // --- looks ---

    public void setTitle(CharSequence s) {
        text = s == null ? "" : s;
        params.setTitle(text);
        if (bar != null) bar.setTitle(text);
        if (title == null) return;
        title.setText(text);
        title.setVisibility(floating && text.length() == 0 ? View.GONE : View.VISIBLE);
    }

    public void setTitleColor(int c) {
        if (title != null) title.setTextColor(c);
    }

    public boolean requestFeature(int f) {
        if (decor != null) throw new android.util.AndroidRuntimeException("requestFeature() must be called before adding content");
        features |= 1 << f;
        return true;
    }

    public boolean hasFeature(int f) {
        return has(f);
    }

    protected final int getFeatures() {
        return features;
    }

    /** A layout of the application's own in place of the title. */
    public void setFeatureInt(int f, int value) {
        if (f != FEATURE_CUSTOM_TITLE || title == null || value == 0) return;
        int at = column.indexOfChild(title);
        if (at < 0) return;
        column.removeViewAt(at);
        FrameLayout box = new FrameLayout(context);
        box.setBackgroundColor(Theme.of(context).button);
        box.setPadding(Theme.px(8), Theme.px(4), Theme.px(8), Theme.px(4));
        LayoutInflater.from(context).inflate(value, box);
        column.addView(box, at, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
    }

    private void icon(Drawable d, boolean left) {
        getDecorView();
        if (title == null) return;
        if (d != null) d.setBounds(0, 0, Theme.px(24), Theme.px(24));
        title.setCompoundDrawablePadding(Theme.px(8));
        title.setCompoundDrawables(left ? d : title.getCompoundDrawables()[0], null, left ? title.getCompoundDrawables()[2] : d, null);
    }

    public void setFeatureDrawableResource(int f, int id) {
        setFeatureDrawable(f, id == 0 ? null : context.getDrawable(id));
    }

    public void setFeatureDrawable(int f, Drawable d) {
        if (f == FEATURE_LEFT_ICON || f == FEATURE_RIGHT_ICON) icon(d, f == FEATURE_LEFT_ICON);
    }

    public void setFeatureDrawableUri(int f, Uri u) {}
    public void setFeatureDrawableAlpha(int f, int alpha) {}
    public void setChildDrawable(int f, Drawable d) {}
    public void setChildInt(int f, int v) {}

    public void setIcon(int id) {}
    public void setLogo(int id) {}

    public void setBackgroundDrawable(Drawable d) {
        background = d;
        ownBackground = true;
        if (decor == null) return;
        decor.setPadding(0, 0, 0, 0);
        decor.setBackground(d);
    }

    public void setBackgroundDrawableResource(int id) {
        setBackgroundDrawable(id == 0 ? null : context.getDrawable(id));
    }

    // --- place and manners ---

    public WindowManager getWindowManager() {
        return (WindowManager) context.getSystemService(Context.WINDOW_SERVICE);
    }

    public final WindowManager.LayoutParams getAttributes() {
        return params;
    }

    private void changed() {
        if (callback != null) callback.onWindowAttributesChanged(params);
        if (decor != null) decor.requestLayout();
        if (layer != null) Host.front();
    }

    public void setAttributes(WindowManager.LayoutParams p) {
        if (p != params) params.copyFrom(p);
        sized = true;
        changed();
    }

    public void setLayout(int w, int h) {
        params.width = w;
        params.height = h;
        sized = true;
        changed();
    }

    public void setGravity(int g) {
        params.gravity = g;
        changed();
    }

    public void setType(int t) {
        params.type = t;
    }

    public void setFormat(int f) {
        params.format = f;
    }

    public void setFlags(int flags, int mask) {
        params.flags = params.flags & ~mask | flags & mask;
        changed();
    }

    public void addFlags(int flags) {
        setFlags(flags, flags);
    }

    public void clearFlags(int flags) {
        setFlags(0, flags);
    }

    public void setDimAmount(float v) {
        params.dimAmount = v;
        changed();
    }

    public void setSoftInputMode(int mode) {
        params.softInputMode = mode;
    }

    public void setWindowAnimations(int id) {
        params.windowAnimations = id;
    }

    // The bars keep the colours of the system.
    public void setStatusBarColor(int c) {}
    public void setNavigationBarColor(int c) {}

    public int getStatusBarColor() {
        return 0xff000000;
    }

    public int getNavigationBarColor() {
        return 0xff000000;
    }

    public void setUiOptions(int o) {}
    public void setVolumeControlStream(int s) {}

    public int getVolumeControlStream() {
        return android.media.AudioManager.USE_DEFAULT_STREAM_TYPE;
    }

    public void setLocalFocus(boolean focused, boolean touch) {}
    public void setSustainedPerformanceMode(boolean on) {}
    public void setClipToOutline(boolean on) {}
    public void setElevation(float v) {}
    public void setAllowEnterTransitionOverlap(boolean on) {}
    public void setAllowReturnTransitionOverlap(boolean on) {}

    /** Whether a touch is meant for what is outside of a dialog. */
    public boolean opti$outside(MotionEvent e) {
        if (e.getAction() == MotionEvent.ACTION_OUTSIDE) return true;
        Rect r = new Rect(0, 0, decor.getWidth(), decor.getHeight());
        // The margin of the background is not part of it.
        Rect p = new Rect();
        if (background != null && background.getPadding(p)) r.set(p.left, p.top, r.right - p.right, r.bottom - p.bottom);
        return e.getAction() == MotionEvent.ACTION_DOWN && !r.contains((int) e.getX(), (int) e.getY());
    }
}
