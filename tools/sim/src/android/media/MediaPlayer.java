package android.media;

public class MediaPlayer {
    private Mixer.Sample sample;
    private Mixer.Voice voice;
    private boolean loop;
    private float vol = 1f;

    public void setDataSource(java.io.FileDescriptor fd, long o, long l) {
        sample = Mixer.load(android.content.res.AssetFileDescriptor.last);
    }

    public void setLooping(boolean b) { loop = b; }

    public void setVolume(float l, float r) {
        vol = (l + r) / 2;
        if (voice != null) voice.vol = vol;
    }

    public void prepare() {}

    public void start() {
        Mixer.stop(voice);
        voice = Mixer.play(sample, vol, loop, true);
    }

    public void release() {
        Mixer.stop(voice);
        voice = null;
    }
}
