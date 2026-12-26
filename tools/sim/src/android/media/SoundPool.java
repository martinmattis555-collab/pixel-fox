package android.media;
public class SoundPool { public static int plays;
    public static class Builder { public Builder setMaxStreams(int n) { return this; } public Builder setAudioAttributes(AudioAttributes a) { return this; } public SoundPool build() { return new SoundPool(); } }
    public int load(android.content.res.AssetFileDescriptor fd, int p) { return 1; }
    public int play(int id, float l, float r, int prio, int loop, float rate) { plays++; return 1; }
    public void autoPause() {} public void autoResume() {} public void release() {} }
