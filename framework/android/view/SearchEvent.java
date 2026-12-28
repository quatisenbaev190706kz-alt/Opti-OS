package android.view;

public class SearchEvent {
    private final InputDevice device;

    public SearchEvent(InputDevice d) {
        device = d;
    }

    public InputDevice getInputDevice() {
        return device;
    }
}
