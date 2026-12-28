package java.net;

import java.io.Closeable;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import opti.Net;

public class Socket implements Closeable {
    private Net net;
    private InetAddress address;
    private int port, timeout;
    private boolean closed, inputEnded, outputEnded, noDelay = true, keepAlive;

    public Socket() {}

    public Socket(String host, int port) throws IOException {
        connect(host, port, 0);
    }

    public Socket(InetAddress a, int port) throws IOException {
        connect(a.getHostName(), port, 0);
    }

    /** Takes over the connection of the other socket. */
    protected Socket(Socket s) throws IOException {
        net = s.opti$net();
        address = s.address;
        port = s.port;
        timeout = s.timeout;
    }

    public void connect(SocketAddress a) throws IOException {
        connect(a, 0);
    }

    public void connect(SocketAddress a, int timeout) throws IOException {
        if (timeout < 0) throw new IllegalArgumentException("connect: timeout can't be negative");
        if (!(a instanceof InetSocketAddress)) throw new IllegalArgumentException("Unsupported address type");
        InetSocketAddress i = (InetSocketAddress) a;
        connect(i.getAddress() != null ? i.getAddress().getHostAddress() : i.getHostString(), i.getPort(), timeout);
    }

    private void connect(String host, int port, int timeout) throws IOException {
        if (closed) throw new SocketException("Socket is closed");
        if (net != null) throw new SocketException("already connected");
        if (port <= 0 || port > 65535) throw new IllegalArgumentException("port out of range:" + port);
        net = Net.tcp(IDN.toASCII(host), port, timeout);
        this.port = port;
        byte[] b = InetAddress.opti$number(net.address());
        if (b != null) address = new Inet4Address(host, b);
        if (closed) net.end();
    }

    protected final Net opti$net() throws IOException {
        if (closed) throw new SocketException("Socket is closed");
        if (net == null) throw new SocketException("Socket is not connected");
        return net;
    }

    protected final String opti$protocol() {
        return net == null ? "NONE" : net.protocol();
    }

    /** Before the first byte: TLS shakes hands here. */
    protected void opti$ready() throws IOException {}

    public InputStream getInputStream() throws IOException {
        final Net n = opti$net();
        return new InputStream() {
            public int read() throws IOException {
                byte[] b = new byte[1];
                return read(b, 0, 1) < 0 ? -1 : b[0] & 255;
            }

            public int read(byte[] b, int off, int len) throws IOException {
                opti$ready();
                return inputEnded ? -1 : n.read(b, off, len, timeout);
            }

            /** How many is not known, only whether there are any. */
            public int available() throws IOException {
                return !n.isClosed() && n.ready() ? 1 : 0;
            }

            public void close() throws IOException {
                Socket.this.close();
            }
        };
    }

    public OutputStream getOutputStream() throws IOException {
        final Net n = opti$net();
        return new OutputStream() {
            public void write(int b) throws IOException {
                write(new byte[] {(byte) b}, 0, 1);
            }

            public void write(byte[] b, int off, int len) throws IOException {
                if (outputEnded) throw new SocketException("Socket output is shutdown");
                opti$ready();
                n.send(b, off, len);
            }

            public void close() throws IOException {
                Socket.this.close();
            }
        };
    }

    public void shutdownInput() throws IOException {
        opti$net();
        inputEnded = true;
    }

    public void shutdownOutput() throws IOException {
        opti$net().endOutput();
        outputEnded = true;
    }

    public void close() throws IOException {
        closed = true;
        if (net != null) net.end();
    }

    public InetAddress getInetAddress() {
        return address;
    }

    public int getPort() {
        return port;
    }

    public SocketAddress getRemoteSocketAddress() {
        return address == null ? null : new InetSocketAddress(address, port);
    }

    public boolean isConnected() {
        return net != null;
    }

    public boolean isClosed() {
        return closed;
    }

    public boolean isInputShutdown() {
        return inputEnded;
    }

    public boolean isOutputShutdown() {
        return outputEnded;
    }

    public void setSoTimeout(int ms) throws SocketException {
        if (ms < 0) throw new IllegalArgumentException("timeout can't be negative");
        timeout = ms;
    }

    public int getSoTimeout() throws SocketException {
        return timeout;
    }

    // The system keeps small packets from waiting anyway; the rest are hints.
    public void setTcpNoDelay(boolean on) throws SocketException {
        noDelay = on;
    }

    public boolean getTcpNoDelay() throws SocketException {
        return noDelay;
    }

    public void setKeepAlive(boolean on) throws SocketException {
        keepAlive = on;
    }

    public boolean getKeepAlive() throws SocketException {
        return keepAlive;
    }

    public void setSoLinger(boolean on, int seconds) throws SocketException {}
    public void setReceiveBufferSize(int n) throws SocketException {}
    public void setSendBufferSize(int n) throws SocketException {}
    public void setReuseAddress(boolean on) throws SocketException {}

    public String toString() {
        return net == null ? "Socket[unconnected]" : "Socket[addr=" + address + ",port=" + port + "]";
    }
}
