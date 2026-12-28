package javax.net.ssl;

public interface SSLSession {
    String getPeerHost();
    int getPeerPort();
    String getProtocol();
    boolean isValid();
}
