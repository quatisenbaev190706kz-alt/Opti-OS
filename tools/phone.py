#!/usr/bin/env python3
"""Drives a running Opti-OS from scripts, through QEMU's control socket.

  phone.py start [qemu args]      boot in the background, wait for the screen
  phone.py stop                   kill the emulator
  phone.py do CMD ARGS...         commands separated by "+", in dp:
      tap X Y | hold X Y | swipe X0 Y0 X1 Y1 [MS] | key NAME... | type TEXT
      shot FILE.png | wait SECONDS | cable in|out
"""
import json
import os
import signal
import socket
import subprocess
import sys
import time

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
RUN = os.environ.get("PHONE_DIR", os.path.join(ROOT, "out/run"))
W, H = 360, 800


class Qmp:
    def __init__(self):
        self.s = socket.socket(socket.AF_UNIX)
        self.s.settimeout(30)
        self.s.connect(RUN + "/qmp")
        self.f = self.s.makefile("rw")
        self.f.readline()
        self("qmp_capabilities")

    def __call__(self, cmd, **args):
        self.f.write(json.dumps({"execute": cmd, "arguments": args}) + "\n")
        self.f.flush()
        while True:
            r = json.loads(self.f.readline())
            if "error" in r:
                raise SystemExit(f"{cmd}: {r['error']['desc']}")
            if "return" in r:
                return r["return"]

    def move(self, x, y, button=None):
        ev = [{"type": "abs", "data": {"axis": a, "value": int(v / m * 32767)}} for a, v, m in (("x", x, W), ("y", y, H))]
        if button is not None:
            ev.append({"type": "btn", "data": {"down": button, "button": "left"}})
        self("input-send-event", events=ev)

    def swipe(self, x0, y0, x1, y1, ms=200):
        self.move(x0, y0, True)
        n = max(2, int(ms / 16))
        for i in range(1, n + 1):
            time.sleep(ms / n / 1000)
            self.move(x0 + (x1 - x0) * i / n, y0 + (y1 - y0) * i / n)
        self.move(x1, y1, False)

    def key(self, names):
        keys = [{"type": "qcode", "data": k} for k in names.split("-")]
        self("send-key", keys=keys, **{"hold-time": 60})
        time.sleep(0.12)

    def type(self, text):
        special = {" ": "spc", ".": "dot", ",": "comma", "/": "slash", "-": "minus", "\n": "ret", "=": "equal",
                   ">": "shift-dot", ":": "shift-semicolon", "_": "shift-minus", "?": "shift-slash", "&": "shift-7", "*": "shift-8", "+": "shift-equal", "|": "shift-backslash", "'": "apostrophe"}
        for c in text:
            self.key(special.get(c) or (f"shift-{c.lower()}" if c.isupper() else c))

    def shot(self, path):
        self("screendump", filename=os.path.abspath(path), format="png")


def start(extra):
    os.makedirs(RUN, exist_ok=True)
    if subprocess.run(["fuser", "-s", ROOT + "/out/data.img"], stderr=subprocess.DEVNULL).returncode == 0:
        sys.exit("already running (out/data.img is in use)")
    log = RUN + "/serial.log"
    open(log, "w").close()
    env = dict(os.environ, APPEND=os.environ.get("APPEND", "loglevel=7"))
    t = time.time()
    p = subprocess.Popen([ROOT + "/tools/run.sh", "-display", "none", "-serial", "file:" + log,
                          "-qmp", f"unix:{RUN}/qmp,server=on,wait=off", *extra],
                         env=env, start_new_session=True, stdout=subprocess.DEVNULL, stderr=open(RUN + "/qemu.err", "w"))
    open(RUN + "/pid", "w").write(str(p.pid))
    while time.time() - t < 60:
        text = open(log, errors="replace").read()
        if "shell exited" in text or "Kernel panic" in text:
            break
        if "first frame" in text:
            print(f"screen up after {time.time() - t:.1f} s")
            return
        if p.poll() is not None:
            break
        time.sleep(0.1)
    sys.exit("did not boot:\n" + open(log, errors="replace").read()[-3000:] + open(RUN + "/qemu.err").read())


def main():
    cmd, *a = sys.argv[1:]
    if cmd == "start":
        return start(a)
    if cmd == "stop":
        try:
            pid = int(open(RUN + "/pid").read())
            os.kill(pid, signal.SIGTERM)
            # It holds the disk image until it is really gone.
            for _ in range(50):
                time.sleep(0.1)
                os.kill(pid, 0)
        except (OSError, ValueError):
            pass
        return
    q = Qmp()
    step = []
    for w in a + ["+"]:
        if w != "+":
            step.append(w)
            continue
        op, *v = step
        step = []
        if op == "tap":
            x, y = map(float, v)
            q.move(x, y, True)
            time.sleep(0.05)
            q.move(x, y, False)
        elif op == "hold":
            x, y = map(float, v)
            q.move(x, y, True)
            time.sleep(0.8)
            q.move(x, y, False)
        elif op == "swipe":
            q.swipe(*map(float, v))
        elif op == "key":
            [q.key(k) for k in v]
        elif op == "type":
            q.type(" ".join(v))
        elif op == "shot":
            q.shot(v[0])
        elif op == "cable":
            q("set_link", name="net", up=v[0] == "in")
        elif op == "wait":
            time.sleep(float(v[0]))
        else:
            sys.exit(f"unknown command {op}")


main()
