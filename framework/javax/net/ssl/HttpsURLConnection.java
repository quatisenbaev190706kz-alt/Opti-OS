package javax.net.ssl;

import java.net.HttpURLConnection;
import java.net.URL;

/**
 * Certificates are always checked by the system. An own verifier or factory is
 * remembered but not asked: they are mostly used to switch the check off.
 */
public abstract class HttpsURLConnection extends HttpURLConnection {
    private static HostnameVerifier defaultVerifier;
    private static SSLSocketFactory defaultFactory;

    protected HostnameVerifier hostnameVerifier = defaultVerifier;
    private SSLSocketFactory factory;

    protected HttpsURLConnection(URL url) {
        super(url);
    }

    public static void setDefaultHostnameVerifier(HostnameVerifier v) {
        defaultVerifier = v;
    }

    public static HostnameVerifier getDefaultHostnameVerifier() {
        return defaultVerifier;
    }

    public void setHostnameVerifier(HostnameVerifier v) {
        hostnameVerifier = v;
    }

    public HostnameVerifier getHostnameVerifier() {
        return hostnameVerifier;
    }

    public static void setDefaultSSLSocketFactory(SSLSocketFactory f) {
        defaultFactory = f;
    }

    public static SSLSocketFactory getDefaultSSLSocketFactory() {
        return defaultFactory != null ? defaultFactory : (SSLSocketFactory) SSLSocketFactory.getDefault();
    }

    public void setSSLSocketFactory(SSLSocketFactory f) {
        factory = f;
    }

    public SSLSocketFactory getSSLSocketFactory() {
        return factory != null ? factory : getDefaultSSLSocketFactory();
    }
}
