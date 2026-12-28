package android.content.pm;

public class ConfigurationInfo implements android.os.Parcelable {
    /** No OpenGL ES at all. */
    public static final int GL_ES_VERSION_UNDEFINED = 0;

    public int reqGlEsVersion = GL_ES_VERSION_UNDEFINED, reqTouchScreen = 3, reqKeyboardType, reqNavigation, reqInputFeatures;

    public String getGlEsVersion() {
        return "0.0";
    }
}
