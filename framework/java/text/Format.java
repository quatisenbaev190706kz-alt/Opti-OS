package java.text;

public abstract class Format implements Cloneable, java.io.Serializable {
    public final String format(Object o) {
        return format(o, new StringBuffer(), new FieldPosition(0)).toString();
    }

    public abstract StringBuffer format(Object o, StringBuffer to, FieldPosition p);
    public abstract Object parseObject(String s, ParsePosition p);

    public Object parseObject(String s) throws ParseException {
        ParsePosition p = new ParsePosition(0);
        Object o = parseObject(s, p);
        if (p.getIndex() == 0) throw new ParseException("Format.parseObject(String) failed", p.getErrorIndex());
        return o;
    }

    public Object clone() {
        try {
            return super.clone();
        } catch (CloneNotSupportedException e) {
            throw new AssertionError(e);
        }
    }
}
