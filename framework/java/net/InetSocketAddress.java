package java.net;

public class InetSocketAddress extends SocketAddress {
    private final String host;
    private final InetAddress address;
    private final int port;

    public InetSocketAddress(InetAddress a, int port) {
        this(a == null ? "0.0.0.0" : a.getHostName(), a, port);
    }

    /** Looks the name up right away; if there is no such host, isUnresolved. */
    public InetSocketAddress(String host, int port) {
        this(host, find(host), port);
    }

    private InetSocketAddress(String host, InetAddress a, int port) {
        if (port < 0 || port > 65535) throw new IllegalArgumentException("port out of range:" + port);
        this.host = host;
        this.address = a;
        this.port = port;
    }

    private static InetAddress find(String host) {
        try {
            return InetAddress.getByName(host);
        } catch (UnknownHostException e) {
            return null;
        }
    }

    public static InetSocketAddress createUnresolved(String host, int port) {
        return new InetSocketAddress(host, null, port);
    }

    public final int getPort() {
        return port;
    }

    public final InetAddress getAddress() {
        return address;
    }

    public final String getHostName() {
        return host;
    }

    public final String getHostString() {
        return host;
    }

    public final boolean isUnresolved() {
        return address == null;
    }

    public boolean equals(Object o) {
        if (!(o instanceof InetSocketAddress)) return false;
        InetSocketAddress a = (InetSocketAddress) o;
        return port == a.port && java.util.Objects.equals(address, a.address) && (address != null || host.equalsIgnoreCase(a.host));
    }

    public int hashCode() {
        return (address != null ? address.hashCode() : host.toLowerCase().hashCode()) + port;
    }

    public String toString() {
        return (address != null ? address.toString() : host + "/<unresolved>") + ":" + port;
    }
}
