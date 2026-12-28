import java.text.*;
import java.util.*;

/** Dates and calendars. Only what the desktop Java and Android agree about. */
public class Dates {
    static final int[] FIELDS = {
        Calendar.ERA, Calendar.YEAR, Calendar.MONTH, Calendar.WEEK_OF_YEAR, Calendar.WEEK_OF_MONTH, Calendar.DATE, Calendar.DAY_OF_YEAR, Calendar.DAY_OF_WEEK,
        Calendar.DAY_OF_WEEK_IN_MONTH, Calendar.AM_PM, Calendar.HOUR, Calendar.HOUR_OF_DAY, Calendar.MINUTE, Calendar.SECOND, Calendar.MILLISECOND, Calendar.ZONE_OFFSET};

    static void p(Object o) {
        System.out.println(o);
    }

    static String all(Calendar c) {
        StringBuilder b = new StringBuilder();
        for (int f : FIELDS) b.append(c.get(f)).append(' ');
        return b.append(c.getTimeInMillis()).toString();
    }

    static void parse(String pattern, String s) {
        SimpleDateFormat f = new SimpleDateFormat(pattern, Locale.US);
        try {
            p(f.parse(s).getTime());
        } catch (ParseException e) {
            p(e.getMessage() + " " + e.getErrorOffset());
        }
    }

    static void test() throws Exception {
        TimeZone.setDefault(TimeZone.getTimeZone("GMT+05:00"));
        Random r = new Random(5);
        int sum = 0;
        // Weeks that begin on Sunday and on Monday, half of the days before 1582.
        for (int k = 0; k < 4000; k++) {
            Calendar c = new GregorianCalendar(TimeZone.getTimeZone(k % 3 == 0 ? "GMT-03:30" : k % 3 == 1 ? "UTC" : "GMT+13:00"), k % 2 == 0 ? Locale.US : Locale.UK);
            long t = k < 1000 ? 1609459200000L - 86400000L * 366 + 86400000L * k / 2 : k < 2500 ? r.nextLong() % 4000000000000L : r.nextLong() % 60000000000000L;
            c.setTimeInMillis(t);
            String before = all(c);
            sum = sum * 31 + before.hashCode();
            int f = FIELDS[1 + r.nextInt(14)], n = r.nextInt(60) - 30;
            Calendar d = (Calendar) c.clone();
            d.add(f, n);
            sum = sum * 31 + all(d).hashCode();
            if (k % 100 == 0) p(before + " + " + n + " of " + f + ": " + all(d));
            // Setting some fields in the present.
            if (k >= 2500) continue;
            d = (Calendar) c.clone();
            for (int i = r.nextInt(3); i >= 0; i--) {
                f = FIELDS[1 + r.nextInt(14)];
                d.set(f, f == Calendar.YEAR ? 1990 + r.nextInt(50) : r.nextInt(d.getMaximum(f) + 1));
            }
            sum = sum * 31 + all(d).hashCode();
            if (k % 100 == 0) p(all(d));
            sum = sum * 31 + c.getActualMaximum(Calendar.DATE) * 1000 + c.getActualMaximum(Calendar.DAY_OF_YEAR);
        }
        p(sum);
        Calendar c = new GregorianCalendar(2024, Calendar.JANUARY, 31, 10, 20, 30);
        c.add(Calendar.MONTH, 1);
        p(c.getTime());
        c.add(Calendar.YEAR, 1);
        p(c.getTime() + " " + c.getActualMaximum(Calendar.DATE));
        c.roll(Calendar.DATE, 1);
        p(c.getTime());
        c.roll(Calendar.HOUR_OF_DAY, -11);
        p(c.getTime());
        c.clear();
        p(c.getTime());
        c.setLenient(false);
        c.set(2023, Calendar.FEBRUARY, 30);
        try {
            c.getTime();
        } catch (IllegalArgumentException e) {
            p("no such day");
        }
        p(new Date(1000).before(new Date(2000)) + " " + new Date(5).equals(new Date(5)) + " " + new Date(1234567890123L));

        Date d = new Date(1234567890123L);
        for (String s : new String[] {
            "yyyy-MM-dd'T'HH:mm:ss.SSSZ", "yy/M/d h:mm a", "EEE, d MMM yyyy HH:mm:ss Z", "EEEE, MMMM dd", "D w W F u", "k K hh", "X XX XXX", "'it''s' HH 'o''clock'", "G y", "yyyyy MMMMM"}) {
            if (!s.contains("MMMMM")) p(new SimpleDateFormat(s, Locale.US).format(d));
        }
        SimpleDateFormat f = new SimpleDateFormat("d MMMM yyyy, EEEE, HH:mm | LLLL | EEE", new Locale("ru"));
        for (int m = 0; m < 12; m++) p(f.format(new Date(1700000000000L + 2600000000L * m)));
        f = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'");
        f.setTimeZone(TimeZone.getTimeZone("UTC"));
        p(f.format(d) + " " + f.parse("2026-12-28T03:42:10Z").getTime());
        parse("yyyy-MM-dd", "2026-12-28");
        parse("yyyy-MM-dd'T'HH:mm", "2026-12-28T15:00");
        parse("yyyyMMddHHmmss", "20261228034210");
        parse("EEE, dd MMM yyyy HH:mm:ss zzz", "Sun, 06 Nov 1994 08:49:37 GMT");
        parse("yyyy-MM-dd'T'HH:mm:ssX", "2026-12-28T03:42:10+03:00".replace("+03:00", "+03"));
        parse("yyyy-MM-dd'T'HH:mm:ssXXX", "2026-12-28T03:42:10-03:30");
        parse("yyyy-MM-dd'T'HH:mm:ssXXX", "2026-12-28T03:42:10Z");
        parse("yyyy-MM-dd'T'HH:mm:ss.SSSZ", "2026-12-28T03:42:10.250+0530");
        parse("M/d/yy h:mm a", "2/3/21 12:05 PM");
        parse("M/d/yy h:mm a", "2/3/21 12:05 AM");
        parse("MMMM d, yyyy", "december 5, 2020");
        parse("yyyy-MM-dd", "2026-13-45");
        parse("yyyy-MM-dd", "nonsense");
        parse("yyyy-MM-dd", "2026/12/28");
        parse("HH:mm", "7:5");
        parse("yyyy-MM-dd", " 2026-12-28 and more");
        p(new SimpleDateFormat("d MMMM yyyy", new Locale("ru")).parse("5 мая 2024").getTime());
        try {
            new SimpleDateFormat("yyyy-bb");
        } catch (IllegalArgumentException e) {
            p("bad pattern");
        }
        p(TimeZone.getTimeZone("GMT+3").getID() + " " + TimeZone.getTimeZone("GMT-0130").getRawOffset() + " " + TimeZone.getTimeZone("Nowhere/Land").getID() + " " + TimeZone.getDefault().getOffset(0));
        p(DateFormat.getDateInstance(DateFormat.LONG, Locale.US).format(d) + " | " + DateFormat.getDateInstance(DateFormat.LONG, new Locale("ru")).format(d).replace((char) 0xa0, (char) 32).replace((char) 0x202f, (char) 32) + " | " + DateFormat.getTimeInstance(DateFormat.SHORT, new Locale("ru")).format(d));
        c = Calendar.getInstance(TimeZone.getTimeZone("UTC"), Locale.US);
        c.setTime(d);
        p(c.getDisplayName(Calendar.MONTH, Calendar.LONG, Locale.US) + " " + c.getDisplayName(Calendar.DAY_OF_WEEK, Calendar.SHORT, Locale.US));
    }

    public static void main(String[] a) throws Exception {
        test();
    }
}
