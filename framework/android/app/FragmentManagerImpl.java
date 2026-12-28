package android.app;

import android.animation.Animator;
import android.animation.AnimatorInflater;
import android.animation.AnimatorListenerAdapter;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.AttributeSet;
import android.util.SparseArray;
import android.view.Menu;
import android.view.MenuInflater;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import java.util.ArrayList;
import java.util.List;

/** The fragments of an activity or of another fragment. */
final class FragmentManagerImpl extends FragmentManager {
    private static final int ADD = 1, REMOVE = 2, HIDE = 3, SHOW = 4, DETACH = 5, ATTACH = 6;

    private static final class Op {
        final int what;
        final Fragment f;
        int in, out, popIn, popOut;

        Op(int what, Fragment f) {
            this.what = what;
            this.f = f;
        }
    }

    private final class Record extends FragmentTransaction implements BackStackEntry, Runnable {
        final ArrayList<Op> ops = new ArrayList<Op>();
        final ArrayList<Integer> replaces = new ArrayList<Integer>();
        String name;
        boolean stacked, allowed = true, committed;
        int in, out, popIn, popOut, index = -1, transit;
        CharSequence title, shortTitle;
        int titleId, shortTitleId;
        Runnable after;

        private Record op(int what, Fragment f) {
            Op o = new Op(what, f);
            o.in = in;
            o.out = out;
            o.popIn = popIn;
            o.popOut = popOut;
            ops.add(o);
            return this;
        }

        public FragmentTransaction add(Fragment f, String tag) {
            return add(0, f, tag);
        }

        public FragmentTransaction add(int container, Fragment f) {
            return add(container, f, null);
        }

        public FragmentTransaction add(int container, Fragment f, String tag) {
            if (tag != null) {
                if (f.tag != null && !tag.equals(f.tag)) throw new IllegalStateException("Can't change tag of fragment " + f + ": was " + f.tag + " now " + tag);
                f.tag = tag;
            }
            if (container != 0) {
                if (f.id != 0 && f.id != container) throw new IllegalStateException("Can't change container ID of fragment " + f + ": was " + f.id + " now " + container);
                f.container = f.id = container;
            }
            return op(ADD, f);
        }

        public FragmentTransaction replace(int container, Fragment f) {
            return replace(container, f, null);
        }

        public FragmentTransaction replace(int container, Fragment f, String tag) {
            if (container == 0) throw new IllegalArgumentException("Must use non-zero containerViewId");
            // Which ones have to go is known only when it runs.
            replaces.add(ops.size());
            return add(container, f, tag);
        }

        public FragmentTransaction remove(Fragment f) {
            return op(REMOVE, f);
        }

        public FragmentTransaction hide(Fragment f) {
            return op(HIDE, f);
        }

        public FragmentTransaction show(Fragment f) {
            return op(SHOW, f);
        }

        public FragmentTransaction detach(Fragment f) {
            return op(DETACH, f);
        }

        public FragmentTransaction attach(Fragment f) {
            return op(ATTACH, f);
        }

        public boolean isEmpty() {
            return ops.isEmpty();
        }

        public FragmentTransaction setCustomAnimations(int in, int out) {
            return setCustomAnimations(in, out, 0, 0);
        }

        public FragmentTransaction setCustomAnimations(int in, int out, int popIn, int popOut) {
            this.in = in;
            this.out = out;
            this.popIn = popIn;
            this.popOut = popOut;
            return this;
        }

        public FragmentTransaction setTransition(int t) {
            transit = t;
            return this;
        }

        public FragmentTransaction setTransitionStyle(int style) {
            return this;
        }

        public FragmentTransaction addSharedElement(View v, String name) {
            return this;
        }

        public FragmentTransaction addToBackStack(String name) {
            if (!allowed) throw new IllegalStateException("This FragmentTransaction is not allowed to be added to the back stack.");
            this.name = name;
            stacked = true;
            return this;
        }

        public boolean isAddToBackStackAllowed() {
            return allowed;
        }

        public FragmentTransaction disallowAddToBackStack() {
            allowed = false;
            return this;
        }

