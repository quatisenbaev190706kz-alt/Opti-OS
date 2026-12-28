import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.*;
import java.util.zip.*;

/** Streams, URLs and HTTP. PORTS has the ports of tests/server.py. */
public class Net {
    static String base;
    static int echo;
    static final boolean android = "Dalvik".equals(System.getProperty("java.vm.name"));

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

    static String text(InputStream in) throws IOException {
        return new String(all(in), StandardCharsets.UTF_8);
    }

    static HttpURLConnection open(String path) throws IOException {
        return (HttpURLConnection) new URL(base + path).openConnection();
    }

    static String get(String path) throws IOException {
        return text(open(path).getInputStream());
    }

    static void streams() throws Exception {
        String s = "Привет, ґ€ é 😀 ";
        for (String c : new String[] {"UTF-8", "UTF-16", "UTF-16LE", "utf-16be", "windows-1251", "ISO-8859-1", "US-ASCII"}) {
            byte[] b = s.getBytes(c);
            p(c + " " + b.length + " " + Arrays.hashCode(b) + " " + new String(b, c));
        }
        try {
            s.getBytes("nonsense");
        } catch (UnsupportedEncodingException e) {
            p(e);
        }
        p(new String(new byte[] {65, (byte) 0xd0, 66, (byte) 0xff}, "UTF-8") + " " + new String("abcdef".getBytes(), 2, 3));

        // Characters that lie across the edges of the buffers.
        StringBuilder long_ = new StringBuilder("x");
        for (int i = 0; i < 3000; i++) long_.append("я€😀");
        for (String c : new String[] {"UTF-8", "UTF-16LE"}) {
            ByteArrayOutputStream o = new ByteArrayOutputStream();
            Writer w = new OutputStreamWriter(o, c);
            for (int i = 0; i < long_.length(); i++) w.write(long_.charAt(i));
            w.close();
            Reader r = new InputStreamReader(new ByteArrayInputStream(o.toByteArray()), c);
            StringBuilder back = new StringBuilder();
            for (int ch = r.read(); ch >= 0; ch = r.read()) back.append((char) ch);
            p(o.size() + " " + back.toString().equals(long_.toString()));
        }

        BufferedReader r = new BufferedReader(new StringReader("one\ntwo\r\nthree\rfour\n\nsix"), 4);
        for (String l = r.readLine(); l != null; l = r.readLine()) p("<" + l + ">");
        r = new BufferedReader(new StringReader("abcdef"));
        r.read();
        r.mark(10);
        p((char) r.read() + "" + (char) r.read());
        r.reset();
        p(r.readLine() + " " + r.read());

        ByteArrayOutputStream o = new ByteArrayOutputStream();
        DataOutputStream d = new DataOutputStream(new BufferedOutputStream(o, 7));
        d.writeInt(-5);
        d.writeLong(1L << 40 | 3);
        d.writeDouble(Math.PI);
        d.writeFloat(1.5f);
        d.writeShort(-2);
        d.writeUTF("a\0я€😀");
        d.writeBoolean(true);
        d.close();
        p(o.size() + " " + Arrays.hashCode(o.toByteArray()) + " " + d.size());
        DataInputStream i = new DataInputStream(new BufferedInputStream(new ByteArrayInputStream(o.toByteArray()), 3));
        p(i.readInt() + " " + i.readLong() + " " + i.readDouble() + " " + i.readFloat() + " " + i.readShort() + " " + i.readUTF().equals("a\0я€😀") + " " + i.readBoolean());
        try {
            i.readByte();
        } catch (EOFException e) {
            p(e);
        }
        BufferedInputStream m = new BufferedInputStream(new ByteArrayInputStream("0123456789".getBytes()), 4);
        m.read();
        m.mark(8);
        m.read(new byte[6]);
        m.reset();
        p((char) m.read() + " " + m.skip(2) + " " + new String(all(m)));
        StringWriter sw = new StringWriter();
        PrintWriter pw = new PrintWriter(sw);
        pw.print(1);
        pw.printf("[%5.2f|%s]", 2.5, "x");
        pw.println(true);
        pw.append("abc", 1, 2).append('c').flush();
        p(sw);

        CRC32 c = new CRC32();
        c.update("123456789".getBytes());
        p(Long.toHexString(c.getValue()));
        // zlib.compress of "hello hello hello hello"
        byte[] z = {120, -38, -53, 72, -51, -55, -55, 87, -56, 64, 39, 1, 104, 3, 8, -79};
        p(new String(all(new InflaterInputStream(new ByteArrayInputStream(z)))));
        Inflater f = new Inflater();
        f.setInput(z, 0, 5);
        byte[] out = new byte[100];
        int n = f.inflate(out);
        p(f.needsInput() + " " + f.finished());
        f.setInput(z, 5, 11);
        n += f.inflate(out, n, 100 - n);
        p(new String(out, 0, n) + " " + f.finished() + " " + f.getTotalIn() + " " + f.getTotalOut());
        try {
            all(new InflaterInputStream(new ByteArrayInputStream(new byte[] {120, -38, 1, 2, 3, 4, 5, 6})));
        } catch (ZipException e) {
            p("damaged");
        }
        try {
            new GZIPInputStream(new ByteArrayInputStream(new byte[20]));
        } catch (ZipException e) {
            p(e);
        }
    }

