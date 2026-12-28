package opti;

import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;

/** opti-dex get URL, the command behind get in the terminal. */
public final class Get {
    private Get() {}

    static boolean main(String url) {
        try {
            HttpURLConnection c = (HttpURLConnection) new URL(url.contains("://") ? url : "https://" + url).openConnection();
            c.setConnectTimeout(20000);
            c.setReadTimeout(30000);
            boolean ok = c.getResponseCode() < 400;
            InputStream in = ok ? c.getInputStream() : c.getErrorStream();
            byte[] b = new byte[16384];
            for (int n = in.read(b); n >= 0; n = in.read(b)) Native.write(b, 0, n);
            if (!ok) System.out.println("\nHTTP " + c.getResponseCode() + " " + c.getResponseMessage());
            return ok;
        } catch (IOException e) {
            System.out.println(e.toString());
            return false;
        }
    }
}