        public FragmentTransaction setBreadCrumbTitle(int id) {
            titleId = id;
            title = null;
            return this;
        }

        public FragmentTransaction setBreadCrumbTitle(CharSequence s) {
            title = s;
            return this;
        }

        public FragmentTransaction setBreadCrumbShortTitle(int id) {
            shortTitleId = id;
            return this;
        }

        public FragmentTransaction setBreadCrumbShortTitle(CharSequence s) {
            shortTitle = s;
            return this;
        }

        public FragmentTransaction setPrimaryNavigationFragment(Fragment f) {
            return this;
        }

        public FragmentTransaction setReorderingAllowed(boolean on) {
            return this;
        }

        public FragmentTransaction runOnCommit(Runnable r) {
            after = r;
            return this;
        }

        private int commit(boolean lossy, boolean now) {
            if (committed) throw new IllegalStateException("commit already called");
            if (!lossy && saved) throw new IllegalStateException("Can not perform this action after onSaveInstanceState");
            if (over) throw new IllegalStateException("Activity has been destroyed");
            committed = true;
            if (now) {
                run();
                return -1;
            }
            if (stacked) index = nextIndex++;
            enqueue(this);
            return index;
        }

        public int commit() {
            return commit(false, false);
        }

        public int commitAllowingStateLoss() {
            return commit(true, false);
        }

        public void commitNow() {
            commit(false, true);
        }

        public void commitNowAllowingStateLoss() {
            commit(true, true);
        }

        public void run() {
            for (int i = replaces.size() - 1; i >= 0; i--) {
                int at = replaces.get(i);
                Op o = ops.get(at);
                for (Fragment f : new ArrayList<Fragment>(added)) {
                    if (f.container != o.f.container || f == o.f) continue;
                    Op r = new Op(REMOVE, f);
                    r.out = o.out;
                    r.popIn = o.popIn;
                    ops.add(at, r);
                }
            }
            replaces.clear();
            for (Op o : ops) {
                if (stacked) o.f.backStacked = true;
                o.f.animation = o.what == ADD || o.what == SHOW || o.what == ATTACH ? o.in : o.out;
                apply(o.what, o.f);
            }
            if (stacked) stack.add(this);
            moveAll();
            if (stacked) tellStack();
            if (after != null) after.run();
        }

        void undo() {
            for (int i = ops.size() - 1; i >= 0; i--) {
                Op o = ops.get(i);
                boolean enter = o.what == REMOVE || o.what == HIDE || o.what == DETACH;
                o.f.animation = enter ? o.popIn : o.popOut;
                // Each of them has its opposite beside it.
                apply(o.what % 2 == 1 ? o.what + 1 : o.what - 1, o.f);
            }
            for (Op o : ops) {
                o.f.backStacked = false;
                for (Record r : stack) for (Op x : r.ops) if (r != this && x.f == o.f) o.f.backStacked = true;
            }
        }

        public int getId() {
            return index;
        }

        public String getName() {
            return name;
        }

        public int getBreadCrumbTitleRes() {
            return titleId;
        }

        public int getBreadCrumbShortTitleRes() {
            return shortTitleId;
        }

        public CharSequence getBreadCrumbTitle() {
            return titleId != 0 && title == null ? activity.getText(titleId) : title;
        }

        public CharSequence getBreadCrumbShortTitle() {
            return shortTitleId != 0 && shortTitle == null ? activity.getText(shortTitleId) : shortTitle;
        }
    }

    /** What is left of a fragment while there is no activity. */
    private static final class Kept {
        String name, tag;
        Bundle args, state;
        int id, container;
        boolean fromLayout, hidden, detached, added, backStacked;
        int target = -1, targetCode;
        Fragment itself;
        Object children;
    }

    static final class All implements android.os.Parcelable {
        private final ArrayList<Kept> fragments = new ArrayList<Kept>();
        private final ArrayList<Record> stack = new ArrayList<Record>();
        private final ArrayList<int[]> ops = new ArrayList<int[]>();
    }

