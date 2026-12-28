package com.magicminediscover.game;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffColorFilter;
import android.graphics.Rect;
import android.graphics.RectF;

/** Boite a outils d'interface, redessinee a chaque image : panneaux noirs dechires, coups de pinceau, craie. */
final class Ui {
    static final int INK = 0xFF0B0C0E, PALE = 0xFFE4E4DC, WHITE = 0xFFFFFFFF, TEAL = 0xFF53E6CF, BTN = 0xFF1FA58C, GOLD = 0xFFF5C445,
            RED = 0xFFEF5B5B, RED_D = 0xFFC23C3C, GREEN = 0xFF86E07A, GREEN_D = 0xFF2E8A4A, GREY = 0xFFA4A9A4, DIM = 0xFF5F6568,
            BLUE = 0xFF78CCFF, OFF = 0xFF2A2F33;
    static final int LEFT = -1, CENTER = 0, RIGHT = 1;
    static final int BODY = 0, BOLD = 1, TITLE = 2;

    Canvas c;
    final Assets as;
    private final Paint pf = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint ps = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint pt = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint pb = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final RectF r = new RectF();
    private final Rect src = new Rect();
    private final Bitmap[] pan = new Bitmap[3], brush = new Bitmap[2], blots = new Bitmap[2];
    private final Bitmap lineB, header;
    private final int[] cfColor = new int[64];
    private final ColorFilter[] cfFilter = new ColorFilter[64];
    private int cfN;
    boolean tap, clicked, down;
    float tapX, tapY, downX, downY, offY, clipT = -1e9f, clipB = 1e9f, t, t0;
    /** Opacite generale (animations d'apparition). */
    float a = 1f;

    Ui(Assets as) {
        this.as = as;
        ps.setStyle(Paint.Style.STROKE);
        ps.setStrokeCap(Paint.Cap.ROUND);
        ps.setStrokeJoin(Paint.Join.ROUND);
        for (int i = 0; i < 3; i++) pan[i] = as.get("ui/panel" + i);
        for (int i = 0; i < 2; i++) {
            brush[i] = as.get("ui/stroke" + i);
            blots[i] = as.get("ui/blot" + i);
        }
        lineB = as.get("ui/line");
        header = as.get("ui/header");
    }

    void begin(Canvas canvas, float time) {
        c = canvas;
        t = time;
        clicked = false;
        offY = 0;
        clipT = -1e9f;
        clipB = 1e9f;
        a = 1f;
    }

    boolean hit(float x, float y, float w, float h) {
        if (down && downY >= clipT && downY <= clipB) {
            float dy = downY + offY;
            if (downX >= x && downX < x + w && dy >= y && dy < y + h) {
                // retour tactile : l'element sous le doigt s'eclaircit
                float keep = a;
                a = 1f;
                nine(pan[pick(x, y, w, h, 3)], x + 6, y + 6, w - 12, h - 12, 0x2EFFFFFF);
                a = keep;
            }
        }
        if (!tap || tapY < clipT || tapY > clipB) return false;
        float ty = tapY + offY;
        if (tapX >= x && tapX < x + w && ty >= y && ty < y + h) {
            tap = false;
            clicked = true;
            return true;
        }
        return false;
    }

    // ------------------------------------------------------------------ couleurs

    private int al(int color) {
        if (a >= 1f) return color;
        int v = (int) (((color >>> 24) & 255) * Math.max(0f, a));
        return (color & 0x00FFFFFF) | (v << 24);
    }

    /** Vrai si la couleur, une fois l'opacite generale appliquee, laisse voir ce qu'il y a dessous. */
    private boolean translucent(int color) {
        return a < 1f || (color >>> 24) < 255;
    }

    /** Peinture d'image teintee (les textures d'interface sont blanches). */
    private Paint tint(int color) {
        int rgb = color | 0xFF000000;
        if (rgb == WHITE) {
            pb.setColorFilter(null);
        } else {
            ColorFilter f = null;
            for (int i = 0; i < cfN; i++) {
                if (cfColor[i] == rgb) {
                    f = cfFilter[i];
                    break;
                }
            }
            if (f == null) {
                f = new PorterDuffColorFilter(rgb, PorterDuff.Mode.SRC_IN);
                if (cfN < cfColor.length) {
                    cfColor[cfN] = rgb;
                    cfFilter[cfN++] = f;
                }
            }
            pb.setColorFilter(f);
        }
        pb.setAlpha((int) (((color >>> 24) & 255) * Math.max(0f, Math.min(1f, a))));
        return pb;
    }

