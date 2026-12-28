package android.text.format;

import android.content.Context;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;

public class DateFormat {
    /** The system shows the time like this everywhere. */
    public static boolean is24HourFormat(Context c) {
        return true;
    }

    public static java.text.DateFormat getTimeFormat(Context c) {
        return new SimpleDateFormat("HH:mm");
    }

    public static java.text.DateFormat getDateFormat(Context c) {
        return java.text.DateFormat.getDateInstance(java.text.DateFormat.SHORT);
    }

    public static java.text.DateFormat getMediumDateFormat(Context c) {
        return java.text.DateFormat.getDateInstance(java.text.DateFormat.MEDIUM);
    }

    public static java.text.DateFormat getLongDateFormat(Context c) {
        return java.text.DateFormat.getDateInstance(java.text.DateFormat.LONG);
    }

    public static CharSequence format(CharSequence pattern, long time) {
        return format(pattern, new Date(time));
    }

    public static CharSequence format(CharSequence pattern, Date d) {
        return new SimpleDateFormat(pattern.toString()).format(d);
    }

    public static CharSequence format(CharSequence pattern, Calendar c) {
        SimpleDateFormat f = new SimpleDateFormat(pattern.toString());
        f.setTimeZone(c.getTimeZone());
        return f.format(c.getTime());
    }
}