    private Activity activity;
    private final Fragment parent;
    int state;
    private boolean saved, over, running;
    private int nextIndex;
    private final ArrayList<Fragment> active = new ArrayList<Fragment>();
    private final ArrayList<Fragment> added = new ArrayList<Fragment>();
    private final ArrayList<Record> stack = new ArrayList<Record>();
    private final ArrayList<Runnable> pending = new ArrayList<Runnable>();
    private final ArrayList<OnBackStackChangedListener> listeners = new ArrayList<OnBackStackChangedListener>();
    private final ArrayList<FragmentLifecycleCallbacks> watchers = new ArrayList<FragmentLifecycleCallbacks>();
    private final Handler handler = new Handler(Looper.getMainLooper());

    private final Runnable exec = new Runnable() {
        public void run() {
            executePendingTransactions();
        }
    };

    FragmentManagerImpl(Activity a, Fragment parent) {
        activity = a;
        this.parent = parent;
    }

    private void enqueue(Runnable r) {
        synchronized (pending) {
            pending.add(r);
            handler.removeCallbacks(exec);
            handler.post(exec);
        }
    }

    public boolean executePendingTransactions() {
        if (running) throw new IllegalStateException("Recursive entry to executePendingTransactions");
        if (over) return false;
        boolean any = false;
        running = true;
        try {
            while (true) {
                ArrayList<Runnable> l;
                synchronized (pending) {
                    if (pending.isEmpty()) return any;
                    l = new ArrayList<Runnable>(pending);
                    pending.clear();
                    handler.removeCallbacks(exec);
                }
                any = true;
                for (Runnable r : l) r.run();
            }
        } finally {
            running = false;
        }
    }

    private void apply(int what, Fragment f) {
        switch (what) {
            case ADD:
                if (added.contains(f)) throw new IllegalStateException("Fragment already added: " + f);
                if (!active.contains(f)) active.add(f);
                f.manager = this;
                f.parent = parent;
                if (!f.detached) added.add(f);
                f.added = !f.detached;
                f.removing = false;
                break;
            case REMOVE:
                added.remove(f);
                f.added = false;
                f.removing = true;
                break;
            case HIDE:
            case SHOW:
                boolean hide = what == HIDE;
                if (f.hidden == hide) return;
                f.hidden = hide;
                if (f.view != null) show(f, !hide);
                f.onHiddenChanged(hide);
                break;
            case DETACH:
                added.remove(f);
                f.added = false;
                f.detached = true;
                break;
            case ATTACH:
                if (!f.detached) return;
                f.detached = false;
                f.added = true;
                if (!added.contains(f)) added.add(f);
                break;
        }
        if (f.menu && f.activity != null) f.activity.invalidateOptionsMenu();
    }

    private Animator animator(Fragment f, boolean enter) {
        if (state < Fragment.STARTED) return null;
        Animator a = f.onCreateAnimator(0, enter, f.animation);
        return a != null || f.animation == 0 ? a : AnimatorInflater.loadAnimator(activity, f.animation);
    }

    private void show(final Fragment f, final boolean on) {
        Animator a = animator(f, on);
        final View v = f.view;
        if (on || a == null) v.setVisibility(on ? View.VISIBLE : View.GONE);
        if (a == null) return;
        a.setTarget(v);
        if (!on) {
            a.addListener(new AnimatorListenerAdapter() {
                public void onAnimationEnd(Animator x) {
                    if (f.hidden) v.setVisibility(View.GONE);
                }
            });
        }
        a.start();
    }

    // --- states ---

    private int goal(Fragment f) {
        int g = f.added ? state : f.detached || f.backStacked ? Fragment.CREATED : Fragment.NEW;
        return Math.min(state, g);
    }

    private void moveAll() {
        for (Fragment f : new ArrayList<Fragment>(active)) if (active.contains(f)) move(f, goal(f));
        if (parent == null && activity != null) activity.opti$menuStale();
    }

    void to(int s) {
        state = s;
        moveAll();
    }

    private void move(Fragment f, int to) {
        while (f.state < to) up(f, to);
        while (f.state > to) down(f);
        if (to == Fragment.NEW && !f.added && state > Fragment.NEW) {
            active.remove(f);
            f.manager = null;
            f.removing = false;
        }
    }

