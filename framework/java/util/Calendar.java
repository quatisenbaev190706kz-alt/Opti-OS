package java.util;

public abstract class Calendar implements Comparable<Calendar>, Cloneable, java.io.Serializable {
    public static final int ERA = 0, YEAR = 1, MONTH = 2, WEEK_OF_YEAR = 3, WEEK_OF_MONTH = 4, DATE = 5, DAY_OF_MONTH = 5;
    public static final int DAY_OF_YEAR = 6, DAY_OF_WEEK = 7, DAY_OF_WEEK_IN_MONTH = 8, AM_PM = 9, HOUR = 10, HOUR_OF_DAY = 11;
    public static final int MINUTE = 12, SECOND = 13, MILLISECOND = 14, ZONE_OFFSET = 15, DST_OFFSET = 16, FIELD_COUNT = 17;
    public static final int SUNDAY = 1, MONDAY = 2, TUESDAY = 3, WEDNESDAY = 4, THURSDAY = 5, FRIDAY = 6, SATURDAY = 7;
    public static final int JANUARY = 0, FEBRUARY = 1, MARCH = 2, APRIL = 3, MAY = 4, JUNE = 5, JULY = 6, AUGUST = 7;
    public static final int SEPTEMBER = 8, OCTOBER = 9, NOVEMBER = 10, DECEMBER = 11, UNDECIMBER = 12;
    public static final int AM = 0, PM = 1, ALL_STYLES = 0, SHORT = 1, LONG = 2;

    protected int[] fields = new int[FIELD_COUNT];
    protected long time;
    protected boolean isTimeSet;
    /** When each field was set, as a counter: 0 is never, 1 computed from the time. Later ones win. */
    int[] stamp = new int[FIELD_COUNT];
    private int next = 2;
    private boolean lenient = true;
    private TimeZone zone;
    private int first, minimal;

    protected Calendar() {
        this(TimeZone.getDefault(), Locale.getDefault());
    }

    protected Calendar(TimeZone z, Locale l) {
        zone = z;
        boolean sunday = l.getCountry().equals("US") || l.getCountry().isEmpty() && !l.getLanguage().equals("ru");
        first = sunday ? SUNDAY : MONDAY;
        minimal = sunday ? 1 : 4;
    }

    public static Calendar getInstance() {
        return new GregorianCalendar();
    }

    public static Calendar getInstance(TimeZone z) {
        return new GregorianCalendar(z);
    }

    public static Calendar getInstance(Locale l) {
        return new GregorianCalendar(l);
    }

    public static Calendar getInstance(TimeZone z, Locale l) {
        return new GregorianCalendar(z, l);
    }

    protected abstract void computeTime();
    protected abstract void computeFields();
    public abstract void add(int field, int amount);
    public abstract void roll(int field, boolean up);
    public abstract int getMinimum(int field);
    public abstract int getMaximum(int field);
    public abstract int getGreatestMinimum(int field);
    public abstract int getLeastMaximum(int field);

    public int getActualMinimum(int field) {
        return getMinimum(field);
    }

    public int getActualMaximum(int field) {
        return getMaximum(field);
    }

    public long getTimeInMillis() {
        if (!isTimeSet) {
            computeTime();
            isTimeSet = true;
        }
        return time;
    }

    public void setTimeInMillis(long t) {
        time = t;
        isTimeSet = true;
        fill();
    }

    private void fill() {
        computeFields();
        Arrays.fill(stamp, 1);
        next = 2;
    }

    /** Brings all fields in line with what has been set. */
    protected void complete() {
        if (isTimeSet) return;
        getTimeInMillis();
        fill();
    }

    public final Date getTime() {
        return new Date(getTimeInMillis());
    }

    public final void setTime(Date d) {
        setTimeInMillis(d.getTime());
    }

    public int get(int field) {
        complete();
        return fields[field];
    }

    public void set(int field, int value) {
        fields[field] = value;
        stamp[field] = next++;
        isTimeSet = false;
    }

    public final void set(int year, int month, int day) {
        set(YEAR, year);
        set(MONTH, month);
        set(DATE, day);
    }

    public final void set(int year, int month, int day, int hour, int minute) {
        set(year, month, day);
        set(HOUR_OF_DAY, hour);
        set(MINUTE, minute);
    }

    public final void set(int year, int month, int day, int hour, int minute, int second) {
        set(year, month, day, hour, minute);
        set(SECOND, second);
    }

    public final void clear() {
        Arrays.fill(fields, 0);
        Arrays.fill(stamp, 0);
        isTimeSet = false;
    }

    public final void clear(int field) {
        fields[field] = 0;
        stamp[field] = 0;
        isTimeSet = false;
    }

    public final boolean isSet(int field) {
        return stamp[field] != 0;
    }

    public void roll(int field, int amount) {
        for (; amount > 0; amount--) roll(field, true);
        for (; amount < 0; amount++) roll(field, false);
    }

    public TimeZone getTimeZone() {
        return zone;
    }

    public void setTimeZone(TimeZone z) {
        // What has been set so far stays as it reads, a time stays the same moment.
        zone = z;
        if (isTimeSet) fill();
    }

    public void setLenient(boolean on) {
        lenient = on;
    }

    public boolean isLenient() {
        return lenient;
    }

    public int getFirstDayOfWeek() {
        return first;
    }

    public void setFirstDayOfWeek(int d) {
        first = d;
        if (isTimeSet) fill();
    }

    public int getMinimalDaysInFirstWeek() {
        return minimal;
    }

    public void setMinimalDaysInFirstWeek(int n) {
        minimal = n;
        if (isTimeSet) fill();
    }

    /** The name of a month, weekday, half of the day or era; null for other fields. */
    public String getDisplayName(int field, int style, Locale l) {
        java.text.DateFormatSymbols s = new java.text.DateFormatSymbols(l);
        String[] v = field == MONTH ? style == LONG ? s.getMonths() : s.getShortMonths()
            : field == DAY_OF_WEEK ? style == LONG ? s.getWeekdays() : s.getShortWeekdays()
            : field == AM_PM ? s.getAmPmStrings() : field == ERA ? s.getEras() : null;
        return v == null ? null : v[get(field)];
    }

    public boolean before(Object o) {
        return o instanceof Calendar && compareTo((Calendar) o) < 0;
    }

    public boolean after(Object o) {
        return o instanceof Calendar && compareTo((Calendar) o) > 0;
    }

    public int compareTo(Calendar c) {
        return Long.compare(getTimeInMillis(), c.getTimeInMillis());
    }

    public boolean equals(Object o) {
        if (!(o instanceof Calendar)) return false;
        Calendar c = (Calendar) o;
        return compareTo(c) == 0 && lenient == c.lenient && first == c.first && minimal == c.minimal && zone.equals(c.zone);
    }

    public int hashCode() {
        long t = getTimeInMillis();
        return (int) (t ^ t >>> 32) ^ first << 2 ^ minimal << 5 ^ zone.hashCode();
    }

    public Object clone() {
        try {
            Calendar c = (Calendar) super.clone();
            c.fields = fields.clone();
            c.stamp = stamp.clone();
            c.zone = (TimeZone) zone.clone();
            return c;
        } catch (CloneNotSupportedException e) {
            throw new AssertionError(e);
        }
    }

    public String toString() {
        return getClass().getName() + "[time=" + getTimeInMillis() + ",zone=" + zone + "]";
    }
}
