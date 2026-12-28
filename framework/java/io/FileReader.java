package java.io;

public class FileReader extends InputStreamReader {
    public FileReader(String path) throws FileNotFoundException {
        super(new FileInputStream(path));
    }

    public FileReader(File f) throws FileNotFoundException {
        super(new FileInputStream(f));
    }

    public FileReader(FileDescriptor f) {
        super(new FileInputStream(f));
    }
}