    private void up(Fragment f, int to) {
        switch (f.state) {
            case Fragment.NEW:
                if (f.target != null && f.target.state < Fragment.CREATED && active.contains(f.target)) move(f.target, Fragment.CREATED);
                f.activity = activity;
                f.parent = parent;
                f.manager = this;
                f.onAttach((android.content.Context) activity);
                if (parent == null) activity.onAttachFragment(f);
                else parent.onAttachFragment(f);
                for (FragmentLifecycleCallbacks c : watchers()) c.onFragmentAttached(this, f, activity);
                f.state = Fragment.CREATED;
                if (!f.created) {
                    f.created = true;
                    if (f.saved != null && f.saved.containsKey("opti:children")) ((FragmentManagerImpl) f.getChildFragmentManager()).restore(f.saved.getParcelable("opti:children"));
                    f.onCreate(f.saved);
                    for (FragmentLifecycleCallbacks c : watchers()) c.onFragmentCreated(this, f, f.saved);
                } else if (f.children != null) {
                    f.children.activity = activity;
                }
                if (f.children != null) f.children.to(Fragment.CREATED);
                break;
            case Fragment.CREATED:
                if (f.view == null) makeView(f);
                f.state = Fragment.WITH_VIEW;
                f.onActivityCreated(f.saved);
                for (FragmentLifecycleCallbacks c : watchers()) c.onFragmentActivityCreated(this, f, f.saved);
                if (f.children != null) f.children.to(Fragment.WITH_VIEW);
                if (f.view != null) {
                    SparseArray<android.os.Parcelable> s = f.saved == null ? null : f.saved.<android.os.Parcelable>getSparseParcelableArray("opti:views");
                    if (s != null) f.view.restoreHierarchyState(s);
                    f.onViewStateRestored(f.saved);
                }
                f.saved = null;
                break;
            case Fragment.WITH_VIEW:
                f.state = Fragment.STARTED;
                if (f.loaders != null) f.loaders.start();
                f.onStart();
                for (FragmentLifecycleCallbacks c : watchers()) c.onFragmentStarted(this, f);
                if (f.children != null) f.children.to(Fragment.STARTED);
                break;
            case Fragment.STARTED:
                f.state = Fragment.RESUMED;
                f.onResume();
                for (FragmentLifecycleCallbacks c : watchers()) c.onFragmentResumed(this, f);
                if (f.children != null) f.children.to(Fragment.RESUMED);
                break;
        }
    }

    private void makeView(Fragment f) {
        ViewGroup into = null;
        if (f.container != 0 && !f.fromLayout) {
            View v = parent != null ? parent.view == null ? null : parent.view.findViewById(f.container) : activity.findViewById(f.container);
            if (v == null) throw new IllegalArgumentException("No view found for id 0x" + Integer.toHexString(f.container) + " for fragment " + f);
            into = (ViewGroup) v;
        }
        f.into = into;
        f.view = f.onCreateView(f.onGetLayoutInflater(f.saved), into, f.saved);
        if (f.view == null) return;
        if (f.hidden) f.view.setVisibility(View.GONE);
        if (into != null) {
            into.addView(f.view);
            Animator a = f.hidden ? null : animator(f, true);
            if (a != null) {
                a.setTarget(f.view);
                a.start();
            }
        }
        f.onViewCreated(f.view, f.saved);
        for (FragmentLifecycleCallbacks c : watchers()) c.onFragmentViewCreated(this, f, f.view, f.saved);
    }

