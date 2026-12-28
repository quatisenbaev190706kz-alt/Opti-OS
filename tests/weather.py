#!/usr/bin/env python3
"""Stands in for Open-Meteo, to try samples/weather where the internet does not
reach it. Makes up the weather, but answers in the same format.

weather.py CERT.pem [--dns]   HTTPS on port 443 of this computer

CERT.pem is weather.pem from tests/certs.sh; Opti-OS has to
trust whoever signed it (see CACERTS in tools/mkdata.sh). With --dns there is
also a name server on port 53 that sends every name to 10.0.2.2, which is this
computer as QEMU shows it: enter 10.0.2.2 under Settings, Network, DNS."""
import datetime
import http.server
import json
import socket
import ssl
import sys
import threading
import urllib.parse

CITIES = {
    "москва": ("Москва", 55.75, 37.62), "moscow": ("Moscow", 55.75, 37.62),
    "лондон": ("Лондон", 51.51, -0.13), "london": ("London", 51.51, -0.13),
    "сочи": ("Сочи", 43.6, 39.73), "sochi": ("Sochi", 43.6, 39.73),
}
WEATHER = {  # temperature, feels, humidity, day, code, wind; days as code, low, high, chance
    56: (-4.6, -9.2, 86, 1, 73, 4.2, [(73, -7.8, -3.1, 90), (3, -9.4, -5.0, 20), (71, -8.0, -2.2, 65), (2, -12.3, -6.1, 5), (0, -15.6, -8.9, 0), (75, -10.1, -1.4, 80), (61, -2.0, 2.3, 70)]),
    52: (8.2, 5.9, 91, 0, 61, 6.4, [(61, 5.0, 9.4, 85), (80, 4.4, 8.1, 60), (45, 2.0, 7.7, 10), (3, 3.1, 8.8, 15), (2, 1.2, 7.0, 5), (51, 4.0, 9.9, 45), (95, 6.3, 11.8, 75)]),
    44: (14.3, 13.6, 58, 1, 1, 2.1, [(1, 8.8, 15.2, 0), (0, 9.1, 17.4, 0), (2, 10.0, 16.8, 5), (61, 9.6, 13.0, 75), (80, 8.2, 12.1, 60), (3, 7.7, 13.9, 15), (0, 8.0, 16.2, 0)]),
}


class Handler(http.server.BaseHTTPRequestHandler):
    protocol_version = "HTTP/1.1"

    def do_GET(self):
        path, _, q = self.path.partition("?")
        q = dict(urllib.parse.parse_qsl(q))
        if path == "/v1/search":
            c = CITIES.get(q["name"].lower())
            a = {"generationtime_ms": 0.5}
            if c:
                a["results"] = [{"id": 1, "name": c[0], "latitude": c[1], "longitude": c[2], "timezone": "GMT"}]
        elif path == "/v1/forecast":
            t, feels, wet, day, code, wind, days = WEATHER[round(float(q["latitude"]))]
            start = datetime.date.today()
            a = {
                "latitude": float(q["latitude"]), "longitude": float(q["longitude"]), "utc_offset_seconds": 0,
                "current": {"time": f"{start}T12:00", "interval": 900, "temperature_2m": t, "apparent_temperature": feels,
                            "relative_humidity_2m": wet, "is_day": day, "weather_code": code, "wind_speed_10m": wind},
                "daily": {"time": [str(start + datetime.timedelta(i)) for i in range(len(days))],
                          "weather_code": [d[0] for d in days], "temperature_2m_min": [d[1] for d in days],
                          "temperature_2m_max": [d[2] for d in days], "precipitation_probability_max": [d[3] for d in days]},
            }
        else:
            self.send_error(404)
            return
        b = json.dumps(a, ensure_ascii=False).encode()
        self.send_response(200)
        self.send_header("Content-Type", "application/json; charset=utf-8")
        self.send_header("Content-Length", str(len(b)))
        self.end_headers()
        self.wfile.write(b)


class Server(http.server.ThreadingHTTPServer):
    daemon_threads = True

    def finish_request(self, request, address):
        super().finish_request(tls.wrap_socket(request, server_side=True), address)


def names():
    s = socket.socket(socket.AF_INET, socket.SOCK_DGRAM)
    s.bind(("127.0.0.1", 53))
    while True:
        q, who = s.recvfrom(512)
        end = q.index(0, 12) + 5
        print("name", q[12:end - 5], flush=True)
        kind = q[end - 4:end - 2]
        answer = b"\xc0\x0c\0\1\0\1\0\0\0\x3c\0\4" + socket.inet_aton("10.0.2.2") if kind == b"\0\1" else b""
        s.sendto(q[:2] + b"\x81\x80\0\1\0" + bytes([bool(answer)]) + b"\0\0\0\0" + q[12:end] + answer, who)


tls = ssl.SSLContext(ssl.PROTOCOL_TLS_SERVER)
tls.load_cert_chain(sys.argv[1])
if "--dns" in sys.argv:
    threading.Thread(target=names, daemon=True).start()
Server(("127.0.0.1", 443), Handler).serve_forever()
