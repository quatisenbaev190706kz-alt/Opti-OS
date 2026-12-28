package java.util;

public class GregorianCalendar extends Calendar {
    public static final int BC = 0, AD = 1;
    private static final long DAY = 86400000;
    /** 15 October 1582, as a day from 1970. Before it the Julian calendar counts. */
    private static final long CHANGE = -141427;
    private static final int[] BEFORE = {0, 31, 59, 90, 120, 151, 181, 212, 243, 273, 304, 334, 365};
    private static final int[] MIN = {0, 1, 0, 1, 0, 1, 1, 1, 1, 0, 0, 0, 0, 0, 0, -50400000, 0};
    private static final int[] MAX = {1, 292278994, 11, 53, 6, 31, 366, 7, 6, 1, 11, 23, 59, 59, 999, 50400000, 7200000};
    private static final int[] LEAST = {1, 292269054, 11, 52, 4, 28, 365, 7, 4, 1, 11, 23, 59, 59, 999, 50400000, 1200000};

    public GregorianCalendar() {
        this(TimeZone.getDefault(), Locale.getDefault());
    }

    public GregorianCalendar(TimeZone z) {
        this(z, Locale.getDefault());
    }

    public GregorianCalendar(Locale l) {
        this(TimeZone.getDefault(), l);
    }

    public GregorianCalendar(TimeZone z, Locale l) {
        super(z, l);
        setTimeInMillis(System.currentTimeMillis());
    }

    public GregorianCalendar(int year, int month, int day) {
        this(year, month, day, 0, 0, 0);
    }

    public GregorianCalendar(int year, int month, int day, int hour, int minute) {
        this(year, month, day, hour, minute, 0);
    }

    public GregorianCalendar(int year, int month, int day, int hour, int minute, int second) {
        super(TimeZone.getDefault(), Locale.getDefault());
        clear();
        set(year, month, day, hour, minute, second);
        complete();
    }

    private static long div(long a, long b) {
        return (a >= 0 ? a : a - b + 1) / b;
    }

    private static boolean leap(long year, boolean julian) {
        return (year & 3) == 0 && (julian || year % 100 != 0 || year % 400 == 0);
    }

    public boolean isLeapYear(int year) {
        return leap(year, year < 1582);
    }

    /** The first of January, as a day from 1970. */
    private static long yearStart(long year, boolean julian) {
        long y = year - 1, days = y * 365 + div(y, 4) - 719162;
        return julian ? days - 2 : days - div(y, 100) + div(y, 400);
    }

    private static long monthStart(long year, int month, boolean julian) {
        return yearStart(year, julian) + BEFORE[month] + (month > 1 && leap(year, julian) ? 1 : 0);
    }

    /** A day of a month as a day from 1970; both may lie outside their ranges. */
    private static long day(long year, long month, long day) {
        year += div(month, 12);
        int m = (int) (month - div(month, 12) * 12);
        long d = monthStart(year, m, false) + day - 1;
        return d >= CHANGE ? d : monthStart(year, m, true) + day - 1;
    }

    private static int month(long year, int m) {
        return (int) (day(year, m + 1, 1) - day(year, m, 1));
    }

    private int weeks(int day, int weekday) {
        // How many weeks have begun before a day counted from 1.
        int start = Math.floorMod(weekday - (day - 1) - getFirstDayOfWeek(), 7);
        int n = (day - 1 + start) / 7;
        return 7 - start >= getMinimalDaysInFirstWeek() ? n + 1 : n;
    }

    protected void computeFields() {
        int offset = getTimeZone().getOffset(time);
        long local = time + offset, d = div(local, DAY);
        int ms = (int) (local - d * DAY);
        boolean julian = d < CHANGE;
        long year = 1970 + div(d * 400, julian ? 146100 : 146097);
        while (yearStart(year, julian) > d) year--;
        while (yearStart(year + 1, julian) <= d) year++;
        int inYear = (int) (d - yearStart(year, julian)), m = 0;
        while (m < 11 && monthStart(year, m + 1, julian) <= d) m++;
        int inMonth = (int) (d - monthStart(year, m, julian)) + 1, weekday = (int) Math.floorMod(d + 4, 7L) + 1;
        if (!julian && year == 1582) inYear -= 10;

        int[] f = fields;
        f[ERA] = year > 0 ? AD : BC;
        f[YEAR] = (int) (year > 0 ? year : 1 - year);
        f[MONTH] = m;
        f[DATE] = inMonth;
        f[DAY_OF_YEAR] = inYear + 1;
        f[DAY_OF_WEEK] = weekday;
        f[DAY_OF_WEEK_IN_MONTH] = (inMonth - 1) / 7 + 1;
        f[WEEK_OF_MONTH] = weeks(inMonth, weekday);
        int w = weeks(inYear + 1, weekday);
        if (w == 0) {
            // It still belongs to the last week of the year before.
            w = weeks(inYear + 1 + (int) (day(year, 0, 1) - day(year - 1, 0, 1)), weekday);
        } else if (w >= 52) {
            int left = (int) (day(year + 1, 0, 1) - d), start = Math.floorMod(weekday - 1 + left - (getFirstDayOfWeek() - 1), 7);
            // The first of January lies in this week and enough of the week after it.
            if (left <= start && 7 - start >= getMinimalDaysInFirstWeek()) w = 1;
        }
        f[WEEK_OF_YEAR] = w;
        f[HOUR_OF_DAY] = ms / 3600000;
        f[HOUR] = f[HOUR_OF_DAY] % 12;
        f[AM_PM] = f[HOUR_OF_DAY] / 12;
        f[MINUTE] = ms / 60000 % 60;
        f[SECOND] = ms / 1000 % 60;
        f[MILLISECOND] = ms % 1000;
        f[ZONE_OFFSET] = offset;
        f[DST_OFFSET] = 0;
    }

