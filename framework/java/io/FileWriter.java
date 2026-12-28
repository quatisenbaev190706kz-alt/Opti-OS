package java.io;

public class FileWriter extends OutputStreamWriter {
    public FileWriter(String path) throws IOException {
        super(new FileOutputStream(path));
    }

    public FileWriter(String path, boolean append) throws IOException {
        super(new FileOutputStream(path, append));
    }

    public FileWriter(File f) throws IOException {
        super(new FileOutputStream(f));
    }

    public FileWriter(File f, boolean append) throws IOException {
        super(new FileOutputStream(f, append));
    }

    public FileWriter(FileDescriptor f) {
        super(new FileOutputStream(f));
    }
}
