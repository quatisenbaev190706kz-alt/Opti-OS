package javax.net.ssl;

public interface HostnameVerifier {
    boolean verify(String host, SSLSession session);
}
