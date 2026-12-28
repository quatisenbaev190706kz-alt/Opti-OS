import android.net.*;
import android.util.Base64;
import java.util.Arrays;

/** The expected lines follow the documentation of Android; Base64 was checked against Python. */
public class AndroidNet {
    static void p(Object o) {
        System.out.println(o);
    }

    static void uri(String s) {
        Uri u = Uri.parse(s);
        p(u.getScheme() + "|" + u.getAuthority() + "|" + u.getUserInfo() + "|" + u.getHost() + "|" + u.getPort() + "|" + u.getPath() + "|" + u.getQuery() + "|" + u.getFragment() + "|" + u.getSchemeSpecificPart() + "|" + u.isOpaque() + "|" + u.getPathSegments());
    }

    static void test() throws Exception {
        uri("https://user@example.com:8080/a%20b/c?x=1&y=%D1%8F#top");
        uri("mailto:someone@example.com");
        uri("/only/path");
        uri("content://media/1");
        uri("");
        Uri u = Uri.parse("http://h/p?a=1&b=two+words&a=3&c&d=%26");
        p(u.getQueryParameter("a") + " " + u.getQueryParameters("a") + " " + u.getQueryParameter("b") + " <" + u.getQueryParameter("c") + "> " + u.getQueryParameter("d") + " " + u.getQueryParameter("e") + " " + u.getQueryParameterNames());
        p(new Uri.Builder().scheme("https").authority("api.example.com").path("v1").appendPath("a/b c").appendQueryParameter("q", "я & +").appendQueryParameter("n", "1").fragment("x y").build());
        p(u.buildUpon().clearQuery().appendPath("z").build() + " " + Uri.withAppendedPath(u.buildUpon().clearQuery().build(), "/k"));
        p(Uri.encode("a b/я*~+") + " " + Uri.encode("a/b", "/") + " " + Uri.decode("a+b%20c%D1%8F") + " " + u.getLastPathSegment());
        try {
            Uri.parse("mailto:a").getQueryParameter("x");
        } catch (UnsupportedOperationException e) {
            p("opaque");
        }

        byte[] b = new byte[100];
        for (int i = 0; i < b.length; i++) b[i] = (byte) (i * 37);
        for (int n : new int[] {0, 1, 2, 3, 57, 58, 100}) {
            byte[] c = Arrays.copyOf(b, n);
            for (int f : new int[] {Base64.DEFAULT, Base64.NO_WRAP, Base64.NO_WRAP | Base64.URL_SAFE | Base64.NO_PADDING, Base64.CRLF}) {
                String s = Base64.encodeToString(c, f);
                if (f != Base64.CRLF) p(s.replace("\n", "~"));
                if (!Arrays.equals(Base64.decode(s, f), c)) p("not the same: " + n + " " + f);
            }
        }
        for (String s : new String[] {"A", "AB=", "AA==A"}) {
            try {
                p(Base64.decode(s, 0).length);
            } catch (IllegalArgumentException e) {
                p(e.getMessage());
            }
        }

        // Without an activity there is no getSystemService.
        ConnectivityManager m = (ConnectivityManager) Class.forName("android.net.ConnectivityManager").newInstance();
        NetworkInfo i = m.getActiveNetworkInfo();
        p(i + " " + i.isConnected() + " " + m.getNetworkInfo(ConnectivityManager.TYPE_WIFI));
        NetworkCapabilities c = m.getNetworkCapabilities(m.getActiveNetwork());
        p(c.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) + " " + c.hasTransport(NetworkCapabilities.TRANSPORT_WIFI));
        for (int k = 0; k < 2; k++) {
            final java.util.concurrent.CountDownLatch seen = new java.util.concurrent.CountDownLatch(1);
            ConnectivityManager.NetworkCallback back = new ConnectivityManager.NetworkCallback() {
                public void onAvailable(Network n) {
                    p("available");
                    seen.countDown();
                }
            };
            m.registerNetworkCallback(new NetworkRequest.Builder().addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET).build(), back);
            p(seen.await(3, java.util.concurrent.TimeUnit.SECONDS));
            m.unregisterNetworkCallback(back);
        }
    }

    public static void main(String[] a) throws Exception {
        test();
    }
}
