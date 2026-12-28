package android.media;

public final class AudioAttributes implements android.os.Parcelable {
    public static final int USAGE_UNKNOWN = 0, USAGE_MEDIA = 1, USAGE_ALARM = 4, USAGE_NOTIFICATION = 5, USAGE_GAME = 14, CONTENT_TYPE_UNKNOWN = 0, CONTENT_TYPE_SPEECH = 1, CONTENT_TYPE_MUSIC = 2, CONTENT_TYPE_SONIFICATION = 4;

    private int usage, content, flags;

    private AudioAttributes() {}

    public int getUsage() {
        return usage;
    }

    public int getContentType() {
        return content;
    }

    public int getFlags() {
        return flags;
    }

    public static class Builder {
        private final AudioAttributes a = new AudioAttributes();

        public Builder setUsage(int u) {
            a.usage = u;
            return this;
        }

        public Builder setContentType(int t) {
            a.content = t;
            return this;
        }

        public Builder setFlags(int f) {
            a.flags = f;
            return this;
        }

        public Builder setLegacyStreamType(int t) {
            return this;
        }

        public AudioAttributes build() {
            return a;
        }
    }
}
