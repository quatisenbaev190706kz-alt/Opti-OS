package android.app;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;

/** Notifications show up in the shade of the system, with their title and text. */
public class NotificationManager {
    public static final int IMPORTANCE_NONE = 0, IMPORTANCE_MIN = 1, IMPORTANCE_LOW = 2, IMPORTANCE_DEFAULT = 3, IMPORTANCE_HIGH = 4;

    private static final NotificationManager ONE = new NotificationManager();

    private final HashMap<String, Integer> shown = new HashMap<String, Integer>();
    private final HashMap<String, NotificationChannel> channels = new HashMap<String, NotificationChannel>();
    private int next = 1;

    private NotificationManager() {}

    public static NotificationManager opti$get() {
        return ONE;
    }

    public void notify(int id, Notification n) {
        notify(null, id, n);
    }

    public synchronized void notify(String tag, int id, Notification n) {
        String k = tag + "/" + id;
        Integer i = shown.get(k);
        if (i == null) shown.put(k, i = next++);
        String title = n.opti$title(), text = n.opti$text();
        opti.Native.notify(i, title == null ? android.content.res.Resources.getSystem().getText(opti.Packages.app().labelRes, opti.Native.packageName()).toString() : title, text == null ? "" : text);
    }

    public void cancel(int id) {
        cancel(null, id);
    }

    public synchronized void cancel(String tag, int id) {
        Integer i = shown.remove(tag + "/" + id);
        if (i != null) opti.Native.unnotify(i);
    }

    public synchronized void cancelAll() {
        for (int i : shown.values()) opti.Native.unnotify(i);
        shown.clear();
    }

    public boolean areNotificationsEnabled() {
        return true;
    }

    public int getImportance() {
        return IMPORTANCE_DEFAULT;
    }

    public void createNotificationChannel(NotificationChannel c) {
        channels.put(c.getId(), c);
    }

    public void createNotificationChannels(List<NotificationChannel> l) {
        for (NotificationChannel c : l) createNotificationChannel(c);
    }

    public NotificationChannel getNotificationChannel(String id) {
        return channels.get(id);
    }

    public List<NotificationChannel> getNotificationChannels() {
        return new ArrayList<NotificationChannel>(channels.values());
    }

    public void deleteNotificationChannel(String id) {
        channels.remove(id);
    }

    public int getCurrentInterruptionFilter() {
        return 1;
    }

    public boolean isNotificationPolicyAccessGranted() {
        return false;
    }
}