    // ------------------------------------------------------------------ formes

    void fill(float x, float y, float w, float h, int color) {
        pf.setColor(al(color));
        c.drawRect(x, y, x + w, y + h, pf);
    }

    void circle(float x, float y, float rad, int color) {
        pf.setColor(al(color));
        c.drawCircle(x, y, rad, pf);
    }

    void ring(float x, float y, float rad, int color, float width) {
        ps.setColor(al(color));
        ps.setStrokeWidth(width);
        c.drawCircle(x, y, rad, ps);
    }

    void line(float x0, float y0, float x1, float y1, int color, float width) {
        ps.setColor(al(color));
        ps.setStrokeWidth(width);
        c.drawLine(x0, y0, x1, y1, ps);
    }

    /** Texture decoupee en 9 : les bords dechires gardent leur taille, le centre s'etire. */
    private void nine(Bitmap b, float x, float y, float w, float h, int color) {
        Paint p = tint(color);
        float k = Math.max(0.42f, Math.min(1f, Math.min(w, h) / 150f));
        int cs = 72, bw = b.getWidth(), bh = b.getHeight();
        if (translucent(color)) {
            // translucide (apparition, surbrillance) : un seul morceau etire, donc aucun raccord visible
            float sx = (w - 8 * k) / (bw - 68f), sy = (h - 8 * k) / (bh - 68f);
            r.set(x + 4 * k - 34 * sx, y + 4 * k - 34 * sy, x + w - 4 * k + 34 * sx, y + h - 4 * k + 34 * sy);
            c.drawBitmap(b, null, r, p);
            return;
        }
        float e = 30 * k, cd = cs * k;
        float x0 = x - e, x3 = x + w + e, y0 = y - e, y3 = y + h + e;
        float x1 = x0 + cd, x2 = x3 - cd, y1 = y0 + cd, y2 = y3 - cd;
        for (int j = 0; j < 3; j++) {
            int sy0 = j == 0 ? 0 : j == 1 ? cs : bh - cs, sy1 = j == 0 ? cs : j == 1 ? bh - cs : bh;
            float dy0 = j == 0 ? y0 : j == 1 ? y1 - 0.6f : y2 - 0.6f, dy1 = j == 0 ? y1 + 0.6f : j == 1 ? y2 + 0.6f : y3;
            for (int i = 0; i < 3; i++) {
                int sx0 = i == 0 ? 0 : i == 1 ? cs : bw - cs, sx1 = i == 0 ? cs : i == 1 ? bw - cs : bw;
                float dx0 = i == 0 ? x0 : i == 1 ? x1 - 0.6f : x2 - 0.6f, dx1 = i == 0 ? x1 + 0.6f : i == 1 ? x2 + 0.6f : x3;
                src.set(sx0, sy0, sx1, sy1);
                r.set(dx0, dy0, dx1, dy1);
                c.drawBitmap(b, src, r, p);
            }
        }
    }

    private static int pick(float x, float y, float w, float h, int n) {
        return (Game.hash((int) (x * 3 + w), (int) (y * 5 + h)) >>> 4) % n;
    }

    /** Panneau noir aux bords dechires. */
    void panel(float x, float y, float w, float h) {
        nine(pan[pick(x, y, w, h, 3)], x, y, w, h, INK);
    }

    /** Panneau noir avec un lisere dechire de couleur (selection, legendaire...). */
    void panel(float x, float y, float w, float h, int glow) {
        int k = pick(x, y, w, h, 3);
        nine(pan[(k + 1) % 3], x - 5, y - 5, w + 10, h + 10, glow);
        nine(pan[k], x, y, w, h, INK);
    }

