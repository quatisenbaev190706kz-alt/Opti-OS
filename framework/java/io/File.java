package java.io;

import java.util.ArrayList;
import opti.Files;

public class File implements Serializable, Comparable<File> {
    public static final char separatorChar = '/', pathSeparatorChar = ':';
    public static final String separator = "/", pathSeparator = ":";

    private static int temp;
    private final String path;

    public File(String p) {
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < p.length(); i++) if (p.charAt(i) != '/' || i == 0 || p.charAt(i - 1) != '/') b.append(p.charAt(i));
        if (b.length() > 1 && b.charAt(b.length() - 1) == '/') b.setLength(b.length() - 1);
        path = b.toString();
    }

    public File(String dir, String name) {
        this(dir == null ? name : dir + "/" + name);
    }

    public File(File dir, String name) {
        this(dir == null ? name : dir.path + "/" + name);
    }

    public File(java.net.URI u) {
        this(u.getPath());
    }

    public String getName() {
        return path.substring(path.lastIndexOf('/') + 1);
    }

    public String getPath() {
        return path;
    }

    public String getParent() {
        int i = path.lastIndexOf('/');
        return i > 0 ? path.substring(0, i) : i == 0 && path.length() > 1 ? "/" : null;
    }

    public File getParentFile() {
        String p = getParent();
        return p == null ? null : new File(p);
    }

    public boolean isAbsolute() {
        return path.startsWith("/");
    }

    public String getAbsolutePath() {
        return isAbsolute() ? path : path.isEmpty() ? Files.home() : Files.home() + "/" + path;
    }

    public File getAbsoluteFile() {
        return new File(getAbsolutePath());
    }

    public String getCanonicalPath() throws IOException {
        String p = Files.real(getAbsolutePath());
        if (p != null) return p;
        ArrayList<String> parts = new ArrayList<String>();
        for (String s : getAbsolutePath().split("/")) {
            if (s.equals("..") && !parts.isEmpty()) parts.remove(parts.size() - 1);
            else if (!s.isEmpty() && !s.equals(".") && !s.equals("..")) parts.add(s);
        }
        return "/" + String.join("/", parts);
    }

    public File getCanonicalFile() throws IOException {
        return new File(getCanonicalPath());
    }

    public java.net.URI toURI() {
        return java.net.URI.create("file:" + android.net.Uri.encode(getAbsolutePath(), "/"));
    }

    @Deprecated
    public java.net.URL toURL() throws java.net.MalformedURLException {
        return new java.net.URL("file:" + getAbsolutePath());
    }

    private long stat(int what) {
        long[] v = Files.stat(path);
        return v == null ? 0 : v[what];
    }

    public boolean exists() {
        return stat(0) != 0;
    }

    public boolean isFile() {
        return stat(0) == 1;
    }

    public boolean isDirectory() {
        return stat(0) == 2;
    }

    public boolean isHidden() {
        return getName().startsWith(".");
    }

    public long length() {
        return stat(1);
    }

    public long lastModified() {
        return stat(2);
    }

    public boolean setLastModified(long ms) {
        return Files.touch(path, ms);
    }

    public boolean canRead() {
        return (stat(3) & 1) != 0;
    }

    public boolean canWrite() {
        return (stat(3) & 2) != 0;
    }

    public boolean canExecute() {
        return (stat(3) & 4) != 0;
    }

    private boolean change(int what, String to) {
        try {
            return Files.change(what, path, to);
        } catch (IOException e) {
            return false;
        }
    }

    public boolean createNewFile() throws IOException {
        return Files.change(Files.NEW, path, null);
    }

    public boolean mkdir() {
        return change(Files.DIRECTORY, null);
    }

    public boolean mkdirs() {
        if (exists()) return false;
        File p = getParentFile();
        if (p != null && !p.exists()) p.mkdirs();
        return mkdir();
    }

    public boolean delete() {
        return change(Files.DELETE, null);
    }

    public void deleteOnExit() {}

    public boolean renameTo(File f) {
        return change(Files.RENAME, f.path);
    }

    public boolean setReadOnly() {
        return change(Files.READ_ONLY, null);
    }

    public boolean setWritable(boolean on) {
        return change(on ? Files.WRITABLE : Files.READ_ONLY, null);
    }

    public boolean setWritable(boolean on, boolean owner) {
        return setWritable(on);
    }

    public boolean setReadable(boolean on) {
        return on && exists();
    }

    public boolean setReadable(boolean on, boolean owner) {
        return setReadable(on);
    }

    public boolean setExecutable(boolean on) {
        return false;
    }

    public boolean setExecutable(boolean on, boolean owner) {
        return false;
    }

    public String[] list() {
        return Files.list(path);
    }

    public String[] list(FilenameFilter f) {
        String[] v = list();
        if (v == null || f == null) return v;
        ArrayList<String> l = new ArrayList<String>();
        for (String s : v) if (f.accept(this, s)) l.add(s);
        return l.toArray(new String[0]);
    }

    public File[] listFiles() {
        return listFiles((FilenameFilter) null);
    }

    public File[] listFiles(FilenameFilter f) {
        String[] v = list(f);
        if (v == null) return null;
        File[] r = new File[v.length];
        for (int i = 0; i < r.length; i++) r[i] = new File(this, v[i]);
        return r;
    }

    public File[] listFiles(FileFilter f) {
        File[] v = listFiles();
        if (v == null || f == null) return v;
        ArrayList<File> l = new ArrayList<File>();
        for (File x : v) if (f.accept(x)) l.add(x);
        return l.toArray(new File[0]);
    }

    public static File[] listRoots() {
        return new File[] {new File("/")};
    }

    public long getFreeSpace() {
        return Files.space(path)[0];
    }

    public long getUsableSpace() {
        return Files.space(path)[0];
    }

    public long getTotalSpace() {
        return Files.space(path)[1];
    }

    public static File createTempFile(String prefix, String suffix) throws IOException {
        return createTempFile(prefix, suffix, null);
    }

    public static File createTempFile(String prefix, String suffix, File dir) throws IOException {
        if (prefix.length() < 3) throw new IllegalArgumentException("Prefix string too short");
        if (dir == null) {
            dir = new File(System.getProperty("java.io.tmpdir", Files.home()));
            dir.mkdirs();
        }
        while (true) {
            File f = new File(dir, prefix + System.nanoTime() + ++temp + (suffix == null ? ".tmp" : suffix));
            if (f.createNewFile()) return f;
        }
    }

    public int compareTo(File f) {
        return path.compareTo(f.path);
    }

    public boolean equals(Object o) {
        return o instanceof File && ((File) o).path.equals(path);
    }

    public int hashCode() {
        return path.hashCode() ^ 1234321;
    }

    public String toString() {
        return path;
    }
}
