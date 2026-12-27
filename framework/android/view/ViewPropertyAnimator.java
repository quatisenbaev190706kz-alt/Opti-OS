package android.view;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.TimeInterpolator;
import android.animation.ValueAnimator;
import java.util.ArrayList;

public class ViewPropertyAnimator {
    private static final int X = 0, Y = 1, SX = 2, SY = 3, ROT = 4, ALPHA = 5;

    private final View view;
    private final ArrayList<float[]> todo = new ArrayList<float[]>();
    private long duration = 300, delay;
    private TimeInterpolator curve;
    private Runnable start, end;
    private Animator.AnimatorListener listener;
    private ValueAnimator running;
    private boolean scheduled;

    ViewPropertyAnimator(View v) {
        view = v;
    }

    private float get(int what) {
        switch (what) {
            case X: return view.getTranslationX();
            case Y: return view.getTranslationY();
            case SX: return view.getScaleX();
            case SY: return view.getScaleY();
            case ROT: return view.getRotation();
        }
        return view.getAlpha();
    }

    private void set(int what, float v) {
        switch (what) {
            case X: view.setTranslationX(v); break;
            case Y: view.setTranslationY(v); break;
            case SX: view.setScaleX(v); break;
            case SY: view.setScaleY(v); break;
            case ROT: view.setRotation(v); break;
            default: view.setAlpha(v);
        }
    }

    private ViewPropertyAnimator to(int what, float v) {
        for (int i = todo.size() - 1; i >= 0; i--) if (todo.get(i)[0] == what) todo.remove(i);
        todo.add(new float[] {what, 0, v});
        if (!scheduled) {
            scheduled = true;
            // Starts once the caller has said everything it wants.
            view.post(new Runnable() {
                public void run() {
                    if (scheduled) start();
                }
            });
        }
        return this;
    }

    public ViewPropertyAnimator alpha(float v) {
        return to(ALPHA, v);
    }

    public ViewPropertyAnimator translationX(float v) {
        return to(X, v);
    }

    public ViewPropertyAnimator translationY(float v) {
        return to(Y, v);
    }

    public ViewPropertyAnimator translationXBy(float v) {
        return to(X, get(X) + v);
    }

    public ViewPropertyAnimator translationYBy(float v) {
        return to(Y, get(Y) + v);
    }

    public ViewPropertyAnimator x(float v) {
        return to(X, v - view.getLeft());
    }

    public ViewPropertyAnimator y(float v) {
        return to(Y, v - view.getTop());
    }

    public ViewPropertyAnimator scaleX(float v) {
        return to(SX, v);
    }

    public ViewPropertyAnimator scaleY(float v) {
        return to(SY, v);
    }

    public ViewPropertyAnimator rotation(float v) {
        return to(ROT, v);
    }

    public ViewPropertyAnimator rotationBy(float v) {
        return to(ROT, get(ROT) + v);
    }

    public ViewPropertyAnimator setDuration(long ms) {
        duration = ms;
        return this;
    }

    public ViewPropertyAnimator setStartDelay(long ms) {
        delay = ms;
        return this;
    }

    public ViewPropertyAnimator setInterpolator(TimeInterpolator i) {
        curve = i;
        return this;
    }

    public ViewPropertyAnimator setListener(Animator.AnimatorListener l) {
        listener = l;
        return this;
    }

    public ViewPropertyAnimator withStartAction(Runnable r) {
        start = r;
        return this;
    }

    public ViewPropertyAnimator withEndAction(Runnable r) {
        end = r;
        return this;
    }

    public ViewPropertyAnimator withLayer() {
        return this;
    }

    public void cancel() {
        scheduled = false;
        todo.clear();
        if (running != null) running.cancel();
    }

    public void start() {
        scheduled = false;
        if (running != null) running.cancel();
        final ArrayList<float[]> now = new ArrayList<float[]>(todo);
        todo.clear();
        for (float[] p : now) p[1] = get((int) p[0]);
        final Runnable first = start, last = end;
        start = end = null;
        ValueAnimator a = ValueAnimator.ofFloat(0, 1);
        running = a;
        a.setDuration(duration);
        a.setStartDelay(delay);
        if (curve != null) a.setInterpolator(curve);
        a.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
            public void onAnimationUpdate(ValueAnimator a) {
                float t = (Float) a.getAnimatedValue();
                for (float[] p : now) set((int) p[0], p[1] + (p[2] - p[1]) * t);
            }
        });
        a.addListener(new AnimatorListenerAdapter() {
            private boolean cancelled;

            public void onAnimationStart(Animator a) {
                if (first != null) first.run();
            }

            public void onAnimationCancel(Animator a) {
                cancelled = true;
            }

            public void onAnimationEnd(Animator a) {
                if (last != null && !cancelled) last.run();
            }
        });
        if (listener != null) a.addListener(listener);
        a.start();
    }
}
