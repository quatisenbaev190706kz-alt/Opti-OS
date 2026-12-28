package android.content;

import android.content.pm.ActivityInfo;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Bundle;
import android.os.Parcel;
import android.os.Parcelable;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Set;

public class Intent implements Parcelable, Cloneable {
    public static final String ACTION_MAIN = "android.intent.action.MAIN", ACTION_VIEW = "android.intent.action.VIEW", ACTION_DEFAULT = ACTION_VIEW;
    public static final String ACTION_SEND = "android.intent.action.SEND", ACTION_SENDTO = "android.intent.action.SENDTO", ACTION_SEND_MULTIPLE = "android.intent.action.SEND_MULTIPLE";
    public static final String ACTION_EDIT = "android.intent.action.EDIT", ACTION_PICK = "android.intent.action.PICK", ACTION_INSERT = "android.intent.action.INSERT", ACTION_DELETE = "android.intent.action.DELETE";
    public static final String ACTION_DIAL = "android.intent.action.DIAL", ACTION_CALL = "android.intent.action.CALL", ACTION_SEARCH = "android.intent.action.SEARCH", ACTION_WEB_SEARCH = "android.intent.action.WEB_SEARCH";
    public static final String ACTION_GET_CONTENT = "android.intent.action.GET_CONTENT", ACTION_OPEN_DOCUMENT = "android.intent.action.OPEN_DOCUMENT", ACTION_CREATE_DOCUMENT = "android.intent.action.CREATE_DOCUMENT";
    public static final String ACTION_CHOOSER = "android.intent.action.CHOOSER", ACTION_BOOT_COMPLETED = "android.intent.action.BOOT_COMPLETED", ACTION_BATTERY_CHANGED = "android.intent.action.BATTERY_CHANGED";
    public static final String ACTION_TIME_TICK = "android.intent.action.TIME_TICK", ACTION_TIME_CHANGED = "android.intent.action.TIME_SET", ACTION_TIMEZONE_CHANGED = "android.intent.action.TIMEZONE_CHANGED";
    public static final String ACTION_SCREEN_ON = "android.intent.action.SCREEN_ON", ACTION_SCREEN_OFF = "android.intent.action.SCREEN_OFF", ACTION_USER_PRESENT = "android.intent.action.USER_PRESENT";
    public static final String CATEGORY_DEFAULT = "android.intent.category.DEFAULT", CATEGORY_LAUNCHER = "android.intent.category.LAUNCHER", CATEGORY_BROWSABLE = "android.intent.category.BROWSABLE";
    public static final String CATEGORY_HOME = "android.intent.category.HOME", CATEGORY_OPENABLE = "android.intent.category.OPENABLE", CATEGORY_INFO = "android.intent.category.INFO";
    public static final String EXTRA_TEXT = "android.intent.extra.TEXT", EXTRA_SUBJECT = "android.intent.extra.SUBJECT", EXTRA_TITLE = "android.intent.extra.TITLE", EXTRA_STREAM = "android.intent.extra.STREAM";
    public static final String EXTRA_INTENT = "android.intent.extra.INTENT", EXTRA_EMAIL = "android.intent.extra.EMAIL", EXTRA_HTML_TEXT = "android.intent.extra.HTML_TEXT";
    public static final String EXTRA_SHORTCUT_INTENT = "android.intent.extra.shortcut.INTENT", EXTRA_SHORTCUT_NAME = "android.intent.extra.shortcut.NAME", EXTRA_SHORTCUT_ICON = "android.intent.extra.shortcut.ICON";
    public static final int FLAG_GRANT_READ_URI_PERMISSION = 1, FLAG_GRANT_WRITE_URI_PERMISSION = 2, FLAG_RECEIVER_REGISTERED_ONLY = 0x40000000, FLAG_RECEIVER_FOREGROUND = 0x10000000;
    public static final int FLAG_ACTIVITY_NO_HISTORY = 0x40000000, FLAG_ACTIVITY_SINGLE_TOP = 0x20000000, FLAG_ACTIVITY_NEW_TASK = 0x10000000, FLAG_ACTIVITY_MULTIPLE_TASK = 0x8000000;
    public static final int FLAG_ACTIVITY_CLEAR_TOP = 0x4000000, FLAG_ACTIVITY_FORWARD_RESULT = 0x2000000, FLAG_ACTIVITY_EXCLUDE_FROM_RECENTS = 0x800000, FLAG_ACTIVITY_RESET_TASK_IF_NEEDED = 0x200000;
    public static final int FLAG_ACTIVITY_NO_USER_ACTION = 0x40000, FLAG_ACTIVITY_REORDER_TO_FRONT = 0x20000, FLAG_ACTIVITY_NO_ANIMATION = 0x10000, FLAG_ACTIVITY_CLEAR_TASK = 0x8000;
    public static final int FILL_IN_ACTION = 1, FILL_IN_DATA = 2, FILL_IN_CATEGORIES = 4, FILL_IN_COMPONENT = 8, FILL_IN_PACKAGE = 16, URI_INTENT_SCHEME = 1;

