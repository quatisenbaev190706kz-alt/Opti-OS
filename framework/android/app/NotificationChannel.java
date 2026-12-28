package android.app;

public final class NotificationChannel implements android.os.Parcelable {
    public static final String DEFAULT_CHANNEL_ID = "miscellaneous";

    private final String id;
    private CharSequence name;
    private String description, group;
    private int importance;

    public NotificationChannel(String id, CharSequence name, int importance) {
        this.id = id;
        this.name = name;
        this.importance = importance;
    }

    public String getId() {
        return id;
    }

    public CharSequence getName() {
        return name;
    }

    public void setName(CharSequence s) {
        name = s;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String s) {
        description = s;
    }

    public int getImportance() {
        return importance;
    }

    public void setImportance(int i) {
        importance = i;
    }

    public String getGroup() {
        return group;
    }

    public void setGroup(String g) {
        group = g;
    }

    public void enableLights(boolean on) {}
    public void enableVibration(boolean on) {}
    public void setLightColor(int c) {}
    public void setVibrationPattern(long[] p) {}
    public void setShowBadge(boolean on) {}
    public void setBypassDnd(boolean on) {}
    public void setLockscreenVisibility(int v) {}
    public void setSound(android.net.Uri u, android.media.AudioAttributes a) {}
}
