package org.xmlpull.v1;

public class XmlPullParserException extends Exception {
    protected Throwable detail;
    protected int row = -1, column = -1;

    public XmlPullParserException(String s) {
        super(s);
    }

    public XmlPullParserException(String s, XmlPullParser p, Throwable cause) {
        super((s == null ? "" : s + " ") + (p == null ? "" : "(position:" + p.getPositionDescription() + ") ") + (cause == null ? "" : "caused by: " + cause));
        if (p != null) {
            row = p.getLineNumber();
            column = p.getColumnNumber();
        }
        detail = cause;
    }

    public Throwable getDetail() {
        return detail;
    }

    public int getLineNumber() {
        return row;
    }

    public int getColumnNumber() {
        return column;
    }
}
