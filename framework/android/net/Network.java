package android.net;

import java.io.IOException;
import java.net.InetAddress;
import java.net.URL;
import java.net.URLConnection;
import java.net.UnknownHostException;

/** There is one at a time, the default. */
public class Network implements android.os.Parcelable {
    final int id;

    Network(int id) {
        this.id = id;
    }

    public URLConnection openConnection(URL u) throws IOException {
        return u.openConnection();
    }

    public InetAddress[] getAllByName(String host) throws UnknownHostException {
        return InetAddress.getAllByName(host);
    }

    public InetAddress getByName(String host) throws UnknownHostException {
        return InetAddress.getByName(host);
    }

    public javax.net.SocketFactory getSocketFactory() {
        return javax.net.SocketFactory.getDefault();
    }

    public boolean equals(Object o) {
        return o instanceof Network && ((Network) o).id == id;
    }

    public int hashCode() {
        return id * 11;
    }

    public String toString() {
        return Integer.toString(id);
    }
}
