package android.media;

import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.SourceDataLine;
import java.io.BufferedInputStream;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;

/** Petit melangeur audio de la version PC : additionne les sons en cours et les envoie a la carte son. */
public final class Mixer {
    static final int RATE = 44100;
    /** Mis a true par la version PC ; le banc d'essai reste muet et ne charge aucun son. */
    public static boolean enabled;
    private static SourceDataLine line;
    private static boolean failed;
    private static final ArrayList<Voice> voices = new ArrayList<>();
    private static final HashMap<String, Sample> cache = new HashMap<>();
    static volatile boolean sfxPaused;

    static final class Sample {
        short[] data;
        int channels;
        float rate;
    }

    static final class Voice {
        Sample s;
        double pos, step;
        float vol;
        boolean loop, music, dead;
    }

    private Mixer() {}

    /** Etat de la sortie son, pour l'essai automatique de la version PC. */
    public static String status() {
        return line != null ? "ok" : failed ? "indisponible" : "pas encore ouvert";
    }

    /** Charge un son .wav (16 bits) ; null s'il manque ou si le son est coupe. */
    static Sample load(String path) {
        if (!enabled || path == null) return null;
        synchronized (cache) {
            if (cache.containsKey(path)) return cache.get(path);
            Sample s = null;
            try (InputStream raw = new android.content.res.AssetManager().open(path);
                 AudioInputStream in = AudioSystem.getAudioInputStream(new BufferedInputStream(raw))) {
                AudioFormat f = in.getFormat();
                if (f.getSampleSizeInBits() == 16 && !f.isBigEndian() && f.getEncoding() == AudioFormat.Encoding.PCM_SIGNED) {
                    ByteArrayOutputStream bo = new ByteArrayOutputStream();
                    byte[] buf = new byte[16384];
                    for (int n; (n = in.read(buf)) > 0; ) bo.write(buf, 0, n);
                    byte[] b = bo.toByteArray();
                    s = new Sample();
                    s.channels = f.getChannels();
                    s.rate = f.getSampleRate();
                    s.data = new short[b.length / 2];
                    for (int i = 0; i < s.data.length; i++) s.data[i] = (short) ((b[2 * i] & 255) | (b[2 * i + 1] << 8));
                }
            } catch (Exception e) {
                s = null;
            }
            cache.put(path, s);
            return s;
        }
    }

    static Voice play(Sample s, float vol, boolean loop, boolean music) {
        if (s == null || s.data.length == 0 || !start()) return null;
        Voice v = new Voice();
        v.s = s;
        v.vol = vol;
        v.loop = loop;
        v.music = music;
        v.step = s.rate / RATE;
        synchronized (voices) {
            if (voices.size() > 40) return null;
            voices.add(v);
        }
        return v;
    }

    static void stop(Voice v) {
        if (v != null) v.dead = true;
    }

    private static synchronized boolean start() {
        if (line != null) return true;
        if (failed) return false;
        try {
            AudioFormat f = new AudioFormat(RATE, 16, 2, true, false);
            SourceDataLine l = AudioSystem.getSourceDataLine(f);
            l.open(f, 2048 * 4);
            l.start();
            line = l;
            Thread t = new Thread(Mixer::run, "audio");
            t.setDaemon(true);
            t.setPriority(Thread.MAX_PRIORITY);
            t.start();
            return true;
        } catch (Throwable e) {
            failed = true;
            return false;
        }
    }

    /** Remplit un bloc stereo (entiers 16 bits entrelaces). Separe de la carte son pour pouvoir etre teste. */
    static void mix(int[] acc, int frames) {
        java.util.Arrays.fill(acc, 0, frames * 2, 0);
        synchronized (voices) {
            for (int k = voices.size() - 1; k >= 0; k--) {
                Voice v = voices.get(k);
                if (v.dead) {
                    voices.remove(k);
                    continue;
                }
                if (!v.music && sfxPaused) continue;
                Sample s = v.s;
                int ch = s.channels, n = s.data.length / ch;
                int vol = (int) (v.vol * 256);
                for (int i = 0; i < frames; i++) {
                    int p = (int) v.pos;
                    if (p >= n) {
                        if (!v.loop) {
                            v.dead = true;
                            break;
                        }
                        v.pos -= n;
                        p = (int) v.pos;
                    }
                    int q = p + 1 < n ? p + 1 : (v.loop ? 0 : p);
                    float fr = (float) (v.pos - p);
                    float l = s.data[p * ch] + (s.data[q * ch] - s.data[p * ch]) * fr;
                    float r = ch == 1 ? l : s.data[p * ch + 1] + (s.data[q * ch + 1] - s.data[p * ch + 1]) * fr;
                    acc[2 * i] += (int) l * vol >> 8;
                    acc[2 * i + 1] += (int) r * vol >> 8;
                    v.pos += v.step;
                }
            }
        }
    }

    private static void run() {
        final int frames = 512;
        int[] acc = new int[frames * 2];
        byte[] out = new byte[frames * 4];
        while (true) {
            mix(acc, frames);
            for (int i = 0; i < frames * 2; i++) {
                int x = acc[i];
                if (x > 32767) x = 32767;
                else if (x < -32768) x = -32768;
                out[2 * i] = (byte) x;
                out[2 * i + 1] = (byte) (x >> 8);
            }
            line.write(out, 0, out.length);
        }
    }
}
