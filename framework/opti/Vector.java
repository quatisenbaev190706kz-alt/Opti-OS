package opti;

import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.drawable.Drawable;
import java.util.ArrayList;

/** What a &lt;vector&gt; resource becomes. */
public class Vector extends Drawable {
    private final int width, height;
    private final float vw, vh;
    private final ArrayList<Path> paths = new ArrayList<Path>();
    private final ArrayList<Paint> paints = new ArrayList<Paint>();
    private int alpha = 255;

    Vector(int width, int height, float vw, float vh) {
        this.width = width;
        this.height = height;
        this.vw = vw;
        this.vh = vh;
    }

    void add(String data, int fill, int stroke, float strokeWidth, Matrix m) {
        Path p = parse(data);
        if (m != null) {
            p.transform(m);
            strokeWidth = m.mapRadius(strokeWidth);
        }
        for (int i = 0; i < 2; i++) {
            Paint q = new Paint();
            q.setColor(i == 0 ? fill : stroke);
            if (i == 1) {
                q.setStyle(Paint.Style.STROKE);
                q.setStrokeWidth(strokeWidth);
            }
            if (q.getAlpha() == 0 || i == 1 && strokeWidth <= 0) continue;
            paths.add(p);
            paints.add(q);
        }
    }

    public int getIntrinsicWidth() {
        return width;
    }

    public int getIntrinsicHeight() {
        return height;
    }

    public void setAlpha(int a) {
        alpha = a;
        invalidateSelf();
    }

    public int getAlpha() {
        return alpha;
    }

    public void draw(Canvas c) {
        c.save();
        c.translate(getBounds().left, getBounds().top);
        c.scale(getBounds().width() / vw, getBounds().height() / vh);
        c.opti$fade(alpha / 255f);
        ColorFilter f = opti$filter();
        for (int i = 0; i < paths.size(); i++) {
            paints.get(i).setColorFilter(f);
            c.drawPath(paths.get(i), paints.get(i));
        }
        c.restore();
    }

    /** SVG path data. Coordinates are blown up while curves are flattened, for smoothness. */
    public static Path parse(String s) {
        final float K = 24;
        Path p = new Path();
        float x = 0, y = 0, sx = 0, sy = 0, cx = 0, cy = 0;
        char cmd = 0, prev = 0;
        int[] at = {0};
        float[] v = new float[7];
        while (true) {
            skip(s, at);
            if (at[0] >= s.length()) break;
            char c = s.charAt(at[0]);
            if (Character.isLetter(c)) {
                cmd = c;
                at[0]++;
            } else if (cmd == 'M') {
                cmd = 'L';
            } else if (cmd == 'm') {
                cmd = 'l';
            }
            char u = Character.toUpperCase(cmd);
            boolean rel = cmd != u;
            int n = u == 'Z' ? 0 : u == 'H' || u == 'V' ? 1 : u == 'M' || u == 'L' || u == 'T' ? 2 : u == 'S' || u == 'Q' ? 4 : u == 'C' ? 6 : 7;
            for (int i = 0; i < n; i++) v[i] = number(s, at, u == 'A' && (i == 3 || i == 4));
            if (rel && u != 'A' && u != 'H' && u != 'V') {
                for (int i = 0; i < n; i++) v[i] += i % 2 == 0 ? x : y;
            }
            float ox = x, oy = y;
            switch (u) {
                case 'Z':
                    p.close();
                    x = sx;
                    y = sy;
                    break;
                case 'M':
                    x = sx = v[0];
                    y = sy = v[1];
                    p.moveTo(x * K, y * K);
                    break;
                case 'L':
                    x = v[0];
                    y = v[1];
                    p.lineTo(x * K, y * K);
                    break;
                case 'H':
                    x = rel ? x + v[0] : v[0];
                    p.lineTo(x * K, y * K);
                    break;
                case 'V':
                    y = rel ? y + v[0] : v[0];
                    p.lineTo(x * K, y * K);
                    break;
                case 'C':
                case 'S': {
                    boolean smooth = prev == 'C' || prev == 'S';
                    int o = u == 'S' ? 0 : 2;
                    float x1 = u == 'C' ? v[0] : smooth ? 2 * x - cx : x, y1 = u == 'C' ? v[1] : smooth ? 2 * y - cy : y;
                    cx = v[o];
                    cy = v[o + 1];
                    x = v[o + 2];
                    y = v[o + 3];
                    p.cubicTo(x1 * K, y1 * K, cx * K, cy * K, x * K, y * K);
                    break;
                }
                case 'Q':
                case 'T': {
                    boolean smooth = prev == 'Q' || prev == 'T';
                    cx = u == 'Q' ? v[0] : smooth ? 2 * x - cx : x;
                    cy = u == 'Q' ? v[1] : smooth ? 2 * y - cy : y;
                    x = v[n - 2];
                    y = v[n - 1];
                    p.quadTo(cx * K, cy * K, x * K, y * K);
                    break;
                }
                case 'A':
                    x = rel ? x + v[5] : v[5];
                    y = rel ? y + v[6] : v[6];
                    arc(p, ox, oy, x, y, v[0], v[1], v[2], v[3] != 0, v[4] != 0, K);
                    break;
                default:
                    throw new IllegalArgumentException("path command " + cmd);
            }
            prev = u;
        }
        p.opti$shrink(K);
        return p;
    }

