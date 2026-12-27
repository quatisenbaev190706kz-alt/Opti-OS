package java.lang;

public class Runtime {
    private static final Runtime ONE = new Runtime();

    public static Runtime getRuntime() {
        return ONE;
    }

    public int availableProcessors() {
        return 1;
    }

    public void gc() {
        System.gc();
    }
}
