package android.net;

public final class NetworkCapabilities {
    public static final int NET_CAPABILITY_NOT_METERED = 11, NET_CAPABILITY_INTERNET = 12, NET_CAPABILITY_NOT_RESTRICTED = 13;
    public static final int NET_CAPABILITY_TRUSTED = 14, NET_CAPABILITY_NOT_VPN = 15, NET_CAPABILITY_VALIDATED = 16;
    public static final int TRANSPORT_CELLULAR = 0, TRANSPORT_WIFI = 1, TRANSPORT_BLUETOOTH = 2, TRANSPORT_ETHERNET = 3, TRANSPORT_VPN = 4;

    private final int transport;

    NetworkCapabilities(int transport) {
        this.transport = transport;
    }

    public boolean hasTransport(int t) {
        return t == transport;
    }

    /** VALIDATED means here that there is an address; nobody is asked whether the internet answers. */
    public boolean hasCapability(int c) {
        return c >= NET_CAPABILITY_NOT_METERED && c <= NET_CAPABILITY_VALIDATED;
    }

    public int getLinkDownstreamBandwidthKbps() {
        return 0;
    }

    public int getLinkUpstreamBandwidthKbps() {
        return 0;
    }
}
