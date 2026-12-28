package android.net;

import java.util.ArrayList;

public class NetworkRequest {
    private final ArrayList<Integer> transports, capabilities;

    private NetworkRequest(Builder b) {
        transports = new ArrayList<Integer>(b.transports);
        capabilities = new ArrayList<Integer>(b.capabilities);
    }

    boolean opti$fits(NetworkCapabilities c) {
        boolean any = transports.isEmpty();
        for (int t : transports) any |= c.hasTransport(t);
        for (int i : capabilities) any &= c.hasCapability(i);
        return any;
    }

    public static class Builder {
        private final ArrayList<Integer> transports = new ArrayList<Integer>(), capabilities = new ArrayList<Integer>();

        public Builder addTransportType(int t) {
            transports.add(t);
            return this;
        }

        public Builder removeTransportType(int t) {
            transports.remove((Object) t);
            return this;
        }

        public Builder addCapability(int c) {
            capabilities.add(c);
            return this;
        }

        public Builder removeCapability(int c) {
            capabilities.remove((Object) c);
            return this;
        }

        public NetworkRequest build() {
            return new NetworkRequest(this);
        }
    }
}
