package java.util;

/**
 * Zones are offsets from Greenwich: the one from the settings, GMT and
 * GMT+hh:mm. There is no database of places and of summer time, so other
 * names give GMT, which is what Android does with names it does not know.
 */
public abstract class TimeZone implements Cloneable, java.io.Serializable {
    public static final int SHORT = 0, LONG = 1;
    private static TimeZone own;
    private String id;

    public static TimeZone getDefault() {
        if (own != null) return own;
        int minutes = opti.Native.utcOffset();
        return new SimpleTimeZone(minutes * 60000, minutes == 0 ? "GMT" : name(minutes, true, true));
    }

    public static void setDefault(TimeZone z) {
        own = z;
    }

    /** GMT+05:30, +0530 or +05:30 */
    static String name(int minutes, boolean gmt, boolean colon) {
        int m = Math.abs(minutes);
        return (gmt ? "GMT" : "") + (minutes < 0 ? '-' : '+') + m / 600 + m / 60 % 10 + (colon ? ":" : "") + m % 60 / 10 + m % 10;
    }

    public static TimeZone getTimeZone(String id) {
        if (id.equals("UTC") || id.equals("Etc/UTC") || id.equals("Zulu") || id.equals("UCT")) return new SimpleTimeZone(0, id);
        if (id.startsWith("GMT") && id.length() > 4) {
            int[] end = {3};
            int m = offset(id, end);
            if (end[0] == id.length()) return new SimpleTimeZone(m * 60000, m == 0 ? "GMT" : name(m, true, true));
        }
        return new SimpleTimeZone(0, "GMT");
    }

    /**
     * Reads +5, +05, +530, +0530 or +05:30 at at[0] and moves that to the end,
     * or leaves it alone if there is none.
     */
    public static int opti$offset(String s, int[] at) {
        return offset(s, at);
    }

    private static int offset(String s, int[] at) {
        int i = at[0];
        if (i >= s.length() || s.charAt(i) != '+' && s.charAt(i) != '-') return 0;
        boolean minus = s.charAt(i++) == '-';
        int start = i, v = 0;
        while (i < s.length() && i < start + 4 && Character.isDigit(s.charAt(i))) v = v * 10 + s.charAt(i++) - '0';
        int n = i - start, h = n > 2 ? v / 100 : v, m = n > 2 ? v % 100 : 0;
        if (n == 0) return 0;
        if (n <= 2 && i + 2 < s.length() && s.charAt(i) == ':' && Character.isDigit(s.charAt(i + 1)) && Character.isDigit(s.charAt(i + 2))) {
            m = (s.charAt(i + 1) - '0') * 10 + s.charAt(i + 2) - '0';
            i += 3;
        }
        if (h > 23 || m > 59) return 0;
        at[0] = i;
        return minus ? -(h * 60 + m) : h * 60 + m;
    }

    public static String[] getAvailableIDs() {
        return new String[] {"GMT", "UTC"};
    }

    public abstract int getRawOffset();
    public abstract void setRawOffset(int ms);
    public abstract boolean useDaylightTime();
    public abstract boolean inDaylightTime(Date d);
    public abstract int getOffset(int era, int year, int month, int day, int weekday, int ms);

    public int getOffset(long time) {
        return getRawOffset();
    }

    public int getDSTSavings() {
        return 0;
    }

    public String getID() {
        return id;
    }

    public void setID(String s) {
        if (s == null) throw new NullPointerException();
        id = s;
    }

    public final String getDisplayName() {
        return getDisplayName(false, LONG, Locale.getDefault());
    }

    public final String getDisplayName(Locale l) {
        return getDisplayName(false, LONG, l);
    }

    public final String getDisplayName(boolean summer, int style) {
        return getDisplayName(summer, style, Locale.getDefault());
    }

    public String getDisplayName(boolean summer, int style, Locale l) {
        int m = getRawOffset() / 60000;
        return m == 0 ? id : name(m, true, true);
    }

    public boolean hasSameRules(TimeZone z) {
        return z != null && z.getRawOffset() == getRawOffset();
    }

    public Object clone() {
        return new SimpleTimeZone(getRawOffset(), id);
    }
}