    static void url(String s) {
        try {
            URL u = new URL(s);
            p(u.getProtocol() + "|" + u.getHost() + "|" + u.getPort() + "|" + u.getPath() + "|" + u.getQuery() + "|" + u.getRef() + "|" + u.getUserInfo() + "|" + u.getAuthority() + "|" + u);
        } catch (MalformedURLException e) {
            p(e.getMessage());
        }
    }

    static void uri(String s) {
        try {
            URI u = new URI(s);
            p(u.getScheme() + "|" + u.getHost() + "|" + u.getPort() + "|" + u.getPath() + "|" + u.getRawPath() + "|" + u.getQuery() + "|" + u.getFragment() + "|" + u.getAuthority() + "|" + u.getSchemeSpecificPart() + "|" + u.normalize());
        } catch (URISyntaxException e) {
            p(e.getMessage());
        }
    }

    static void addresses() throws Exception {
        for (String s : new String[] {"http://a.b/c?d=e#f", "HTTPS://user:pw@Host:8080", "http://h?q", "http://h/a/./b/../c", "nope", "gopher7x://a", "file:/a/b"}) url(s);
        URL b = new URL("http://h:81/a/b/c?q#r");
        for (String s : new String[] {"d", "../d", "/d", "#y", "//other/z", "http://k/", "./", ""}) p(new URL(b, s));
        p(new URL("http://h/x").equals(new URL("http://H:80/x")) + " " + new URL("http://h/x").getDefaultPort());
        for (String s : new String[] {"http://a.b:8/c%20d?e=%D1%8F#f", "mailto:a@b.c", "/x/../y", "a b", "http://h/%zz", "", "x://", "http://h_x/a"}) uri(s);
        URI u = new URI("http://h/a/b/c");
        for (String s : new String[] {"d", "../d", "/d?x", "#y", "../../../d", "http://k/"}) p(u.resolve(s));
        p(new URI("http", "h", "/a b/я?", "f#").toASCIIString() + " " + new URI("http", null, "h", 5, "/p", "q=1 2", null));
        String s = "a b&c=d/е*~+%";
        p(URLEncoder.encode(s, "UTF-8") + " " + URLEncoder.encode(s, "windows-1251"));
        p(URLDecoder.decode(URLEncoder.encode(s, "UTF-8"), "UTF-8").equals(s));
        try {
            URLDecoder.decode("a+%D0%B5%2", "UTF-8");
        } catch (IllegalArgumentException e) {
            p("half an escape");
        }
    }

    /** Where Android follows the newer RFC 3986 and the desktop Java the old one. */
    static void query() throws Exception {
        String s = new URL(new URL("http://h/a/b?q"), "?x").toString();
        if (android && !s.equals("http://h/a/b?x")) p(s);
    }

