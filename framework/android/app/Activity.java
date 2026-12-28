package android.app;

import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.ContextThemeWrapper;
import android.view.KeyEvent;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.FrameLayout;
import opti.Host;
import opti.Theme;

public class Activity extends ContextThemeWrapper implements KeyEvent.Callback {
    public static final int RESULT_CANCELED = 0, RESULT_OK = -1, RESULT_FIRST_USER = 1;

    private Intent intent;
    private FrameLayout content;
    private Window window;
    private CharSequence title = "";
    private boolean finishing, changing;
    private int result = RESULT_CANCELED, request = -1;
    private Intent resultData;
    private Activity caller;

    // --- for opti.Host ---

    public final void opti$start(Context base, Intent i, Activity from, int code) {
        attachBaseContext(base);
        intent = i;
        caller = from;
        request = code;
        content = new FrameLayout(this);
        content.setId(android.R.id.content);
        content.setBackgroundColor(Theme.BACKGROUND);
        window = new Window(content);
        onCreate(null);
        onStart();
        onPostCreate(null);
    }

    /** 0 resume, 1 pause, 2 stop, 3 destroy, 4 restart */
    public final void opti$step(int step) {
        switch (step) {
            case 0:
                onResume();
                onWindowFocusChanged(true);
                break;
            case 1:
                onWindowFocusChanged(false);
                onPause();
                break;
            case 2:
                onStop();
                break;
            case 3:
                onDestroy();
                if (request >= 0 && caller != null) caller.onActivityResult(request, result, resultData);
                break;
            case 4:
                onRestart();
                onStart();
                break;
        }
    }

    // --- what apps override ---

    protected void onCreate(Bundle saved) {}
    protected void onPostCreate(Bundle saved) {}
    protected void onStart() {}
    protected void onRestart() {}
    protected void onResume() {}
    protected void onPause() {}
    protected void onStop() {}
    protected void onDestroy() {}
    protected void onSaveInstanceState(Bundle out) {}
    protected void onRestoreInstanceState(Bundle saved) {}
    protected void onNewIntent(Intent i) {}
    protected void onActivityResult(int request, int result, Intent data) {}
    public void onWindowFocusChanged(boolean on) {}
    public void onConfigurationChanged(android.content.res.Configuration c) {}
    public void onLowMemory() {}

    public void onBackPressed() {
        finish();
    }

    public boolean onTouchEvent(MotionEvent e) {
        return false;
    }

    public boolean dispatchTouchEvent(MotionEvent e) {
        return content.dispatchTouchEvent(e) || onTouchEvent(e);
    }

    public boolean onKeyDown(int code, KeyEvent e) {
        return false;
    }

    public boolean onKeyUp(int code, KeyEvent e) {
        return false;
    }

    // --- content ---

    public void setContentView(int layout) {
        content.removeAllViews();
        getLayoutInflater().inflate(layout, content);
    }

    public void setContentView(View v) {
        setContentView(v, new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
    }

    public void setContentView(View v, ViewGroup.LayoutParams p) {
        content.removeAllViews();
        content.addView(v, p);
    }

    public void addContentView(View v, ViewGroup.LayoutParams p) {
        content.addView(v, p);
    }

    public View findViewById(int id) {
        return content.findViewById(id);
    }

    public LayoutInflater getLayoutInflater() {
        return LayoutInflater.from(this);
    }

    public Window getWindow() {
        return window;
    }

    public WindowManager getWindowManager() {
        return (WindowManager) getSystemService(WINDOW_SERVICE);
    }

    public final boolean requestWindowFeature(int f) {
        return true;
    }

    public View getCurrentFocus() {
        return Host.focus();
    }

    public void setTitle(CharSequence t) {
        title = t;
    }

    public void setTitle(int id) {
        setTitle(getString(id));
    }

    public final CharSequence getTitle() {
        return title;
    }

    // The screen stays upright.
    public void setRequestedOrientation(int o) {}

    // --- life ---

    public Intent getIntent() {
        return intent;
    }

    public void setIntent(Intent i) {
        intent = i;
    }

    public final Application getApplication() {
        return (Application) getApplicationContext();
    }

    public ComponentName getComponentName() {
        return new ComponentName(this, getClass());
    }

    public String getLocalClassName() {
        return getClass().getName();
    }

    public SharedPreferences getPreferences(int mode) {
        return getSharedPreferences(getLocalClassName(), mode);
    }

    public void startActivity(Intent i) {
        startActivityForResult(i, -1);
    }

    public void startActivityForResult(Intent i, int code) {
        Host.start(i, this, code);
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
        Host.finish(this);
    }

    public void finishAffinity() {
        opti.Native.finish();
    }

    public boolean isFinishing() {
        return finishing;
    }

    public boolean isDestroyed() {
        return finishing;
    }

    public void recreate() {}

    public void overridePendingTransition(int in, int out) {}

    public final void runOnUiThread(Runnable r) {
        if (Looper.getMainLooper().isCurrentThread()) r.run();
        else new Handler(Looper.getMainLooper()).post(r);
    }
}
