package java.text;

import java.util.Calendar;
import java.util.Date;
import java.util.GregorianCalendar;
import java.util.Locale;
import java.util.TimeZone;

public class SimpleDateFormat extends DateFormat {
    private static final String LETTERS = "GyMLdDHhKkmsSEucawWFzZXY";

    private String pattern;
    private DateFormatSymbols names;
    /** where the hundred years begin that yy means */
    private Date century;

    public SimpleDateFormat() {
        this("M/d/yy h:mm a");
    }

    public SimpleDateFormat(String pattern) {
        this(pattern, Locale.getDefault());
    }

    public SimpleDateFormat(String pattern, Locale l) {
        this(pattern, new DateFormatSymbols(l), l);
    }

    public SimpleDateFormat(String pattern, DateFormatSymbols names) {
        this(pattern, names, Locale.getDefault());
    }

    private SimpleDateFormat(String pattern, DateFormatSymbols names, Locale l) {
        this.names = names;
        calendar = new GregorianCalendar(l);
        applyPattern(pattern);
    }

    public void applyPattern(String p) {
        boolean quoted = false;
        for (int i = 0; i < p.length(); i++) {
            char c = p.charAt(i);
            if (c == '\'') quoted = !quoted;
            else if (!quoted && (c >= 'a' && c <= 'z' || c >= 'A' && c <= 'Z') && LETTERS.indexOf(c) < 0) {
                throw new IllegalArgumentException("Unknown pattern character '" + c + "'");
            }
        }
        if (quoted) throw new IllegalArgumentException("Unterminated quote");
        pattern = p;
    }

    public String toPattern() {
        return pattern;
    }

    public DateFormatSymbols getDateFormatSymbols() {
        return names;
    }

    public void setDateFormatSymbols(DateFormatSymbols s) {
        names = s;
    }

    public Date get2DigitYearStart() {
        if (century == null) {
            Calendar c = new GregorianCalendar();
            c.add(Calendar.YEAR, -80);
            century = c.getTime();
        }
        return century;
    }

    public void set2DigitYearStart(Date d) {
        century = d;
    }

    /**
     * The next piece of the pattern from i: text, or a run of one letter.
     * Returns its end; for text, out gets what it stands for.
     */
    private int piece(int i, StringBuilder out) {
        char c = pattern.charAt(i);
        out.setLength(0);
        if (c != '\'' && LETTERS.indexOf(c) >= 0) {
            int j = i;
            while (j < pattern.length() && pattern.charAt(j) == c) j++;
            return j;
        }
        boolean quoted = false;
        for (; i < pattern.length(); i++) {
            c = pattern.charAt(i);
            if (c == '\'') {
                if (i + 1 < pattern.length() && pattern.charAt(i + 1) == '\'') out.append(pattern.charAt(++i));
                else quoted = !quoted;
            } else if (!quoted && LETTERS.indexOf(c) >= 0) {
                break;
            } else {
                out.append(c);
            }
        }
        return i;
    }

    private static void number(StringBuffer b, int v, int digits) {
        String s = Integer.toString(v);
        for (int i = s.length(); i < digits; i++) b.append('0');
        b.append(s);
    }

    /** The calendar field of a letter that is a plain number, or -1. */
    private static int field(char c) {
        switch (c) {
            case 'd': return Calendar.DATE;
            case 'D': return Calendar.DAY_OF_YEAR;
            case 'H':
            case 'k': return Calendar.HOUR_OF_DAY;
            case 'h':
            case 'K': return Calendar.HOUR;
            case 'm': return Calendar.MINUTE;
            case 's': return Calendar.SECOND;
            case 'S': return Calendar.MILLISECOND;
            case 'w': return Calendar.WEEK_OF_YEAR;
            case 'W': return Calendar.WEEK_OF_MONTH;
            case 'F': return Calendar.DAY_OF_WEEK_IN_MONTH;
            default: return -1;
        }
    }