    private int or(int field, int other) {
        return isSet(field) ? fields[field] : other;
    }

    /** When both were set, or 0. */
    private int both(int a, int b) {
        return stamp[a] == 0 || stamp[b] == 0 ? 0 : Math.max(stamp[a], stamp[b]);
    }

    protected void computeTime() {
        if (!isLenient()) {
            for (int i = 0; i < ZONE_OFFSET; i++) {
                if (stamp[i] > 1 && (fields[i] < getMinimum(i) || fields[i] > getMaximum(i))) throw new IllegalArgumentException("field " + i + ": " + fields[i]);
            }
        }
        long year = or(YEAR, 1970);
        if (or(ERA, AD) == BC) year = 1 - year;
        int month = or(MONTH, 0), weekday = or(DAY_OF_WEEK, getFirstDayOfWeek());
        int dom = stamp[DATE], wom = both(WEEK_OF_MONTH, DAY_OF_WEEK), dim = both(DAY_OF_WEEK_IN_MONTH, DAY_OF_WEEK);
        int doy = stamp[DAY_OF_YEAR], woy = both(WEEK_OF_YEAR, DAY_OF_WEEK);
        int best = Math.max(Math.max(dom, wom), Math.max(dim, Math.max(doy, woy)));
        long d;
        if (best == dom) {
            d = day(year, month, or(DATE, 1));
            if (!isLenient() && isSet(DATE) && fields[DATE] > month(year, month)) throw new IllegalArgumentException("DAY_OF_MONTH");
        } else if (best == wom && stamp[WEEK_OF_MONTH] >= stamp[WEEK_OF_YEAR] && (wom != dim || stamp[WEEK_OF_MONTH] >= stamp[DAY_OF_WEEK_IN_MONTH])) {
            d = week(day(year, month, 1), fields[WEEK_OF_MONTH], weekday);
        } else if (best == dim && stamp[DAY_OF_WEEK_IN_MONTH] >= stamp[WEEK_OF_YEAR]) {
            int n = fields[DAY_OF_WEEK_IN_MONTH];
            long start = day(year, n < 0 ? month + 1 : month, 1);
            d = start + Math.floorMod(weekday - 5 - start, 7L) + 7 * (n < 0 ? n : n - 1);
        } else if (best == doy) {
            d = day(year, 0, 1) + fields[DAY_OF_YEAR] - 1;
        } else {
            d = week(day(year, 0, 1), fields[WEEK_OF_YEAR], weekday);
        }
        long hour = both(HOUR, AM_PM) > stamp[HOUR_OF_DAY] || stamp[HOUR] > 1 && stamp[HOUR_OF_DAY] == 0 ? or(HOUR, 0) + 12 * or(AM_PM, 0) : or(HOUR_OF_DAY, 0);
        long ms = ((hour * 60 + or(MINUTE, 0)) * 60 + or(SECOND, 0)) * 1000 + or(MILLISECOND, 0);
        int offset = stamp[ZONE_OFFSET] > 1 ? fields[ZONE_OFFSET] + or(DST_OFFSET, 0) : getTimeZone().getRawOffset();
        time = d * DAY + ms - offset;
    }

    /** A weekday in week n of a month or year that begins on the day start. */
    private long week(long start, int n, int weekday) {
        int f = getFirstDayOfWeek(), into = (int) Math.floorMod(start + 5 - f, 7L);
        long first = start - into;
        if (7 - into < getMinimalDaysInFirstWeek()) first += 7;
        return first + 7L * (n - 1) + Math.floorMod(weekday - f, 7);
    }

