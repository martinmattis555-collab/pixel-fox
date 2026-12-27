package android.graphics;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Composite;
import java.awt.CompositeContext;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RadialGradientPaint;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.TexturePaint;
import java.awt.geom.AffineTransform;
import java.awt.geom.Arc2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.awt.image.ColorModel;
import java.awt.image.DataBufferInt;
import java.awt.image.Raster;
import java.awt.image.WritableRaster;
import java.util.ArrayDeque;
import java.util.HashMap;

/**
 * Faux Canvas Android dessine avec Java2D (banc d'essai et version PC).
 * Quand "fast" est actif (ecran opaque), les images droites sont copiees par des boucles maison,
 * bien plus rapides que Java2D ; le reste (texte, formes, images tournees) passe par Java2D.
 */
public class Canvas {
    public static final java.awt.font.FontRenderContext FRC = new java.awt.font.FontRenderContext(null, true, true);
    private static final HashMap<Long, BufferedImage> TINTED = new HashMap<>();
    /** Copies d'images deja mises a la bonne taille (dessin net et rapide des elements fixes). */
    private static final HashMap<Key, Tex> SCALED = new HashMap<>();
    private static long scaledPixels;
    private static final int[] SEEN = new int[8192];
    private static final Key PROBE = new Key();

    final Graphics2D g;
    final Bitmap b;
    private final ArrayDeque<Object[]> stack = new ArrayDeque<>();
    private AffineTransform cur = new AffineTransform();
    private int[] px;
    private int W, H, cx0, cy0, cx1, cy1;

    public Canvas(Bitmap b) {
        this.b = b;
        g = b.im.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        W = b.im.getWidth();
        H = b.im.getHeight();
        cx1 = W;
        cy1 = H;
    }

    /** Active le dessin rapide : a n'utiliser que pour un ecran opaque entierement redessine a chaque image. */
    public void setFast(boolean on) {
        px = on ? ((DataBufferInt) b.im.getRaster().getDataBuffer()).getData() : null;
    }

    private static final class Key {
        Tex t;
        int sx, sy, sw, sh, dw, dh;

        @Override
        public int hashCode() {
            return ((((((System.identityHashCode(t) * 31 + sx) * 31 + sy) * 31 + sw) * 31 + sh) * 31 + dw) * 31) + dh;
        }

        @Override
        public boolean equals(Object o) {
            Key k = (Key) o;
            return k.t == t && k.sx == sx && k.sy == sy && k.sw == sw && k.sh == sh && k.dw == dw && k.dh == dh;
        }
    }

    // ------------------------------------------------------------------ etat

    public int save() {
        int n = stack.size();
        stack.push(new Object[]{g.getTransform(), g.getClip(), new int[]{cx0, cy0, cx1, cy1}});
        return n;
    }

    public void restoreToCount(int n) {
        while (stack.size() > n) restore();
    }

    public void restore() {
        Object[] s = stack.pop();
        g.setTransform((AffineTransform) s[0]);
        g.setClip((Shape) s[1]);
        int[] c = (int[]) s[2];
        cx0 = c[0];
        cy0 = c[1];
        cx1 = c[2];
        cy1 = c[3];
        cur = (AffineTransform) s[0];
    }

    public void translate(float x, float y) {
        g.translate(x, y);
        cur = g.getTransform();
    }

    public void scale(float x, float y) {
        g.scale(x, y);
        cur = g.getTransform();
    }

    public void scale(float sx, float sy, float px, float py) {
        g.translate(px, py);
        g.scale(sx, sy);
        g.translate(-px, -py);
        cur = g.getTransform();
    }

    public void rotate(float d, float px, float py) {
        g.rotate(Math.toRadians(d), px, py);
        cur = g.getTransform();
    }

    public boolean clipRect(float l, float t, float r, float bt) {
        g.clip(new Rectangle2D.Float(l, t, r - l, bt - t));
        if (straight()) {
            double x0 = cur.getScaleX() * l + cur.getTranslateX(), x1 = cur.getScaleX() * r + cur.getTranslateX();
            double y0 = cur.getScaleY() * t + cur.getTranslateY(), y1 = cur.getScaleY() * bt + cur.getTranslateY();
            cx0 = Math.max(cx0, (int) Math.ceil(Math.min(x0, x1) - 0.5));
            cx1 = Math.min(cx1, (int) Math.ceil(Math.max(x0, x1) - 0.5));
            cy0 = Math.max(cy0, (int) Math.ceil(Math.min(y0, y1) - 0.5));
            cy1 = Math.min(cy1, (int) Math.ceil(Math.max(y0, y1) - 0.5));
        }
        return true;
    }