    public StringBuffer format(Date d, StringBuffer b, FieldPosition p) {
        Calendar c = calendar;
        c.setTime(d);
        StringBuilder text = new StringBuilder();
        for (int i = 0; i < pattern.length(); ) {
            char k = pattern.charAt(i);
            int end = piece(i, text), n = end - i;
            i = end;
            if (text.length() > 0 || LETTERS.indexOf(k) < 0) {
                b.append(text);
                continue;
            }
            switch (k) {
                case 'G': b.append(names.getEras()[c.get(Calendar.ERA)]); break;
                case 'y':
                case 'Y':
                    int y = c.get(Calendar.YEAR);
                    if (k == 'Y') {
                        // The year that the week belongs to.
                        int w = c.get(Calendar.WEEK_OF_YEAR), m = c.get(Calendar.MONTH);
                        y += w == 1 && m == 11 ? 1 : w > 50 && m == 0 ? -1 : 0;
                    }
                    if (n == 2) number(b, y % 100, 2);
                    else number(b, y, n);
                    break;
                case 'M':
                case 'L':
                    int m = c.get(Calendar.MONTH);
                    if (n < 3) number(b, m + 1, n);
                    else b.append((k == 'M' ? n == 3 ? names.getShortMonths() : names.getMonths() : n == 3 ? names.shortAlone : names.alone)[m]);
                    break;
                case 'E':
                case 'c':
                    b.append((n < 4 ? names.getShortWeekdays() : names.getWeekdays())[c.get(Calendar.DAY_OF_WEEK)]);
                    break;
                case 'u': number(b, (c.get(Calendar.DAY_OF_WEEK) + 5) % 7 + 1, n); break;
                case 'a': b.append(names.getAmPmStrings()[c.get(Calendar.AM_PM)]); break;
                case 'z': b.append(c.getTimeZone().getDisplayName(false, n < 4 ? TimeZone.SHORT : TimeZone.LONG)); break;
                case 'Z':
                case 'X':
                    int o = c.get(Calendar.ZONE_OFFSET) / 60000;
                    if (k == 'X' && o == 0) {
                        b.append('Z');
                        break;
                    }
                    int a = Math.abs(o);
                    b.append(o < 0 ? '-' : '+');
                    number(b, a / 60, 2);
                    if (k == 'X' && n == 1) break;
                    if (k == 'X' && n == 3) b.append(':');
                    number(b, a % 60, 2);
                    break;
                default:
                    int v = c.get(field(k));
                    if (v == 0 && (k == 'h' || k == 'k')) v = k == 'h' ? 12 : 24;
                    number(b, v, n);
            }
        }
        return b;
    }

    /** The longest of the names that s continues with at i, or -1. */
    private static int name(String s, int i, String[] v) {
        int best = -1;
        for (int k = 0; k < v.length; k++) {
            if (!v[k].isEmpty() && s.regionMatches(true, i, v[k], 0, v[k].length()) && (best < 0 || v[k].length() > v[best].length())) best = k;
        }
        return best;
    }

    private static Date fail(ParsePosition p, int at) {
        p.setErrorIndex(at);
        return null;
    }