    public static final Creator<Intent> CREATOR = new Creator<Intent>() {
        public Intent createFromParcel(Parcel p) {
            Intent i = new Intent();
            i.readFromParcel(p);
            return i;
        }

        public Intent[] newArray(int n) {
            return new Intent[n];
        }
    };

    private String action, type, pkg;
    private Uri data;
    private ComponentName component;
    private HashSet<String> categories;
    private Bundle extras;
    private int flags;
    private ClipData clip;
    private Intent selector;
    private android.graphics.Rect bounds;

    public Intent() {}

    public Intent(String action) {
        this.action = action;
    }

    public Intent(String action, Uri data) {
        this.action = action;
        this.data = data;
    }

    public Intent(Context c, Class<?> cls) {
        component = new ComponentName(c, cls);
    }

    public Intent(String action, Uri data, Context c, Class<?> cls) {
        this(action, data);
        component = new ComponentName(c, cls);
    }

    public Intent(Intent o) {
        action = o.action;
        type = o.type;
        pkg = o.pkg;
        data = o.data;
        component = o.component;
        flags = o.flags;
        clip = o.clip;
        selector = o.selector;
        bounds = o.bounds;
        if (o.categories != null) categories = new HashSet<String>(o.categories);
        if (o.extras != null) extras = new Bundle(o.extras);
    }

    public Object clone() {
        return new Intent(this);
    }

    public Intent cloneFilter() {
        Intent i = new Intent(this);
        i.extras = null;
        i.flags = 0;
        return i;
    }

    public static Intent createChooser(Intent target, CharSequence title) {
        Intent i = new Intent(ACTION_CHOOSER);
        i.putExtra(EXTRA_INTENT, target);
        if (title != null) i.putExtra(EXTRA_TITLE, title);
        return i;
    }

    public static Intent createChooser(Intent target, CharSequence title, IntentSender s) {
        return createChooser(target, title);
    }

    public static Intent makeMainActivity(ComponentName c) {
        return new Intent(ACTION_MAIN).setComponent(c).addCategory(CATEGORY_LAUNCHER);
    }

    public static Intent makeRestartActivityTask(ComponentName c) {
        return makeMainActivity(c).addFlags(FLAG_ACTIVITY_NEW_TASK | FLAG_ACTIVITY_CLEAR_TASK);
    }