    /** Coup de pinceau horizontal couvrant le rectangle. */
    void stroke(float x, float y, float w, float h, int color) {
        Bitmap b = brush[pick(x, y, w, h, 2)];
        Paint p = tint(color);
        int bw = b.getWidth(), bh = b.getHeight(), cs = 120;
        float top = y - h * 0.34f, bot = y + h * 1.34f;
        float k = (bot - top) / bh;
        float cd = Math.min(cs * k, (w + 60 * k) / 2f - 1);
        float x0 = x - 30 * k, x3 = x + w + 30 * k, x1 = x0 + cd, x2 = x3 - cd;
        if (translucent(color)) {
            r.set(x0, top, x3, bot);
            c.drawBitmap(b, null, r, p);
            return;
        }
        src.set(0, 0, cs, bh);
        r.set(x0, top, x1 + 0.6f, bot);
        c.drawBitmap(b, src, r, p);
        src.set(cs, 0, bw - cs, bh);
        r.set(x1 - 0.6f, top, x2 + 0.6f, bot);
        c.drawBitmap(b, src, r, p);
        src.set(bw - cs, 0, bw, bh);
        r.set(x2 - 0.6f, top, x3, bot);
        c.drawBitmap(b, src, r, p);
    }

    /** Trait de pinceau fin (soulignement, separation). */
    void rule(float x, float y, float w, float thick, int color) {
        r.set(x, y - thick * 1.5f, x + w, y + thick * 1.5f);
        c.drawBitmap(lineB, null, r, tint(color));
    }

    /** Tache d'encre ronde. */
    void blot(float cx, float cy, float size, int color) {
        float s = size * 0.7f;
        r.set(cx - s, cy - s, cx + s, cy + s);
        c.drawBitmap(blots[((int) (cx + cy)) & 1], null, r, tint(color));
    }

    /** Bandeau noir du haut de l'ecran, bord inferieur dechire. */
    void banner(float w, float h) {
        float bh = header.getHeight() * w / header.getWidth();
        float edge = bh * 116f / 160f;
        if (h > edge) fill(0, 0, w, h - edge + 2, INK);
        r.set(0, h - edge, w, h - edge + bh);
        c.drawBitmap(header, null, r, tint(INK));
    }

    // ------------------------------------------------------------------ boutons

    /** Bouton en coup de pinceau colore, texte blanc. */
    boolean button(String label, float x, float y, float w, float h, int color, float size) {
        stroke(x, y, w, h, color);
        textO(label, x + w / 2, y + h / 2 + size * 0.34f, size, WHITE, CENTER, TITLE);
        return hit(x, y, w, h);
    }

    /** Bouton sombre : panneau dechire, texte colore. */
    boolean dark(String label, float x, float y, float w, float h, int color, float size) {
        panel(x, y, w, h);
        text(label, x + w / 2, y + h / 2 + size * 0.34f, size, color, CENTER, TITLE);
        return hit(x, y, w, h);
    }

    // ------------------------------------------------------------------ textes

    private void font(float size, int font) {
        pt.setTypeface(font == TITLE ? as.title : font == BOLD ? as.bold : as.body);
        pt.setTextSize(size);
    }

    void text(String s, float x, float y, float size, int color, int align, int font) {
        s = Lang.tr(s);
        font(size, font);
        pt.setColor(al(color));
        pt.setTextAlign(align == LEFT ? Paint.Align.LEFT : align == CENTER ? Paint.Align.CENTER : Paint.Align.RIGHT);
        c.drawText(s, x, y, pt);
    }

    /** Texte cerne d'encre, lisible sur n'importe quel fond. */
    void textO(String s, float x, float y, float size, int color, int align, int font) {
        s = Lang.tr(s);
        int ink = (INK & 0x00FFFFFF) | (color & 0xFF000000);
        float o = Math.max(1.5f, size * 0.05f);
        text(s, x - o, y, size, ink, align, font);
        text(s, x + o, y, size, ink, align, font);
        text(s, x, y - o, size, ink, align, font);
        text(s, x, y + o * 1.7f, size, ink, align, font);
        text(s, x, y, size, color, align, font);
    }

    float width(String s, float size, int font) {
        s = Lang.tr(s);
        font(size, font);
        return pt.measureText(s);
    }

    /** Taille de texte reduite si besoin pour tenir dans la largeur donnee. */
    float fit(String s, float size, float maxW, int font) {
        s = Lang.tr(s);
        float w = width(s, size, font);
        return w <= maxW ? size : size * maxW / w;
    }

    /** Unite ("%", "s") qui ne doit jamais etre separee de son nombre. */
    private static boolean unit(String s, int i, int n) {
        char ch = s.charAt(i);
        if (ch == '%') return true;
        return ch == 's' && (i + 1 == n || " \n.,;)".indexOf(s.charAt(i + 1)) >= 0);
    }

    private static boolean numeric(String s, int a, int b) {
        for (int i = a; i < b; i++) {
            char ch = s.charAt(i);
            if ((ch >= '0' && ch <= '9') || ch == '%') return true;
        }
        return false;
    }

