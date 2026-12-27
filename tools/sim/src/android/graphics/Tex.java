package android.graphics;

import java.awt.image.BufferedImage;

/** Image en memoire au format ARGB premultiplie, avec ses reductions de moitie (pour le dessin rapide sur PC). */
final class Tex {
    final int w, h;
    final int[] px;
    private Tex half;

    Tex(int w, int h, int[] px) {
        this.w = w;
        this.h = h;
        this.px = px;
    }

    /** Copie d'une image Java2D, en appliquant un filtre de couleur eventuel. */
    static Tex of(BufferedImage im, ColorFilter f) {
        int w = im.getWidth(), h = im.getHeight();
        int[] p = im.getRGB(0, 0, w, h, null, 0, w);
        for (int i = 0; i < p.length; i++) {
            int c = f == null ? p[i] : f.apply(p[i]);
            int a = c >>> 24;
            if (a == 255) {
                p[i] = c;
                continue;
            }
            if (a == 0) {
                p[i] = 0;
                continue;
            }
            int k = a + (a >>> 7);
            p[i] = (a << 24) | ((((c & 0xFF00FF) * k) >>> 8) & 0xFF00FF) | ((((c & 0xFF00) * k) >>> 8) & 0xFF00);
        }
        return new Tex(w, h, p);
    }

    /** Version deux fois plus petite (moyenne de quatre points), ou null si l'image est deja minuscule. */
    Tex half() {
        if (half == null && w >= 2 && h >= 2) {
            int hw = w / 2, hh = h / 2;
            int[] o = new int[hw * hh];
            for (int y = 0; y < hh; y++) {
                int r0 = 2 * y * w, r1 = r0 + w;
                for (int x = 0; x < hw; x++) {
                    int a = px[r0 + 2 * x], b = px[r0 + 2 * x + 1], c = px[r1 + 2 * x], d = px[r1 + 2 * x + 1];
                    int rb = ((a & 0xFF00FF) + (b & 0xFF00FF) + (c & 0xFF00FF) + (d & 0xFF00FF) + 0x20002) >>> 2 & 0xFF00FF;
                    int ag = ((a >>> 8 & 0xFF00FF) + (b >>> 8 & 0xFF00FF) + (c >>> 8 & 0xFF00FF) + (d >>> 8 & 0xFF00FF) + 0x20002) >>> 2 & 0xFF00FF;
                    o[y * hw + x] = rb | ag << 8;
                }
            }
            half = new Tex(hw, hh, o);
        }
        return half;
    }

    /** Point interpole entre quatre voisins ; u et v en virgule fixe 16.16, centres de points a +0,5. */
    int sample(int u, int v) {
        u -= 32768;
        v -= 32768;
        int x0 = u >> 16, y0 = v >> 16, fx = u >> 8 & 255, fy = v >> 8 & 255;
        int x1 = x0 + 1, y1 = y0 + 1;
        if (x0 < 0) x0 = 0; else if (x0 >= w) x0 = w - 1;
        if (x1 < 0) x1 = 0; else if (x1 >= w) x1 = w - 1;
        if (y0 < 0) y0 = 0; else if (y0 >= h) y0 = h - 1;
        if (y1 < 0) y1 = 0; else if (y1 >= h) y1 = h - 1;
        int a = px[y0 * w + x0], b = px[y0 * w + x1], c = px[y1 * w + x0], d = px[y1 * w + x1];
        if (a == b && c == d && a == c) return a;
        int gx = 256 - fx, gy = 256 - fy;
        int trb = ((a & 0xFF00FF) * gx + (b & 0xFF00FF) * fx) >>> 8 & 0xFF00FF, tag = ((a >>> 8 & 0xFF00FF) * gx + (b >>> 8 & 0xFF00FF) * fx) >>> 8 & 0xFF00FF;
        int brb = ((c & 0xFF00FF) * gx + (d & 0xFF00FF) * fx) >>> 8 & 0xFF00FF, bag = ((c >>> 8 & 0xFF00FF) * gx + (d >>> 8 & 0xFF00FF) * fx) >>> 8 & 0xFF00FF;
        return ((trb * gy + brb * fy) >>> 8 & 0xFF00FF) | ((tag * gy + bag * fy) >>> 8 & 0xFF00FF) << 8;
    }

    /** Morceau de l'image remis a une taille donnee, avec interpolation. */
    Tex scaled(float sx, float sy, float sw, float sh, int dw, int dh) {
        int[] o = new int[dw * dh];
        int du = (int) (sw / dw * 65536), dv = (int) (sh / dh * 65536);
        int u0 = (int) (sx * 65536) + du / 2, v = (int) (sy * 65536) + dv / 2;
        for (int y = 0; y < dh; y++, v += dv) {
            int u = u0, r = y * dw;
            for (int x = 0; x < dw; x++, u += du) o[r + x] = sample(u, v);
        }
        return new Tex(dw, dh, o);
    }
}
