package java.util;

public class Date implements Comparable<Date>, Cloneable, java.io.Serializable {
    private static final java.text.SimpleDateFormat TEXT = new java.text.SimpleDateFormat("EEE MMM dd HH:mm:ss zzz yyyy", Locale.US);
    private long time;

    public Date() {
        this(System.currentTimeMillis());
    }

    public Date(long time) {
        this.time = time;
    }

    @Deprecated
    public Date(int year, int month, int day) {
        this(year, month, day, 0, 0, 0);
    }

    @Deprecated
    public Date(int year, int month, int day, int hour, int minute) {
        this(year, month, day, hour, minute, 0);
    }

    @Deprecated
    public Date(int year, int month, int day, int hour, int minute, int second) {
        this(new GregorianCalendar(year + 1900, month, day, hour, minute, second).getTimeInMillis());
    }

    public long getTime() {
        return time;
    }

    public void setTime(long t) {
        time = t;
    }

    public boolean before(Date d) {
        return time < d.time;
    }

    public boolean after(Date d) {
        return time > d.time;
    }

    private int field(int f) {
        Calendar c = new GregorianCalendar();
        c.setTimeInMillis(time);
        return c.get(f);
    }

    @Deprecated
    public int getYear() {
        return field(Calendar.YEAR) - 1900;
    }

    @Deprecated
    public int getMonth() {
        return field(Calendar.MONTH);
    }

    @Deprecated
    public int getDate() {
        return field(Calendar.DATE);
    }

    @Deprecated
    public int getDay() {
        return field(Calendar.DAY_OF_WEEK) - 1;
    }

    @Deprecated
    public int getHours() {
        return field(Calendar.HOUR_OF_DAY);
    }

    @Deprecated
    public int getMinutes() {
        return field(Calendar.MINUTE);
    }

    @Deprecated
    public int getSeconds() {
        return field(Calendar.SECOND);
    }

    @Deprecated
    public int getTimezoneOffset() {
        return -TimeZone.getDefault().getOffset(time) / 60000;
    }

    public Object clone() {
        return new Date(time);
    }

    public int compareTo(Date d) {
        return Long.compare(time, d.time);
    }

    public boolean equals(Object o) {
        return o instanceof Date && ((Date) o).time == time;
    }

    public int hashCode() {
        return (int) (time ^ time >>> 32);
    }

    public String toString() {
        synchronized (TEXT) {
            TEXT.setTimeZone(TimeZone.getDefault());
            return TEXT.format(this);
        }
    }
}
