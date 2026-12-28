package java.io;

public class CharArrayReader extends StringReader {
    public CharArrayReader(char[] v) {
        super(new String(v));
    }

    public CharArrayReader(char[] v, int off, int len) {
        super(new String(v, off, Math.min(len, v.length - off)));
    }
}
