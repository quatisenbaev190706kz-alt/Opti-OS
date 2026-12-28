package java.net;

import java.io.IOException;

public class InetAddress implements java.io.Serializable {
    private String name;
    private final byte[] bytes;

    InetAddress(String name, byte[] bytes) {
        this.name = name;
        this.bytes = bytes;
    }

    /** The bytes of a.b.c.d, or null. */
    static byte[] opti$number(String s) {
        String[] p = s.split("\\.", -1);
        if (p.length != 4) return null;
        byte[] b = new byte[4];
        for (int i = 0; i < 4; i++) {
            if (p[i].isEmpty() || p[i].length() > 3) return null;
            for (int k = 0; k < p[i].length(); k++) if (p[i].charAt(k) < '0' || p[i].charAt(k) > '9') return null;
            int v = Integer.parseInt(p[i]);
            if (v > 255) return null;
            b[i] = (byte) v;
        }
        return b;
    }

    public static InetAddress[] getAllByName(String host) throws UnknownHostException {
        if (host == null || host.isEmpty()) return new InetAddress[] {getLoopbackAddress()};
        byte[] n = opti$number(host);
        if (n != null) return new InetAddress[] {new Inet4Address(null, n)};
        try {
            String[] s = opti.Net.resolve(IDN.toASCII(host));
            InetAddress[] v = new InetAddress[s.length];
            for (int i = 0; i < s.length; i++) v[i] = new Inet4Address(host, opti$number(s[i]));
            return v;
        } catch (UnknownHostException e) {
            throw e;
        } catch (IOException e) {
            throw new UnknownHostException(host + ": " + e.getMessage());
        }
    }

    public static InetAddress getByName(String host) throws UnknownHostException {
        return getAllByName(host)[0];
    }

    public static InetAddress getByAddress(byte[] b) throws UnknownHostException {
        return getByAddress(null, b);
    }

    public static InetAddress getByAddress(String host, byte[] b) throws UnknownHostException {
        if (b.length != 4) throw new UnknownHostException("addr is of illegal length");
        return new Inet4Address(host, b.clone());
    }

    public static InetAddress getLoopbackAddress() {
        return new Inet4Address("localhost", new byte[] {127, 0, 0, 1});
    }

    public static InetAddress getLocalHost() {
        return getLoopbackAddress();
    }

    public byte[] getAddress() {
        return bytes.clone();
    }

    public String getHostAddress() {
        return (bytes[0] & 255) + "." + (bytes[1] & 255) + "." + (bytes[2] & 255) + "." + (bytes[3] & 255);
    }

    public String getHostName() {
        return name != null ? name : getHostAddress();
    }

    public String getCanonicalHostName() {
        return getHostName();
    }

    public boolean isLoopbackAddress() {
        return bytes[0] == 127;
    }

    public boolean isAnyLocalAddress() {
        return (bytes[0] | bytes[1] | bytes[2] | bytes[3]) == 0;
    }

    public boolean isSiteLocalAddress() {
        int a = bytes[0] & 255, b = bytes[1] & 255;
        return a == 10 || a == 172 && b >> 4 == 1 || a == 192 && b == 168;
    }

    public boolean equals(Object o) {
        return o instanceof InetAddress && java.util.Arrays.equals(bytes, ((InetAddress) o).bytes);
    }

    public int hashCode() {
        return bytes[0] << 24 | (bytes[1] & 255) << 16 | (bytes[2] & 255) << 8 | bytes[3] & 255;
    }

    public String toString() {
        return (name == null ? "" : name) + "/" + getHostAddress();
    }
}