    /** intent:…#Intent;action=…;end, or an address to view */
    public static Intent parseUri(String s, int flags) throws java.net.URISyntaxException {
        int i = s.lastIndexOf('#');
        if (i < 0 || !s.startsWith("#Intent;", i)) return new Intent(ACTION_VIEW, Uri.parse(s));
        Intent r = new Intent(ACTION_VIEW);
        String scheme = null, base = s.substring(0, i);
        for (String part : s.substring(i + 8).split(";")) {
            int eq = part.indexOf('=');
            if (eq < 0) continue;
            String k = part.substring(0, eq), v = Uri.decode(part.substring(eq + 1));
            if (k.equals("action")) r.action = v;
            else if (k.equals("category")) r.addCategory(v);
            else if (k.equals("type")) r.type = v;
            else if (k.equals("package")) r.pkg = v;
            else if (k.equals("scheme")) scheme = v;
            else if (k.equals("component")) r.component = ComponentName.unflattenFromString(v);
            else if (k.equals("launchFlags")) r.flags = Integer.decode(v);
            else if (k.startsWith("S.")) r.putExtra(k.substring(2), v);
            else if (k.startsWith("i.")) r.putExtra(k.substring(2), Integer.parseInt(v));
            else if (k.startsWith("B.")) r.putExtra(k.substring(2), Boolean.parseBoolean(v));
            else if (k.startsWith("l.")) r.putExtra(k.substring(2), Long.parseLong(v));
        }
        if (base.startsWith("intent:")) base = scheme == null ? base.substring(7) : scheme + base.substring(6);
        if (!base.isEmpty()) r.data = Uri.parse(base);
        return r;
    }

    public static Intent parseIntent(android.content.res.Resources r, org.xmlpull.v1.XmlPullParser p, android.util.AttributeSet a) {
        return opti.Packages.intent(r, p);
    }

    public Intent setAction(String a) {
        action = a;
        return this;
    }

    public String getAction() {
        return action;
    }

    public Uri getData() {
        return data;
    }

    public String getDataString() {
        return data == null ? null : data.toString();
    }

    public String getScheme() {
        return data == null ? null : data.getScheme();
    }

    public Intent setData(Uri u) {
        data = u;
        type = null;
        return this;
    }

    public Intent setDataAndNormalize(Uri u) {
        return setData(u);
    }

    public Intent setType(String t) {
        data = null;
        type = t;
        return this;
    }

    public Intent setTypeAndNormalize(String t) {
        return setType(normalizeMimeType(t));
    }

    public Intent setDataAndType(Uri u, String t) {
        data = u;
        type = t;
        return this;
    }

    public static String normalizeMimeType(String t) {
        if (t == null) return null;
        int i = t.indexOf(';');
        return (i < 0 ? t : t.substring(0, i)).trim().toLowerCase();
    }

    public String getType() {
        return type;
    }

    public String resolveType(Context c) {
        return type;
    }

    public String resolveType(ContentResolver r) {
        return type != null ? type : data != null && "content".equals(data.getScheme()) ? r.getType(data) : null;
    }

    public Intent addCategory(String c) {
        if (categories == null) categories = new HashSet<String>();
        categories.add(c);
        return this;
    }

    public void removeCategory(String c) {
        if (categories != null) categories.remove(c);
        if (categories != null && categories.isEmpty()) categories = null;
    }

    public boolean hasCategory(String c) {
        return categories != null && categories.contains(c);
    }

    public Set<String> getCategories() {
        return categories;
    }

    public void setSelector(Intent i) {
        selector = i;
    }

    public Intent getSelector() {
        return selector;
    }

    public void setClipData(ClipData c) {
        clip = c;
    }

    public ClipData getClipData() {
        return clip;
    }

    public void setSourceBounds(android.graphics.Rect r) {
        bounds = r;
    }

    public android.graphics.Rect getSourceBounds() {
        return bounds;
    }

    public Intent setPackage(String p) {
        pkg = p;
        return this;
    }

    public String getPackage() {
        return pkg;
    }

    public Intent setComponent(ComponentName c) {
        component = c;
        return this;
    }

    public Intent setClass(Context c, Class<?> cls) {
        return setComponent(new ComponentName(c, cls));
    }

    public Intent setClassName(Context c, String cls) {
        return setComponent(new ComponentName(c, cls));
    }

