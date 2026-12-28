package java.text;

import java.util.Locale;

/** English, and Russian for the language ru. */
public class DateFormatSymbols {
    private static final String[] MONTHS = words("January February March April May June July August September October November December ");
    private static final String[] DAYS = words(" Sunday Monday Tuesday Wednesday Thursday Friday Saturday");
    private static final String[] MONTHS_RU = words("января февраля марта апреля мая июня июля августа сентября октября ноября декабря ");
    private static final String[] MONTHS_RU_SHORT = words("янв. февр. мар. апр. мая июн. июл. авг. сент. окт. нояб. дек. ");
    private static final String[] MONTHS_RU_ALONE = words("январь февраль март апрель май июнь июль август сентябрь октябрь ноябрь декабрь ");
    private static final String[] MONTHS_RU_ALONE_SHORT = words("янв. февр. март апр. май июнь июль авг. сент. окт. нояб. дек. ");
    private static final String[] DAYS_RU = words(" воскресенье понедельник вторник среда четверг пятница суббота");
    private static final String[] DAYS_RU_SHORT = words(" вс пн вт ср чт пт сб");

    private String[] months, shortMonths, days, shortDays, ampm = {"AM", "PM"}, eras;
    /** without a day next to them */
    String[] alone, shortAlone;

    public DateFormatSymbols() {
        this(Locale.getDefault());
    }

    public DateFormatSymbols(Locale l) {
        boolean ru = l.getLanguage().equals("ru");
        months = ru ? MONTHS_RU : MONTHS;
        shortMonths = ru ? MONTHS_RU_SHORT : cut(MONTHS);
        days = ru ? DAYS_RU : DAYS;
        shortDays = ru ? DAYS_RU_SHORT : cut(DAYS);
        alone = ru ? MONTHS_RU_ALONE : months;
        shortAlone = ru ? MONTHS_RU_ALONE_SHORT : shortMonths;
        eras = ru ? new String[] {"до н. э.", "н. э."} : new String[] {"BC", "AD"};
    }

    public static DateFormatSymbols getInstance() {
        return new DateFormatSymbols();
    }

    public static DateFormatSymbols getInstance(Locale l) {
        return new DateFormatSymbols(l);
    }

    private static String[] words(String s) {
        return s.split(" ", -1);
    }

    private static String[] cut(String[] v) {
        String[] r = new String[v.length];
        for (int i = 0; i < v.length; i++) r[i] = v[i].substring(0, Math.min(3, v[i].length()));
        return r;
    }

    public String[] getMonths() {
        return months.clone();
    }

    public void setMonths(String[] v) {
        months = alone = v.clone();
    }

    public String[] getShortMonths() {
        return shortMonths.clone();
    }

    public void setShortMonths(String[] v) {
        shortMonths = shortAlone = v.clone();
    }

    public String[] getWeekdays() {
        return days.clone();
    }

    public void setWeekdays(String[] v) {
        days = v.clone();
    }

    public String[] getShortWeekdays() {
        return shortDays.clone();
    }

    public void setShortWeekdays(String[] v) {
        shortDays = v.clone();
    }

    public String[] getAmPmStrings() {
        return ampm.clone();
    }

    public void setAmPmStrings(String[] v) {
        ampm = v.clone();
    }

    public String[] getEras() {
        return eras.clone();
    }

    public void setEras(String[] v) {
        eras = v.clone();
    }
}