    private static void skip(String s, int[] at) {
        while (at[0] < s.length() && (s.charAt(at[0]) <= ' ' || s.charAt(at[0]) == ',')) at[0]++;
    }

    private static float number(String s, int[] at, boolean flag) {
        skip(s, at);
        int a = at[0], i = a;
        if (flag) {
            at[0]++;
            return s.charAt(a) - '0';
        }
        boolean dot = false;
        for (; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c == '-' || c == '+') {
                if (i > a && s.charAt(i - 1) != 'e' && s.charAt(i - 1) != 'E') break;
            } else if (c == '.') {
                if (dot) break;
                dot = true;
            } else if (!Character.isDigit(c) && c != 'e' && c != 'E') {
                break;
            }
        }
        at[0] = i;
        return Float.parseFloat(s.substring(a, i));
    }

    /** End points to centre, as in the SVG specification, F.6.5. */
    private static void arc(Path p, float x0, float y0, float x1, float y1, float rx, float ry, float turn, boolean large, boolean sweep, float k) {
        if (rx == 0 || ry == 0 || x0 == x1 && y0 == y1) {
            p.lineTo(x1 * k, y1 * k);
            return;
        }
        rx = Math.abs(rx);
        ry = Math.abs(ry);
        double t = Math.toRadians(turn), cos = Math.cos(t), sin = Math.sin(t);
        double dx = (x0 - x1) / 2, dy = (y0 - y1) / 2, px = cos * dx + sin * dy, py = cos * dy - sin * dx;
        double fit = px * px / (rx * rx) + py * py / (ry * ry);
        if (fit > 1) {
            rx *= Math.sqrt(fit);
            ry *= Math.sqrt(fit);
        }
        double q = (double) rx * rx * py * py + (double) ry * ry * px * px;
        double m = Math.sqrt(Math.max(0, ((double) rx * rx * ry * ry - q) / q)) * (large == sweep ? -1 : 1);
        double ax = m * rx * py / ry, ay = -m * ry * px / rx;
        double cx = cos * ax - sin * ay + (x0 + x1) / 2, cy = sin * ax + cos * ay + (y0 + y1) / 2;
        double a0 = Math.atan2((py - ay) / ry, (px - ax) / rx), a1 = Math.atan2((-py - ay) / ry, (-px - ax) / rx), d = a1 - a0;
        if (sweep && d < 0) d += 2 * Math.PI;
        if (!sweep && d > 0) d -= 2 * Math.PI;
        int n = (int) Math.max(4, Math.abs(d) * 12);
        for (int i = 1; i <= n; i++) {
            double a = a0 + d * i / n, ex = rx * Math.cos(a), ey = ry * Math.sin(a);
            p.lineTo((float) (cos * ex - sin * ey + cx) * k, (float) (sin * ex + cos * ey + cy) * k);
        }
    }
}
