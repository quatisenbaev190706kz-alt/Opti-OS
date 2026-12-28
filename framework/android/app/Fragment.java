package android.app;

import android.animation.Animator;
import android.content.ComponentCallbacks2;
import android.content.Context;
import android.content.Intent;
import android.content.res.Configuration;
import android.content.res.Resources;
import android.os.Bundle;
import android.os.Parcel;
import android.util.AndroidRuntimeException;
import android.util.AttributeSet;
import android.view.ContextMenu;
import android.view.LayoutInflater;
import android.view.Menu;
import android.view.MenuInflater;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;

public class Fragment implements ComponentCallbacks2, View.OnCreateContextMenuListener {
    public static class InstantiationException extends AndroidRuntimeException {
        public InstantiationException(String s, Exception cause) {
            super(s, cause);
        }
    }

    public static class SavedState implements android.os.Parcelable {
        final Bundle state;

        SavedState(Bundle b) {
            state = b;
        }

        public void writeToParcel(Parcel p, int flags) {
            p.writeBundle(state);
        }
    }

    static final int NEW = 0, CREATED = 1, WITH_VIEW = 2, STARTED = 3, RESUMED = 4;

    int state = NEW;
    Bundle args, saved;
    FragmentManagerImpl manager, children;
    Activity activity;
    Fragment parent, target;
    int targetCode, id, container, animation;
    String tag;
    boolean fromLayout, added, detached, hidden, retained, removing, menu, menuShown = true, created, backStacked, stateSaved;
    boolean visibleHint = true;
    ViewGroup into;
    View view;
    LoaderManagerImpl loaders;

    public Fragment() {}

    public static Fragment instantiate(Context c, String name) {
        return instantiate(c, name, null);
    }

    public static Fragment instantiate(Context c, String name, Bundle args) {
        try {
            Fragment f = (Fragment) Class.forName(name).newInstance();
            f.args = args;
            return f;
        } catch (ReflectiveOperationException e) {
            throw new InstantiationException("Unable to instantiate fragment " + name + ": make sure class name exists, is public, and has an empty constructor that is public", e);
        }
    }

    // --- who and where ---

    public final int getId() {
        return id;
    }

    public final String getTag() {
        return tag;
    }

    public void setArguments(Bundle b) {
        if (added && isStateSaved()) throw new IllegalStateException("Fragment already active");
        args = b;
    }

    public final Bundle getArguments() {
        return args;
    }

    public final boolean isStateSaved() {
        return manager != null && manager.isStateSaved();
    }

    public void setInitialSavedState(SavedState s) {
        saved = s == null ? null : s.state;
    }

    public void setTargetFragment(Fragment f, int code) {
        target = f;
        targetCode = code;
    }

    public final Fragment getTargetFragment() {
        return target;
    }

    public final int getTargetRequestCode() {
        return targetCode;
    }

    public Context getContext() {
        return activity;
    }

    public final Activity getActivity() {
        return activity;
    }

    public final Object getHost() {
        return activity;
    }

    public final Resources getResources() {
        if (activity == null) throw new IllegalStateException("Fragment " + this + " not attached to Activity");
        return activity.getResources();
    }

    public final CharSequence getText(int id) {
        return getResources().getText(id);
    }

    public final String getString(int id) {
        return getResources().getString(id);
    }

    public final String getString(int id, Object... args) {
        return getResources().getString(id, args);
    }

    public final FragmentManager getFragmentManager() {
        return manager;
    }

    public final FragmentManager getChildFragmentManager() {
        if (children == null) {
            children = new FragmentManagerImpl(activity, this);
            children.state = Math.min(state, RESUMED);
        }
        return children;
    }

    public final Fragment getParentFragment() {
        return parent;
    }

    public final boolean isAdded() {
        return activity != null && added;
    }

    public final boolean isDetached() {
        return detached;
    }

    public final boolean isRemoving() {
        return removing;
    }

    public final boolean isInLayout() {
        return fromLayout;
    }

    public final boolean isResumed() {
        return state >= RESUMED;
    }

    public final boolean isVisible() {
        return isAdded() && !hidden && view != null && view.isAttachedToWindow() && view.getVisibility() == View.VISIBLE;
    }

    public final boolean isHidden() {
        return hidden;
    }

    public void onHiddenChanged(boolean on) {}

    public void setRetainInstance(boolean on) {
        retained = on;
    }

    public final boolean getRetainInstance() {
        return retained;
    }

    public void setHasOptionsMenu(boolean on) {
        if (menu == on) return;
        menu = on;
        if (isAdded() && !hidden) activity.invalidateOptionsMenu();
    }

    public void setMenuVisibility(boolean on) {
        if (menuShown == on) return;
        menuShown = on;
        if (menu && isAdded() && !hidden) activity.invalidateOptionsMenu();
    }

    public void setUserVisibleHint(boolean on) {
        visibleHint = on;
    }