    private void down(Fragment f) {
        switch (f.state) {
            case Fragment.RESUMED:
                if (f.children != null) f.children.to(Fragment.STARTED);
                f.state = Fragment.STARTED;
                f.onPause();
                for (FragmentLifecycleCallbacks c : watchers()) c.onFragmentPaused(this, f);
                break;
            case Fragment.STARTED:
                if (f.children != null) f.children.to(Fragment.WITH_VIEW);
                f.state = Fragment.WITH_VIEW;
                f.onStop();
                for (FragmentLifecycleCallbacks c : watchers()) c.onFragmentStopped(this, f);
                if (f.loaders != null) f.loaders.stop();
                break;
            case Fragment.WITH_VIEW:
                if (f.view != null && f.saved == null && !f.removing) f.saved = views(f, null);
                if (f.children != null) f.children.to(Fragment.CREATED);
                f.state = Fragment.CREATED;
                f.onDestroyView();
                for (FragmentLifecycleCallbacks c : watchers()) c.onFragmentViewDestroyed(this, f);
                leave(f);
                f.view = null;
                f.into = null;
                break;
            case Fragment.CREATED:
                f.state = Fragment.NEW;
                boolean keep = f.retained && activity != null && activity.opti$moving() && f.added;
                if (!keep) {
                    if (f.children != null) f.children.destroy();
                    f.children = null;
                    if (f.loaders != null) f.loaders.destroy();
                    f.loaders = null;
                    f.created = false;
                    f.onDestroy();
                    for (FragmentLifecycleCallbacks c : watchers()) c.onFragmentDestroyed(this, f);
                }
                f.onDetach();
                for (FragmentLifecycleCallbacks c : watchers()) c.onFragmentDetached(this, f);
                f.activity = null;
                break;
        }
    }

    private void leave(Fragment f) {
        final View v = f.view;
        if (v == null) return;
        final ViewGroup g = (ViewGroup) v.getParent();
        if (g == null) return;
        Animator a = f.hidden || over ? null : animator(f, false);
        if (a == null) {
            g.removeView(v);
            return;
        }
        a.setTarget(v);
        a.addListener(new AnimatorListenerAdapter() {
            public void onAnimationEnd(Animator x) {
                g.removeView(v);
            }
        });
        a.start();
    }

    private ArrayList<FragmentLifecycleCallbacks> watchers() {
        ArrayList<FragmentLifecycleCallbacks> l = new ArrayList<FragmentLifecycleCallbacks>(watchers);
        if (parent != null && parent.manager != null) l.addAll(parent.manager.watchers());
        return l;
    }

    void destroy() {
        over = true;
        to(Fragment.NEW);
        handler.removeCallbacks(exec);
    }

    /** A fragment that a layout names. */
    View inflate(android.content.Context c, AttributeSet a, View into) {
        opti.Attrs x = opti.Attrs.from(a);
        String name = x.str("class") != null ? x.str("class") : x.str("name"), tag = x.str("tag");
        int id = x.ref("id"), box = into == null ? 0 : into.getId();
        Fragment f = id != 0 ? findFragmentById(id) : null;
        if (f == null && tag != null) f = findFragmentByTag(tag);
        if (f == null) {
            f = Fragment.instantiate(c, name);
            f.fromLayout = true;
            f.id = id != 0 ? id : box;
            f.container = box;
            f.tag = tag;
            f.activity = activity;
            f.manager = this;
            f.onInflate(c, a, null);
            apply(ADD, f);
        }
        f.fromLayout = true;
        move(f, Fragment.CREATED);
        if (f.view == null) makeView(f);
        if (f.view == null) throw new IllegalStateException("Fragment " + name + " did not create a view.");
        if (id != 0) f.view.setId(id);
        if (f.view.getTag() == null) f.view.setTag(tag);
        View v = f.view;
        if (v.getParent() != null) ((ViewGroup) v.getParent()).removeView(v);
        final Fragment g = f;
        // The rest once the layout is complete.
        if (state > Fragment.CREATED) {
            enqueue(new Runnable() {
                public void run() {
                    move(g, goal(g));
                }
            });
        }
        return v;
    }

    // --- keeping ---

    private Bundle views(Fragment f, Bundle b) {
        if (f.view == null) return b;
        SparseArray<android.os.Parcelable> s = new SparseArray<android.os.Parcelable>();
        f.view.saveHierarchyState(s);
        if (b == null) b = new Bundle();
        b.putSparseParcelableArray("opti:views", s);
        return b;
    }

    private Bundle state(Fragment f) {
        if (f.state == Fragment.NEW) return f.saved;
        Bundle b = f.saved != null && f.view == null ? f.saved : new Bundle();
        f.onSaveInstanceState(b);
        for (FragmentLifecycleCallbacks c : watchers()) c.onFragmentSaveInstanceState(this, f, b);
        if (f.children != null) b.putParcelable("opti:children", f.children.save());
        return views(f, b);
    }

