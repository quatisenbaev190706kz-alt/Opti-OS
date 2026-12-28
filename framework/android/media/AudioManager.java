package android.media;

/** There is no sound yet: volumes are remembered and nothing more. */
public class AudioManager {
    public static final int STREAM_VOICE_CALL = 0, STREAM_SYSTEM = 1, STREAM_RING = 2, STREAM_MUSIC = 3, STREAM_ALARM = 4, STREAM_NOTIFICATION = 5, USE_DEFAULT_STREAM_TYPE = Integer.MIN_VALUE;
    public static final int AUDIOFOCUS_GAIN = 1, AUDIOFOCUS_GAIN_TRANSIENT = 2, AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK = 3, AUDIOFOCUS_LOSS = -1, AUDIOFOCUS_LOSS_TRANSIENT = -2, AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK = -3;
    public static final int AUDIOFOCUS_REQUEST_FAILED = 0, AUDIOFOCUS_REQUEST_GRANTED = 1, RINGER_MODE_SILENT = 0, RINGER_MODE_VIBRATE = 1, RINGER_MODE_NORMAL = 2, ADJUST_RAISE = 1, ADJUST_LOWER = -1, ADJUST_SAME = 0, MODE_NORMAL = 0;
    public static final int FX_KEY_CLICK = 0, FLAG_SHOW_UI = 1;
    public static final String ACTION_AUDIO_BECOMING_NOISY = "android.media.AUDIO_BECOMING_NOISY", PROPERTY_OUTPUT_SAMPLE_RATE = "android.media.property.OUTPUT_SAMPLE_RATE", PROPERTY_OUTPUT_FRAMES_PER_BUFFER = "android.media.property.OUTPUT_FRAMES_PER_BUFFER";

    public interface OnAudioFocusChangeListener {
        void onAudioFocusChange(int change);
    }

    private static final int[] volume = {8, 8, 8, 8, 8, 8, 8, 8, 8, 8, 8};

    public int getStreamVolume(int s) {
        return volume[s];
    }

    public int getStreamMaxVolume(int s) {
        return 15;
    }

    public void setStreamVolume(int s, int v, int flags) {
        volume[s] = Math.max(0, Math.min(15, v));
    }

    public void adjustStreamVolume(int s, int by, int flags) {
        setStreamVolume(s, volume[s] + by, flags);
    }

    public void adjustVolume(int by, int flags) {
        adjustStreamVolume(STREAM_MUSIC, by, flags);
    }

    public void setStreamMute(int s, boolean on) {}

    public int getRingerMode() {
        return RINGER_MODE_NORMAL;
    }

    public void setRingerMode(int m) {}

    public int getMode() {
        return MODE_NORMAL;
    }

    public void setMode(int m) {}

    public boolean isMusicActive() {
        return false;
    }

    public boolean isWiredHeadsetOn() {
        return false;
    }

    public boolean isBluetoothA2dpOn() {
        return false;
    }

    public boolean isSpeakerphoneOn() {
        return true;
    }

    public void setSpeakerphoneOn(boolean on) {}

    public boolean isMicrophoneMute() {
        return true;
    }

    public void playSoundEffect(int which) {}
    public void playSoundEffect(int which, float volume) {}
    public void loadSoundEffects() {}
    public void unloadSoundEffects() {}

    public int requestAudioFocus(OnAudioFocusChangeListener l, int stream, int how) {
        return AUDIOFOCUS_REQUEST_GRANTED;
    }

    public int abandonAudioFocus(OnAudioFocusChangeListener l) {
        return AUDIOFOCUS_REQUEST_GRANTED;
    }

    public String getProperty(String k) {
        return k.equals(PROPERTY_OUTPUT_SAMPLE_RATE) ? "48000" : k.equals(PROPERTY_OUTPUT_FRAMES_PER_BUFFER) ? "256" : null;
    }

    public int generateAudioSessionId() {
        return 1;
    }

    public void registerMediaButtonEventReceiver(android.content.ComponentName c) {}
    public void unregisterMediaButtonEventReceiver(android.content.ComponentName c) {}
}
