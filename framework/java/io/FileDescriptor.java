package java.io;

/** opti.Files knows the open file by this object. */
public final class FileDescriptor {
    public static final FileDescriptor in = new FileDescriptor(), out = new FileDescriptor(), err = new FileDescriptor();

    public boolean valid() {
        return opti.Files.isOpen(this);
    }

    public void sync() throws SyncFailedException {
        try {
            opti.Files.sync(this);
        } catch (IOException e) {
            throw new SyncFailedException(e.getMessage());
        }
    }
}