    All save() {
        if (!running) executePendingTransactions();
        saved = true;
        if (active.isEmpty()) return null;
        All all = new All();
        for (Fragment f : active) {
            Kept k = new Kept();
            k.name = f.getClass().getName();
            k.tag = f.tag;
            k.args = f.args;
            k.id = f.id;
            k.container = f.container;
            k.fromLayout = f.fromLayout;
            k.hidden = f.hidden;
            k.detached = f.detached;
            k.added = f.added;
            k.backStacked = f.backStacked;
            k.target = f.target == null ? -1 : active.indexOf(f.target);
            k.targetCode = f.targetCode;
            k.state = state(f);
            if (f.retained) k.itself = f;
            all.fragments.add(k);
        }
        for (Record r : stack) {
            all.stack.add(r);
            for (Op o : r.ops) all.ops.add(new int[] {o.what, active.indexOf(o.f), o.in, o.out, o.popIn, o.popOut});
        }
        return all;
    }

    void restore(android.os.Parcelable p) {
        if (!(p instanceof All)) return;
        All all = (All) p;
        for (Kept k : all.fragments) {
            Fragment f = k.itself != null ? k.itself : Fragment.instantiate(activity, k.name, k.args);
            f.tag = k.tag;
            f.id = k.id;
            f.container = k.container;
            f.fromLayout = k.fromLayout;
            f.hidden = k.hidden;
            f.detached = k.detached;
            f.added = k.added;
            f.backStacked = k.backStacked;
            f.targetCode = k.targetCode;
            f.saved = k.state;
            f.manager = this;
            f.parent = parent;
            active.add(f);
            if (f.added) added.add(f);
        }
        for (int i = 0; i < active.size(); i++) if (all.fragments.get(i).target >= 0) active.get(i).target = active.get(all.fragments.get(i).target);
        int at = 0;
        for (Record old : all.stack) {
            Record r = new Record();
            r.name = old.name;
            r.stacked = r.committed = true;
            r.index = old.index;
            r.title = old.title;
            r.titleId = old.titleId;
            nextIndex = Math.max(nextIndex, r.index + 1);
            for (int i = 0; i < old.ops.size(); i++) {
                int[] v = all.ops.get(at++);
                Op o = new Op(v[0], active.get(v[1]));
                o.in = v[2];
                o.out = v[3];
                o.popIn = v[4];
                o.popOut = v[5];
                r.ops.add(o);
            }
            stack.add(r);
        }
    }

    void unsaved() {
        saved = false;
        for (Fragment f : active) if (f.children != null) f.children.unsaved();
    }

    public Fragment.SavedState saveFragmentInstanceState(Fragment f) {
        Bundle b = state(f);
        return b == null ? null : new Fragment.SavedState(b);
    }

    public void putFragment(Bundle b, String key, Fragment f) {
        b.putInt(key, active.indexOf(f));
    }

    public Fragment getFragment(Bundle b, String key) {
        int i = b.getInt(key, -1);
        return i < 0 ? null : active.get(i);
    }

    // --- the stack ---

    private void tellStack() {
        for (OnBackStackChangedListener l : new ArrayList<OnBackStackChangedListener>(listeners)) l.onBackStackChanged();
    }

    /** Everything down to a place; false if there is nothing. */
    private boolean pop(int to) {
        if (stack.size() <= to) return false;
        while (stack.size() > to) stack.remove(stack.size() - 1).undo();
        moveAll();
        tellStack();
        return true;
    }

    /** From which entry on to pop; -1 for none. */
    private int from(String name, int id, int flags) {
        if (name == null && id < 0) return (flags & POP_BACK_STACK_INCLUSIVE) != 0 ? 0 : stack.size() - 1;
        int i = stack.size() - 1;
        while (i >= 0 && !(name != null ? name.equals(stack.get(i).name) : stack.get(i).index == id)) i--;
        if (i < 0) return -1;
        if ((flags & POP_BACK_STACK_INCLUSIVE) == 0) return i + 1;
        while (i > 0 && (name != null ? name.equals(stack.get(i - 1).name) : stack.get(i - 1).index == id)) i--;
        return i;
    }