    public Date parse(String s, ParsePosition p) {
        TimeZone own = calendar.getTimeZone();
        Calendar c = calendar;
        c.clear();
        int at = p.getIndex(), half = -1, shortYear = -1;
        StringBuilder text = new StringBuilder();
        for (int i = 0; i < pattern.length(); ) {
            char k = pattern.charAt(i);
            int end = piece(i, text), n = end - i;
            i = end;
            if (text.length() > 0 || LETTERS.indexOf(k) < 0) {
                for (int j = 0; j < text.length(); j++) {
                    char t = text.charAt(j);
                    if (t == ' ' || t == '\t') {
                        // One blank or several, and none at the end of a piece before another blank.
                        if (at >= s.length() || s.charAt(at) != ' ' && s.charAt(at) != '\t') return fail(p, at);
                        while (at < s.length() && (s.charAt(at) == ' ' || s.charAt(at) == '\t')) at++;
                        while (j + 1 < text.length() && (text.charAt(j + 1) == ' ' || text.charAt(j + 1) == '\t')) j++;
                    } else if (at >= s.length() || s.charAt(at) != t) {
                        return fail(p, at);
                    } else {
                        at++;
                    }
                }
                continue;
            }
            if (k != 'z' && k != 'Z' && k != 'X') while (at < s.length() && (s.charAt(at) == ' ' || s.charAt(at) == '\t')) at++;
            String[][] words = k == 'G' ? new String[][] {names.getEras()} : k == 'a' ? new String[][] {names.getAmPmStrings()}
                : k == 'E' || k == 'c' ? new String[][] {names.getWeekdays(), names.getShortWeekdays()}
                : (k == 'M' || k == 'L') && n > 2 ? new String[][] {names.getMonths(), names.getShortMonths(), names.alone, names.shortAlone} : null;
            if (words != null) {
                int found = -1, length = 0;
                for (String[] v : words) {
                    int f = name(s, at, v);
                    if (f >= 0 && v[f].length() > length) {
                        found = f;
                        length = v[f].length();
                    }
                }
                if (found < 0) return fail(p, at);
                at += length;
                if (k == 'a') half = found;
                else c.set(k == 'G' ? Calendar.ERA : k == 'M' || k == 'L' ? Calendar.MONTH : Calendar.DAY_OF_WEEK, found);
                continue;
            }
            if (k == 'z' || k == 'Z' || k == 'X') {
                int start = at;
                int[] to = {at};
                int offset = 0;
                if (k == 'X' && at < s.length() && s.charAt(at) == 'Z') {
                    to[0]++;
                } else {
                    if (k != 'X' && (s.startsWith("GMT", at) || s.startsWith("UTC", at))) start = to[0] = at + 3;
                    offset = TimeZone.opti$offset(s, to);
                    if (to[0] == at) return fail(p, at);
                }
                at = to[0];
                c.set(Calendar.ZONE_OFFSET, offset * 60000);
                c.set(Calendar.DST_OFFSET, 0);
                continue;
            }
            // Numbers that touch the next number are as long as the pattern says.
            boolean tight = i < pattern.length() && "yMdDHhKkmsSuwWFLY".indexOf(pattern.charAt(i)) >= 0;
            int start = at, v = 0;
            boolean minus = k == 'y' && at + 1 < s.length() && s.charAt(at) == '-';
            if (minus) start = ++at;
            while (at < s.length() && at - start < (tight ? n : 9) && Character.isDigit(s.charAt(at))) v = v * 10 + Character.digit(s.charAt(at++), 10);
            if (at == start) return fail(p, at);
            if (minus) v = -v;
            if (k == 'y' || k == 'Y') {
                if (n <= 2 && at - start == 2 && !minus) shortYear = v;
                c.set(Calendar.YEAR, v);
            } else if (k == 'M' || k == 'L') {
                c.set(Calendar.MONTH, v - 1);
            } else if (k == 'u') {
                c.set(Calendar.DAY_OF_WEEK, v % 7 + 1);
            } else {
                if (k == 'h' && v == 12 || k == 'k' && v == 24) v = 0;
                c.set(field(k), v);
            }
        }
        if (half >= 0) c.set(Calendar.AM_PM, half);
        long t;
        try {
            if (shortYear >= 0) {
                Date from = get2DigitYearStart();
                Calendar f = new GregorianCalendar(own);
                f.setTime(from);
                int first = f.get(Calendar.YEAR), y = first - first % 100 + shortYear;
                Calendar g = (Calendar) c.clone();
                g.set(Calendar.YEAR, y);
                if (g.getTimeInMillis() < from.getTime()) y += 100;
                c.set(Calendar.YEAR, y);
            }
            t = c.getTimeInMillis();
        } catch (IllegalArgumentException e) {
            return fail(p, at);
        }
        p.setIndex(at);
        return new Date(t);
    }

    public Object clone() {
        return super.clone();
    }

    public boolean equals(Object o) {
        return o instanceof SimpleDateFormat && ((SimpleDateFormat) o).pattern.equals(pattern);
    }

    public int hashCode() {
        return pattern.hashCode();
    }
}
