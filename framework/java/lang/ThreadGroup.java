package java.lang;

/** Only a name in signatures: all threads of an app are one group. */
public class ThreadGroup {
    private final String name;

    public ThreadGroup(String name) {
        this.name = name;
    }

    public final String getName() {
        return name;
    }
}
