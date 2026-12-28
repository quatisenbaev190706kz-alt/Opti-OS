package java.text;

import java.util.Calendar;
import java.util.Date;
import java.util.Locale;
import java.util.TimeZone;

public abstract class DateFormat extends Format {
    public static final int FULL = 0, LONG = 1, MEDIUM = 2, SHORT = 3, DEFAULT = 2;
    private static final String[] DATE = {"EEEE, MMMM d, y", "MMMM d, y", "MMM d, y", "M/d/yy"};
    private static final String[] DATE_RU = {"EEEE, d MMMM y\u00a0'г'.", "d MMMM y\u00a0'г'.", "d MMM y\u00a0'г'.", "dd.MM.y"};
    private static final String[] TIME = {"h:mm:ss a zzzz", "h:mm:ss a z", "h:mm:ss a", "h:mm a"};
    private static final String[] TIME_RU = {"HH:mm:ss zzzz", "HH:mm:ss z", "HH:mm:ss", "HH:mm"};

    protected Calendar calendar;

    protected DateFormat() {}

    private static DateFormat make(int date, int time, Locale l) {
        boolean ru = l.getLanguage().equals("ru");
        String d = date < 0 ? "" : (ru ? DATE_RU : DATE)[date], t = time < 0 ? "" : (ru ? TIME_RU : TIME)[time];
        return new SimpleDateFormat(d + (date < 0 || time < 0 ? "" : ", ") + t, l);
    }

    public static final DateFormat getInstance() {
        return getDateTimeInstance(SHORT, SHORT);
    }

    public static final DateFormat getDateInstance() {
        return getDateInstance(DEFAULT);
    }

    public static final DateFormat getDateInstance(int style) {
        return getDateInstance(style, Locale.getDefault());
    }

    public static final DateFormat getDateInstance(int style, Locale l) {
        return make(style, -1, l);
    }

    public static final DateFormat getTimeInstance() {
        return getTimeInstance(DEFAULT);
    }

    public static final DateFormat getTimeInstance(int style) {
        return getTimeInstance(style, Locale.getDefault());
    }

    public static final DateFormat getTimeInstance(int style, Locale l) {
        return make(-1, style, l);
    }

    public static final DateFormat getDateTimeInstance() {
        return getDateTimeInstance(DEFAULT, DEFAULT);
    }

    public static final DateFormat getDateTimeInstance(int date, int time) {
        return getDateTimeInstance(date, time, Locale.getDefault());
    }

    public static final DateFormat getDateTimeInstance(int date, int time, Locale l) {
        return make(date, time, l);
    }

    public final String format(Date d) {
        return format(d, new StringBuffer(), new FieldPosition(0)).toString();
    }

    public final StringBuffer format(Object o, StringBuffer to, FieldPosition p) {
        if (o instanceof Date) return format((Date) o, to, p);
        if (o instanceof Number) return format(new Date(((Number) o).longValue()), to, p);
        throw new IllegalArgumentException("Cannot format given Object as a Date");
    }

    public abstract StringBuffer format(Date d, StringBuffer to, FieldPosition p);
    public abstract Date parse(String s, ParsePosition p);

    public Date parse(String s) throws ParseException {
        ParsePosition p = new ParsePosition(0);
        Date d = parse(s, p);
        if (p.getIndex() == 0) throw new ParseException("Unparseable date: \"" + s + "\"", p.getErrorIndex());
        return d;
    }

    public Object parseObject(String s, ParsePosition p) {
        return parse(s, p);
    }

    public Calendar getCalendar() {
        return calendar;
    }

    public void setCalendar(Calendar c) {
        calendar = c;
    }

    public TimeZone getTimeZone() {
        return calendar.getTimeZone();
    }

    public void setTimeZone(TimeZone z) {
        calendar.setTimeZone(z);
    }

    public void setLenient(boolean on) {
        calendar.setLenient(on);
    }

    public boolean isLenient() {
        return calendar.isLenient();
    }

    public Object clone() {
        DateFormat f = (DateFormat) super.clone();
        f.calendar = (Calendar) calendar.clone();
        return f;
    }
}
