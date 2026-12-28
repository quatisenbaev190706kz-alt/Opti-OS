package android.app;

import android.view.View;

public abstract class FragmentTransaction {
    public static final int TRANSIT_NONE = 0, TRANSIT_UNSET = -1, TRANSIT_FRAGMENT_OPEN = 0x1001, TRANSIT_FRAGMENT_CLOSE = 0x2002, TRANSIT_FRAGMENT_FADE = 0x1003, TRANSIT_ENTER_MASK = 0x1000, TRANSIT_EXIT_MASK = 0x2000;

    public abstract FragmentTransaction add(Fragment f, String tag);
    public abstract FragmentTransaction add(int container, Fragment f);
    public abstract FragmentTransaction add(int container, Fragment f, String tag);
    public abstract FragmentTransaction replace(int container, Fragment f);
    public abstract FragmentTransaction replace(int container, Fragment f, String tag);
    public abstract FragmentTransaction remove(Fragment f);
    public abstract FragmentTransaction hide(Fragment f);
    public abstract FragmentTransaction show(Fragment f);
    public abstract FragmentTransaction detach(Fragment f);
    public abstract FragmentTransaction attach(Fragment f);
    public abstract boolean isEmpty();
    public abstract FragmentTransaction setCustomAnimations(int in, int out);
    public abstract FragmentTransaction setCustomAnimations(int in, int out, int popIn, int popOut);
    public abstract FragmentTransaction setTransition(int t);
    public abstract FragmentTransaction setTransitionStyle(int style);
    public abstract FragmentTransaction addSharedElement(View v, String name);
    public abstract FragmentTransaction addToBackStack(String name);
    public abstract boolean isAddToBackStackAllowed();
    public abstract FragmentTransaction disallowAddToBackStack();
    public abstract FragmentTransaction setBreadCrumbTitle(int id);
    public abstract FragmentTransaction setBreadCrumbTitle(CharSequence s);
    public abstract FragmentTransaction setBreadCrumbShortTitle(int id);
    public abstract FragmentTransaction setBreadCrumbShortTitle(CharSequence s);
    public abstract FragmentTransaction setPrimaryNavigationFragment(Fragment f);
    public abstract FragmentTransaction setReorderingAllowed(boolean on);
    public abstract FragmentTransaction runOnCommit(Runnable r);
    public abstract int commit();
    public abstract int commitAllowingStateLoss();
    public abstract void commitNow();
    public abstract void commitNowAllowingStateLoss();
}
