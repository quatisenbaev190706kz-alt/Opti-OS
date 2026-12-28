package javax.net.ssl;

import java.io.IOException;
import java.net.InetAddress;
import java.net.Socket;
import javax.net.SocketFactory;

public abstract class SSLSocketFactory extends SocketFactory {
    /** Its sockets also check that the certificate is for the host. */
    public static SocketFactory getDefault() {
        return new SSLSocketFactory() {
            public Socket createSocket() {
                return new SSLSocket();
            }

            public Socket createSocket(String host, int port) throws IOException {
                return new SSLSocket(host, port);
            }

            public Socket createSocket(InetAddress a, int port) throws IOException {
                return new SSLSocket(a.getHostName(), port);
            }

            public Socket createSocket(Socket s, String host, int port, boolean autoClose) throws IOException {
                return new SSLSocket(s, host);
            }
        };
    }

    public abstract Socket createSocket(Socket s, String host, int port, boolean autoClose) throws IOException;
}