    private void later(final String name, final int id, final int flags) {
        enqueue(new Runnable() {
            public void run() {
                int i = from(name, id, flags);
                if (i >= 0) pop(i);
            }
        });
    }

    private boolean now(String name, int id, int flags) {
        if (saved) throw new IllegalStateException("Can not perform this action after onSaveInstanceState");
        executePendingTransactions();
        int i = from(name, id, flags);
        return i >= 0 && pop(i);
    }

    public void popBackStack() {
        later(null, -1, 0);
    }

    public boolean popBackStackImmediate() {
        return now(null, -1, 0);
    }

    public void popBackStack(String name, int flags) {
        later(name, -1, flags);
    }

    public boolean popBackStackImmediate(String name, int flags) {
        return now(name, -1, flags);
    }

    public void popBackStack(int id, int flags) {
        if (id < 0) throw new IllegalArgumentException("Bad id: " + id);
        later(null, id, flags);
    }

    public boolean popBackStackImmediate(int id, int flags) {
        if (id < 0) throw new IllegalArgumentException("Bad id: " + id);
        return now(null, id, flags);
    }

    /** For the back key: children come first. */
    boolean back() {
        if (state < Fragment.STARTED) return false;
        for (int i = added.size() - 1; i >= 0; i--) if (added.get(i).children != null && !added.get(i).hidden && added.get(i).children.back()) return true;
        return !stack.isEmpty() && popBackStackImmediate();
    }

    public int getBackStackEntryCount() {
        return stack.size();
    }

    public BackStackEntry getBackStackEntryAt(int i) {
        return stack.get(i);
    }

    public void addOnBackStackChangedListener(OnBackStackChangedListener l) {
        listeners.add(l);
    }

    public void removeOnBackStackChangedListener(OnBackStackChangedListener l) {
        listeners.remove(l);
    }

    // --- finding ---

    public FragmentTransaction beginTransaction() {
        return new Record();
    }

    public Fragment findFragmentById(int id) {
        for (int i = added.size() - 1; i >= 0; i--) if (added.get(i).id == id) return added.get(i);
        for (int i = active.size() - 1; i >= 0; i--) if (active.get(i).id == id && !active.get(i).removing) return active.get(i);
        return null;
    }

    public Fragment findFragmentByTag(String tag) {
        if (tag == null) return null;
        for (int i = added.size() - 1; i >= 0; i--) if (tag.equals(added.get(i).tag)) return added.get(i);
        for (int i = active.size() - 1; i >= 0; i--) if (tag.equals(active.get(i).tag) && !active.get(i).removing) return active.get(i);
        return null;
    }

    public List<Fragment> getFragments() {
        return new ArrayList<Fragment>(added);
    }

    public boolean isDestroyed() {
        return over;
    }

    public boolean isStateSaved() {
        return saved;
    }

    public void registerFragmentLifecycleCallbacks(FragmentLifecycleCallbacks c, boolean deep) {
        watchers.add(c);
    }

    public void unregisterFragmentLifecycleCallbacks(FragmentLifecycleCallbacks c) {
        watchers.remove(c);
    }

    // --- menus ---

    void createMenu(Menu m, MenuInflater i) {
        for (Fragment f : added) {
            if (f.hidden) continue;
            if (f.menu && f.menuShown) f.onCreateOptionsMenu(m, i);
            if (f.children != null) f.children.createMenu(m, i);
        }
    }

    void prepareMenu(Menu m) {
        for (Fragment f : added) {
            if (f.hidden) continue;
            if (f.menu && f.menuShown) f.onPrepareOptionsMenu(m);
            if (f.children != null) f.children.prepareMenu(m);
        }
    }

    boolean picked(MenuItem i, boolean context) {
        for (Fragment f : new ArrayList<Fragment>(added)) {
            if (f.hidden) continue;
            if (context ? f.onContextItemSelected(i) : f.menu && f.menuShown && f.onOptionsItemSelected(i)) return true;
            if (f.children != null && f.children.picked(i, context)) return true;
        }
        return false;
    }
}
