package android.graphics.drawable;

import android.os.SystemClock;
import java.util.ArrayList;

public class AnimationDrawable extends DrawableContainer implements Runnable, Animatable {
    private final ArrayList<Integer> times = new ArrayList<Integer>();
    private boolean once, running;

    public void addFrame(Drawable d, int ms) {
        times.add(ms);
        add(d);
        if (opti$index() < 0) selectDrawable(0);
    }

    public int getNumberOfFrames() {
        return items.size();
    }

    public Drawable getFrame(int i) {
        return items.get(i);
    }

    public int getDuration(int i) {
        return times.get(i);
    }

    public boolean isOneShot() {
        return once;
    }

    public void setOneShot(boolean on) {
        once = on;
    }

    public void start() {
        if (running || items.isEmpty()) return;
        running = true;
        show(0);
    }

    public void stop() {
        running = false;
        unscheduleSelf(this);
    }

    public boolean isRunning() {
        return running;
    }

    private void show(int i) {
        selectDrawable(i);
        if (once && i == items.size() - 1) running = false;
        else if (items.size() > 1) scheduleSelf(this, SystemClock.uptimeMillis() + times.get(i));
    }

    public void run() {
        if (running) show((opti$index() + 1) % items.size());
    }

    public boolean setVisible(boolean on, boolean restart) {
        boolean changed = super.setVisible(on, restart);
        unscheduleSelf(this);
        if (on && running) show(restart ? 0 : Math.max(0, opti$index()));
        return changed;
    }
}
