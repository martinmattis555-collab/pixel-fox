package com.pixelfox.game;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Rect;
import android.view.MotionEvent;
import android.view.View;

import java.util.ArrayList;
import java.util.Random;

/** Pixel Fox : un petit jeu de course en pixel art. Tout est dessine dans une image basse resolution puis agrandi. */
public class GameView extends View {

    private static final int VH = 96;
    private static final int MENU = 0, PLAY = 1, OVER = 2;
    private static final int ROCK = 0, CACTUS = 1, BAT = 2, COIN = 3;
    private static final int HERO_X = 24;

    private static final String[] FOX_A = {
            "......o...o.",
            "......oo.oo.",
            "......ooooo.",
            "......okook.",
            "ww....oooww.",
            "oow..ooooo..",
            ".oo.oooooo..",
            ".oooooooww..",
            "..ooooooww..",
            "..oooooooo..",
            "..o.o..o.o..",
            "..k.k..k.k.."};
    private static final String[] FOX_B = {
            "......o...o.",
            "......oo.oo.",
            "......ooooo.",
            "......okook.",
            "ww....oooww.",
            "oow..ooooo..",
            ".oo.oooooo..",
            ".oooooooww..",
            "..ooooooww..",
            "..oooooooo..",
            "..oo....oo..",
            ".k........k."};
    private static final String[] ROCK_S = {
            "..ssss..",
            ".sswsss.",
            "sswsssks",
            "ssssskks",
            "sssskkss",
            "sskssssk",
            "skksskkk",
            "kkkkkkkk"};
    private static final String[] CACTUS_S = {
            "...gg...",
            "..gGgg..",
            "..gGgg..",
            "g.gGgg..",
            "g.gGgg.g",
            "g.gGgg.g",
            "gggGgg.g",
            ".ggGgggg",
            "..gGggg.",
            "..gGgg..",
            "..gGgg..",
            "..gGgg..",
            "..gGgg..",
            "..gGgg.."};
    private static final String[] BAT_A = {
            "p........p",
            "pp..pp..pp",
            "pppppppppp",
            ".ppwppwpp.",
            "..pppppp..",
            "...p..p..."};
    private static final String[] BAT_B = {
            "..........",
            "....pp....",
            ".pppppppp.",
            "pppwppwppp",
            "pp.pppp.pp",
            "p..p..p..p"};
    private static final String[] COIN_S = {
            ".yyyy.",
            "yywwyy",
            "ywyyyy",
            "yyyyyb",
            "yyyyby",
            ".ybby."};

    private static final String CHARS = "ABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789";
    private static final String[] FONT = {
            "010101111101101", "110101110101110", "011100100100011", "110101101101110",
            "111100110100111", "111100110100100", "011100101101011", "101101111101101",
            "111010010010111", "001001001101010", "101101110101101", "100100100100111",
            "101111111101101", "110101101101101", "010101101101010", "110101110100100",
            "010101101110011", "110101110101101", "011100010001110", "111010010010010",
            "101101101101111", "101101101101010", "101101111111101", "101101010101101",
            "101101010010010", "111001010100111",
            "111101101101111", "010110010010111", "110001010100111", "110001010001110",
            "101101111001001", "111100110001110", "011100111101111", "111001010010010",
            "111101111101111", "111101111001110"};

    private int vw = 170;
    private Bitmap buf;
    private Canvas bc;
    private final Paint p = new Paint();
    private final Paint blit = new Paint();
    private final Rect dst = new Rect();
    private final Random rnd = new Random();
    private final SharedPreferences prefs;

    private int state = MENU;
    private long last;
    private float t;
    private final float groundY = VH - 14;
    private float py = groundY, vy;
    private int jumps;
    private float speed = 70, scroll, nextSpawn, overTimer, distScore;
    private int bonus, score, best;
    /** Chaque element : {x, y (haut), type}. */
    private final ArrayList<float[]> things = new ArrayList<float[]>();

    public GameView(Context c) {
        super(c);
        prefs = c.getSharedPreferences("pixelfox", Context.MODE_PRIVATE);
        best = prefs.getInt("best", 0);
        blit.setFilterBitmap(false);
        blit.setAntiAlias(false);
        p.setAntiAlias(false);
        setFocusable(true);
    }

    @Override
    protected void onSizeChanged(int w, int h, int ow, int oh) {
        if (w <= 0 || h <= 0) return;
        vw = Math.max(120, Math.round(VH * (w / (float) h)));
        buf = Bitmap.createBitmap(vw, VH, Bitmap.Config.ARGB_8888);
        bc = new Canvas(buf);
        dst.set(0, 0, w, h);
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        last = 0;
    }

