package android.util;

import android.os.SystemClock;
import java.util.ArrayList;

public class TimingLogger {
    private String tag, label;
    private final ArrayList<Long> times = new ArrayList<Long>();
    private final ArrayList<String> names = new ArrayList<String>();

    public TimingLogger(String tag, String label) {
        reset(tag, label);
    }

    public void reset(String tag, String label) {
        this.tag = tag;
        this.label = label;
        reset();
    }

    public void reset() {
        times.clear();
        names.clear();
        addSplit(null);
    }

    public void addSplit(String s) {
        times.add(SystemClock.elapsedRealtime());
        names.add(s);
    }

    public void dumpToLog() {
        Log.d(tag, label + ": begin");
        for (int i = 1; i < times.size(); i++) Log.d(tag, label + ":      " + (times.get(i) - times.get(i - 1)) + " ms, " + names.get(i));
        Log.d(tag, label + ": end, " + (times.get(times.size() - 1) - times.get(0)) + " ms");
    }
}