    /** Vrai si le repere courant n'est ni tourne ni incline (seul cas traite par le dessin rapide). */
    private boolean straight() {
        return cur.getShearX() == 0 && cur.getShearY() == 0;
    }

    static Color col(int c) {
        return new Color((c >> 16) & 255, (c >> 8) & 255, c & 255, c >>> 24);
    }

    private static boolean additive(Paint p) {
        return p != null && p.xfer instanceof PorterDuffXfermode && ((PorterDuffXfermode) p.xfer).mode == PorterDuff.Mode.ADD;
    }

    // ------------------------------------------------------------------ formes et texte (Java2D)

    public void drawColor(int c) {
        g.setComposite(AlphaComposite.SrcOver);
        g.setPaint(col(c));
        g.fillRect(-10000, -10000, 30000, 30000);
    }

    private void setup(Paint p) {
        float a = (p.color >>> 24) / 255f;
        if (p.shader instanceof BitmapShader) {
            BitmapShader s = (BitmapShader) p.shader;
            AffineTransform m = s.local == null ? new AffineTransform() : s.local.at;
            Rectangle2D anchor = new Rectangle2D.Double(m.getTranslateX(), m.getTranslateY(), s.bmp.getWidth() * m.getScaleX(), s.bmp.getHeight() * m.getScaleY());
            g.setPaint(new TexturePaint(s.bmp.im, anchor));
            g.setComposite(AlphaComposite.SrcOver.derive(a));
        } else if (p.shader instanceof RadialGradient) {
            g.setPaint(gradient((RadialGradient) p.shader));
            g.setComposite(AlphaComposite.SrcOver.derive(a));
        } else {
            g.setPaint(col(p.color | 0xFF000000));
            g.setComposite(additive(p) ? new Add(a) : AlphaComposite.SrcOver.derive(a));
        }
        g.setStroke(new BasicStroke(p.width, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
    }

    private static RadialGradientPaint gradient(RadialGradient s) {
        Color[] cs = new Color[s.colors.length];
        for (int i = 0; i < cs.length; i++) cs[i] = col(s.colors[i]);
        return new RadialGradientPaint(s.cx, s.cy, s.r, s.stops, cs);
    }

    private void shape(Shape s, Paint p) {
        setup(p);
        if (p.style == Paint.Style.STROKE) g.draw(s);
        else g.fill(s);
        g.setComposite(AlphaComposite.SrcOver);
    }

    public void drawRect(float l, float t, float r, float bt, Paint p) {
        if (px != null && p.style == Paint.Style.FILL && straight() && fastRect(l, t, r, bt, p)) return;
        shape(new Rectangle2D.Float(l, t, r - l, bt - t), p);
    }

    public void drawRoundRect(RectF r, float rx, float ry, Paint p) {
        shape(new RoundRectangle2D.Float(r.left, r.top, r.right - r.left, r.bottom - r.top, rx * 2, ry * 2), p);
    }

    public void drawCircle(float x, float y, float r, Paint p) {
        shape(new Ellipse2D.Float(x - r, y - r, 2 * r, 2 * r), p);
    }

    public void drawOval(RectF r, Paint p) {
        shape(new Ellipse2D.Float(r.left, r.top, r.right - r.left, r.bottom - r.top), p);
    }

    public void drawArc(RectF r, float st, float sw, boolean center, Paint p) {
        shape(new Arc2D.Float(r.left, r.top, r.right - r.left, r.bottom - r.top, -st, -sw, center ? Arc2D.PIE : Arc2D.OPEN), p);
    }

    public void drawLine(float x0, float y0, float x1, float y1, Paint p) {
        Paint.Style s = p.style;
        p.style = Paint.Style.STROKE;
        shape(new Line2D.Float(x0, y0, x1, y1), p);
        p.style = s;
    }

    public void drawPath(Path path, Paint p) {
        shape(path.p, p);
    }

    public void drawText(String s, float x, float y, Paint p) {
        if (s.isEmpty()) return;
        setup(p);
        Font f = p.font();
        g.setFont(f);
        if (p.align != Paint.Align.LEFT) {
            float w = (float) f.getStringBounds(s, FRC).getWidth();
            x -= p.align == Paint.Align.CENTER ? w / 2 : w;
        }
        g.drawString(s, x, y);
        g.setComposite(AlphaComposite.SrcOver);
    }

    public void drawText(String s, int a, int e, float x, float y, Paint p) {
        drawText(s.substring(a, e), x, y, p);
    }

    // ------------------------------------------------------------------ images

    public void drawBitmap(Bitmap bm, Rect src, RectF d, Paint p) {
        BufferedImage im = bm.im;
        int sx = 0, sy = 0, sw = im.getWidth(), sh = im.getHeight();
        if (src != null) {
            sx = src.left;
            sy = src.top;
            sw = src.right - src.left;
            sh = src.bottom - src.top;
        }
        int alpha = p == null ? 255 : p.color >>> 24;
        if (alpha <= 0 || sw <= 0 || sh <= 0) return;
        boolean add = additive(p);
        if (px != null && straight() && cur.getScaleY() > 0) {
            double x0 = cur.getScaleX() * d.left + cur.getTranslateX(), x1 = cur.getScaleX() * d.right + cur.getTranslateX();
            double y0 = cur.getScaleY() * d.top + cur.getTranslateY(), y1 = cur.getScaleY() * d.bottom + cur.getTranslateY();
            boolean flip = x1 < x0;
            if (flip) {
                double t = x0;
                x0 = x1;
                x1 = t;
            }
            int dx0 = (int) Math.round(x0), dy0 = (int) Math.round(y0), dx1 = (int) Math.round(x1), dy1 = (int) Math.round(y1);
            if (dx1 <= dx0 || dy1 <= dy0 || dx1 <= cx0 || dy1 <= cy0 || dx0 >= cx1 || dy0 >= cy1) return;
            blit(bm.tex(p == null ? null : p.filter), sx, sy, sw, sh, dx0, dy0, dx1, dy1, flip, alpha + (alpha >>> 7), add);
            return;
        }
        if (p != null && p.filter != null) {
            long key = ((long) System.identityHashCode(bm) << 32) | p.filter.id;
            BufferedImage t = TINTED.get(key);
            if (t == null) {
                t = new BufferedImage(im.getWidth(), im.getHeight(), BufferedImage.TYPE_INT_ARGB);
                for (int yy = 0; yy < im.getHeight(); yy++) for (int xx = 0; xx < im.getWidth(); xx++) t.setRGB(xx, yy, p.filter.apply(im.getRGB(xx, yy)));
                TINTED.put(key, t);
            }
            im = t;
        }
        g.setComposite(add ? new Add(alpha / 255f) : AlphaComposite.SrcOver.derive(alpha / 255f));
        g.drawImage(im, Math.round(d.left), Math.round(d.top), Math.round(d.right), Math.round(d.bottom), sx, sy, sx + sw, sy + sh, null);
        g.setComposite(AlphaComposite.SrcOver);
    }

    /** Dessin rapide d'un morceau d'image dans un rectangle de l'ecran. */
    private void blit(Tex t, float sx, float sy, float sw, float sh, int dx0, int dy0, int dx1, int dy1, boolean flip, int a256, boolean add) {
        int dw = dx1 - dx0, dh = dy1 - dy0;
        // un element fixe revu a la meme taille est mis en cache a cette taille exacte : net, puis tres rapide
        if (!add && (long) dw * dh <= 4_000_000L) {
            Key k = PROBE;
            k.t = t;
            k.sx = (int) sx;
            k.sy = (int) sy;
            k.sw = (int) sw;
            k.sh = (int) sh;
            k.dw = dw;
            k.dh = dh;
            Tex c = SCALED.get(k);
            if (c == null) {
                int hsh = k.hashCode(), slot = hsh & (SEEN.length - 1);
                if (SEEN[slot] == hsh) {
                    Tex from = t;
                    float fx = sx, fy = sy, fw = sw, fh = sh;
                    while (fw / dw >= 2f && fh / dh >= 2f && from.half() != null) {
                        from = from.half();
                        fx /= 2;
                        fy /= 2;
                        fw /= 2;
                        fh /= 2;
                    }
                    c = from.scaled(fx, fy, fw, fh, dw, dh);
                    if (scaledPixels > 40_000_000L) {
                        SCALED.clear();
                        scaledPixels = 0;
                    }
                    Key nk = new Key();
                    nk.t = t;
                    nk.sx = k.sx;
                    nk.sy = k.sy;
                    nk.sw = k.sw;
                    nk.sh = k.sh;
                    nk.dw = dw;
                    nk.dh = dh;
                    SCALED.put(nk, c);
                    scaledPixels += (long) dw * dh;
                } else {
                    SEEN[slot] = hsh;
                }
            }
            if (c != null) {
                copy(c, 0, 0, dw, dh, dx0, dy0, dx1, dy1, flip, a256, false, false);
                return;
            }
        }
        // sinon : lecture directe dans la reduction la plus proche (interpolee si l'image est agrandie)
        float ratio = Math.max(sw / dw, sh / dh);
        while (ratio >= 1.5f && t.half() != null) {
            t = t.half();
            sx /= 2;
            sy /= 2;
            sw /= 2;
            sh /= 2;
            ratio /= 2;
        }
        copy(t, sx, sy, sw, sh, dx0, dy0, dx1, dy1, flip, a256, add, ratio < 0.8f);
    }

    private void copy(Tex t, float sx, float sy, float sw, float sh, int dx0, int dy0, int dx1, int dy1, boolean flip, int a256, boolean add, boolean smooth) {
        int dw = dx1 - dx0, dh = dy1 - dy0;
        int du = (int) (sw / dw * 65536), dv = (int) (sh / dh * 65536);
        int u0 = (int) (sx * 65536) + du / 2, v0 = (int) (sy * 65536) + dv / 2;
        if (flip) {
            u0 = (int) ((sx + sw) * 65536) - du / 2;
            du = -du;
        }
        int x0 = Math.max(dx0, cx0), x1 = Math.min(dx1, cx1), y0 = Math.max(dy0, cy0), y1 = Math.min(dy1, cy1);
        if (x0 >= x1 || y0 >= y1) return;
        u0 += (x0 - dx0) * du;
        v0 += (y0 - dy0) * dv;
        final int[] sp = t.px, dp = px;
        final int tw = t.w, th = t.h, umax = (tw << 16) - 1, vmax = (th << 16) - 1;
        for (int y = y0; y < y1; y++, v0 += dv) {
            int v = v0 < 0 ? 0 : v0 > vmax ? vmax : v0;
            int row = (v >> 16) * tw, o = y * W + x0, u = u0;
            for (int x = x0; x < x1; x++, o++, u += du) {
                int uu = u < 0 ? 0 : u > umax ? umax : u;
                int s = smooth ? t.sample(uu, v) : sp[row + (uu >> 16)];
                if (s == 0) continue;
                if (a256 < 256) {
                    s = (((s & 0xFF00FF) * a256) >>> 8 & 0xFF00FF) | (((s >>> 8 & 0xFF00FF) * a256) & 0xFF00FF00);
                    if (s == 0) continue;
                }
                int d = dp[o];
                if (add) {
                    int r = (d & 0xFF0000) + (s & 0xFF0000), gg = (d & 0xFF00) + (s & 0xFF00), bb = (d & 0xFF) + (s & 0xFF);
                    dp[o] = 0xFF000000 | (r > 0xFF0000 ? 0xFF0000 : r) | (gg > 0xFF00 ? 0xFF00 : gg) | (bb > 0xFF ? 0xFF : bb);
                } else {
                    int a = s >>> 24;
                    if (a == 255) {
                        dp[o] = s;
                    } else {
                        int ia = 255 - a;
                        ia += ia >>> 7;
                        dp[o] = 0xFF000000 | ((s & 0xFFFFFF) + ((((d & 0xFF00FF) * ia) >>> 8 & 0xFF00FF) | (((d & 0xFF00) * ia) >>> 8 & 0xFF00)));
                    }
                }
            }
        }
    }

    /** Rectangles plein ecran rapides : sol en mosaique, degrade de nuit, couleur unie. Renvoie false si non traite. */
    private boolean fastRect(float l, float t, float r, float bt, Paint p) {
        double ax = cur.getScaleX(), ay = cur.getScaleY();
        if (ax <= 0 || ay <= 0) return false;
        int x0 = Math.max(cx0, (int) Math.round(ax * l + cur.getTranslateX())), x1 = Math.min(cx1, (int) Math.round(ax * r + cur.getTranslateX()));
        int y0 = Math.max(cy0, (int) Math.round(ay * t + cur.getTranslateY())), y1 = Math.min(cy1, (int) Math.round(ay * bt + cur.getTranslateY()));
        int alpha = p.color >>> 24, a256 = alpha + (alpha >>> 7);
        if (p.shader instanceof BitmapShader) {
            BitmapShader s = (BitmapShader) p.shader;
            if (s.local == null || alpha < 255) return false;
            if (x0 >= x1 || y0 >= y1) return true;
            AffineTransform m = s.local.at;
            int tw = (int) Math.round(s.bmp.getWidth() * m.getScaleX() * ax), th = (int) Math.round(s.bmp.getHeight() * m.getScaleY() * ay);
            if (tw < 8 || th < 8) return false;
            if (s.tile == null || s.tileW != tw || s.tileH != th) {
                Tex full = s.bmp.tex(null);
                s.tile = full.scaled(0, 0, full.w, full.h, tw, th);
                s.tileW = tw;
                s.tileH = th;
            }
            int ox = (int) Math.floor(m.getTranslateX() * ax + cur.getTranslateX()), oy = (int) Math.floor(m.getTranslateY() * ay + cur.getTranslateY());
            int[] sp = s.tile.px;
            for (int y = y0; y < y1; y++) {
                int row = Math.floorMod(y - oy, th) * tw, x = x0;
                while (x < x1) {
                    int u = Math.floorMod(x - ox, tw), n = Math.min(tw - u, x1 - x);
                    System.arraycopy(sp, row + u, px, y * W + x, n);
                    x += n;
                }
            }
            return true;
        }
        if (p.shader instanceof RadialGradient) {
            RadialGradient s = (RadialGradient) p.shader;
            if (x0 >= x1 || y0 >= y1) return true;
            int w = x1 - x0, h = y1 - y0;
            long key = ((long) w << 40) ^ ((long) h << 20) ^ Double.hashCode(ax) ^ ((long) x0 << 50) ^ ((long) y0 << 8);
            if (s.cache == null || s.cacheKey != key) {
                BufferedImage tmp = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
                Graphics2D tg = tmp.createGraphics();
                tg.translate(-x0, -y0);
                tg.transform(cur);
                tg.setPaint(gradient(s));
                tg.fill(new Rectangle2D.Float(l, t, r - l, bt - t));
                tg.dispose();
                s.cache = Tex.of(tmp, null);
                s.cacheKey = key;
            }
            copy(s.cache, 0, 0, w, h, x0, y0, x1, y1, false, a256, false, false);
            return true;
        }
        if (p.shader != null || additive(p)) return false;
        if (x0 >= x1 || y0 >= y1 || alpha == 0) return true;
        int c = p.color & 0xFFFFFF;
        if (alpha == 255) {
            for (int y = y0; y < y1; y++) java.util.Arrays.fill(px, y * W + x0, y * W + x1, 0xFF000000 | c);
            return true;
        }
        int ia = 256 - a256;
        int srb = ((c & 0xFF00FF) * a256) >>> 8 & 0xFF00FF, sg = ((c & 0xFF00) * a256) >>> 8 & 0xFF00;
        for (int y = y0; y < y1; y++) {
            for (int o = y * W + x0, e = y * W + x1; o < e; o++) {
                int d = px[o];
                px[o] = 0xFF000000 | (srb + (((d & 0xFF00FF) * ia) >>> 8 & 0xFF00FF)) | (sg + (((d & 0xFF00) * ia) >>> 8 & 0xFF00));
            }
        }
        return true;
    }

    /** Melange additif pour Java2D (lent : seulement pour les images tournees). */
    static final class Add implements Composite, CompositeContext {
        final float a;

        Add(float a) { this.a = a; }

        public CompositeContext createContext(ColorModel s, ColorModel d, RenderingHints h) { return this; }

        public void dispose() {}

        public void compose(Raster src, Raster dstIn, WritableRaster dstOut) {
            int w = Math.min(src.getWidth(), dstIn.getWidth()), h = Math.min(src.getHeight(), dstIn.getHeight());
            int[] s = new int[4], d = new int[4];
            for (int y = 0; y < h; y++) {
                for (int x = 0; x < w; x++) {
                    src.getPixel(x, y, s);
                    dstIn.getPixel(x, y, d);
                    float sa = (s.length > 3 ? s[3] / 255f : 1f) * a;
                    for (int k = 0; k < 3; k++) d[k] = Math.min(255, d[k] + (int) (s[k] * sa));
                    dstOut.setPixel(x, y, d);
                }
            }
        }
    }
}
