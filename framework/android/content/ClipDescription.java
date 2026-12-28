package android.content;

public class ClipDescription implements android.os.Parcelable {
    public static final String MIMETYPE_TEXT_PLAIN = "text/plain", MIMETYPE_TEXT_HTML = "text/html", MIMETYPE_TEXT_URILIST = "text/uri-list", MIMETYPE_TEXT_INTENT = "text/vnd.android.intent";

    private CharSequence label;
    private final String[] types;

    public ClipDescription(CharSequence label, String[] types) {
        this.label = label;
        this.types = types;
    }

    public CharSequence getLabel() {
        return label;
    }

    public int getMimeTypeCount() {
        return types.length;
    }

    public String getMimeType(int i) {
        return types[i];
    }

    public boolean hasMimeType(String t) {
        for (String m : types) if (compareMimeTypes(m, t)) return true;
        return false;
    }

    public static boolean compareMimeTypes(String type, String want) {
        return want.equals("*/*") || want.equals(type) || want.endsWith("/*") && type.startsWith(want.substring(0, want.length() - 1));
    }
}
