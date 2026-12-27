package org.opti.tasks;

import android.content.Context;
import android.content.SharedPreferences;
import java.util.ArrayList;
import java.util.List;

final class Task {
    String text;
    boolean done, starred;
    int priority = 1, progress;

    Task(String text) {
        this.text = text;
    }

    /** All tasks of the app, kept in one preference file. */
    static final List<Task> ALL = new ArrayList<>();

    private static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences("tasks", Context.MODE_PRIVATE);
    }

    static void load(Context c) {
        ALL.clear();
        SharedPreferences p = prefs(c);
        for (int i = 0; i < p.getInt("count", 0); i++) {
            Task t = new Task(p.getString("text" + i, ""));
            t.done = p.getBoolean("done" + i, false);
            t.starred = p.getBoolean("starred" + i, false);
            t.priority = p.getInt("priority" + i, 1);
            t.progress = p.getInt("progress" + i, 0);
            ALL.add(t);
        }
    }

    static void save(Context c) {
        SharedPreferences.Editor e = prefs(c).edit().clear().putInt("count", ALL.size());
        for (int i = 0; i < ALL.size(); i++) {
            Task t = ALL.get(i);
            e.putString("text" + i, t.text).putBoolean("done" + i, t.done).putBoolean("starred" + i, t.starred);
            e.putInt("priority" + i, t.priority).putInt("progress" + i, t.progress);
        }
        e.apply();
    }
}