    public Intent setClassName(String pkg, String cls) {
        return setComponent(new ComponentName(pkg, cls));
    }

    public ComponentName getComponent() {
        return component;
    }

    public ComponentName resolveActivity(PackageManager m) {
        if (component != null) return component;
        android.content.pm.ResolveInfo r = m.resolveActivity(this, PackageManager.MATCH_DEFAULT_ONLY);
        return r == null ? null : new ComponentName(r.activityInfo.packageName, r.activityInfo.name);
    }

    public ActivityInfo resolveActivityInfo(PackageManager m, int flags) {
        android.content.pm.ResolveInfo r = m.resolveActivity(this, flags);
        return r == null ? null : r.activityInfo;
    }

    public Intent setFlags(int f) {
        flags = f;
        return this;
    }

    public Intent addFlags(int f) {
        flags |= f;
        return this;
    }

    public void removeFlags(int f) {
        flags &= ~f;
    }

    public int getFlags() {
        return flags;
    }

    public boolean filterEquals(Intent o) {
        return o != null && java.util.Objects.equals(action, o.action) && java.util.Objects.equals(data, o.data) && java.util.Objects.equals(type, o.type)
            && java.util.Objects.equals(pkg, o.pkg) && java.util.Objects.equals(component, o.component) && java.util.Objects.equals(categories, o.categories);
    }

    public int filterHashCode() {
        return java.util.Arrays.asList(action, data, type, pkg, component, categories).hashCode();
    }

    public int fillIn(Intent o, int how) {
        int r = 0;
        if (o.action != null && (action == null || (how & FILL_IN_ACTION) != 0)) {
            action = o.action;
            r |= FILL_IN_ACTION;
        }
        if ((o.data != null || o.type != null) && (data == null && type == null || (how & FILL_IN_DATA) != 0)) {
            data = o.data;
            type = o.type;
            r |= FILL_IN_DATA;
        }
        if (o.categories != null && (categories == null || (how & FILL_IN_CATEGORIES) != 0)) {
            categories = new HashSet<String>(o.categories);
            r |= FILL_IN_CATEGORIES;
        }
        if (o.component != null && (how & FILL_IN_COMPONENT) != 0) {
            component = o.component;
            r |= FILL_IN_COMPONENT;
        }
        flags |= o.flags;
        if (o.extras != null) {
            Bundle b = new Bundle(o.extras);
            if (extras != null) b.putAll(extras);
            extras = b;
        }
        return r;
    }

    public String toURI() {
        return toUri(0);
    }

    public String toUri(int how) {
        StringBuilder b = new StringBuilder(data == null ? "" : data.toString()).append("#Intent;");
        if (action != null) b.append("action=").append(Uri.encode(action)).append(';');
        if (categories != null) for (String c : categories) b.append("category=").append(Uri.encode(c)).append(';');
        if (type != null) b.append("type=").append(Uri.encode(type, "/")).append(';');
        if (flags != 0) b.append("launchFlags=0x").append(Integer.toHexString(flags)).append(';');
        if (pkg != null) b.append("package=").append(Uri.encode(pkg)).append(';');
        if (component != null) b.append("component=").append(Uri.encode(component.flattenToShortString(), "/")).append(';');
        return b.append("end").toString();
    }

    public String toString() {
        StringBuilder b = new StringBuilder("Intent {");
        if (action != null) b.append(" act=").append(action);
        if (categories != null) b.append(" cat=").append(categories);
        if (data != null) b.append(" dat=").append(data);
        if (type != null) b.append(" typ=").append(type);
        if (flags != 0) b.append(" flg=0x").append(Integer.toHexString(flags));
        if (pkg != null) b.append(" pkg=").append(pkg);
        if (component != null) b.append(" cmp=").append(component.flattenToShortString());
        if (extras != null) b.append(" (has extras)");
        return b.append(" }").toString();
    }

    public int describeContents() {
        return 0;
    }

