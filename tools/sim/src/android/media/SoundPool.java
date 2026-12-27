package android.media;

import java.util.ArrayList;

public class SoundPool {
    public static int plays;
    private final ArrayList<Mixer.Sample> samples = new ArrayList<>();

    public static class Builder {
        public Builder setMaxStreams(int n) { return this; }
        public Builder setAudioAttributes(AudioAttributes a) { return this; }
        public SoundPool build() { return new SoundPool(); }
    }

    public int load(android.content.res.AssetFileDescriptor fd, int p) {
        samples.add(Mixer.load(fd.path));
        return samples.size();
    }

    public int play(int id, float l, float r, int prio, int loop, float rate) {
        plays++;
        if (id >= 1 && id <= samples.size()) Mixer.play(samples.get(id - 1), (l + r) / 2, false, false);
        return 1;
    }

    public void autoPause() { Mixer.sfxPaused = true; }

    public void autoResume() { Mixer.sfxPaused = false; }

    public void release() {}
}
