package android.media;

/** Essai du melangeur audio sans carte son : charge les sons et verifie le signal produit. */
public class MixTest {
    public static void main(String[] a) throws Exception {
        android.content.res.AssetManager.ROOT = null;
        Mixer.enabled = true;
        String[] names = {"click", "fire", "levelup", "menu", "battle"};
        for (String n : names) {
            Mixer.Sample s = Mixer.load("snd/" + n + ".wav");
            System.out.println(n + " : " + (s == null ? "ABSENT" : s.data.length / s.channels / s.rate + " s, " + s.rate + " Hz, canaux=" + s.channels));
        }
        java.lang.reflect.Field f = Mixer.class.getDeclaredField("voices");
        f.setAccessible(true);
        @SuppressWarnings("unchecked") java.util.ArrayList<Mixer.Voice> voices = (java.util.ArrayList<Mixer.Voice>) f.get(null);
        Mixer.Voice m = new Mixer.Voice();
        m.s = Mixer.load("snd/menu.wav"); m.vol = 0.55f; m.loop = true; m.music = true; m.step = m.s.rate / Mixer.RATE;
        Mixer.Voice c = new Mixer.Voice();
        c.s = Mixer.load("snd/fire.wav"); c.vol = 0.8f; c.step = c.s.rate / Mixer.RATE;
        voices.add(m); voices.add(c);
        int[] acc = new int[1024];
        long peak = 0, energy = 0, blocks = 0;
        // 60 s de musique : plus long que la boucle (27 s), pour verifier le rebouclage
        for (int i = 0; i < 60 * 44100 / 512; i++) {
            Mixer.mix(acc, 512);
            for (int k = 0; k < 1024; k++) { peak = Math.max(peak, Math.abs(acc[k])); energy += Math.abs(acc[k]); }
            blocks++;
        }
        System.out.println("60 s melangees : pic=" + peak + " (max 32767), niveau moyen=" + energy / (blocks * 1024) + ", voix restantes=" + voices.size() + " (1 = la musique en boucle, l'effet est termine)");
    }
}
