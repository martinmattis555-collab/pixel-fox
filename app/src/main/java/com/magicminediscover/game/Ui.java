package com.magicminediscover.game;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;

/** Petite boite a outils d'interface, redessinee a chaque image : panneaux traces a la main, boutons, textes. */
final class Ui {
    static final int INK = 0xFF101014, PANEL = 0xEE15181B, PANEL2 = 0xFF20262A, PALE = 0xFFE2E2DC, TEAL = 0xFF30BE9A, TEAL_D = 0xFF1B7260,
            GOLD = 0xFFE8B84A, RED = 0xFFE05454, RED_D = 0xFF7A2A2A, GREY = 0xFF9A9F9A, DIM = 0xFF5C6264, WHITE = 0xFFFFFFFF, GREEN = 0xFF78C86E;
    static final int LEFT = -1, CENTER = 0, RIGHT = 1;
    static final int BODY = 0, BOLD = 1, TITLE = 2;

    Canvas c;
    final Assets as;
    private final Paint pf = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint ps = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint pt = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint pb = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final RectF r = new RectF();
    private final Path path = new Path();
    boolean tap, clicked;
    float tapX, tapY, offY, clipT = -1e9f, clipB = 1e9f, t;

    Ui(Assets as) {
        this.as = as;
        ps.setStyle(Paint.Style.STROKE);
        ps.setStrokeCap(Paint.Cap.ROUND);
        ps.setStrokeJoin(Paint.Join.ROUND);
    }

    void begin(Canvas canvas, float time) {
        c = canvas;
        t = time;
        clicked = false;
        offY = 0;
        clipT = -1e9f;
        clipB = 1e9f;
    }

    boolean hit(float x, float y, float w, float h) {
        if (!tap || tapY < clipT || tapY > clipB) return false;
        float ty = tapY + offY;
        if (tapX >= x && tapX < x + w && ty >= y && ty < y + h) {
            tap = false;
            clicked = true;
            return true;
        }
        return false;
    }

    void fill(float x, float y, float w, float h, int color) {
        pf.setColor(color);
        c.drawRect(x, y, x + w, y + h, pf);
    }

    void round(float x, float y, float w, float h, float rad, int color) {
        pf.setColor(color);
        r.set(x, y, x + w, y + h);
        c.drawRoundRect(r, rad, rad, pf);
    }

    void circle(float x, float y, float rad, int color) {
        pf.setColor(color);
        c.drawCircle(x, y, rad, pf);
    }

    void ring(float x, float y, float rad, int color, float width) {
        ps.setColor(color);
        ps.setStrokeWidth(width);
        c.drawCircle(x, y, rad, ps);
    }

    void line(float x0, float y0, float x1, float y1, int color, float width) {
        ps.setColor(color);
        ps.setStrokeWidth(width);
        c.drawLine(x0, y0, x1, y1, ps);
    }

    /** Contour trace a la main (deux passes legerement decalees). */
    void rough(float x, float y, float w, float h, int color, float width) {
        int seed = (int) (x * 3 + y * 7 + w * 13 + h * 17);
        int a = (color >>> 24) & 255;
        for (int pass = 0; pass < 2; pass++) {
            float j = pass == 0 ? 2.0f : 3.6f;
            path.reset();
            for (int k = 0; k <= 4; k++) {
                int q = k % 4;
                float cx = (q == 1 || q == 2) ? x + w : x, cy = q >= 2 ? y + h : y;
                int hs = Game.hash(seed + pass * 31, q);
                cx += ((hs & 255) / 255f - 0.5f) * 2 * j;
                cy += (((hs >>> 8) & 255) / 255f - 0.5f) * 2 * j;
                if (k == 0) {
                    path.moveTo(cx, cy);
                } else {
                    int p = (k - 1) % 4;
                    float mx = (p == 0 || p == 2) ? x + w / 2 : (p == 1 ? x + w : x);
                    float my = (p == 1 || p == 3) ? y + h / 2 : (p == 0 ? y : y + h);
                    int hm = Game.hash(seed + pass * 17 + 5, p);
                    mx += ((hm & 255) / 255f - 0.5f) * 2 * j;
                    my += (((hm >>> 8) & 255) / 255f - 0.5f) * 2 * j;
                    path.quadTo(mx, my, cx, cy);
                }
            }
            path.close();
            ps.setColor((color & 0x00FFFFFF) | ((pass == 0 ? a : a * 2 / 5) << 24));
            ps.setStrokeWidth(pass == 0 ? width : width * 0.6f);
            c.drawPath(path, ps);
        }
    }