    static void http() throws Exception {
        HttpURLConnection c = open("/hello");
        p(c.getResponseCode() + " " + c.getResponseMessage() + " " + c.getContentType() + " " + c.getContentLength() + " " + c.getLastModified());
        p(c.getHeaderField(0) + " " + c.getHeaderFieldKey(0) + " " + c.getHeaderField("x-two") + " " + c.getHeaderFields().get(null) + " " + c.getHeaderFields().get("X-Two").size());
        BufferedReader r = new BufferedReader(new InputStreamReader(c.getInputStream(), "UTF-8"));
        p(r.readLine() + " " + r.readLine());

        for (String path : new String[] {"/close", "/continue", "/echo?q=1&z=%20"}) p(get(path));
        String s = get("/chunked");
        p(s.length() + " " + s.substring(0, 13));
        byte[] big = all(open("/big").getInputStream());
        p(big.length + " " + Arrays.hashCode(big));
        c = open("/gzip");
        InputStream in = c.getInputStream();
        if ("gzip".equals(c.getContentEncoding())) in = new GZIPInputStream(in);
        s = text(in);
        p(s.length() + " " + s.substring(0, 14));

        c = open("/echo");
        c.setRequestProperty("X-Own", "1");
        c.addRequestProperty("x-other", "2");
        c.setRequestProperty("x-own", "три".length() + "");
        c.setDoOutput(true);
        c.getOutputStream().write("тело запроса".getBytes("UTF-8"));
        p(text(c.getInputStream()) + " " + c.getRequestMethod());
        c = open("/echo");
        c.setDoOutput(true);
        c.setRequestMethod("PUT");
        c.setRequestProperty("Content-Type", "application/json");
        c.setChunkedStreamingMode(1000);
        OutputStream o = c.getOutputStream();
        for (int i = 0; i < 300; i++) o.write("0123456789".getBytes());
        o.close();
        p(text(c.getInputStream()));
        c = open("/echo");
        c.setDoOutput(true);
        c.setFixedLengthStreamingMode(5);
        o = c.getOutputStream();
        o.write("12345".getBytes());
        o.close();
        p(text(c.getInputStream()));
        c = open("/hello");
        c.setRequestMethod("HEAD");
        p(c.getResponseCode() + " " + c.getContentLength() + " " + all(c.getInputStream()).length);
        c = open("/echo");
        c.setRequestMethod("DELETE");
        p(text(c.getInputStream()));

        for (String code : new String[] {"301", "302", "303", "307"}) {
            c = open("/redirect?" + code);
            p(c.getResponseCode() + " " + c.getURL().getFile() + " " + text(c.getInputStream()).trim());
        }
        c = open("/redirect");
        c.setInstanceFollowRedirects(false);
        p(c.getResponseCode() + " " + c.getHeaderField("Location") + " " + text(c.getInputStream()));
        c = open("/redirect?302");
        c.setDoOutput(true);
        c.getOutputStream().write(1);
        p(c.getResponseCode() + " " + c.getRequestMethod());
        c = open("/scheme");
        p(c.getResponseCode() + " " + text(c.getInputStream()));
        try {
            get("/a/loop");
        } catch (ProtocolException e) {
            p("too many");
        }

        c = open("/nowhere");
        p(c.getResponseCode() + " " + text(c.getErrorStream()));
        try {
            c.getInputStream();
        } catch (FileNotFoundException e) {
            p(e.getMessage().replace(base, ""));
        }
        c = open("/status?500");
        try {
            c.getInputStream();
        } catch (IOException e) {
            p(c.getResponseCode() + " " + text(c.getErrorStream()));
        }
        p(open("/status?204").getResponseCode());
        c = open("/hello");
        c.setRequestProperty("X", "y");
        c.getResponseCode();
        try {
            c.setRequestProperty("X", "z");
        } catch (IllegalStateException e) {
            p("connected");
        }
        try {
            open("/hello").setRequestProperty("X", "a\r\nEvil: 1");
        } catch (IllegalArgumentException e) {
            p("no line breaks");
        }
        try {
            open("/hello").setRequestMethod("FETCH");
        } catch (ProtocolException e) {
            p(e.getMessage());
        }
        try {
            open("/hello").getOutputStream();
        } catch (ProtocolException e) {
            p("no output");
        }
    }

