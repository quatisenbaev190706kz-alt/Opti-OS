package android.graphics;

public class SurfaceTexture {
    public interface OnFrameAvailableListener {
        void onFrameAvailable(SurfaceTexture t);
    }

    public SurfaceTexture(int name) {}

    public void setOnFrameAvailableListener(OnFrameAvailableListener l) {}
    public void setDefaultBufferSize(int w, int h) {}
    public void updateTexImage() {}
    public void release() {}
}