    void panel(float x, float y, float w, float h, int fill, int border) {
        round(x, y, w, h, 10, fill);
        rough(x, y, w, h, border, 3f);
    }

    void panel(float x, float y, float w, float h) {
        panel(x, y, w, h, PANEL, PALE);
    }

    boolean button(String label, float x, float y, float w, float h, int fill, int color, float size) {
        round(x, y, w, h, 10, fill);
        rough(x, y, w, h, PALE, 3f);
        text(label, x + w / 2, y + h / 2 + size * 0.34f, size, color, CENTER, BOLD);
        return hit(x, y, w, h);
    }

    private void font(float size, int font) {
        pt.setTypeface(font == TITLE ? as.title : font == BOLD ? as.bold : as.body);
        pt.setTextSize(size);
    }

    void text(String s, float x, float y, float size, int color, int align, int font) {
        font(size, font);
        pt.setColor(color);
        pt.setTextAlign(align == LEFT ? Paint.Align.LEFT : align == CENTER ? Paint.Align.CENTER : Paint.Align.RIGHT);
        c.drawText(s, x, y, pt);
    }

    /** Texte cerne d'encre, lisible sur n'importe quel fond. */
    void textO(String s, float x, float y, float size, int color, int align, int font) {
        int a = (color >>> 24) & 255;
        int ink = (INK & 0x00FFFFFF) | (a << 24);
        float o = Math.max(1.5f, size * 0.055f);
        text(s, x - o, y, size, ink, align, font);
        text(s, x + o, y, size, ink, align, font);
        text(s, x, y - o, size, ink, align, font);
        text(s, x, y + o * 1.6f, size, ink, align, font);
        text(s, x, y, size, color, align, font);
    }

    float width(String s, float size, int font) {
        font(size, font);
        return pt.measureText(s);
    }

    /** Texte avec retour a la ligne ; renvoie le y de la ligne suivante. */
    float wrap(String s, float x, float y, float w, float size, int color, int font) {
        font(size, font);
        pt.setColor(color);
        pt.setTextAlign(Paint.Align.LEFT);
        float lh = size * 1.22f;
        int n = s.length(), start = 0;
        while (start < n) {
            int end = start, lastSpace = -1;
            while (end < n) {
                char ch = s.charAt(end);
                if (ch == '\n') break;
                if (ch == ' ') {
                    if (pt.measureText(s, start, end) > w) break;
                    lastSpace = end;
                }
                end++;
            }
            if (end >= n || s.charAt(end) == '\n') {
                if (pt.measureText(s, start, end) > w && lastSpace > start) end = lastSpace;
            } else if (lastSpace > start) {
                end = lastSpace;
            }
            c.drawText(s, start, end, x, y, pt);
            y += lh;
            start = end < n && (s.charAt(end) == ' ' || s.charAt(end) == '\n') ? end + 1 : end;
        }
        return y;
    }

    void icon(Bitmap b, float cx, float cy, float size, float alpha) {
        pb.setAlpha(alpha >= 1f ? 255 : (int) (Math.max(0f, alpha) * 255));
        r.set(cx - size / 2, cy - size / 2, cx + size / 2, cy + size / 2);
        c.drawBitmap(b, null, r, pb);
    }

    void icon(String name, float cx, float cy, float size) {
        icon(as.get("ico/" + name), cx, cy, size, 1f);
    }

    void bar(float x, float y, float w, float h, float frac, int color) {
        fill(x - 2, y - 2, w + 4, h + 4, INK);
        fill(x, y, w, h, 0xFF2A3034);
        if (frac > 0) fill(x, y, w * Math.min(1f, frac), h, color);
    }

    /** Petites pastilles de niveau. */
    void pips(float x, float y, int n, int max, int color, float s) {
        for (int i = 0; i < max; i++) {
            fill(x + i * (s + 3) - 1, y - 1, s + 2, s + 2, INK);
            fill(x + i * (s + 3), y, s, s, i < n ? color : 0xFF3A4044);
        }
    }

    /** Zone defilante : tout ce qui suit est decale et decoupe jusqu'a scrollEnd. */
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
}
