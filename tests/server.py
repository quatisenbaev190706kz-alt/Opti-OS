#!/usr/bin/env python3
"""The web server for tests/java/Net.java and Tls.java.

server.py DIR writes the ports to DIR/ports ("http https wrong expired") once it
listens. DIR has ca.pem and, for the three TLS ports, <name>.pem with key and
certificate."""
import gzip
import http.server
import os
import socket
import ssl
import sys
import threading
import time


class Handler(http.server.BaseHTTPRequestHandler):
    protocol_version = "HTTP/1.1"

    def log_message(self, *a):
        pass

    def reply(self, code, body=b"", headers=(), length=True):
        self.send_response(code)
        for k, v in headers:
            self.send_header(k, v)
        if length:
            self.send_header("Content-Length", str(len(body)))
        self.end_headers()
        if self.command != "HEAD":
            self.wfile.write(body)

    def chunks(self, parts):
        for p in parts:
            self.wfile.write(b"%x;ext=1\r\n%s\r\n" % (len(p), p))
            self.wfile.flush()
        self.wfile.write(b"0\r\nX-Trailer: 1\r\n\r\n")

    def body(self):
        if self.headers.get("Transfer-Encoding") == "chunked":
            b = b""
            while n := int(self.rfile.readline(), 16):
                b += self.rfile.read(n)
                self.rfile.readline()
            self.rfile.readline()
            return b
        return self.rfile.read(int(self.headers.get("Content-Length", 0)))

    def answer(self):
        path, _, query = self.path.partition("?")
        text = [("Content-Type", "text/plain; charset=utf-8")]
        body = self.body()
        if path == "/hello":
            self.reply(200, "Привет, мир\n".encode(), text + [("X-Two", "a"), ("X-Two", "b"), ("Last-Modified", "Sun, 06 Nov 1994 08:49:37 GMT")])
        elif path == "/echo":
            h = "".join(f"{k}={self.headers.get(k)}\n" for k in ("X-Own", "Content-Type", "Content-Length", "Transfer-Encoding", "Authorization"))
            self.reply(200, f"{self.command} {self.path}\n{h}[{len(body)}] ".encode() + body[:60], text)
        elif path == "/port":
            self.reply(200, str(self.client_address[1]).encode())
        elif path == "/chunked":
            self.send_response(200)
            self.send_header("Transfer-Encoding", "chunked")
            self.end_headers()
            self.chunks([b"one ", b"two ", "три ".encode(), b"x" * 30000])
        elif path == "/close":
            self.reply(200, b"until the end", [("Connection", "close")], length=False)
            self.close_connection = True
        elif path == "/big":
            self.reply(200, bytes(i * 7 & 255 for i in range(1 << 20)))
        elif path == "/gzip":
            data = gzip.compress("Сжатый текст. ".encode() * 1000)
            self.reply(200, data, text + [("Content-Encoding", "gzip")])
        elif path == "/asked":
            # What the client wants without being told.
            self.reply(200, ("gzip" if self.headers.get("Accept-Encoding") == "gzip" else "plain").encode())
        elif path == "/redirect":
            self.reply(int(query or 302), b"moved", [("Location", "a/../hello?x=1")])
        elif path == "/a/loop":
            self.reply(302, b"", [("Location", "loop")])
        elif path == "/scheme":
            self.reply(302, b"elsewhere", [("Location", "ftp://localhost/")])
        elif path == "/status":
            self.reply(int(query), b"body of " + query.encode(), text)
        elif path == "/slow":
            time.sleep(0.4)
            self.reply(200, b"late")
        elif path == "/cut":
            self.send_response(200)
            self.send_header("Content-Length", "100")
            self.end_headers()
            self.wfile.write(b"only this")
            self.close_connection = True
        elif path == "/drop":
            # Hangs up after the answer without having said so.
            self.reply(200, str(self.client_address[1]).encode())
            self.close_connection = True
        elif path == "/continue":
            self.wfile.write(b"HTTP/1.1 100 Continue\r\n\r\n")
            self.reply(200, b"after 100")
        elif path == "/rubbish":
            self.wfile.write(b"this is not HTTP\r\n\r\n")
            self.close_connection = True
        else:
            self.reply(404, b"nothing at " + path.encode(), text)

    do_GET = do_POST = do_PUT = do_DELETE = do_HEAD = do_OPTIONS = answer


class Server(http.server.ThreadingHTTPServer):
    daemon_threads = True

    def handle_error(self, request, address):
        pass  # clients that hang up are part of the test

    def finish_request(self, request, address):
        if self.tls:
            request.settimeout(10)
            request = self.tls.wrap_socket(request, server_side=True)
        try:
            super().finish_request(request, address)
        finally:
            request.close()


def serve(tls=None):
    s = Server(("127.0.0.1", 0), Handler)
    s.tls = None
    if tls:
        s.tls = ssl.SSLContext(ssl.PROTOCOL_TLS_SERVER)
        s.tls.load_cert_chain(tls)
    threading.Thread(target=s.serve_forever, daemon=True).start()
    return s.server_address[1]


def echo():
    """Sends back lines in capitals, for plain sockets."""
    s = socket.create_server(("127.0.0.1", 0))

    def client(c):
        with c, c.makefile("rwb") as f:
            for line in f:
                f.write(line.upper())
                f.flush()

    def loop():
        while True:
            threading.Thread(target=client, args=(s.accept()[0],), daemon=True).start()

    threading.Thread(target=loop, daemon=True).start()
    return s.getsockname()[1]


d = sys.argv[1]
ports = [serve(), echo()] + [serve(f"{d}/{n}.pem") for n in ("good", "wrong", "expired", "stranger") if os.path.exists(f"{d}/{n}.pem")]
with open(f"{d}/ports.tmp", "w") as f:
    f.write(" ".join(map(str, ports)))
os.rename(f"{d}/ports.tmp", f"{d}/ports")
threading.Event().wait()
