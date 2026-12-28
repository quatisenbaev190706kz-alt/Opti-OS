package android.app;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.drawable.Icon;
import android.net.Uri;
import android.os.Bundle;
import android.widget.RemoteViews;
import java.util.ArrayList;

public class Notification implements android.os.Parcelable {
    public static final int DEFAULT_ALL = -1, DEFAULT_SOUND = 1, DEFAULT_VIBRATE = 2, DEFAULT_LIGHTS = 4;
    public static final int FLAG_SHOW_LIGHTS = 1, FLAG_ONGOING_EVENT = 2, FLAG_INSISTENT = 4, FLAG_ONLY_ALERT_ONCE = 8, FLAG_AUTO_CANCEL = 16, FLAG_NO_CLEAR = 32, FLAG_FOREGROUND_SERVICE = 64, FLAG_GROUP_SUMMARY = 512;
    public static final int PRIORITY_DEFAULT = 0, PRIORITY_LOW = -1, PRIORITY_MIN = -2, PRIORITY_HIGH = 1, PRIORITY_MAX = 2, VISIBILITY_PUBLIC = 1, VISIBILITY_PRIVATE = 0, VISIBILITY_SECRET = -1;
    public static final int COLOR_DEFAULT = 0, STREAM_DEFAULT = -1;
    public static final String EXTRA_TITLE = "android.title", EXTRA_TEXT = "android.text", EXTRA_SUB_TEXT = "android.subText", EXTRA_INFO_TEXT = "android.infoText", EXTRA_BIG_TEXT = "android.bigText";
    public static final String CATEGORY_CALL = "call", CATEGORY_MESSAGE = "msg", CATEGORY_ALARM = "alarm", CATEGORY_SERVICE = "service", CATEGORY_PROGRESS = "progress";

    public long when = System.currentTimeMillis();
    public int icon, iconLevel, number, defaults, flags, priority, color, visibility, ledARGB, ledOnMS, ledOffMS, audioStreamType = STREAM_DEFAULT;
    public PendingIntent contentIntent, deleteIntent, fullScreenIntent;
    public CharSequence tickerText;
    public RemoteViews contentView, bigContentView, headsUpContentView, tickerView;
    public Bitmap largeIcon;
    public Uri sound;
    public long[] vibrate;
    public String category;
    public Bundle extras = new Bundle();
    public Action[] actions;
    public Notification publicVersion;
    private String channel, group;

    public static class Action implements android.os.Parcelable {
        public int icon;
        public CharSequence title;
        public PendingIntent actionIntent;
        private final Bundle extras = new Bundle();

        public Action(int icon, CharSequence title, PendingIntent p) {
            this.icon = icon;
            this.title = title;
            actionIntent = p;
        }

        public Bundle getExtras() {
            return extras;
        }

        public static final class Builder {
            private final Action a;

            public Builder(int icon, CharSequence title, PendingIntent p) {
                a = new Action(icon, title, p);
            }

            public Builder(Icon icon, CharSequence title, PendingIntent p) {
                this(0, title, p);
            }

            public Builder addExtras(Bundle b) {
                if (b != null) a.extras.putAll(b);
                return this;
            }

            public Bundle getExtras() {
                return a.extras;
            }

            public Action build() {
                return a;
            }
        }
    }

    public Notification() {}

    @Deprecated
    public Notification(int icon, CharSequence ticker, long when) {
        this.icon = icon;
        tickerText = ticker;
        this.when = when;
    }

    public void setLatestEventInfo(Context c, CharSequence title, CharSequence text, PendingIntent p) {
        extras.putCharSequence(EXTRA_TITLE, title);
        extras.putCharSequence(EXTRA_TEXT, text);
        contentIntent = p;
    }

    public String getChannelId() {
        return channel;
    }

    public String getGroup() {
        return group;
    }

    public String opti$title() {
        CharSequence s = extras.getCharSequence(EXTRA_TITLE);
        return s == null ? null : s.toString();
    }

    public String opti$text() {
        CharSequence s = extras.getCharSequence(EXTRA_BIG_TEXT);
        if (s == null) s = extras.getCharSequence(EXTRA_TEXT);
        if (s == null) s = tickerText;
        return s == null ? null : s.toString();
    }

    public abstract static class Style {
        protected Builder mBuilder;
        CharSequence title, text;

        public void setBuilder(Builder b) {
            mBuilder = b;
        }

        public Notification build() {
            return mBuilder.setStyle(this).build();
        }
    }

    public static class BigTextStyle extends Style {
        public BigTextStyle() {}

        public BigTextStyle(Builder b) {
            setBuilder(b);
        }

        public BigTextStyle setBigContentTitle(CharSequence s) {
            title = s;
            return this;
        }

        public BigTextStyle setSummaryText(CharSequence s) {
            return this;
        }

        public BigTextStyle bigText(CharSequence s) {
            text = s;
            return this;
        }
    }

    public static class BigPictureStyle extends Style {
        public BigPictureStyle() {}

        public BigPictureStyle(Builder b) {
            setBuilder(b);
        }

        public BigPictureStyle setBigContentTitle(CharSequence s) {
            title = s;
            return this;
        }

        public BigPictureStyle setSummaryText(CharSequence s) {
            text = s;
            return this;
        }

        public BigPictureStyle bigPicture(Bitmap b) {
            return this;
        }

        public BigPictureStyle bigLargeIcon(Bitmap b) {
            return this;
        }
    }

    public static class InboxStyle extends Style {
        public InboxStyle() {}

        public InboxStyle(Builder b) {
            setBuilder(b);
        }

        public InboxStyle setBigContentTitle(CharSequence s) {
            title = s;
            return this;
        }

        public InboxStyle setSummaryText(CharSequence s) {
            return this;
        }

