package android.app;

import android.content.Context;
import android.os.Bundle;
import android.view.View;

public abstract class FragmentManager {
    public static final int POP_BACK_STACK_INCLUSIVE = 1;

    public interface BackStackEntry {
        int getId();
        String getName();
        int getBreadCrumbTitleRes();
        int getBreadCrumbShortTitleRes();
        CharSequence getBreadCrumbTitle();
        CharSequence getBreadCrumbShortTitle();
    }

    public interface OnBackStackChangedListener {
        void onBackStackChanged();
    }

    public abstract static class FragmentLifecycleCallbacks {
        public void onFragmentPreAttached(FragmentManager m, Fragment f, Context c) {}
        public void onFragmentAttached(FragmentManager m, Fragment f, Context c) {}
        public void onFragmentPreCreated(FragmentManager m, Fragment f, Bundle saved) {}
        public void onFragmentCreated(FragmentManager m, Fragment f, Bundle saved) {}
        public void onFragmentActivityCreated(FragmentManager m, Fragment f, Bundle saved) {}
        public void onFragmentViewCreated(FragmentManager m, Fragment f, View v, Bundle saved) {}
        public void onFragmentStarted(FragmentManager m, Fragment f) {}
        public void onFragmentResumed(FragmentManager m, Fragment f) {}
        public void onFragmentPaused(FragmentManager m, Fragment f) {}
        public void onFragmentStopped(FragmentManager m, Fragment f) {}
        public void onFragmentSaveInstanceState(FragmentManager m, Fragment f, Bundle out) {}
        public void onFragmentViewDestroyed(FragmentManager m, Fragment f) {}
        public void onFragmentDestroyed(FragmentManager m, Fragment f) {}
        public void onFragmentDetached(FragmentManager m, Fragment f) {}
    }

    public abstract FragmentTransaction beginTransaction();
    public abstract boolean executePendingTransactions();
    public abstract Fragment findFragmentById(int id);
    public abstract Fragment findFragmentByTag(String tag);
    public abstract void popBackStack();
    public abstract boolean popBackStackImmediate();
    public abstract void popBackStack(String name, int flags);
    public abstract boolean popBackStackImmediate(String name, int flags);
    public abstract void popBackStack(int id, int flags);
    public abstract boolean popBackStackImmediate(int id, int flags);
    public abstract int getBackStackEntryCount();
    public abstract BackStackEntry getBackStackEntryAt(int i);
    public abstract void addOnBackStackChangedListener(OnBackStackChangedListener l);
    public abstract void removeOnBackStackChangedListener(OnBackStackChangedListener l);
    public abstract void putFragment(Bundle b, String key, Fragment f);
    public abstract Fragment getFragment(Bundle b, String key);
    public abstract Fragment.SavedState saveFragmentInstanceState(Fragment f);
    public abstract boolean isDestroyed();
    public abstract boolean isStateSaved();
    public abstract java.util.List<Fragment> getFragments();
    public abstract void registerFragmentLifecycleCallbacks(FragmentLifecycleCallbacks c, boolean deep);
    public abstract void unregisterFragmentLifecycleCallbacks(FragmentLifecycleCallbacks c);

    public void invalidateOptionsMenu() {}
    public static void enableDebugLogging(boolean on) {}
    public void dump(String prefix, java.io.FileDescriptor f, java.io.PrintWriter w, String[] args) {}
}
