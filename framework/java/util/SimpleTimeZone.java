package java.util;

/** Without summer time. */
public class SimpleTimeZone extends TimeZone {
    private int offset;

    public SimpleTimeZone(int offset, String id) {
        this.offset = offset;
        setID(id);
    }

    public int getRawOffset() {
        return offset;
    }

    public void setRawOffset(int ms) {
        offset = ms;
    }

    public boolean useDaylightTime() {
        return false;
    }

    public boolean inDaylightTime(Date d) {
        return false;
    }

    public int getOffset(int era, int year, int month, int day, int weekday, int ms) {
        return offset;
    }

    public boolean equals(Object o) {
        return o instanceof SimpleTimeZone && ((SimpleTimeZone) o).offset == offset && ((SimpleTimeZone) o).getID().equals(getID());
    }

    public int hashCode() {
        return offset;
    }

    public String toString() {
        return "SimpleTimeZone[id=" + getID() + ",offset=" + offset + "]";
    }
}
