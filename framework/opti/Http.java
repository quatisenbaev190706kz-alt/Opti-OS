package opti;

/** What URL.openConnection gives for http; the work is done in java.net.Http. */
public final class Http extends java.net.HttpURLConnection {
    public Http(java.net.URL u) {
        super(u);
    }
}