    private void start() {
        things.clear();
        state = PLAY;
        py = groundY;
        vy = 0;
        jumps = 0;
        speed = 70;
        distScore = 0;
        bonus = 0;
        score = 0;
        nextSpawn = 120;
    }

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        if (e.getAction() == MotionEvent.ACTION_DOWN) {
            if (state == MENU) {
                start();
            } else if (state == PLAY) {
                if (jumps < 2) {
                    vy = -190;
                    jumps++;
                }
            } else if (overTimer <= 0) {
                start();
            }
        }
        return true;
    }

    private void spawn() {
        int r = rnd.nextInt(10);
        float x = vw + 4;
        if (r < 4) {
            things.add(new float[]{x, groundY - 8, ROCK});
        } else if (r < 7) {
            things.add(new float[]{x, groundY - 14, CACTUS});
            if (rnd.nextInt(3) == 0) things.add(new float[]{x + 1, groundY - 36, COIN});
        } else if (r < 9 && score > 40) {
            things.add(new float[]{x, groundY - 25, BAT});
        } else {
            things.add(new float[]{x, groundY - 28, COIN});
        }
        nextSpawn = 70 + rnd.nextInt(70) + speed * 0.35f;
    }

    private static int widthOf(int type) {
        return type == BAT ? 10 : type == COIN ? 6 : 8;
    }

    private static int heightOf(int type) {
        return type == CACTUS ? 14 : type == ROCK ? 8 : 6;
    }

    private void update(float dt) {
        t += dt;
        if (state == OVER) {
            overTimer -= dt;
            return;
        }
        if (state != PLAY) {
            scroll += 20 * dt;
            return;
        }
        speed = Math.min(170, speed + 2.5f * dt);
        scroll += speed * dt;
        distScore += speed * dt * 0.1f;
        vy += 520 * dt;
        py += vy * dt;
        if (py >= groundY) {
            py = groundY;
            vy = 0;
            jumps = 0;
        }
        nextSpawn -= speed * dt;
        if (nextSpawn <= 0) spawn();

        float hl = HERO_X + 2, hr = HERO_X + 10, ht = py - 11, hb = py - 1;
        for (int i = things.size() - 1; i >= 0; i--) {
            float[] o = things.get(i);
            int type = (int) o[2];
            o[0] -= speed * dt * (type == BAT ? 1.25f : 1f);
            if (o[0] < -20) {
                things.remove(i);
                continue;
            }
            float l = o[0] + 1, rr = o[0] + widthOf(type) - 1, tp = o[1] + 1, bt = o[1] + heightOf(type);
            if (hl < rr && hr > l && ht < bt && hb > tp) {
                if (type == COIN) {
                    bonus += 10;
                    things.remove(i);
                } else {
                    state = OVER;
                    overTimer = 0.6f;
                    if (score > best) {
                        best = score;
                        prefs.edit().putInt("best", best).apply();
                    }
                    return;
                }
            }
        }
        score = (int) distScore + bonus;
    }

    private void rect(float l, float tp, float r, float b, int color) {
        p.setColor(color);
        bc.drawRect(l, tp, r, b, p);
    }

    private static int colorOf(char ch) {
        switch (ch) {
            case 'o': return 0xFFF08A24;
            case 'w': return 0xFFFFFFFF;
            case 'k': return 0xFF20202A;
            case 's': return 0xFF8A8FA0;
            case 'g': return 0xFF4CC04C;
            case 'G': return 0xFF2A7A2A;
            case 'p': return 0xFF9A5BD0;
            case 'y': return 0xFFFFD23F;
            case 'b': return 0xFFC08A10;
            default: return 0;
        }
    }

    private void sprite(String[] rows, int x, int y) {
        for (int j = 0; j < rows.length; j++) {
            String row = rows[j];
            for (int i = 0; i < row.length(); i++) {
                int c = colorOf(row.charAt(i));
                if (c != 0) rect(x + i, y + j, x + i + 1, y + j + 1, c);
            }
        }
    }

    private void text(String s, int x, int y, int sc, int color) {
        for (int n = 0; n < s.length(); n++) {
            int idx = CHARS.indexOf(s.charAt(n));
            if (idx >= 0) {
                String g = FONT[idx];
                for (int k = 0; k < 15; k++) {
                    if (g.charAt(k) == '1') {
                        int px = x + (n * 4 + k % 3) * sc, pyy = y + (k / 3) * sc;
                        rect(px, pyy, px + sc, pyy + sc, color);
                    }
                }
            }
        }
    }

    private void centered(String s, int y, int sc, int color) {
        int w = (s.length() * 4 - 1) * sc;
        text(s, (vw - w) / 2 + 1, y + 1, sc, 0xFF101020);
        text(s, (vw - w) / 2, y, sc, color);
    }

    private void render() {
        bc.drawColor(0xFF1B1B3A);
        rect(0, 40, vw, groundY, 0xFF2A2350);
        rect(0, 60, vw, groundY, 0xFF45305F);
        // etoiles
        for (int i = 0; i < 24; i++) {
            int sx = ((i * 37 - (int) (scroll * 0.04f)) % vw + vw) % vw;
            int sy = (i * 53) % 46;
            if (((int) (t * 2) + i) % 7 != 0) rect(sx, sy, sx + 1, sy + 1, 0xFFE8E8FF);
        }
        // lune
        rect(vw - 30, 10, vw - 20, 20, 0xFFF4F0C0);
        rect(vw - 27, 12, vw - 24, 15, 0xFFD8D2A0);
        // montagnes
        int m1 = (int) (scroll * 0.2f), m2 = (int) (scroll * 0.45f);
        for (int x = 0; x < vw; x++) {
            int h1 = 30 - Math.abs((x + m1) % 56 - 28);
            rect(x, groundY - 8 - h1, x + 1, groundY, 0xFF2E2E5E);
        }
        for (int x = 0; x < vw; x++) {
            int h2 = 16 - Math.abs((x + m2) % 32 - 16);
            rect(x, groundY - 2 - h2, x + 1, groundY, 0xFF3F3F7A);
        }
        // sol
        rect(0, groundY, vw, VH, 0xFF6B4A2B);
        rect(0, groundY, vw, groundY + 2, 0xFF6BCB5B);
        rect(0, groundY + 2, vw, groundY + 3, 0xFF3B7A3B);
        for (int i = 0; i < 16; i++) {
            int gx = ((i * 23 - (int) scroll) % vw + vw) % vw;
            int gy = (int) groundY + 5 + (i * 7) % 8;
            rect(gx, gy, gx + 2, gy + 1, 0xFF4A321C);
        }
        // objets
        boolean flap = ((int) (t * 8)) % 2 == 0;
        for (int i = 0; i < things.size(); i++) {
            float[] o = things.get(i);
            int type = (int) o[2], x = (int) o[0], y = (int) o[1];
            if (type == ROCK) sprite(ROCK_S, x, y);
            else if (type == CACTUS) sprite(CACTUS_S, x, y);
            else if (type == BAT) sprite(flap ? BAT_A : BAT_B, x, y);
            else sprite(COIN_S, x, y + (((int) (t * 4) + i) % 2));
        }
        // renard
        boolean ground = py >= groundY;
        boolean frameB = state == PLAY && (!ground || ((int) (t * 10)) % 2 == 0);
        if (state != OVER || ((int) (t * 12)) % 2 == 0) {
            sprite(frameB ? FOX_B : FOX_A, HERO_X, (int) py - 12);
        }
        // textes
        if (state == MENU) {
            centered("PIXEL FOX", 16, 3, 0xFFF08A24);
            if (((int) (t * 2)) % 2 == 0) centered("TOUCHE POUR JOUER", 44, 1, 0xFFFFFFFF);
            if (best > 0) centered("RECORD " + best, 56, 1, 0xFFFFD23F);
        } else {
            text(String.valueOf(score), 5, 5, 1, 0xFF101020);
            text(String.valueOf(score), 4, 4, 1, 0xFFFFFFFF);
            String b = "MAX " + best;
            text(b, vw - b.length() * 4 - 3, 4, 1, 0xFFFFD23F);
            if (state == OVER) {
                centered("PERDU", 18, 3, 0xFFFF5A5A);
                centered("SCORE " + score, 42, 1, 0xFFFFFFFF);
                if (overTimer <= 0 && ((int) (t * 2)) % 2 == 0) {
                    centered("TOUCHE POUR REJOUER", 54, 1, 0xFFFFFFFF);
                }
            }
        }
    }

    @Override
    protected void onDraw(Canvas canvas) {
        long now = System.nanoTime();
        float dt = last == 0 ? 0 : Math.min(0.05f, (now - last) / 1e9f);
        last = now;
        if (buf != null) {
            update(dt);
            render();
            canvas.drawBitmap(buf, null, dst, blit);
        }
        postInvalidateOnAnimation();
    }
}
