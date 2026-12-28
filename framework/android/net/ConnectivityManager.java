package android.net;

import android.os.Handler;
import java.util.ArrayList;
import opti.Net;

public class ConnectivityManager {
    public static final int TYPE_MOBILE = 0, TYPE_WIFI = 1, TYPE_VPN = 17, TYPE_ETHERNET = 9;
    public static final String CONNECTIVITY_ACTION = "android.net.conn.CONNECTIVITY_CHANGE";

    // The fields of a report, see net.rs, and the state that means online.
    private static final int STATE = 0, ALLOWED = 1, IFACE = 2;
    private static final String ONLINE = "3", CONNECTING = "2";

    public static class NetworkCallback {
        private Handler handler;
        private NetworkRequest request;
        private Network shown;

        public void onAvailable(Network n) {}
        public void onLosing(Network n, int ms) {}
        public void onLost(Network n) {}
        public void onUnavailable() {}
        public void onCapabilitiesChanged(Network n, NetworkCapabilities c) {}
    }

    private static final ArrayList<NetworkCallback> callbacks = new ArrayList<NetworkCallback>();
    private static Net watch;
    /** what the watching thread knows; null while there is none */
    private static String[] last;
    /** a new number each time the network comes back */
    private static int count = 100;
    private static boolean online;

    /** The state of the network now, or null. */
    private static String[] now() {
        synchronized (callbacks) {
            if (last != null) return last;
        }
        Net n = Net.watch();
        try {
            // opti-net answers at once; the limit is for when it is not there.
            return parse(n.report(System.nanoTime() / 1000000 + 1000));
        } finally {
            n.end();
        }
    }

    private static String[] parse(String s) {
        return s == null || s.isEmpty() ? null : s.split("\t", -1);
    }

    private static boolean online(String[] r) {
        return r != null && r[STATE].equals(ONLINE) && r[ALLOWED].equals("1");
    }

    private static int type(String[] r) {
        return r[IFACE].startsWith("wl") ? TYPE_WIFI : r[IFACE].startsWith("ww") || r[IFACE].startsWith("rmnet") ? TYPE_MOBILE : TYPE_ETHERNET;
    }

    private static NetworkCapabilities capabilities(String[] r) {
        int t = type(r);
        return new NetworkCapabilities(t == TYPE_WIFI ? NetworkCapabilities.TRANSPORT_WIFI
            : t == TYPE_MOBILE ? NetworkCapabilities.TRANSPORT_CELLULAR : NetworkCapabilities.TRANSPORT_ETHERNET);
    }

    private static NetworkInfo info(String[] r) {
        if (online(r)) return new NetworkInfo(type(r), NetworkInfo.State.CONNECTED, NetworkInfo.DetailedState.CONNECTED);
        if (r[STATE].equals(ONLINE)) return new NetworkInfo(type(r), NetworkInfo.State.DISCONNECTED, NetworkInfo.DetailedState.BLOCKED);
        if (r[STATE].equals(CONNECTING)) return new NetworkInfo(type(r), NetworkInfo.State.CONNECTING, NetworkInfo.DetailedState.OBTAINING_IPADDR);
        return new NetworkInfo(type(r), NetworkInfo.State.DISCONNECTED, NetworkInfo.DetailedState.DISCONNECTED);
    }

    /** Null when offline. */
    public NetworkInfo getActiveNetworkInfo() {
        String[] r = now();
        return r == null || !r[STATE].equals(ONLINE) ? null : info(r);
    }

    public NetworkInfo getNetworkInfo(int type) {
        String[] r = now();
        return r == null || type(r) != type ? null : info(r);
    }

    public NetworkInfo getNetworkInfo(Network n) {
        return n == null ? null : getActiveNetworkInfo();
    }

    public NetworkInfo[] getAllNetworkInfo() {
        String[] r = now();
        return r == null ? new NetworkInfo[0] : new NetworkInfo[] {info(r)};
    }

    public Network getActiveNetwork() {
        return online(now()) ? new Network(count) : null;
    }

    public Network[] getAllNetworks() {
        Network n = getActiveNetwork();
        return n == null ? new Network[0] : new Network[] {n};
    }

    public NetworkCapabilities getNetworkCapabilities(Network n) {
        String[] r = n == null ? null : now();
        return online(r) ? capabilities(r) : null;
    }

    public boolean isActiveNetworkMetered() {
        return false;
    }

    public void registerDefaultNetworkCallback(NetworkCallback c) {
        registerNetworkCallback(null, c, null);
    }

    public void registerDefaultNetworkCallback(NetworkCallback c, Handler h) {
        registerNetworkCallback(null, c, h);
    }

    public void registerNetworkCallback(NetworkRequest r, NetworkCallback c) {
        registerNetworkCallback(r, c, null);
    }

    public void registerNetworkCallback(NetworkRequest r, NetworkCallback c, Handler h) {
        synchronized (callbacks) {
            if (callbacks.contains(c)) throw new IllegalArgumentException("NetworkCallback was already registered");
            c.request = r;
            c.handler = h;
            c.shown = null;
            callbacks.add(c);
            if (watch == null) {
                final Net n = watch = Net.watch();
                Thread t = new Thread("ConnectivityThread") {
                    public void run() {
                        follow(n);
                    }
                };
                t.setDaemon(true);
                t.start();
            } else if (last != null) {
                tell(c);
            }
        }
    }

    public void unregisterNetworkCallback(NetworkCallback c) {
        synchronized (callbacks) {
            if (!callbacks.remove(c)) throw new IllegalArgumentException("NetworkCallback was not registered");
            if (!callbacks.isEmpty()) return;
            // Ends the thread.
            watch.end();
            watch = null;
            last = null;
        }
    }

    private static void follow(Net n) {
        while (true) {
            String[] r = parse(n.report(0));
            if (r == null) {
                // opti-net has been started again, or nobody is interested any more.
                android.os.SystemClock.sleep(500);
                synchronized (callbacks) {
                    if (watch != n) return;
                    n.end();
                    n = watch = Net.watch();
                }
                continue;
            }
            synchronized (callbacks) {
                if (watch != n) return;
                last = r;
                if (online(r) && !online) count++;
                online = online(r);
                for (NetworkCallback c : callbacks) tell(c);
            }
        }
    }

    /** Tells c what it does not know yet. */
    private static void tell(final NetworkCallback c) {
        final NetworkCapabilities k = online(last) ? capabilities(last) : null;
        final Network now = k != null && (c.request == null || c.request.opti$fits(k)) ? new Network(count) : null, was = c.shown;
        if (now == null ? was == null : now.equals(was)) return;
        c.shown = now;
        Runnable r = new Runnable() {
            public void run() {
                if (was != null) c.onLost(was);
                if (now == null) return;
                c.onAvailable(now);
                c.onCapabilitiesChanged(now, k);
            }
        };
        (c.handler != null ? c.handler : WORKER.handler()).post(r);
    }

    /** Calls callbacks without a handler, so they may register and unregister freely. */
    private static final class Worker extends android.os.HandlerThread {
        private Handler handler;

        Worker() {
            super("ConnectivityCallbacks");
        }

        synchronized Handler handler() {
            if (handler == null) {
                setDaemon(true);
                start();
                handler = new Handler(getLooper());
            }
            return handler;
        }
    }

    private static final Worker WORKER = new Worker();
}