    public boolean getUserVisibleHint() {
        return visibleHint;
    }

    public LoaderManager getLoaderManager() {
        if (loaders == null) loaders = new LoaderManagerImpl(state >= STARTED);
        return loaders;
    }

    // --- others ---

    public void startActivity(Intent i) {
        startActivity(i, null);
    }

    public void startActivity(Intent i, Bundle options) {
        startActivityForResult(i, -1, options);
    }

    public void startActivityForResult(Intent i, int code) {
        startActivityForResult(i, code, null);
    }

    public void startActivityForResult(Intent i, int code, Bundle options) {
        if (activity == null) throw new IllegalStateException("Fragment " + this + " not attached to Activity");
        activity.opti$startFor(this, i, code);
    }

    public final void requestPermissions(String[] names, int code) {
        activity.opti$ask(this, names, code);
    }

    public void onRequestPermissionsResult(int code, String[] names, int[] results) {}

    public boolean shouldShowRequestPermissionRationale(String name) {
        return false;
    }

    public void onActivityResult(int code, int result, Intent data) {}

    // --- life ---

    public LayoutInflater onGetLayoutInflater(Bundle saved) {
        return activity.getLayoutInflater().cloneInContext(activity);
    }

    public final LayoutInflater getLayoutInflater() {
        return onGetLayoutInflater(null);
    }

    @Deprecated
    public void onInflate(AttributeSet a, Bundle saved) {}

    @Deprecated
    public void onInflate(Activity c, AttributeSet a, Bundle saved) {
        onInflate(a, saved);
    }

    public void onInflate(Context c, AttributeSet a, Bundle saved) {
        onInflate((Activity) c, a, saved);
    }

    public void onAttachFragment(Fragment f) {}

    public void onAttach(Context c) {
        onAttach((Activity) c);
    }

    @Deprecated
    public void onAttach(Activity a) {}

    public Animator onCreateAnimator(int transit, boolean enter, int next) {
        return null;
    }

    public void onCreate(Bundle saved) {}

    public View onCreateView(LayoutInflater i, ViewGroup into, Bundle saved) {
        return null;
    }

    public void onViewCreated(View v, Bundle saved) {}

    public View getView() {
        return view;
    }

    public void onActivityCreated(Bundle saved) {}
    public void onViewStateRestored(Bundle saved) {}
    public void onStart() {}
    public void onResume() {}
    public void onSaveInstanceState(Bundle out) {}
    public void onConfigurationChanged(Configuration c) {}
    public void onPause() {}
    public void onStop() {}
    public void onLowMemory() {}
    public void onTrimMemory(int level) {}
    public void onDestroyView() {}
    public void onDestroy() {}
    public void onDetach() {}
    public void onPrimaryNavigationFragmentChanged(boolean on) {}
    public void onMultiWindowModeChanged(boolean on) {}
    public void onPictureInPictureModeChanged(boolean on) {}

    // --- menus ---

    public void onCreateOptionsMenu(Menu m, MenuInflater i) {}
    public void onPrepareOptionsMenu(Menu m) {}
    public void onDestroyOptionsMenu() {}

    public boolean onOptionsItemSelected(MenuItem i) {
        return false;
    }

    public void onOptionsMenuClosed(Menu m) {}

    public void onCreateContextMenu(ContextMenu m, View v, ContextMenu.ContextMenuInfo i) {
        activity.onCreateContextMenu(m, v, i);
    }

    public void registerForContextMenu(View v) {
        v.setOnCreateContextMenuListener(this);
    }

    public void unregisterForContextMenu(View v) {
        v.setOnCreateContextMenuListener(null);
    }

    public boolean onContextItemSelected(MenuItem i) {
        return false;
    }

    // Things only move with an animator here.
    public void setEnterTransition(android.transition.Transition t) {}
    public void setExitTransition(android.transition.Transition t) {}
    public void setReenterTransition(android.transition.Transition t) {}
    public void setReturnTransition(android.transition.Transition t) {}
    public void setSharedElementEnterTransition(android.transition.Transition t) {}
    public void setSharedElementReturnTransition(android.transition.Transition t) {}
    public void setAllowEnterTransitionOverlap(boolean on) {}
    public void setAllowReturnTransitionOverlap(boolean on) {}
    public void postponeEnterTransition() {}
    public void startPostponedEnterTransition() {}

    public final boolean equals(Object o) {
        return this == o;
    }

    public final int hashCode() {
        return super.hashCode();
    }

    public String toString() {
        return getClass().getSimpleName() + "{" + Integer.toHexString(System.identityHashCode(this)) + (id != 0 ? " id=0x" + Integer.toHexString(id) : "") + (tag != null ? " " + tag : "") + "}";
    }

    public void dump(String prefix, java.io.FileDescriptor f, java.io.PrintWriter w, String[] args) {}
}
