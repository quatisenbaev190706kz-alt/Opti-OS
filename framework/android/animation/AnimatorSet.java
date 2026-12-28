package android.animation;

import android.os.Handler;
import java.util.ArrayList;
import java.util.List;

public final class AnimatorSet extends Animator {
    private static final class Node {
        Animator animator;
        /** Begin with it, and begin after it. */
        ArrayList<Node> with = new ArrayList<Node>(), after = new ArrayList<Node>();
        /** Milliseconds after what is before it. */
        long wait;
        boolean child, done;
    }

    private ArrayList<Node> nodes = new ArrayList<Node>();
    private long delay, duration = -1;
    private TimeInterpolator curve;
    private boolean running, cancelled;
    private int left;
    private Handler handler;

    private Node node(Animator a) {
        for (Node n : nodes) if (n.animator == a) return n;
        Node n = new Node();
        n.animator = a;
        nodes.add(n);
        return n;
    }

    private static void link(ArrayList<Node> l, Node n) {
        if (!l.contains(n)) l.add(n);
        n.child = true;
    }

    public class Builder {
        private final Node now;

        Builder(Node n) {
            now = n;
        }

        public Builder with(Animator a) {
            link(now.with, node(a));
            return this;
        }

        public Builder before(Animator a) {
            link(now.after, node(a));
            return this;
        }

        public Builder after(Animator a) {
            link(node(a).after, now);
            return this;
        }

        public Builder after(long ms) {
            now.wait = ms;
            return this;
        }
    }

    public Builder play(Animator a) {
        return a == null ? null : new Builder(node(a));
    }

    public void playTogether(Animator... l) {
        for (int i = 0; l != null && i < l.length; i++) {
            if (i == 0) play(l[0]);
            else play(l[0]).with(l[i]);
        }
    }

    public void playTogether(java.util.Collection<Animator> l) {
        playTogether(l.toArray(new Animator[0]));
    }

    public void playSequentially(Animator... l) {
        if (l != null && l.length == 1) play(l[0]);
        for (int i = 0; l != null && i < l.length - 1; i++) play(l[i]).before(l[i + 1]);
    }

    public void playSequentially(List<Animator> l) {
        playSequentially(l.toArray(new Animator[0]));
    }

    public ArrayList<Animator> getChildAnimations() {
        ArrayList<Animator> r = new ArrayList<Animator>();
        for (Node n : nodes) r.add(n.animator);
        return r;
    }

    public void setTarget(Object o) {
        for (Node n : nodes) n.animator.setTarget(o);
    }

    public void setInterpolator(TimeInterpolator i) {
        curve = i;
    }

    public TimeInterpolator getInterpolator() {
        return curve;
    }

    public long getStartDelay() {
        return delay;
    }

    public void setStartDelay(long ms) {
        delay = ms;
    }

    public long getDuration() {
        return duration;
    }

    public AnimatorSet setDuration(long ms) {
        if (ms < 0) throw new IllegalArgumentException("duration must be a value of zero or greater");
        duration = ms;
        return this;
    }

    public long getTotalDuration() {
        long most = 0;
        for (Node n : nodes) if (!n.child) {
            long t = total(n);
            if (t < 0) return DURATION_INFINITE;
            most = Math.max(most, t);
        }
        return delay + most;
    }

    private static long total(Node n) {
        long own = n.animator.getTotalDuration(), most = own;
        if (own < 0) return -1;
        for (Node x : n.with) most = Math.max(most, total(x));
        for (Node x : n.after) most = Math.max(most, own + total(x));
        return n.wait + most;
    }

    public boolean isRunning() {
        return running;
    }

    public boolean isStarted() {
        return running;
    }

    private final AnimatorListenerAdapter follow = new AnimatorListenerAdapter() {
        public void onAnimationEnd(Animator a) {
            for (Node n : nodes) if (n.animator == a) ended(n);
        }
    };

    private void ended(Node n) {
        if (n.done) return;
        n.done = true;
        n.animator.removeListener(follow);
        if (!running || cancelled) return;
        left--;
        for (Node x : n.after) begin(x);
        if (left == 0) finish();
    }

    private void begin(final Node n) {
        if (n.done || n.animator.isStarted()) return;
        for (Node x : n.with) begin(x);
        n.animator.addListener(follow);
        if (n.wait > 0) handler().postDelayed(new Runnable() {
            public void run() {
                if (running && !n.done) n.animator.start();
            }
        }, n.wait);
        else n.animator.start();
    }

    private Handler handler() {
        return handler != null ? handler : (handler = new Handler());
    }

    private void finish() {
        running = false;
        tell(1);
    }

    private void ready() {
        running = true;
        cancelled = false;
        left = nodes.size();
        for (Node n : nodes) {
            n.done = false;
            if (duration >= 0) n.animator.setDuration(duration);
            if (curve != null) n.animator.setInterpolator(curve);
        }
    }

    private void go() {
        if (!running) return;
        for (Node n : new ArrayList<Node>(nodes)) if (!n.child) begin(n);
        if (nodes.isEmpty()) finish();
    }

    public void start() {
        ready();
        tell(0);
        if (delay > 0) handler().postDelayed(new Runnable() {
            public void run() {
                go();
            }
        }, delay);
        else go();
    }

    public void cancel() {
        if (!running) return;
        cancelled = true;
        tell(2);
        for (Node n : nodes) {
            n.animator.removeListener(follow);
            n.animator.cancel();
        }
        finish();
    }

    public void end() {
        if (!running) {
            ready();
            tell(0);
        }
        cancelled = true;
        // In the order they would run: the last word on a property is that of the last.
        ArrayList<Node> l = new ArrayList<Node>();
        for (Node n : nodes) if (!n.child) collect(n, l);
        for (Node n : l) {
            n.animator.removeListener(follow);
            if (!n.done) n.animator.end();
        }
        finish();
    }

    private static void collect(Node n, ArrayList<Node> l) {
        if (l.contains(n)) return;
        l.add(n);
        for (Node x : n.with) collect(x, l);
        for (Node x : n.after) collect(x, l);
    }

    public void pause() {
        super.pause();
        for (Node n : nodes) n.animator.pause();
    }

    public void resume() {
        super.resume();
        for (Node n : nodes) n.animator.resume();
    }

    public AnimatorSet clone() {
        AnimatorSet s = new AnimatorSet();
        s.listeners = new ArrayList<AnimatorListener>(listeners);
        s.delay = delay;
        s.duration = duration;
        s.curve = curve;
        for (Node n : nodes) {
            Node m = new Node();
            m.animator = n.animator.clone();
            m.animator.removeListener(follow);
            m.wait = n.wait;
            m.child = n.child;
            s.nodes.add(m);
        }
        for (int i = 0; i < nodes.size(); i++) {
            for (Node x : nodes.get(i).with) s.nodes.get(i).with.add(s.nodes.get(nodes.indexOf(x)));
            for (Node x : nodes.get(i).after) s.nodes.get(i).after.add(s.nodes.get(nodes.indexOf(x)));
        }
        return s;
    }
}
