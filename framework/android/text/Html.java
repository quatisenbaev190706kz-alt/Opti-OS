package android.text;

import android.graphics.drawable.Drawable;

public class Html {
    public static final int FROM_HTML_MODE_LEGACY = 0, FROM_HTML_MODE_COMPACT = 63;

    public interface ImageGetter {
        Drawable getDrawable(String source);
    }

    public interface TagHandler {
        void handleTag(boolean opening, String tag, Editable out, org.xml.sax.XMLReader reader);
    }

    private Html() {}

    public static Spanned fromHtml(String s) {
        return opti.Html.parse(s, null);
    }

    public static Spanned fromHtml(String s, int flags) {
        return opti.Html.parse(s, null);
    }

    public static Spanned fromHtml(String s, ImageGetter g, TagHandler h) {
        return opti.Html.parse(s, g);
    }

    public static Spanned fromHtml(String s, int flags, ImageGetter g, TagHandler h) {
        return opti.Html.parse(s, g);
    }

    public static String escapeHtml(CharSequence s) {
        return TextUtils.htmlEncode(s.toString());
    }

    public static String toHtml(Spanned s) {
        return "<p dir=\"ltr\">" + escapeHtml(s).replace("\n", "<br>\n") + "</p>\n";
    }

    public static String toHtml(Spanned s, int flags) {
        return toHtml(s);
    }
}
