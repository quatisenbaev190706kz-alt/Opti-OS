package android.text.style;

public class URLSpan extends ClickableSpan {
    private final String url;

    public URLSpan(String url) {
        this.url = url;
    }

    public String getURL() {
        return url;
    }

    public void onClick(android.view.View v) {
        try {
            v.getContext().startActivity(new android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(url)));
        } catch (android.content.ActivityNotFoundException e) {
            opti.Native.toast(url);
        }
    }
}
