package android.util;

import java.io.IOException;
import java.io.InputStream;
import java.io.Reader;
import java.io.StringReader;
import org.xml.sax.ContentHandler;
import org.xml.sax.InputSource;
import org.xml.sax.SAXException;
import org.xmlpull.v1.XmlPullParser;
import org.xmlpull.v1.XmlSerializer;

public class Xml {
    public static String FEATURE_RELAXED = "http://xmlpull.org/v1/doc/features.html#relaxed";

    public enum Encoding {
        US_ASCII("US-ASCII"), UTF_8("UTF-8"), UTF_16("UTF-16"), ISO_8859_1("ISO-8859-1");

        final String name;

        Encoding(String s) {
            name = s;
        }
    }

    public static XmlPullParser newPullParser() {
        return new opti.XmlText();
    }

    public static XmlSerializer newSerializer() {
        return new opti.XmlOut();
    }

    public static void parse(String s, ContentHandler h) throws SAXException {
        try {
            opti.Sax.run(new InputSource(new StringReader(s)), h, null);
        } catch (IOException e) {
            throw new AssertionError(e);
        }
    }

    public static void parse(Reader r, ContentHandler h) throws IOException, SAXException {
        opti.Sax.run(new InputSource(r), h, null);
    }

    public static void parse(InputStream in, Encoding e, ContentHandler h) throws IOException, SAXException {
        InputSource s = new InputSource(in);
        s.setEncoding(e.name);
        opti.Sax.run(s, h, null);
    }

    public static Encoding findEncodingByName(String s) throws java.io.UnsupportedEncodingException {
        if (s == null) return Encoding.UTF_8;
        for (Encoding e : Encoding.values()) if (e.name.equalsIgnoreCase(s)) return e;
        throw new java.io.UnsupportedEncodingException(s);
    }

    public static AttributeSet asAttributeSet(XmlPullParser p) {
        return p instanceof AttributeSet ? (AttributeSet) p : opti.Attrs.from(null);
    }
}