        public InboxStyle addLine(CharSequence s) {
            text = text == null ? s : text + "\n" + s;
            return this;
        }
    }

    public static class MediaStyle extends Style {
        public MediaStyle() {}

        public MediaStyle setShowActionsInCompactView(int... i) {
            return this;
        }
    }

    public static class Builder {
        private final Notification n = new Notification();
        private final ArrayList<Action> actions = new ArrayList<Action>();
        private Style style;

        public Builder(Context c) {}

        public Builder(Context c, String channel) {
            n.channel = channel;
        }

        public Builder setChannelId(String id) {
            n.channel = id;
            return this;
        }

        public Builder setContentTitle(CharSequence s) {
            n.extras.putCharSequence(EXTRA_TITLE, s);
            return this;
        }

        public Builder setContentText(CharSequence s) {
            n.extras.putCharSequence(EXTRA_TEXT, s);
            return this;
        }

        public Builder setSubText(CharSequence s) {
            n.extras.putCharSequence(EXTRA_SUB_TEXT, s);
            return this;
        }

        public Builder setContentInfo(CharSequence s) {
            n.extras.putCharSequence(EXTRA_INFO_TEXT, s);
            return this;
        }

        public Builder setTicker(CharSequence s) {
            n.tickerText = s;
            return this;
        }

        public Builder setTicker(CharSequence s, RemoteViews v) {
            return setTicker(s);
        }

        public Builder setWhen(long ms) {
            n.when = ms;
            return this;
        }

        public Builder setSmallIcon(int id) {
            n.icon = id;
            return this;
        }

        public Builder setSmallIcon(int id, int level) {
            n.icon = id;
            n.iconLevel = level;
            return this;
        }

        public Builder setSmallIcon(Icon i) {
            return this;
        }

        public Builder setLargeIcon(Bitmap b) {
            n.largeIcon = b;
            return this;
        }

        public Builder setLargeIcon(Icon i) {
            return this;
        }

        public Builder setContentIntent(PendingIntent p) {
            n.contentIntent = p;
            return this;
        }

        public Builder setDeleteIntent(PendingIntent p) {
            n.deleteIntent = p;
            return this;
        }

        public Builder setFullScreenIntent(PendingIntent p, boolean high) {
            n.fullScreenIntent = p;
            return this;
        }

        public Builder setContent(RemoteViews v) {
            n.contentView = v;
            return this;
        }

        public Builder setCustomContentView(RemoteViews v) {
            return setContent(v);
        }

        public Builder setCustomBigContentView(RemoteViews v) {
            n.bigContentView = v;
            return this;
        }

        public Builder setNumber(int i) {
            n.number = i;
            return this;
        }

        public Builder setProgress(int most, int now, boolean unknown) {
            return this;
        }

        public Builder setSound(Uri u) {
            n.sound = u;
            return this;
        }

        public Builder setSound(Uri u, int stream) {
            return setSound(u);
        }

        public Builder setVibrate(long[] p) {
            n.vibrate = p;
            return this;
        }

        public Builder setLights(int color, int on, int off) {
            n.ledARGB = color;
            return this;
        }

        private Builder flag(int f, boolean on) {
            n.flags = on ? n.flags | f : n.flags & ~f;
            return this;
        }

        public Builder setOngoing(boolean on) {
            return flag(FLAG_ONGOING_EVENT, on);
        }

        public Builder setOnlyAlertOnce(boolean on) {
            return flag(FLAG_ONLY_ALERT_ONCE, on);
        }

        public Builder setAutoCancel(boolean on) {
            return flag(FLAG_AUTO_CANCEL, on);
        }

        public Builder setDefaults(int d) {
            n.defaults = d;
            return this;
        }

        public Builder setPriority(int p) {
            n.priority = p;
            return this;
        }

        public Builder setCategory(String c) {
            n.category = c;
            return this;
        }

        public Builder setColor(int c) {
            n.color = c;
            return this;
        }

        public Builder setVisibility(int v) {
            n.visibility = v;
            return this;
        }

        public Builder setPublicVersion(Notification p) {
            n.publicVersion = p;
            return this;
        }

        public Builder setGroup(String g) {
            n.group = g;
            return this;
        }

        public Builder setGroupSummary(boolean on) {
            return flag(FLAG_GROUP_SUMMARY, on);
        }

        public Builder setSortKey(String s) {
            return this;
        }

        public Builder setLocalOnly(boolean on) {
            return this;
        }

        public Builder setShowWhen(boolean on) {
            return this;
        }

        public Builder setUsesChronometer(boolean on) {
            return this;
        }

        public Builder setTimeoutAfter(long ms) {
            return this;
        }

        public Builder setBadgeIconType(int t) {
            return this;
        }

        public Builder addPerson(String uri) {
            return this;
        }

        public Builder setExtras(Bundle b) {
            if (b != null) n.extras.putAll(b);
            return this;
        }

        public Builder addExtras(Bundle b) {
            return setExtras(b);
        }

        public Bundle getExtras() {
            return n.extras;
        }

        public Builder addAction(int icon, CharSequence title, PendingIntent p) {
            return addAction(new Action(icon, title, p));
        }

        public Builder addAction(Action a) {
            actions.add(a);
            return this;
        }

        public Builder setStyle(Style s) {
            style = s;
            if (s != null) s.mBuilder = this;
            return this;
        }

        @Deprecated
        public Notification getNotification() {
            return build();
        }

        public Notification build() {
            n.actions = actions.toArray(new Action[0]);
            if (style != null && style.title != null) n.extras.putCharSequence(EXTRA_TITLE, style.title);
            if (style != null && style.text != null) n.extras.putCharSequence(EXTRA_BIG_TEXT, style.text);
            return n;
        }
    }
}
