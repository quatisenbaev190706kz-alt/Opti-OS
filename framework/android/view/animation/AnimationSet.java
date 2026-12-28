package android.view.animation;

import android.content.Context;
import android.util.AttributeSet;
import java.util.ArrayList;
import java.util.List;
import opti.Attrs;

public class AnimationSet extends Animation {
    private ArrayList<Animation> list = new ArrayList<Animation>();
    private final boolean share;
    /** What was set on the whole and goes down to the parts. */
    private boolean hasDuration, hasMode, hasAfter, hasBefore;
    private final Transformation part = new Transformation();

    public AnimationSet(Context c, AttributeSet set) {
        super(c, set);
        Attrs a = Attrs.of(c, set, 0, 0);
        share = a.bool("shareInterpolator", true);
        hasDuration = a.has("duration");
        hasMode = a.has("repeatMode");
        hasAfter = a.has("fillAfter");
        hasBefore = a.has("fillBefore");
        if (a.has("startOffset")) super.setStartOffset(a.num("startOffset", 0));
    }

    public AnimationSet(boolean share) {
        this.share = share;
    }

    protected AnimationSet clone() throws CloneNotSupportedException {
        AnimationSet s = (AnimationSet) super.clone();
        s.list = new ArrayList<Animation>();
        for (Animation a : list) s.list.add(a.clone());
        return s;
    }

    public void addAnimation(Animation a) {
        list.add(a);
    }

    public List<Animation> getAnimations() {
        return list;
    }

    public void setDuration(long ms) {
        super.setDuration(ms);
        hasDuration = true;
    }

    public long getDuration() {
        if (hasDuration) return super.getDuration();
        long most = 0;
        for (Animation a : list) most = Math.max(most, a.getDuration());
        return most;
    }

    public void setRepeatMode(int m) {
        super.setRepeatMode(m);
        hasMode = true;
    }

    public void setFillAfter(boolean on) {
        super.setFillAfter(on);
        hasAfter = true;
    }

    public void setFillBefore(boolean on) {
        super.setFillBefore(on);
        hasBefore = true;
    }

    public long computeDurationHint() {
        long most = 0;
        for (Animation a : list) most = Math.max(most, a.computeDurationHint());
        return most;
    }

    public void initialize(int w, int h, int pw, int ph) {
        super.initialize(w, h, pw, ph);
        for (Animation a : list) {
            if (hasDuration) a.setDuration(super.getDuration());
            if (hasMode) a.setRepeatMode(getRepeatMode());
            if (hasAfter) a.setFillAfter(getFillAfter());
            if (hasBefore) a.setFillBefore(getFillBefore());
            if (share) a.setInterpolator(getInterpolator());
            a.initialize(w, h, pw, ph);
        }
    }

    public void reset() {
        super.reset();
        // Also asked for by the constructor above.
        if (list != null) for (Animation a : list) a.reset();
    }

    public void setStartTime(long ms) {
        super.setStartTime(ms);
        if (list != null) for (Animation a : list) a.setStartTime(ms);
    }

    public void restrictDuration(long ms) {
        super.restrictDuration(ms);
        for (Animation a : list) a.restrictDuration(ms);
    }

    public void scaleCurrentDuration(float f) {
        for (Animation a : list) a.scaleCurrentDuration(f);
    }

    private boolean begun, over;
    private AnimationListener listener;

    public void setAnimationListener(AnimationListener l) {
        super.setAnimationListener(l);
        listener = l;
    }

    public boolean getTransformation(long now, Transformation out) {
        boolean more = false, all = true;
        if (getStartTime() == -1) {
            super.setStartTime(now);
            begun = over = false;
        }
        long offset = getStartOffset();
        out.clear();
        for (int i = list.size() - 1; i >= 0; i--) {
            Animation a = list.get(i);
            // Theirs begin when the whole does.
            if (a.getStartTime() == -1 && offset > 0) a.setStartTime(now + offset);
            part.clear();
            boolean goes = a.getTransformation(now, part);
            more |= goes;
            if (goes || a.getFillAfter() || !a.hasEnded()) out.compose(part);
            all &= a.hasEnded();
        }
        if (!begun) {
            begun = true;
            if (listener != null) listener.onAnimationStart(this);
        }
        if (all && !more && !over) {
            over = true;
            final AnimationListener l = listener;
            if (l != null) new android.os.Handler().post(new Runnable() {
                public void run() {
                    l.onAnimationEnd(AnimationSet.this);
                }
            });
        }
        return more;
    }

    public void opti$detach() {
        if (!begun || over) return;
        over = true;
        if (listener != null) listener.onAnimationEnd(this);
    }

    public void cancel() {
        for (Animation a : list) a.cancel();
        opti$detach();
    }

    public boolean hasStarted() {
        return begun;
    }

    public boolean hasEnded() {
        return over;
    }
}
