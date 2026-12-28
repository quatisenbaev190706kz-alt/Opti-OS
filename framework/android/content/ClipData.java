package android.content;

import android.net.Uri;
import java.util.ArrayList;

public class ClipData implements android.os.Parcelable {
    public static class Item {
        final CharSequence text;
        final String html;
        final Intent intent;
        final Uri uri;

        public Item(CharSequence text) {
            this(text, null, null, null);
        }

        public Item(CharSequence text, String html) {
            this(text, html, null, null);
        }

        public Item(Intent i) {
            this(null, null, i, null);
        }

        public Item(Uri u) {
            this(null, null, null, u);
        }

        public Item(CharSequence text, Intent i, Uri u) {
            this(text, null, i, u);
        }

        public Item(CharSequence text, String html, Intent i, Uri u) {
            this.text = text;
            this.html = html;
            intent = i;
            uri = u;
        }

        public CharSequence getText() {
            return text;
        }

        public String getHtmlText() {
            return html;
        }

        public Intent getIntent() {
            return intent;
        }

        public Uri getUri() {
            return uri;
        }

        public CharSequence coerceToText(Context c) {
            return text != null ? text : uri != null ? uri.toString() : intent != null ? intent.toUri(Intent.URI_INTENT_SCHEME) : "";
        }

        public CharSequence coerceToStyledText(Context c) {
            return coerceToText(c);
        }
    }

    private final ClipDescription description;
    private final ArrayList<Item> items = new ArrayList<Item>();

    public ClipData(CharSequence label, String[] types, Item i) {
        this(new ClipDescription(label, types), i);
    }

    public ClipData(ClipDescription d, Item i) {
        description = d;
        items.add(i);
    }

    public static ClipData newPlainText(CharSequence label, CharSequence text) {
        return new ClipData(label, new String[] {ClipDescription.MIMETYPE_TEXT_PLAIN}, new Item(text));
    }

    public static ClipData newHtmlText(CharSequence label, CharSequence text, String html) {
        return new ClipData(label, new String[] {ClipDescription.MIMETYPE_TEXT_HTML}, new Item(text, html));
    }

    public static ClipData newIntent(CharSequence label, Intent i) {
        return new ClipData(label, new String[] {ClipDescription.MIMETYPE_TEXT_INTENT}, new Item(i));
    }

    public static ClipData newRawUri(CharSequence label, Uri u) {
        return new ClipData(label, new String[] {ClipDescription.MIMETYPE_TEXT_URILIST}, new Item(u));
    }

    public static ClipData newUri(ContentResolver r, CharSequence label, Uri u) {
        return newRawUri(label, u);
    }

    public ClipDescription getDescription() {
        return description;
    }

    public void addItem(Item i) {
        items.add(i);
    }

    public int getItemCount() {
        return items.size();
    }

    public Item getItemAt(int i) {
        return items.get(i);
    }
}
