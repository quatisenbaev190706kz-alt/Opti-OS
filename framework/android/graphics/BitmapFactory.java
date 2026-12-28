package android.graphics;

import android.content.res.Resources;
import android.util.TypedValue;
import java.io.ByteArrayOutputStream;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import opti.Native;

public class BitmapFactory {
    public static class Options {
        public boolean inJustDecodeBounds, inMutable, inScaled = true, inDither, inPurgeable, inInputShareable, inPreferQualityOverSpeed, inPremultiplied = true, mCancel;
        public int inSampleSize, inDensity, inTargetDensity, inScreenDensity, outWidth = -1, outHeight = -1;
        public Bitmap.Config inPreferredConfig = Bitmap.Config.ARGB_8888, outConfig;
        public Bitmap inBitmap;
        public byte[] inTempStorage;
        public String outMimeType;

        public void requestCancelDecode() {
            mCancel = true;
        }
    }

    private static final String[] TYPES = {null, "image/png", "image/jpeg", "image/webp", "image/gif"};

    private BitmapFactory() {}

    public static Bitmap decodeByteArray(byte[] b, int off, int len) {
        return decodeByteArray(b, off, len, null);
    }

    public static Bitmap decodeByteArray(byte[] b, int off, int len, Options o) {
        if ((off | len) < 0 || b.length < off + len) throw new ArrayIndexOutOfBoundsException();
        boolean size = o != null && o.inJustDecodeBounds;
        Bitmap m = size ? null : new Bitmap();
        int[] v = Native.bitmapDecode(m, b, off, len, o == null ? 1 : o.inSampleSize);
        if (v == null) {
            if (o != null) o.outWidth = o.outHeight = -1;
            return null;
        }
        if (o != null) {
            o.outMimeType = TYPES[v[2]];
            o.outConfig = Bitmap.Config.ARGB_8888;
        }
        float by = o != null && o.inScaled && o.inDensity > 0 && o.inTargetDensity > 0 && o.inDensity != o.inTargetDensity && v.length == 3 ? (float) o.inTargetDensity / o.inDensity : 1;
        if (!size) {
            m.width = v[0];
            m.height = v[1];
            m.mutable = false;
            if (o != null && o.inDensity > 0) m.density = o.inDensity;
            if (v[2] == 2) m.setHasAlpha(false);
            if (v.length > 3) m.nine = java.util.Arrays.copyOfRange(v, 3, v.length);
            if (by != 1) {
                m = Bitmap.createScaledBitmap(m, Math.max(1, (int) (v[0] * by + 0.5f)), Math.max(1, (int) (v[1] * by + 0.5f)), true);
                m.density = o.inTargetDensity;
            }
            m.mutable = o != null && o.inMutable;
        }
        if (o != null) {
            int s = size ? Math.max(1, o.inSampleSize) : 1;
            o.outWidth = m != null ? m.width : Math.max(1, (int) (v[0] / s * by + 0.5f));
            o.outHeight = m != null ? m.height : Math.max(1, (int) (v[1] / s * by + 0.5f));
        }
        return m;
    }

    public static Bitmap decodeStream(InputStream in) {
        return decodeStream(in, null, null);
    }

    public static Bitmap decodeStream(InputStream in, Rect pad, Options o) {
        if (in == null) return null;
        try {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] b = new byte[16384];
            for (int n; (n = in.read(b)) > 0; ) out.write(b, 0, n);
            byte[] v = out.toByteArray();
            // Apps read the size first and then the picture from the same stream.
            if (o != null && o.inJustDecodeBounds && in.markSupported()) in.reset();
            return decodeByteArray(v, 0, v.length, o);
        } catch (IOException e) {
            return null;
        }
    }

    public static Bitmap decodeFile(String path) {
        return decodeFile(path, null);
    }

    public static Bitmap decodeFile(String path, Options o) {
        try {
            InputStream in = new FileInputStream(path);
            try {
                return decodeStream(in, null, o);
            } finally {
                in.close();
            }
        } catch (IOException e) {
            return null;
        }
    }

    public static Bitmap decodeFileDescriptor(java.io.FileDescriptor f) {
        return decodeFileDescriptor(f, null, null);
    }

    public static Bitmap decodeFileDescriptor(java.io.FileDescriptor f, Rect pad, Options o) {
        return decodeStream(new FileInputStream(f), pad, o);
    }

    public static Bitmap decodeResource(Resources r, int id) {
        return decodeResource(r, id, null);
    }

    public static Bitmap decodeResource(Resources r, int id, Options o) {
        String path = Native.file(id);
        byte[] b = path == null || path.endsWith(".xml") ? null : Native.zipRead(path);
        if (b == null) return null;
        if (o == null) o = new Options();
        int d = Native.fileDensity(id);
        if (o.inDensity == 0) o.inDensity = d == 0 ? 160 : d == 0xffff || d == 0xfffe ? 0 : d;
        if (o.inTargetDensity == 0) o.inTargetDensity = r == null ? 0 : r.getDisplayMetrics().densityDpi;
        return decodeByteArray(b, 0, b.length, o);
    }

    public static Bitmap decodeResourceStream(Resources r, TypedValue v, InputStream in, Rect pad, Options o) {
        return decodeStream(in, pad, o);
    }
}
