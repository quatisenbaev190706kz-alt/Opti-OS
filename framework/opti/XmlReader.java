package opti;

import android.content.res.XmlResourceParser;
import java.util.ArrayList;
import org.xmlpull.v1.XmlPullParserException;

/** Walks through a compiled XML file. */
public final class XmlReader implements XmlResourceParser {
    private static final class Step {
        final int event;
        final Xml x;

        Step(int event, Xml x) {
            this.event = event;
            this.x = x;
        }
    }

    private static final Attrs NONE = new Attrs(new String[0], 0, 0, 0);

    private final ArrayList<Step> steps = new ArrayList<Step>();
    private int at, depth;

    public XmlReader(Xml x) {
        steps.add(new Step(START_DOCUMENT, null));
        add(x);
        steps.add(new Step(END_DOCUMENT, null));
    }

    private void add(Xml x) {
        if (x.name.equals("#text")) {
            steps.add(new Step(TEXT, x));
            return;
        }
        steps.add(new Step(START_TAG, x));
        for (Xml i : x.children) add(i);
        steps.add(new Step(END_TAG, x));
    }

    Attrs attrs() {
        return getEventType() == START_TAG ? steps.get(at).x.attrs : NONE;
    }

    /** The element whose start was just read. */
    public Xml element() {
        return steps.get(at).x;
    }

    /** Leaves the element whose start was just read. */
    public void skip() {
        Xml x = element();
        while (at + 1 < steps.size() && !(getEventType() == END_TAG && steps.get(at).x == x)) next();
    }

    public int getEventType() {
        return steps.get(at).event;
    }

    public int next() {
        if (getEventType() == END_TAG) depth--;
        if (at + 1 < steps.size()) at++;
        if (getEventType() == START_TAG) depth++;
        return getEventType();
    }

    public int nextToken() {
        return next();
    }

    public int nextTag() throws XmlPullParserException {
        int e = next();
        if (e == TEXT && isWhitespace()) e = next();
        if (e != START_TAG && e != END_TAG) throw new XmlPullParserException("expected start or end tag", this, null);
        return e;
    }

    public String nextText() throws XmlPullParserException {
        if (getEventType() != START_TAG) throw new XmlPullParserException("parser must be on START_TAG to read next text", this, null);
        int e = next();
        if (e == END_TAG) return "";
        if (e != TEXT) throw new XmlPullParserException("parser must be on START_TAG or TEXT to read text", this, null);
        String s = getText();
        if (next() != END_TAG) throw new XmlPullParserException("event TEXT it must be immediately followed by END_TAG", this, null);
        return s;
    }

    public void require(int type, String namespace, String name) throws XmlPullParserException {
        if (type != getEventType() || name != null && !name.equals(getName())) throw new XmlPullParserException("expected " + TYPES[type], this, null);
    }

    public String getName() {
        int e = getEventType();
        return e == START_TAG || e == END_TAG ? steps.get(at).x.name : null;
    }

    public String getText() {
        return getEventType() == TEXT ? steps.get(at).x.attrs.str("text") : null;
    }

    public char[] getTextCharacters(int[] range) {
        String s = getText();
        if (s == null) return null;
        range[0] = 0;
        range[1] = s.length();
        return s.toCharArray();
    }

    public boolean isWhitespace() {
        return getText() != null && getText().trim().isEmpty();
    }

    public int getDepth() {
        return depth;
    }

    public String getPrefix() {
        return null;
    }

    public String getNamespace() {
        return "";
    }

    public String getNamespace(String prefix) {
        return null;
    }

    public int getNamespaceCount(int depth) {
        return 0;
    }

    public String getNamespacePrefix(int i) {
        return null;
    }

    public String getNamespaceUri(int i) {
        return null;
    }

    public boolean isEmptyElementTag() {
        return element().children.isEmpty();
    }

    public int getLineNumber() {
        return -1;
    }

    public int getColumnNumber() {
        return -1;
    }

    public String getInputEncoding() {
        return null;
    }

    public void setInput(java.io.Reader in) {
        throw new UnsupportedOperationException();
    }

    public void setInput(java.io.InputStream in, String encoding) {
        throw new UnsupportedOperationException();
    }

    public void defineEntityReplacementText(String name, String text) {}
    public void setFeature(String name, boolean on) {}
    public void setProperty(String name, Object value) {}

    public boolean getFeature(String name) {
        return false;
    }

    public Object getProperty(String name) {
        return null;
    }

    public void close() {}

    // --- attributes ---

    public int getAttributeCount() {
        return getEventType() == START_TAG ? attrs().getAttributeCount() : -1;
    }

    public String getAttributeName(int i) {
        return attrs().getAttributeName(i);
    }

    public String getAttributeNamespace(int i) {
        return attrs().getAttributeNamespace(i);
    }

    public String getAttributePrefix(int i) {
        return null;
    }

    public String getAttributeType(int i) {
        return "CDATA";
    }

    public boolean isAttributeDefault(int i) {
        return false;
    }

    public String getAttributeValue(int i) {
        return attrs().getAttributeValue(i);
    }

    public String getAttributeValue(String namespace, String name) {
        return attrs().getAttributeValue(namespace, name);
    }

    public int getAttributeNameResource(int i) {
        return attrs().getAttributeNameResource(i);
    }

    public int getAttributeIntValue(String namespace, String name, int other) {
        return attrs().getAttributeIntValue(namespace, name, other);
    }

    public int getAttributeIntValue(int i, int other) {
        return attrs().getAttributeIntValue(i, other);
    }

    public int getAttributeUnsignedIntValue(String namespace, String name, int other) {
        return attrs().getAttributeIntValue(namespace, name, other);
    }

    public float getAttributeFloatValue(String namespace, String name, float other) {
        return attrs().getAttributeFloatValue(namespace, name, other);
    }

    public boolean getAttributeBooleanValue(String namespace, String name, boolean other) {
        return attrs().getAttributeBooleanValue(namespace, name, other);
    }

    public boolean getAttributeBooleanValue(int i, boolean other) {
        return attrs().getAttributeBooleanValue(i, other);
    }

    public int getAttributeResourceValue(String namespace, String name, int other) {
        return attrs().getAttributeResourceValue(namespace, name, other);
    }

    public int getAttributeResourceValue(int i, int other) {
        return attrs().getAttributeResourceValue(i, other);
    }

    public int getAttributeListValue(String namespace, String name, String[] options, int other) {
        return attrs().getAttributeListValue(namespace, name, options, other);
    }

    public String getIdAttribute() {
        return attrs().getIdAttribute();
    }

    public String getClassAttribute() {
        return attrs().getClassAttribute();
    }

    public int getIdAttributeResourceValue(int other) {
        return attrs().getIdAttributeResourceValue(other);
    }

    public int getStyleAttribute() {
        return attrs().getStyleAttribute();
    }

    public String getPositionDescription() {
        return "Binary XML file";
    }
}