    public void add(int field, int amount) {
        if (amount == 0) return;
        complete();
        switch (field) {
            case ERA:
                return;
            case YEAR:
            case MONTH:
                long y = fields[ERA] == BC ? 1 - fields[YEAR] : fields[YEAR], m = fields[MONTH];
                if (field == YEAR) y += amount;
                else m += amount;
                y += div(m, 12);
                m -= div(m, 12) * 12;
                move(y, (int) m);
                return;
            case WEEK_OF_YEAR:
            case WEEK_OF_MONTH:
            case DAY_OF_WEEK_IN_MONTH: shift(amount * 7 * DAY); return;
            case DATE:
            case DAY_OF_YEAR:
            case DAY_OF_WEEK: shift(amount * DAY); return;
            case AM_PM: shift(amount * DAY / 2); return;
            case HOUR:
            case HOUR_OF_DAY: shift(amount * 3600000L); return;
            case MINUTE: shift(amount * 60000L); return;
            case SECOND: shift(amount * 1000L); return;
            case MILLISECOND: shift(amount); return;
            default: throw new IllegalArgumentException();
        }
    }

    private void shift(long ms) {
        setTimeInMillis(time + ms);
    }

    /** To another month, on the same day or the last one there is. */
    private void move(long year, int month) {
        long into = Math.floorMod(time + fields[ZONE_OFFSET], DAY);
        long d = day(year, month, Math.min(fields[DATE], month(year, month)));
        setTimeInMillis(d * DAY + into - fields[ZONE_OFFSET]);
    }

    public void roll(int field, boolean up) {
        roll(field, up ? 1 : -1);
    }

    /** Changes one field and leaves the larger ones alone. */
    public void roll(int field, int amount) {
        if (amount == 0) return;
        complete();
        int v = fields[field];
        switch (field) {
            case YEAR:
                add(YEAR, fields[ERA] == BC ? -amount : amount);
                return;
            case MONTH:
                move(fields[ERA] == BC ? 1 - fields[YEAR] : fields[YEAR], Math.floorMod(v + amount, 12));
                return;
            case DAY_OF_WEEK:
                int from = Math.floorMod(v - getFirstDayOfWeek(), 7);
                shift((Math.floorMod(from + amount, 7) - from) * DAY);
                return;
            case HOUR: shift((Math.floorMod(v + amount, 12) - v) * 3600000L); return;
            case HOUR_OF_DAY: shift((Math.floorMod(v + amount, 24) - v) * 3600000L); return;
            case AM_PM: shift((Math.floorMod(v + amount, 2) - v) * DAY / 2); return;
            case MINUTE: shift((Math.floorMod(v + amount, 60) - v) * 60000L); return;
            case SECOND: shift((Math.floorMod(v + amount, 60) - v) * 1000L); return;
            case MILLISECOND: shift(Math.floorMod(v + amount, 1000) - v); return;
            case DATE:
            case DAY_OF_YEAR:
                int n = getActualMaximum(field);
                shift((Math.floorMod(v - 1 + amount, n) - (v - 1)) * DAY);
                return;
            case ERA:
                set(ERA, Math.floorMod(v + amount, 2));
                complete();
                return;
            default: throw new UnsupportedOperationException("roll field " + field);
        }
    }

    public int getMinimum(int field) {
        return MIN[field];
    }

    public int getMaximum(int field) {
        return MAX[field];
    }

    public int getGreatestMinimum(int field) {
        return MIN[field];
    }

    public int getLeastMaximum(int field) {
        return LEAST[field];
    }

    public int getActualMaximum(int field) {
        complete();
        long year = fields[ERA] == BC ? 1 - fields[YEAR] : fields[YEAR];
        Calendar c;
        switch (field) {
            case DATE: return month(year, fields[MONTH]);
            case DAY_OF_YEAR: return (int) (day(year + 1, 0, 1) - day(year, 0, 1));
            case DAY_OF_WEEK_IN_MONTH: return fields[field] + (month(year, fields[MONTH]) - fields[DATE]) / 7;
            case WEEK_OF_MONTH:
                c = (Calendar) clone();
                c.set(DATE, month(year, fields[MONTH]));
                return c.get(WEEK_OF_MONTH);
            case WEEK_OF_YEAR:
                c = (Calendar) clone();
                c.set((int) year, DECEMBER, 31);
                while (c.get(WEEK_OF_YEAR) == 1) c.add(DATE, -1);
                return c.get(WEEK_OF_YEAR);
            default: return MAX[field];
        }
    }

    public final Date getGregorianChange() {
        return new Date(CHANGE * DAY);
    }
}