    /** Texte avec retour a la ligne ; les nombres prennent la couleur d'accent. Renvoie le y de la ligne suivante. */
    float wrap(String s, float x, float y, float w, float size, int color, int accent, int font) {
        s = Lang.tr(s);
        font(size, font);
        pt.setTextAlign(Paint.Align.LEFT);
        float lh = size * 1.24f, space = pt.measureText(" "), cx = x;
        int n = s.length(), i = 0;
        boolean glue = false;
        while (i < n) {
            int j = i;
            while (j < n && s.charAt(j) != ' ' && s.charAt(j) != '\n') j++;
            if (j > i) {
                float ww = pt.measureText(s, i, j), need = ww;
                boolean num = numeric(s, i, j);
                int k = j + 1;
                boolean next = num && j < n && s.charAt(j) == ' ' && k < n && unit(s, k, n);
                if (next) {
                    int e = k;
                    while (e < n && s.charAt(e) != ' ' && s.charAt(e) != '\n') e++;
                    need += space + pt.measureText(s, k, e);
                }
                if (cx > x && cx + need > x + w && !glue) {
                    cx = x;
                    y += lh;
                }
                pt.setColor(al(num || glue ? accent : color));
                c.drawText(s, i, j, cx, y, pt);
                cx += ww + space;
                glue = next;
            }
            if (j < n && s.charAt(j) == '\n') {
                cx = x;
                y += lh;
                glue = false;
            }
            i = j + 1;
        }
        return y + lh;
    }

    float wrap(String s, float x, float y, float w, float size, int color, int font) {
        return wrap(s, x, y, w, size, color, color, font);
    }

    // ------------------------------------------------------------------ images

    /** Icone a la craie, teintee (WHITE = telle quelle). */
    void icon(Bitmap b, float cx, float cy, float size, int color) {
        r.set(cx - size / 2, cy - size / 2, cx + size / 2, cy + size / 2);
        c.drawBitmap(b, null, r, tint(color));
    }

    void icon(String name, float cx, float cy, float size, int color) {
        icon(as.get("ico/" + name), cx, cy, size, color);
    }

    void icon(String name, float cx, float cy, float size) {
        icon(as.get("ico/" + name), cx, cy, size, WHITE);
    }

    /** Image en couleurs (portraits, sprites) avec opacite. */
    void image(Bitmap b, float cx, float cy, float size, float alpha) {
        pb.setColorFilter(null);
        pb.setAlpha((int) (255 * Math.max(0f, Math.min(1f, alpha * a))));
        r.set(cx - size / 2, cy - size / 2, cx + size / 2, cy + size / 2);
        c.drawBitmap(b, null, r, pb);
    }

    /** Jauge tracee au pinceau. */
    void bar(float x, float y, float w, float h, float frac, int color) {
        rule(x - 6, y + h / 2, w + 12, h * 0.62f, INK);
        rule(x, y + h / 2, w, h * 0.42f, 0xFF3A4046);
        if (frac > 0.005f) {
            c.save();
            c.clipRect(x, y - h, x + w * Math.min(1f, frac), y + h * 2);
            rule(x, y + h / 2, w, h * 0.42f, color);
            c.restore();
        }
    }

    /** Petites pastilles de niveau. */
    void pips(float x, float y, int n, int max, int color, float s) {
        for (int i = 0; i < max; i++) circle(x + i * (s + 4) + s / 2, y + s / 2, s / 2, i < n ? color : 0xFF3A4046);
    }

    // ------------------------------------------------------------------ defilement et apparition

    void scrollBegin(float y, float h, float w, float scroll) {
        c.save();
        c.clipRect(0, y, w, y + h);
        c.translate(0, -scroll);
        offY = scroll;
        clipT = y;
        clipB = y + h;
    }

    void scrollEnd() {
        c.restore();
        offY = 0;
        clipT = -1e9f;
        clipB = 1e9f;
    }

    /** Apparition decalee de l'element i : glisse vers le haut en se revelant. A fermer avec leave(). */
    void enter(int i) {
        float e = Math.max(0f, Math.min(1f, (t - t0) / 0.22f - i * 0.32f));
        e = 1 - (1 - e) * (1 - e);
        c.save();
        c.translate(0, (1 - e) * 34);
        a = e;
    }

    void leave() {
        c.restore();
        a = 1f;
    }
}