    public void writeToParcel(Parcel p, int f) {
        p.writeString(action);
        p.writeParcelable(data, f);
        p.writeString(type);
        p.writeInt(flags);
        p.writeString(pkg);
        p.writeParcelable(component, f);
        p.writeStringList(categories == null ? null : new ArrayList<String>(categories));
        p.writeBundle(extras);
    }

    public void readFromParcel(Parcel p) {
        action = p.readString();
        data = p.readParcelable(null);
        type = p.readString();
        flags = p.readInt();
        pkg = p.readString();
        component = p.readParcelable(null);
        ArrayList<String> c = p.createStringArrayList();
        categories = c == null ? null : new HashSet<String>(c);
        extras = p.readBundle();
    }

    // --- extras ---

    private Bundle extras() {
        if (extras == null) extras = new Bundle();
        return extras;
    }

    public void setExtrasClassLoader(ClassLoader l) {}

    public Bundle getExtras() {
        return extras == null ? null : new Bundle(extras);
    }

    public Intent putExtras(Bundle b) {
        extras().putAll(b);
        return this;
    }

    public Intent putExtras(Intent i) {
        if (i.extras != null) extras().putAll(i.extras);
        return this;
    }

    public Intent replaceExtras(Bundle b) {
        extras = b == null ? null : new Bundle(b);
        return this;
    }

    public Intent replaceExtras(Intent i) {
        return replaceExtras(i.extras);
    }

    public void removeExtra(String k) {
        if (extras != null) extras.remove(k);
    }

    public boolean hasExtra(String k) {
        return extras != null && extras.containsKey(k);
    }

    public boolean hasFileDescriptors() {
        return false;
    }

    public Intent putExtra(String k, String v) {
        extras().putString(k, v);
        return this;
    }

    public String getStringExtra(String k) {
        return extras().getString(k);
    }

    public Intent putExtra(String k, int v) {
        extras().putInt(k, v);
        return this;
    }

    public int getIntExtra(String k, int other) {
        return extras().getInt(k, other);
    }

    public Intent putExtra(String k, long v) {
        extras().putLong(k, v);
        return this;
    }

    public long getLongExtra(String k, long other) {
        return extras().getLong(k, other);
    }

    public Intent putExtra(String k, float v) {
        extras().putFloat(k, v);
        return this;
    }

    public float getFloatExtra(String k, float other) {
        return extras().getFloat(k, other);
    }

    public Intent putExtra(String k, double v) {
        extras().putDouble(k, v);
        return this;
    }

    public double getDoubleExtra(String k, double other) {
        return extras().getDouble(k, other);
    }

    public Intent putExtra(String k, boolean v) {
        extras().putBoolean(k, v);
        return this;
    }

    public boolean getBooleanExtra(String k, boolean other) {
        return extras().getBoolean(k, other);
    }

    public Intent putExtra(String k, byte v) {
        extras().putByte(k, v);
        return this;
    }

    public byte getByteExtra(String k, byte other) {
        return extras().getByte(k, other);
    }

    public Intent putExtra(String k, short v) {
        extras().putShort(k, v);
        return this;
    }

    public short getShortExtra(String k, short other) {
        return extras().getShort(k, other);
    }

    public Intent putExtra(String k, char v) {
        extras().putChar(k, v);
        return this;
    }

    public char getCharExtra(String k, char other) {
        return extras().getChar(k, other);
    }

    public Intent putExtra(String k, CharSequence v) {
        extras().putCharSequence(k, v);
        return this;
    }

    public CharSequence getCharSequenceExtra(String k) {
        return extras().getCharSequence(k);
    }

    public Intent putExtra(String k, Bundle v) {
        extras().putBundle(k, v);
        return this;
    }

    public Bundle getBundleExtra(String k) {
        return extras().getBundle(k);
    }

    public Intent putExtra(String k, java.io.Serializable v) {
        extras().putSerializable(k, v);
        return this;
    }

