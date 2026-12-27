package android.graphics;

import java.awt.image.BufferedImage;
import java.util.IdentityHashMap;

public class Bitmap {
    public enum Config { ARGB_8888 }

    public BufferedImage im;
    private Tex tex;
    private IdentityHashMap<ColorFilter, Tex> tints;

    public static Bitmap createBitmap(int w, int h, Config c) {
        Bitmap b = new Bitmap();
        b.im = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        return b;
    }

    public int getWidth() { return im.getWidth(); }

    public int getHeight() { return im.getHeight(); }

    /** Copie rapide de l'image (teintee si un filtre est donne), calculee une seule fois. */
    Tex tex(ColorFilter f) {
        if (f == null) {
            if (tex == null) tex = Tex.of(im, null);
            return tex;
        }
        if (tints == null) tints = new IdentityHashMap<>();
        Tex t = tints.get(f);
        if (t == null) {
            if (tints.size() > 48) tints.clear();
            t = Tex.of(im, f);
            tints.put(f, t);
        }
        return t;
    }
}
