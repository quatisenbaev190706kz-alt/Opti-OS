package javax.net.ssl;

import java.io.IOException;
import java.net.Socket;
import java.net.SocketAddress;

public class SSLSocket extends Socket {
    private boolean secured;
    private String host;

    protected SSLSocket() {}

    protected SSLSocket(String host, int port) throws IOException {
        super(host, port);
        this.host = host;
    }

    /** TLS over a connection that is there already. */
    SSLSocket(Socket s, String host) throws IOException {
        super(s);
        this.host = host;
    }

    public void connect(SocketAddress a, int timeout) throws IOException {
        super.connect(a, timeout);
        host = ((java.net.InetSocketAddress) a).getHostString();
    }

    public synchronized void startHandshake() throws IOException {
        if (secured) return;
        opti$net().startTls(host, getSoTimeout());
        secured = true;
    }

    protected void opti$ready() throws IOException {
        startHandshake();
    }

    public SSLSession getSession() {
        try {
            startHandshake();
        } catch (IOException e) {
            // The session then says that it is not valid.
        }
        return new SSLSession() {
            public String getPeerHost() {
                return host;
            }

            public int getPeerPort() {
                return getPort();
            }

            public String getProtocol() {
                return opti$protocol();
            }

            public boolean isValid() {
                return secured;
            }
        };
    }

    public String[] getSupportedProtocols() {
        return new String[] {"TLSv1.2", "TLSv1.3"};
    }

    public String[] getEnabledProtocols() {
        return getSupportedProtocols();
    }

    /** Older versions are not there, and the newest both sides know is used. */
    public void setEnabledProtocols(String[] p) {}

    public void setUseClientMode(boolean on) {}
}