    static void failures() throws Exception {
        HttpURLConnection c = open("/slow");
        c.setReadTimeout(100);
        try {
            c.getInputStream();
        } catch (SocketTimeoutException e) {
            p(e.getMessage());
        }
        c = open("/slow");
        c.setReadTimeout(5000);
        p(text(c.getInputStream()));
        // The desktop Java does not notice that something is missing, Android does.
        try {
            get("/cut");
            if (android) p("nothing noticed");
        } catch (IOException e) {
            if (!android) throw e;
        }
        try {
            get("/rubbish");
        } catch (IOException e) {
            p("rubbish");
        }
        try {
            // Nobody listens on port 1.
            new URL("http://127.0.0.1:1/").openStream();
        } catch (ConnectException e) {
            p("refused");
        }
        // Connections are used again, also when the server hangs up in between.
        p(get("/port").equals(get("/port")));
        p(get("/drop").equals(get("/port")));
        Thread.sleep(50);
        p(get("/drop").equals(get("/drop")));
        // Many at a time.
        ExecutorService e = Executors.newFixedThreadPool(8);
        List<Future<Integer>> f = new ArrayList<Future<Integer>>();
        for (int i = 0; i < 24; i++) {
            final int n = i;
            f.add(e.submit(new Callable<Integer>() {
                public Integer call() throws Exception {
                    return get(n % 3 == 0 ? "/slow" : n % 3 == 1 ? "/chunked" : "/hello").length();
                }
            }));
        }
        int sum = 0;
        for (Future<Integer> x : f) sum += x.get();
        p(sum);
        e.shutdown();
    }

    static void sockets() throws Exception {
        Socket s = new Socket("127.0.0.1", echo);
        p(s.isConnected() + " " + s.getInetAddress().getHostAddress() + " " + (s.getPort() == echo));
        PrintWriter w = new PrintWriter(new OutputStreamWriter(s.getOutputStream(), "UTF-8"), true);
        BufferedReader r = new BufferedReader(new InputStreamReader(s.getInputStream(), "UTF-8"));
        for (int i = 0; i < 3; i++) {
            w.println("line " + i);
            p(r.readLine());
        }
        s.setSoTimeout(50);
        try {
            r.readLine();
        } catch (SocketTimeoutException e) {
            p(e.getMessage());
        }
        s.setSoTimeout(0);
        w.println("after the timeout");
        p(r.readLine());
        s.shutdownOutput();
        p(r.readLine());
        s.close();
        p(s.isClosed());
        try {
            s.getInputStream();
        } catch (SocketException e) {
            p(e.getMessage());
        }
        // Closing wakes up whoever reads.
        final Socket t = new Socket();
        t.connect(new InetSocketAddress("127.0.0.1", echo), 2000);
        Thread reader = new Thread(new Runnable() {
            public void run() {
                try {
                    p("read " + t.getInputStream().read());
                } catch (IOException e) {
                    p("closed while reading");
                }
            }
        });
        reader.start();
        Thread.sleep(50);
        t.close();
        reader.join();
        p(InetAddress.getByName("1.2.3.4") + " " + InetAddress.getByAddress(new byte[] {10, 0, 0, (byte) 200}).isSiteLocalAddress());
    }

    static void test() throws Exception {
        String[] ports = System.getenv("PORTS").split(" ");
        base = "http://127.0.0.1:" + ports[0];
        echo = Integer.parseInt(ports[1]);
        streams();
        addresses();
        query();
        http();
        failures();
        sockets();
    }

    public static void main(String[] a) throws Exception {
        test();
    }
}