    public java.io.Serializable getSerializableExtra(String k) {
        return extras().getSerializable(k);
    }

    public Intent putExtra(String k, Parcelable v) {
        extras().putParcelable(k, v);
        return this;
    }

    public <T extends Parcelable> T getParcelableExtra(String k) {
        return extras().<T>getParcelable(k);
    }

    public Intent putExtra(String k, String[] v) {
        extras().putStringArray(k, v);
        return this;
    }

    public String[] getStringArrayExtra(String k) {
        return extras().getStringArray(k);
    }

    public Intent putExtra(String k, int[] v) {
        extras().putIntArray(k, v);
        return this;
    }

    public int[] getIntArrayExtra(String k) {
        return extras().getIntArray(k);
    }

    public Intent putExtra(String k, long[] v) {
        extras().putLongArray(k, v);
        return this;
    }

    public long[] getLongArrayExtra(String k) {
        return extras().getLongArray(k);
    }

    public Intent putExtra(String k, float[] v) {
        extras().putFloatArray(k, v);
        return this;
    }

    public float[] getFloatArrayExtra(String k) {
        return extras().getFloatArray(k);
    }

    public Intent putExtra(String k, double[] v) {
        extras().putDoubleArray(k, v);
        return this;
    }

    public double[] getDoubleArrayExtra(String k) {
        return extras().getDoubleArray(k);
    }

    public Intent putExtra(String k, boolean[] v) {
        extras().putBooleanArray(k, v);
        return this;
    }

    public boolean[] getBooleanArrayExtra(String k) {
        return extras().getBooleanArray(k);
    }

    public Intent putExtra(String k, byte[] v) {
        extras().putByteArray(k, v);
        return this;
    }

    public byte[] getByteArrayExtra(String k) {
        return extras().getByteArray(k);
    }

    public Intent putExtra(String k, short[] v) {
        extras().putShortArray(k, v);
        return this;
    }

    public short[] getShortArrayExtra(String k) {
        return extras().getShortArray(k);
    }

    public Intent putExtra(String k, char[] v) {
        extras().putCharArray(k, v);
        return this;
    }

    public char[] getCharArrayExtra(String k) {
        return extras().getCharArray(k);
    }

    public Intent putExtra(String k, CharSequence[] v) {
        extras().putCharSequenceArray(k, v);
        return this;
    }

    public CharSequence[] getCharSequenceArrayExtra(String k) {
        return extras().getCharSequenceArray(k);
    }

    public Intent putExtra(String k, Parcelable[] v) {
        extras().putParcelableArray(k, v);
        return this;
    }

    public Parcelable[] getParcelableArrayExtra(String k) {
        return extras().getParcelableArray(k);
    }

    public Intent putStringArrayListExtra(String k, ArrayList<String> v) {
        extras().putStringArrayList(k, v);
        return this;
    }

    public ArrayList<String> getStringArrayListExtra(String k) {
        return extras().getStringArrayList(k);
    }

    public Intent putIntegerArrayListExtra(String k, ArrayList<Integer> v) {
        extras().putIntegerArrayList(k, v);
        return this;
    }

    public ArrayList<Integer> getIntegerArrayListExtra(String k) {
        return extras().getIntegerArrayList(k);
    }

    public Intent putCharSequenceArrayListExtra(String k, ArrayList<CharSequence> v) {
        extras().putCharSequenceArrayList(k, v);
        return this;
    }

    public ArrayList<CharSequence> getCharSequenceArrayListExtra(String k) {
        return extras().getCharSequenceArrayList(k);
    }

    public Intent putParcelableArrayListExtra(String k, ArrayList<? extends Parcelable> v) {
        extras().putParcelableArrayList(k, v);
        return this;
    }

    public <T extends Parcelable> ArrayList<T> getParcelableArrayListExtra(String k) {
        return extras().<T>getParcelableArrayList(k);
    }
}
