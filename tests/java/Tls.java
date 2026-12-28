import java.io.*;
import java.net.*;
import java.util.*;
import java.util.concurrent.*;
import javax.net.ssl.*;

/** HTTPS and TLS sockets. PORTS has the ports of tests/server.py. */
public class Tls {
    static String[] ports;

    static void p(Object o) {
        System.out.println(o);
    }

    static byte[] all(InputStream in) throws IOException {
        ByteArrayOutputStream b = new ByteArrayOutputStream();
        byte[] v = new byte[5000];
        for (int n = in.read(v); n >= 0; n = in.read(v)) b.write(v, 0, n);
        in.close();
        return b.toByteArray();
    }

    static String get(int server, String host, String path) throws IOException {
        URL u = new URL("https://" + host + ":" + ports[server] + path);
        return new String(all(u.openStream()), "UTF-8");
    }

    static void refuse(String what, int server, String host) throws IOException {
        try {
            p(what + ": accepted " + get(server, host, "/hello"));
        } catch (SSLHandshakeException e) {
            p(what + ": refused");
        }
    }

    static void test() throws Exception {
        ports = System.getenv("PORTS").split(" ");
        p(get(2, "localhost", "/hello").trim());
        p(get(2, "127.0.0.1", "/hello").trim());
        refuse("another host", 3, "localhost");
        refuse("expired", 4, "localhost");
        refuse("unknown authority", 5, "localhost");
        try {
            get(0, "localhost", "/hello");
        } catch (SSLException e) {
            p("not a TLS server");
        }
        byte[] big = all(new URL("https://localhost:" + ports[2] + "/big").openStream());
        p(big.length + " " + Arrays.hashCode(big));
        p(get(2, "localhost", "/port").equals(get(2, "localhost", "/port")));
        p(get(2, "localhost", "/chunked").length() + " " + get(2, "localhost", "/redirect").trim());

        HttpsURLConnection c = (HttpsURLConnection) new URL("https://localhost:" + ports[2] + "/echo").openConnection();
        c.setDoOutput(true);
        c.setReadTimeout(5000);
        byte[] body = new byte[300000];
        Arrays.fill(body, (byte) 'z');
        c.getOutputStream().write(body);
        String s = new String(all(c.getInputStream()));
        p(s.substring(0, s.indexOf('X')) + s.substring(s.indexOf('[')));
        c = (HttpsURLConnection) new URL("https://localhost:" + ports[2] + "/slow").openConnection();
        c.setReadTimeout(100);
        try {
            c.getInputStream();
        } catch (SocketTimeoutException e) {
            p(e.getMessage());
        }

        SSLSocket t = (SSLSocket) SSLSocketFactory.getDefault().createSocket("localhost", Integer.parseInt(ports[2]));
        t.startHandshake();
        p(t.getSession().getProtocol() + " " + t.getSession().getPeerHost());
        t.getOutputStream().write("GET /hello HTTP/1.1\r\nHost: x\r\nConnection: close\r\n\r\n".getBytes());
        s = new String(all(t.getInputStream()), "UTF-8");
        p(s.substring(0, 15) + " " + s.substring(s.length() - 12).trim());

        ExecutorService e = Executors.newFixedThreadPool(6);
        List<Future<Integer>> f = new ArrayList<Future<Integer>>();
        for (int i = 0; i < 12; i++) {
            final int n = i;
            f.add(e.submit(new Callable<Integer>() {
                public Integer call() throws Exception {
                    return get(2, "localhost", n % 2 == 0 ? "/big" : "/slow").length();
                }
            }));
        }
        int sum = 0;
        for (Future<Integer> x : f) sum += x.get();
        p(sum);
        e.shutdown();
    }

    public static void main(String[] a) throws Exception {
        test();
    }
}
