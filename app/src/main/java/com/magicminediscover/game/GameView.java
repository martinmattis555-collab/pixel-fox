package com.magicminediscover.game;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Rect;
import android.view.MotionEvent;
import android.view.View;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Random;

/** Magic MineDiscover : jeu de survie magique en pixel art (portrait). */
public class GameView extends View {

    static final int W = 144;
    static final int HOME = 0, SHOP = 1, LAB = 2, CHARS = 3, WIKI = 4, OPTS = 5, PLAY = 6, LVLUP = 7, PAUSE = 8, OVER = 9;
    static final int ARCANE = 0, FEU = 1, GIVRE = 2, FOUDRE = 3, GAZ = 4, SAT = 5, SOIN = 6, VIT = 7, PUI = 8, AIM = 9;

    static final String[] SPN = {"ARCANE", "FEU", "GIVRE", "FOUDRE", "GAZ", "SATELLITE", "SOIN", "VITESSE", "PUISSANCE", "AIMANT"};
    static final String[] SPD = {"PROJECTILE VERS L'ENNEMI PROCHE", "BOULE DE FEU EXPLOSIVE", "ONDE DE GLACE QUI RALENTIT",
            "ECLAIRS SUR DES ENNEMIS", "NUAGE TOXIQUE AU SOL", "ORBES QUI TOURNENT AUTOUR",
            "REGENERE LA VIE", "DEPLACEMENT PLUS RAPIDE", "+12% DE DEGATS", "ATTIRE L'XP DE PLUS LOIN"};
    static final int[] SPC = {0xFFB58CFF, 0xFFF08A24, 0xFF7FE0FF, 0xFFFFEE9A, 0xFF4CC04C, 0xFFFFC62E, 0xFFFF5A5A, 0xFFFFFFFF, 0xFFFF8040, 0xFF2AA8E0};

    static final String[] RN = {"PUISSANCE", "GAZ", "SOIN", "SATELLITE", "FOUDRE", "VITESSE", "AIMANT", "VIE"};
    static final String[] RD = {"+10% DEGATS", "GAZ DES LE DEPART +15%", "+0.3 VIE/S", "ORBE DES LE DEPART +15%",
            "ECLAIR DES LE DEPART +15%", "+4% VITESSE", "+6 PORTEE XP", "+10 VIE MAX"};
    static final int[] RM = {10, 5, 5, 5, 5, 5, 5, 10};
    static final int ADN_PRICE = 50;

    static final String[] CN = {"SORCIER", "PYRO", "GIVRE", "DRUIDE"};
    static final String[] CD = {"EQUILIBRE. SORT ARCANE.", "FEU +20% DEGATS -20 VIE", "ONDE DE GLACE DES LE DEPART", "GAZ, +20 VIE, REGENERATION"};
    static final int[] CROBE = {0xFF6A3FD0, 0xFFD04A2A, 0xFF2A8AD0, 0xFF3A9A4A};
    static final int[] CROBE2 = {0xFF45288F, 0xFF8F2A18, 0xFF1A5A8F, 0xFF236A30};
    static final int[] CPRICE = {0, 500, 30, 1500};
    static final boolean[] CGEM = {false, false, true, false};
    static final int[] CSTART = {ARCANE, FEU, GIVRE, GAZ};

    static final String[] SHN = {"SAC DE PIECES", "POTION DE RESURRECTION", "GRIMOIRE", "ANNEAU", "COFFRE"};
    static final String[] SHD = {"+200 PIECES", "REVIENS A LA VIE UNE FOIS", "-5% TEMPS DE RECHARGE", "+10% XP", "+10% PIECES GAGNEES"};

    static final String[] EN = {"SLIME", "CHAUVE-SOURIS", "SQUELETTE", "GOLEM", "DEMON"};
    static final float[] EHP = {6, 4, 14, 60, 400};
    static final float[] ESP = {14, 30, 20, 12, 17};
    static final float[] EDM = {6, 4, 8, 15, 18};
    static final float[] ER = {4, 4, 4, 6, 8};
    static final int[] EXP = {1, 1, 2, 6, 30};

    static final String[] WIKI_T = {"LE JEU", "SORTS", "ENNEMIS", "RECHERCHE ADN", "SYNERGIES"};

    int H = 312;
    Bitmap buf;
    private Canvas bc;
    private final Paint p = new Paint();
    private final Paint blit = new Paint();
    private final Rect dst = new Rect();
    private final Rect tmp = new Rect();
    private final Random rnd = new Random();
    private final SharedPreferences prefs;

    private final Bitmap[] wiz = new Bitmap[4];
    private final Bitmap[] ebmp = new Bitmap[5];
    private final Bitmap iCoin, iGem, iHeart, iGear, iStar, iBag, iDna, iPerson, iBook, iPotion;

    // sauvegarde
    int coins, gems, adn, potions, unlocked, sel, bestTime;
    final int[] res = new int[8];
    final int[] art = new int[3];
    boolean stick, shake;

    // interface
    int state = HOME;
    private long last;
    private float t;
    private boolean tapped;
    private float tapX, tapY;
    private int wikiPage;
    private boolean confirmReset;
    private String toast = "";
    private float toastT;
    volatile boolean updateAvailable;

    // commandes
    private boolean touching;
    private float ax, ay, tx, ty;

    // partie
    float px, py, hp, maxHp, time;
    private float inv, spawnT, bossNext, satA, shakeT;
    int level, xp, kills, runCoins, runGems, earned;
    private int pending;
    final int[] sp = new int[10];
    private final float[] cd = new float[6];
    private final int[] choice = new int[3];
    private int nChoice;
    /** {x, y, pv, type, ralenti, gaz, flash, delaiOrbe} */
    final ArrayList<float[]> enemies = new ArrayList<float[]>();
    /** {x, y, vx, vy, degats, type, vie} */
    private final ArrayList<float[]> shots = new ArrayList<float[]>();
    /** {x, y, type, valeur} */
    private final ArrayList<float[]> picks = new ArrayList<float[]>();
    /** {x, y, rayon, vie, dps} */
    private final ArrayList<float[]> clouds = new ArrayList<float[]>();
    /** {type, x, y, rayon, vie, couleur} */
    private final ArrayList<float[]> fx = new ArrayList<float[]>();

    public GameView(Context c) {
        super(c);
        prefs = c.getSharedPreferences("magicminediscover", Context.MODE_PRIVATE);
        load();
        blit.setFilterBitmap(false);
        blit.setAntiAlias(false);
        p.setAntiAlias(false);
        for (int i = 0; i < 4; i++) wiz[i] = Art.make(Art.WIZARD, CROBE[i], CROBE2[i]);
        ebmp[0] = Art.make(Art.SLIME);
        ebmp[1] = Art.make(Art.BAT);
        ebmp[2] = Art.make(Art.SKELETON);
        ebmp[3] = Art.make(Art.GOLEM);
        ebmp[4] = Art.make(Art.BOSS);
        iCoin = Art.make(Art.COIN);
        iGem = Art.make(Art.GEM);
        iHeart = Art.make(Art.HEART);
        iGear = Art.make(Art.GEAR);
        iStar = Art.make(Art.STAR);
        iBag = Art.make(Art.BAG);
        iDna = Art.make(Art.DNA);
        iPerson = Art.make(Art.PERSON);
        iBook = Art.make(Art.BOOK);
        iPotion = Art.make(Art.POTION);
    }

    // ------------------------------------------------------------------ sauvegarde

    private void load() {
        coins = prefs.getInt("coins", 100);
        gems = prefs.getInt("gems", 5);
        adn = prefs.getInt("adn", 0);
        potions = prefs.getInt("potions", 0);
        unlocked = prefs.getInt("unlocked", 1) | 1;
        sel = prefs.getInt("sel", 0);
        bestTime = prefs.getInt("best", 0);
        for (int i = 0; i < res.length; i++) res[i] = prefs.getInt("res" + i, 0);
        for (int i = 0; i < art.length; i++) art[i] = prefs.getInt("art" + i, 0);
        stick = prefs.getInt("stick", 1) == 1;
        shake = prefs.getInt("shake", 1) == 1;
    }

    private void save() {
        SharedPreferences.Editor e = prefs.edit();
        e.putInt("coins", coins).putInt("gems", gems).putInt("adn", adn).putInt("potions", potions)
                .putInt("unlocked", unlocked).putInt("sel", sel).putInt("best", bestTime)
                .putInt("stick", stick ? 1 : 0).putInt("shake", shake ? 1 : 0);
        for (int i = 0; i < res.length; i++) e.putInt("res" + i, res[i]);
        for (int i = 0; i < art.length; i++) e.putInt("art" + i, art[i]);
        e.apply();
    }

    // ------------------------------------------------------------------ systeme

    @Override
    protected void onSizeChanged(int w, int h, int ow, int oh) {
        if (w <= 0 || h <= 0) return;
        H = Math.max(230, Math.min(360, Math.round(W * (h / (float) w))));
        buf = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888);
        bc = new Canvas(buf);
        dst.set(0, 0, w, h);
    }

    void onAppPause() {
        if (state == PLAY) state = PAUSE;
        touching = false;
        last = 0;
    }

    /** Retour : true si le jeu a gere la touche. */
    boolean onBack() {
        if (state == HOME) return false;
        if (state == PLAY) state = PAUSE;
        else if (state == PAUSE) state = PLAY;
        else if (state != LVLUP) state = HOME;
        return true;
    }

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        if (getWidth() <= 0) return true;
        float x = e.getX() * W / getWidth(), y = e.getY() * H / getHeight();
        int a = e.getActionMasked();
        if (a == MotionEvent.ACTION_DOWN) {
            if (state == PLAY) {
                if (x > W - 18 && y < 18) {
                    state = PAUSE;
                } else {
                    touching = true;
                    ax = tx = x;
                    ay = ty = y;
                }
            } else {
                tapped = true;
                tapX = x;
                tapY = y;
            }
        } else if (a == MotionEvent.ACTION_MOVE) {
            if (touching) {
                tx = x;
                ty = y;
            }
        } else if (a == MotionEvent.ACTION_UP || a == MotionEvent.ACTION_CANCEL) {
            touching = false;
        }
        return true;
    }

    @Override
    protected void onDraw(Canvas canvas) {
        long now = System.nanoTime();
        float dt = last == 0 ? 0 : Math.min(0.05f, (now - last) / 1e9f);
        last = now;
        if (buf != null) {
            step(dt);
            canvas.drawBitmap(buf, null, dst, blit);
        }
        postInvalidateOnAnimation();
    }

    /** Avance le jeu de dt secondes et redessine l'image. */
    void step(float dt) {
        t += dt;
        if (toastT > 0) toastT -= dt;
        if (state == PLAY) update(dt);
        switch (state) {
            case HOME: drawHome(); break;
            case SHOP: drawShop(); break;
            case LAB: drawLab(); break;
            case CHARS: drawChars(); break;
            case WIKI: drawWiki(); break;
            case OPTS: drawOpts(); break;
            default: drawGame(); break;
        }
        if (toastT > 0) {
            int w = toast.length() * 4 + 7;
            panel((W - w) / 2, H / 2 - 40, w, 13, 0xFF101020, 0xFFFFC62E);
            ctext(toast, W / 2, H / 2 - 36, 1, 0xFFFFFFFF);
        }
        tapped = false;
    }

    private void say(String s) {
        toast = s;
        toastT = 1.6f;
    }

    // ------------------------------------------------------------------ partie

    private float mul() {
        return (1 + 0.1f * res[0]) * (1 + 0.12f * sp[PUI]) * (sel == 1 ? 1.2f : 1f);
    }

    private float regen() {
        return 0.3f * res[2] + 0.5f * sp[SOIN] + (sel == 3 ? 0.5f : 0f);
    }

    private int need() {
        return 5 + level * 4;
    }

    void startRun() {
        enemies.clear();
        shots.clear();
        picks.clear();
        clouds.clear();
        fx.clear();
        px = py = 0;
        level = 1;
        xp = kills = runCoins = runGems = pending = 0;
        time = 0;
        Arrays.fill(sp, 0);
        Arrays.fill(cd, 0.6f);
        sp[ARCANE] = 1;
        sp[CSTART[sel]] = 1;
        if (res[1] > 0) sp[GAZ] = 1;
        if (res[3] > 0) sp[SAT] = 1;
        if (res[4] > 0) sp[FOUDRE] = 1;
        maxHp = 100 + 10 * res[7] + (sel == 1 ? -20 : 0) + (sel == 3 ? 20 : 0);
        hp = maxHp;
        spawnT = 1;
        bossNext = 60;
        inv = 0;
        touching = false;
        state = PLAY;
    }

    private void endRun() {
        earned = (int) ((runCoins + time / 3f) * (1 + 0.1f * art[2]));
        coins += earned;
        gems += runGems;
        if ((int) time > bestTime) bestTime = (int) time;
        save();
        state = OVER;
    }

    private void spawnEnemy(int type) {
        double a = rnd.nextDouble() * Math.PI * 2;
        float d = Math.max(W, H) / 2f + 20;
        float h = EHP[type] * (1 + time / 90f);
        enemies.add(new float[]{px + (float) Math.cos(a) * d, py + (float) Math.sin(a) * d, h, type, 0, 0, 0, 0});
    }

    private int pickType() {
        int r = rnd.nextInt(100);
        if (time > 120 && r < 8) return 3;
        if (time > 55 && r < 35) return 2;
        if (time > 20 && r < 65) return 1;
        return 0;
    }

    private void hurt(float[] e, float dmg) {
        e[2] -= dmg;
        e[6] = 0.12f;
    }

    private float[] nearest(float range) {
        float best = range * range;
        float[] out = null;
        for (int i = 0; i < enemies.size(); i++) {
            float[] e = enemies.get(i);
            float dx = e[0] - px, dy = e[1] - py, d = dx * dx + dy * dy;
            if (d < best) {
                best = d;
                out = e;
            }
        }
        return out;
    }

    private void explode(float x, float y, float r, float dmg, int color) {
        for (int i = 0; i < enemies.size(); i++) {
            float[] e = enemies.get(i);
            float dx = e[0] - x, dy = e[1] - y, rr = r + ER[(int) e[3]];
            if (dx * dx + dy * dy < rr * rr) hurt(e, dmg * (e[5] > 0 ? 1.5f : 1f));
        }
        fx.add(new float[]{0, x, y, r, 0.3f, color});
    }

    private void castSpells(float dt) {
        float cm = 1 - 0.05f * art[0], m = mul();
        for (int k = 0; k < cd.length; k++) cd[k] -= dt;
        int l = sp[ARCANE];
        if (l > 0 && cd[0] <= 0) {
            float[] e = nearest(120);
            if (e != null) {
                cd[0] = 0.8f * cm * (1 - 0.06f * l);
                int n = l >= 5 ? 3 : l >= 3 ? 2 : 1;
                double a = Math.atan2(e[1] - py, e[0] - px);
                for (int j = 0; j < n; j++) {
                    double aa = a + (j - (n - 1) / 2f) * 0.22;
                    shots.add(new float[]{px, py, (float) Math.cos(aa) * 120, (float) Math.sin(aa) * 120, (5 + 2 * l) * m, 0, 1.4f});
                }
            } else {
                cd[0] = 0.15f;
            }
        }
        l = sp[FEU];
        if (l > 0 && cd[1] <= 0) {
            float[] e = nearest(130);
            if (e != null) {
                cd[1] = 2.4f * cm;
                double a = Math.atan2(e[1] - py, e[0] - px);
                shots.add(new float[]{px, py, (float) Math.cos(a) * 75, (float) Math.sin(a) * 75, (10 + 5 * l) * m, 1, 2f});
            } else {
                cd[1] = 0.2f;
            }
        }
        l = sp[GIVRE];
        if (l > 0 && cd[2] <= 0) {
            cd[2] = 3.5f * cm;
            float r = 28 + 4 * l;
            for (int i = 0; i < enemies.size(); i++) {
                float[] e = enemies.get(i);
                float dx = e[0] - px, dy = e[1] - py;
                if (dx * dx + dy * dy < r * r) {
                    hurt(e, (4 + 3 * l) * m);
                    e[4] = 2.5f;
                }
            }
            fx.add(new float[]{0, px, py, r, 0.3f, 2});
        }
        l = sp[FOUDRE];
        if (l > 0 && cd[3] <= 0 && !enemies.isEmpty()) {
            cd[3] = 2f * cm;
            for (int j = 0, tries = 0; j < l && tries < 30; tries++) {
                float[] e = enemies.get(rnd.nextInt(enemies.size()));
                float dx = e[0] - px, dy = e[1] - py;
                if (dx * dx + dy * dy < 110 * 110 && e[2] > 0) {
                    hurt(e, (12 + 6 * l) * m * (1 + 0.15f * res[4]) * (e[4] > 0 ? 1.5f : 1f));
                    fx.add(new float[]{1, e[0], e[1], 0, 0.2f, 3});
                    j++;
                }
            }
        }
        l = sp[GAZ];
        if (l > 0 && cd[4] <= 0) {
            cd[4] = 4.5f * cm;
            clouds.add(new float[]{px, py, 18 + 3 * l, 4f, (4 + 3 * l) * m * (1 + 0.15f * res[1])});
        }
    }

    private void kill(float[] e) {
        int ty = (int) e[3];
        kills++;
        picks.add(new float[]{e[0], e[1], 0, EXP[ty]});
        if (ty == 4) {
            picks.add(new float[]{e[0] + 6, e[1], 1, 25});
            picks.add(new float[]{e[0] - 6, e[1], 2, 2});
            fx.add(new float[]{0, e[0], e[1], 30, 0.3f, 1});
        } else {
            int r = rnd.nextInt(1000);
            if (r < 120) picks.add(new float[]{e[0] + 3, e[1] + 2, 1, ty == 3 ? 5 : 1});
            else if (r < 135) picks.add(new float[]{e[0] + 3, e[1] + 2, 3, 20});
        }
    }

    private void update(float dt) {
        time += dt;
        if (shakeT > 0) shakeT -= dt;
        float spd = 42f * (1 + 0.04f * res[5] + 0.08f * sp[VIT]);
        if (touching) {
            float dx = tx - ax, dy = ty - ay, d = (float) Math.sqrt(dx * dx + dy * dy);
            if (d > 2) {
                px += dx / d * spd * dt;
                py += dy / d * spd * dt;
                if (d > 18) {
                    ax = tx - dx / d * 18;
                    ay = ty - dy / d * 18;
                }
            }
        }
        if (inv > 0) inv -= dt;
        hp = Math.min(maxHp, hp + regen() * dt);

        spawnT -= dt;
        if (spawnT <= 0 && enemies.size() < 140) {
            spawnT = Math.max(0.09f, 0.7f - time / 220f);
            spawnEnemy(pickType());
            if (time > 60 && rnd.nextInt(3) == 0) spawnEnemy(pickType());
        }
        if (time >= bossNext) {
            bossNext += 60;
            spawnEnemy(4);
            say("UN DEMON APPROCHE !");
        }
        castSpells(dt);

        float m = mul();
        for (int i = shots.size() - 1; i >= 0; i--) {
            float[] s = shots.get(i);
            s[0] += s[2] * dt;
            s[1] += s[3] * dt;
            s[6] -= dt;
            boolean dead = s[6] <= 0;
            for (int j = 0; j < enemies.size() && !dead; j++) {
                float[] e = enemies.get(j);
                if (e[2] <= 0) continue;
                float dx = e[0] - s[0], dy = e[1] - s[1], r = ER[(int) e[3]] + 2;
                if (dx * dx + dy * dy < r * r) {
                    if (s[5] == 1) explode(s[0], s[1], 16 + 2 * sp[FEU], s[4], 1);
                    else hurt(e, s[4]);
                    dead = true;
                }
            }
            if (dead) shots.remove(i);
        }
        for (int i = clouds.size() - 1; i >= 0; i--) {
            float[] c = clouds.get(i);
            c[3] -= dt;
            if (c[3] <= 0) {
                clouds.remove(i);
                continue;
            }
            for (int j = 0; j < enemies.size(); j++) {
                float[] e = enemies.get(j);
                float dx = e[0] - c[0], dy = e[1] - c[1];
                if (dx * dx + dy * dy < c[2] * c[2]) {
                    e[2] -= c[4] * dt;
                    e[5] = 0.3f;
                }
            }
        }
        int ns = sp[SAT];
        if (ns > 0) {
            satA += 2.6f * dt;
            for (int k = 0; k < ns; k++) {
                double a = satA + k * Math.PI * 2 / ns;
                float ox = px + (float) Math.cos(a) * 24, oy = py + (float) Math.sin(a) * 24;
                for (int j = 0; j < enemies.size(); j++) {
                    float[] e = enemies.get(j);
                    float dx = e[0] - ox, dy = e[1] - oy, r = ER[(int) e[3]] + 3;
                    if (e[7] <= 0 && dx * dx + dy * dy < r * r) {
                        hurt(e, (6 + 2 * ns) * m * (1 + 0.15f * res[3]));
                        e[7] = 0.45f;
                    }
                }
            }
        }
        for (int i = enemies.size() - 1; i >= 0; i--) {
            float[] e = enemies.get(i);
            int ty = (int) e[3];
            if (e[2] <= 0) {
                kill(e);
                enemies.remove(i);
                continue;
            }
            e[4] -= dt;
            e[5] -= dt;
            e[6] -= dt;
            e[7] -= dt;
            float dx = px - e[0], dy = py - e[1], d = (float) Math.sqrt(dx * dx + dy * dy);
            if (d > 280) {
                double a = rnd.nextDouble() * Math.PI * 2;
                float far = Math.max(W, H) / 2f + 20;
                e[0] = px + (float) Math.cos(a) * far;
                e[1] = py + (float) Math.sin(a) * far;
                continue;
            }
            float es = ESP[ty] * (e[4] > 0 ? 0.5f : 1f);
            if (d > 1) {
                e[0] += dx / d * es * dt;
                e[1] += dy / d * es * dt;
            }
            if (d < ER[ty] + 5 && inv <= 0) {
                hp -= EDM[ty] * (1 + time / 240f);
                inv = 0.6f;
                shakeT = 0.2f;
                if (hp <= 0) {
                    if (potions > 0) {
                        potions--;
                        hp = maxHp / 2;
                        inv = 2f;
                        explode(px, py, 60, 9999, 1);
                        say("RESURRECTION !");
                        save();
                    } else {
                        endRun();
                        return;
                    }
                }
            }
        }
        float mag = 18 + 6 * res[6] + 10 * sp[AIM];
        for (int i = picks.size() - 1; i >= 0; i--) {
            float[] k = picks.get(i);
            float dx = px - k[0], dy = py - k[1], d = (float) Math.sqrt(dx * dx + dy * dy);
            if (d < 7) {
                int ty = (int) k[2], v = (int) k[3];
                if (ty == 0) xp += Math.max(1, Math.round(v * (1 + 0.1f * art[1])));
                else if (ty == 1) runCoins += v;
                else if (ty == 2) runGems += v;
                else hp = Math.min(maxHp, hp + v);
                picks.remove(i);
            } else if (d < mag) {
                k[0] += dx / d * 110 * dt;
                k[1] += dy / d * 110 * dt;
            } else if (d > 400) {
                picks.remove(i);
            }
        }
        for (int i = fx.size() - 1; i >= 0; i--) {
            float[] f = fx.get(i);
            f[4] -= dt;
            if (f[4] <= 0) fx.remove(i);
        }
        while (xp >= need()) {
            xp -= need();
            level++;
            pending++;
            if (level % 10 == 0) runGems++;
        }
        if (pending > 0) rollChoices();
    }

    private void rollChoices() {
        int[] pool = new int[sp.length];
        int n = 0;
        for (int i = 0; i < sp.length; i++) if (sp[i] < 5) pool[n++] = i;
        if (n == 0) {
            hp = maxHp;
            pending = 0;
            return;
        }
        nChoice = Math.min(3, n);
        for (int i = 0; i < nChoice; i++) {
            int j = i + rnd.nextInt(n - i);
            int s = pool[i];
            pool[i] = pool[j];
            pool[j] = s;
            choice[i] = pool[i];
        }
        touching = false;
        state = LVLUP;
    }

    // ------------------------------------------------------------------ dessin de base

    private void rect(float l, float tp, float r, float b, int color) {
        p.setColor(color);
        bc.drawRect(l, tp, r, b, p);
    }

    private void panel(int x, int y, int w, int h, int fill, int border) {
        rect(x, y, x + w, y + h, border);
        rect(x + 1, y + 1, x + w - 1, y + h - 1, fill);
    }

    private void img(Bitmap b, float x, float y) {
        bc.drawBitmap(b, (int) Math.floor(x), (int) Math.floor(y), null);
    }

    private void imgScaled(Bitmap b, int x, int y, int w, int h) {
        tmp.set(x, y, x + w, y + h);
        bc.drawBitmap(b, null, tmp, blit);
    }

    private void text(String s, int x, int y, int sc, int color) {
        for (int n = 0; n < s.length(); n++) {
            int idx = Art.CHARS.indexOf(s.charAt(n));
            if (idx < 0) continue;
            String g = Art.FONT[idx];
            for (int k = 0; k < 15; k++) {
                if (g.charAt(k) == '1') {
                    int qx = x + (n * 4 + k % 3) * sc, qy = y + (k / 3) * sc;
                    rect(qx, qy, qx + sc, qy + sc, color);
                }
            }
        }
    }

    private void text(String s, int x, int y, int color) {
        text(s, x, y, 1, color);
    }

    private void ctext(String s, int cx, int y, int sc, int color) {
        text(s, cx - (s.length() * 4 - 1) * sc / 2, y, sc, color);
    }

    private void rtext(String s, int right, int y, int color) {
        text(s, right - (s.length() * 4 - 1), y, 1, color);
    }

    /** Texte avec retour a la ligne ; renvoie le y suivant. */
    private int wrap(String s, int x, int y, int maxChars, int color) {
        String[] words = s.split(" ");
        StringBuilder line = new StringBuilder();
        for (String w : words) {
            if (line.length() + w.length() + 1 > maxChars && line.length() > 0) {
                text(line.toString(), x, y, color);
                y += 7;
                line.setLength(0);
            }
            if (line.length() > 0) line.append(' ');
            line.append(w);
        }
        if (line.length() > 0) {
            text(line.toString(), x, y, color);
            y += 7;
        }
        return y;
    }

    private void ring(float cx, float cy, float r, int color) {
        int n = Math.max(12, (int) (r * 3));
        for (int i = 0; i < n; i++) {
            double a = i * Math.PI * 2 / n;
            float x = cx + (float) Math.cos(a) * r, y = cy + (float) Math.sin(a) * r;
            rect((int) x, (int) y, (int) x + 1, (int) y + 1, color);
        }
    }

    private boolean hit(int x, int y, int w, int h) {
        if (tapped && tapX >= x && tapX < x + w && tapY >= y && tapY < y + h) {
            tapped = false;
            return true;
        }
        return false;
    }

    private boolean button(String label, int x, int y, int w, int h, int fill, int border, int color) {
        panel(x, y, w, h, fill, border);
        ctext(label, x + w / 2, y + (h - 5) / 2, 1, color);
        return hit(x, y, w, h);
    }

    private static String clock(int s) {
        return (s / 60 < 10 ? "0" : "") + (s / 60) + ":" + (s % 60 < 10 ? "0" : "") + (s % 60);
    }

    private void nightSky() {
        bc.drawColor(0xFF14122B);
        rect(0, H * 0.45f, W, H, 0xFF1D1840);
        rect(0, H * 0.7f, W, H, 0xFF2A1F52);
        for (int i = 0; i < 40; i++) {
            int sx = (i * 53 + 11) % W, sy = (i * 97 + 7) % (H * 2 / 3);
            if (((int) (t * 2) + i) % 6 != 0) rect(sx, sy, sx + 1, sy + 1, i % 5 == 0 ? 0xFFB58CFF : 0xFFE8E8FF);
        }
    }

    private void wallet(int x, int y) {
        img(iCoin, x, y);
        text(String.valueOf(coins), x + 10, y + 2, 0xFFFFEE9A);
        img(iGem, x, y + 10);
        text(String.valueOf(gems), x + 10, y + 12, 0xFF7FE0FF);
    }

    private void header(String title) {
        nightSky();
        panel(0, 0, W, 17, 0xFF241C4A, 0xFF4A3A8A);
        if (button("<", 2, 2, 15, 13, 0xFF3A2D70, 0xFF8A70E0, 0xFFFFFFFF)) state = HOME;
        ctext(title, W / 2, 6, 1, 0xFFFFC62E);
        img(iCoin, 3, 20);
        text(String.valueOf(coins), 13, 22, 0xFFFFEE9A);
        img(iGem, 60, 20);
        text(String.valueOf(gems), 70, 22, 0xFF7FE0FF);
    }

    // ------------------------------------------------------------------ ecrans

    private void drawHome() {
        nightSky();
        wallet(3, 3);
        panel(W - 17, 2, 15, 15, 0xFF241C4A, 0xFF4A3A8A);
        img(iGear, W - 13.5f, 5.5f);
        if (hit(W - 19, 0, 19, 19)) {
            state = OPTS;
            confirmReset = false;
        }
        ctext("MAGIC", W / 2, 26, 2, 0xFFB58CFF);
        ctext("MINEDISCOVER", W / 2, 39, 2, 0xFFFFC62E);

        int rowY = H - 36, playY = rowY - 28;
        int scale = Math.max(3, Math.min(6, (playY - 70) / 20));
        int size = 16 * scale, wx = (W - size) / 2;
        int wy = 56 + (playY - 60 - size) / 2 + (int) (Math.sin(t * 2) * 2);
        float cy = wy + size + 2;
        for (int k = 0; k < 3; k++) {
            int n = 40;
            for (int i = 0; i < n; i++) {
                double a = i * Math.PI * 2 / n + t * (k == 1 ? -0.6 : 0.6);
                float rx = (size * 0.55f - k * 6), x = W / 2f + (float) Math.cos(a) * rx, y = cy + (float) Math.sin(a) * rx * 0.25f;
                if (i % 2 == 0) rect((int) x, (int) y, (int) x + 1, (int) y + 1, k == 1 ? 0xFFFFC62E : 0xFF8A70E0);
            }
        }
        imgScaled(wiz[sel], wx, wy, size, size);
        for (int i = 0; i < 6; i++) {
            double a = t * 1.3 + i * Math.PI / 3;
            float x = W / 2f + (float) Math.cos(a) * (size * 0.6f), y = wy + size / 2f + (float) Math.sin(a * 1.7) * size * 0.35f;
            rect((int) x, (int) y, (int) x + 2, (int) y + 2, SPC[i]);
        }
        if (bestTime > 0) ctext("RECORD " + clock(bestTime), W / 2, playY - 9, 1, 0xFFE8E8FF);

        if (updateAvailable) {
            if (button("MISE A JOUR DISPONIBLE !", 22, 52, W - 44, 11, 0xFF1F6A3A, 0xFF4CC04C, 0xFFFFFFFF)) {
                Context c = getContext();
                if (c instanceof MainActivity) ((MainActivity) c).openUpdate();
            }
        }

        boolean pulse = ((int) (t * 2)) % 2 == 0;
        panel(4, playY, W - 8, 24, pulse ? 0xFFE0A020 : 0xFFD09018, 0xFFFFEE9A);
        img(iStar, 30, playY + 8);
        img(iStar, W - 38, playY + 8);
        ctext("JOUER", W / 2, playY + 7, 2, 0xFF2A1A05);
        if (hit(4, playY, W - 8, 24)) {
            startRun();
            return;
        }

        String[] lab = {"BOUTIQUE", "ADN", "PERSOS", "WIKI"};
        Bitmap[] ic = {iBag, iDna, iPerson, iBook};
        int[] target = {SHOP, LAB, CHARS, WIKI};
        int bw = (W - 4 - 3) / 4;
        for (int i = 0; i < 4; i++) {
            int x = 2 + i * (bw + 1);
            panel(x, rowY, bw, 32, 0xFF2D2360, 0xFF8A70E0);
            imgScaled(ic[i], x + bw / 2 - 8, rowY + 4, 16, 16);
            ctext(lab[i], x + bw / 2, rowY + 24, 1, 0xFFFFFFFF);
            if (hit(x, rowY, bw, 32)) {
                state = target[i];
                wikiPage = 0;
            }
        }
    }

    private boolean pay(int price, boolean gem) {
        if (gem) {
            if (gems < price) {
                say("PAS ASSEZ DE GEMMES");
                return false;
            }
            gems -= price;
        } else {
            if (coins < price) {
                say("PAS ASSEZ DE PIECES");
                return false;
            }
            coins -= price;
        }
        return true;
    }

    private void price(int v, boolean gem, int right, int y) {
        img(gem ? iGem : iCoin, right - 8, y - 2);
        rtext(String.valueOf(v), right - 10, y, gem ? 0xFF7FE0FF : 0xFFFFEE9A);
    }

    private void drawShop() {
        header("BOUTIQUE");
        int y = 32;
        for (int i = 0; i < 5; i++) {
            panel(3, y, W - 6, 28, 0xFF241C4A, 0xFF4A3A8A);
            text(SHN[i], 7, y + 4, 0xFFFFFFFF);
            text(SHD[i], 7, y + 12, 0xFFB0A8D8);
            boolean max = i >= 2 && art[i - 2] >= 5;
            int cost = i == 0 ? 5 : i == 1 ? 10 : (i == 4 ? 200 : 150) * (art[i - 2] + 1);
            boolean gem = i < 2;
            if (i == 1) text("EN STOCK: " + potions, 7, y + 20, 0xFFFF9A9A);
            if (i >= 2) text("NIV " + art[i - 2] + "/5", 7, y + 20, 0xFFFFC62E);
            if (max) rtext("MAX", W - 7, y + 20, 0xFF4CC04C);
            else price(cost, gem, W - 7, y + 20);
            if (hit(3, y, W - 6, 28) && !max) {
                if (i == 1 && potions >= 3) {
                    say("3 POTIONS MAXIMUM");
                } else if (pay(cost, gem)) {
                    if (i == 0) coins += 200;
                    else if (i == 1) potions++;
                    else art[i - 2]++;
                    say("ACHETE !");
                    save();
                }
            }
            y += 30;
        }
    }

    private void drawLab() {
        header("RECHERCHE ADN");
        img(iDna, 104, 20);
        text(String.valueOf(adn), 114, 22, 0xFF4CC04C);
        panel(3, 31, W - 6, 15, 0xFF1F4A2E, 0xFF4CC04C);
        text("ACHETER 1 POINT ADN", 7, 36, 0xFFFFFFFF);
        price(ADN_PRICE, false, W - 7, 36);
        if (hit(3, 31, W - 6, 15) && pay(ADN_PRICE, false)) {
            adn++;
            save();
        }
        int rh = Math.min(26, (H - 50) / 8), y = 49;
        for (int i = 0; i < 8; i++) {
            panel(3, y, W - 6, rh - 1, 0xFF241C4A, 0xFF4A3A8A);
            text(RN[i], 7, y + 3, 0xFFFFFFFF);
            text(RD[i], 7, y + 11, 0xFFB0A8D8);
            for (int k = 0; k < RM[i]; k++) {
                int qx = W - 8 - (RM[i] - k) * 4;
                rect(qx, y + 3, qx + 3, y + 7, k < res[i] ? 0xFF4CC04C : 0xFF3A3360);
            }
            boolean max = res[i] >= RM[i];
            int cost = res[i] + 1;
            if (max) rtext("MAX", W - 7, y + 11, 0xFF4CC04C);
            else rtext(cost + " ADN", W - 7, y + 11, adn >= cost ? 0xFF4CC04C : 0xFFFF9A9A);
            if (hit(3, y, W - 6, rh - 1) && !max) {
                if (adn < cost) {
                    say("PAS ASSEZ DE POINTS ADN");
                } else {
                    adn -= cost;
                    res[i]++;
                    say(RN[i] + " NIV " + res[i]);
                    save();
                }
            }
            y += rh;
        }
    }

    private void drawChars() {
        header("PERSONNAGES");
        int rh = Math.min(46, (H - 36) / 4), y = 32;
        for (int i = 0; i < 4; i++) {
            boolean own = (unlocked & (1 << i)) != 0;
            panel(3, y, W - 6, rh - 2, i == sel ? 0xFF3A2D70 : 0xFF241C4A, i == sel ? 0xFFFFC62E : 0xFF4A3A8A);
            imgScaled(wiz[i], 7, y + (rh - 2 - 32) / 2, 32, 32);
            text(CN[i], 44, y + 5, 0xFFFFFFFF);
            wrap(CD[i], 44, y + 13, 23, 0xFFB0A8D8);
            if (i == sel) rtext("CHOISI", W - 7, y + rh - 11, 0xFFFFC62E);
            else if (own) rtext("CHOISIR", W - 7, y + rh - 11, 0xFF4CC04C);
            else price(CPRICE[i], CGEM[i], W - 7, y + rh - 11);
            if (hit(3, y, W - 6, rh - 2)) {
                if (own) {
                    sel = i;
                    save();
                } else if (pay(CPRICE[i], CGEM[i])) {
                    unlocked |= 1 << i;
                    sel = i;
                    say(CN[i] + " DEBLOQUE !");
                    save();
                }
            }
            y += rh;
        }
    }

    private void drawWiki() {
        header("WIKI");
        ctext(WIKI_T[wikiPage] + "  " + (wikiPage + 1) + "/5", W / 2, 33, 1, 0xFFFFC62E);
        int y = 44, x = 5, mc = 33;
        int cw = 0xFFFFFFFF, cg = 0xFFB0A8D8;
        if (wikiPage == 0) {
            y = wrap("TU ES UN MAGE DANS UN MONDE ENVAHI PAR LES MONSTRES. SURVIS LE PLUS LONGTEMPS POSSIBLE.", x, y, mc, cw) + 4;
            y = wrap("GLISSE TON DOIGT POUR TE DEPLACER. LES SORTS SE LANCENT TOUT SEULS.", x, y, mc, cg) + 4;
            y = wrap("RAMASSE L'XP BLEUE POUR MONTER DE NIVEAU ET CHOISIR UN SORT OU UNE AMELIORATION.", x, y, mc, cg) + 4;
            y = wrap("LES PIECES SERVENT A LA BOUTIQUE, AUX PERSONNAGES ET AUX POINTS ADN.", x, y, mc, cg) + 4;
            y = wrap("LES GEMMES TOMBENT DES DEMONS, UN TOUTES LES MINUTES, ET TOUS LES 10 NIVEAUX.", x, y, mc, cg) + 4;
            wrap("CHAQUE SORT MONTE JUSQU'AU NIVEAU 5.", x, y, mc, cg);
        } else if (wikiPage == 1) {
            for (int i = 0; i < 10; i++) {
                rect(x, y, x + 3, y + 5, SPC[i]);
                text(SPN[i], x + 6, y, cw);
                text(SPD[i], x + 6, y + 7, cg);
                y += Math.min(19, (H - 70) / 10);
            }
        } else if (wikiPage == 2) {
            String[] d = {"LENT ET FAIBLE", "RAPIDE, FRAGILE", "SOLIDE, DES 1 MINUTE", "TRES RESISTANT, DES 2 MIN", "BOSS : 25 PIECES ET 2 GEMMES"};
            for (int i = 0; i < 5; i++) {
                img(ebmp[i], x + 8 - ebmp[i].getWidth() / 2, y + 8 - ebmp[i].getHeight() / 2);
                text(EN[i], x + 22, y + 1, cw);
                text(d[i], x + 22, y + 8, cg);
                text("VIE " + (int) EHP[i] + "  DEGATS " + (int) EDM[i], x + 22, y + 15, 0xFFFF9A9A);
                y += 28;
            }
            wrap("LES MONSTRES DEVIENNENT PLUS FORTS AVEC LE TEMPS.", x, y + 2, mc, cg);
        } else if (wikiPage == 3) {
            y = wrap("ACHETE DES POINTS ADN AVEC TES PIECES : " + ADN_PRICE + " PIECES LE POINT.", x, y, mc, cw) + 3;
            y = wrap("LE NIVEAU 1 COUTE 1 POINT, LE NIVEAU 2 EN COUTE 2, ETC. LES BONUS SONT PERMANENTS.", x, y, mc, cg) + 5;
            for (int i = 0; i < 8; i++) {
                text(RN[i], x, y, cw);
                rtext(RD[i], W - 5, y, cg);
                y += 9;
            }
        } else {
            y = wrap("COMBINE TES SORTS POUR FAIRE PLUS DE DEGATS :", x, y, mc, cw) + 5;
            y = wrap("GIVRE + FOUDRE : LES ENNEMIS RALENTIS SUBISSENT +50% DE FOUDRE.", x, y, mc, 0xFF7FE0FF) + 5;
            y = wrap("GAZ + FEU : LES ENNEMIS DANS LE GAZ SUBISSENT +50% D'EXPLOSION.", x, y, mc, 0xFF4CC04C) + 5;
            y = wrap("SATELLITE + VITESSE : FONCE DANS LES GROUPES POUR LES BROYER.", x, y, mc, 0xFFFFC62E) + 5;
            wrap("ARCANE NIV 3 ET 5 : TIRE 2 PUIS 3 PROJECTILES.", x, y, mc, 0xFFB58CFF);
        }
        if (button("< PREC", 4, H - 18, 50, 14, 0xFF2D2360, 0xFF8A70E0, 0xFFFFFFFF)) wikiPage = (wikiPage + 4) % 5;
        if (button("SUIV >", W - 54, H - 18, 50, 14, 0xFF2D2360, 0xFF8A70E0, 0xFFFFFFFF)) wikiPage = (wikiPage + 1) % 5;
    }

    private void drawOpts() {
        header("PARAMETRES");
        int y = 36;
        if (button("JOYSTICK VISIBLE : " + (stick ? "OUI" : "NON"), 6, y, W - 12, 18, 0xFF241C4A, 0xFF8A70E0, 0xFFFFFFFF)) {
            stick = !stick;
            save();
        }
        y += 22;
        if (button("SECOUSSES ECRAN : " + (shake ? "OUI" : "NON"), 6, y, W - 12, 18, 0xFF241C4A, 0xFF8A70E0, 0xFFFFFFFF)) {
            shake = !shake;
            save();
        }
        y += 22;
        if (button(confirmReset ? "TOUCHE ENCORE POUR CONFIRMER" : "EFFACER LA SAUVEGARDE", 6, y, W - 12, 18, 0xFF4A1C1C, 0xFFFF5A5A, 0xFFFFFFFF)) {
            if (confirmReset) {
                prefs.edit().clear().apply();
                load();
                say("SAUVEGARDE EFFACEE");
                confirmReset = false;
            } else {
                confirmReset = true;
            }
        }
        y += 30;
        ctext("MAGIC MINEDISCOVER", W / 2, y, 1, 0xFFFFC62E);
        ctext("VERSION " + versionName(), W / 2, y + 9, 1, 0xFFB0A8D8);
    }

    private String versionName() {
        Context c = getContext();
        return c instanceof MainActivity ? ((MainActivity) c).versionLabel() : "TEST";
    }

    // ------------------------------------------------------------------ dessin de la partie

    private static int hash(int x, int y) {
        int h = x * 73856093 ^ y * 19349663;
        h ^= h >>> 13;
        h *= 0x5bd1e995;
        h ^= h >>> 15;
        return h;
    }

    private void drawGame() {
        float camX = px - W / 2f, camY = py - H / 2f;
        if (shake && shakeT > 0 && state == PLAY) {
            camX += rnd.nextInt(3) - 1;
            camY += rnd.nextInt(3) - 1;
        }
        int cx = (int) Math.floor(camX), cy = (int) Math.floor(camY);
        bc.drawColor(0xFF1B2A24);
        int gx0 = (int) Math.floor(cx / 16f), gy0 = (int) Math.floor(cy / 16f);
        for (int gy = gy0; gy <= gy0 + H / 16 + 1; gy++) {
            for (int gx = gx0; gx <= gx0 + W / 16 + 1; gx++) {
                int h = hash(gx, gy);
                int sx = gx * 16 - cx + (h & 7), sy = gy * 16 - cy + ((h >> 3) & 7), k = (h >> 6) & 7;
                if (k == 0) rect(sx, sy, sx + 2, sy + 1, 0xFF2E4A38);
                else if (k == 1) rect(sx, sy, sx + 1, sy + 2, 0xFF3A6044);
                else if (k == 2) rect(sx, sy, sx + 3, sy + 2, 0xFF27332F);
                else if (k == 3) rect(sx, sy, sx + 1, sy + 1, 0xFF4A3A8A);
            }
        }
        // nuages de gaz
        for (int i = 0; i < clouds.size(); i++) {
            float[] c = clouds.get(i);
            int r = (int) c[2], ox = (int) c[0] - cx, oy = (int) c[1] - cy, ph = (int) (t * 6);
            for (int y = -r; y <= r; y += 2) {
                for (int x = -r; x <= r; x += 2) {
                    if (x * x + y * y <= r * r && ((x + y) / 2 + ph + i) % 3 != 0) {
                        rect(ox + x, oy + y, ox + x + 1, oy + y + 1, c[3] < 1 ? 0xFF2A7A2A : 0xFF4CC04C);
                    }
                }
            }
        }
        // butin
        for (int i = 0; i < picks.size(); i++) {
            float[] k = picks.get(i);
            int x = (int) k[0] - cx, y = (int) k[1] - cy, ty = (int) k[2];
            if (x < -8 || y < -8 || x > W + 8 || y > H + 8) continue;
            if (ty == 0) {
                rect(x - 1, y - 1, x + 2, y + 2, 0xFF2AA8E0);
                rect(x, y, x + 1, y + 1, 0xFFFFFFFF);
            } else {
                img(ty == 1 ? iCoin : ty == 2 ? iGem : iHeart, x - 4, y - 4);
            }
        }
        // ennemis
        for (int i = 0; i < enemies.size(); i++) {
            float[] e = enemies.get(i);
            int ty = (int) e[3];
            Bitmap b = ebmp[ty];
            int x = (int) e[0] - cx - b.getWidth() / 2, y = (int) e[1] - cy - b.getHeight() / 2;
            if (x < -16 || y < -16 || x > W || y > H) continue;
            img(b, x, y);
            if (e[6] > 0) rect(x + 1, y + 1, x + b.getWidth() - 1, y + b.getHeight() - 1, 0xFFFFFFFF);
            if (e[4] > 0) rect(x, y + b.getHeight(), x + b.getWidth(), y + b.getHeight() + 1, 0xFF7FE0FF);
            if (ty == 4) {
                float max = EHP[4] * (1 + time / 90f);
                rect(x, y - 3, x + 16, y - 1, 0xFF401010);
                rect(x, y - 3, x + Math.max(0, Math.min(16, 16 * e[2] / max)), y - 1, 0xFFFF5A5A);
            }
        }
        // joueur
        int sx = (int) px - cx, sy = (int) py - cy;
        if (inv <= 0 || ((int) (t * 14)) % 2 == 0 || state != PLAY) img(wiz[sel], sx - 8, sy - 8);
        int ns = sp[SAT];
        for (int k = 0; k < ns; k++) {
            double a = satA + k * Math.PI * 2 / ns;
            int ox = sx + (int) (Math.cos(a) * 24), oy = sy + (int) (Math.sin(a) * 24);
            rect(ox - 2, oy - 1, ox + 2, oy + 1, 0xFFFFC62E);
            rect(ox - 1, oy - 2, ox + 1, oy + 2, 0xFFFFC62E);
            rect(ox - 1, oy - 1, ox + 1, oy + 1, 0xFFFFFFFF);
        }
        // projectiles
        for (int i = 0; i < shots.size(); i++) {
            float[] s = shots.get(i);
            int x = (int) s[0] - cx, y = (int) s[1] - cy;
            if (s[5] == 1) {
                rect(x - 2, y - 2, x + 2, y + 2, 0xFFF08A24);
                rect(x - 1, y - 1, x + 1, y + 1, 0xFFFFEE9A);
            } else {
                rect(x - 1, y - 1, x + 1, y + 1, 0xFFB58CFF);
                rect(x, y, x + 1, y + 1, 0xFFFFFFFF);
            }
        }
        // effets
        for (int i = 0; i < fx.size(); i++) {
            float[] f = fx.get(i);
            int x = (int) f[1] - cx, y = (int) f[2] - cy, col = SPC[(int) f[5]];
            if (f[0] == 0) {
                float r = f[3] * (1 - f[4] / 0.3f * 0.6f);
                ring(x, y, r, col);
                ring(x, y, r * 0.7f, col);
            } else {
                int zx = x;
                for (int yy = y - 44; yy < y; yy += 4) {
                    int nx = x + ((hash(yy, i) & 7) - 3);
                    rect(Math.min(zx, nx), yy, Math.max(zx, nx) + 1, yy + 1, col);
                    rect(nx, yy, nx + 1, yy + 4, 0xFFFFFFFF);
                    zx = nx;
                }
            }
        }
        // joystick
        if (state == PLAY && touching && stick) {
            ring(ax, ay, 12, 0xFF8A70E0);
            rect(tx - 2, ty - 2, tx + 2, ty + 2, 0xFFFFFFFF);
        }
        drawHud();
        if (state == LVLUP) drawLevelUp();
        else if (state == PAUSE) drawPause();
        else if (state == OVER) drawOver();
    }

    private void drawHud() {
        rect(2, 2, W - 20, 8, 0xFF101020);
        rect(3, 3, 3 + (W - 24) * Math.max(0, hp) / maxHp, 7, 0xFFFF5A5A);
        rect(2, 9, W - 20, 12, 0xFF101020);
        rect(3, 10, 3 + (W - 24) * Math.min(1f, xp / (float) need()), 11, 0xFF2AA8E0);
        panel(W - 17, 2, 15, 15, 0xFF241C4A, 0xFF8A70E0);
        rect(W - 12, 6, W - 10, 13, 0xFFFFFFFF);
        rect(W - 8, 6, W - 6, 13, 0xFFFFFFFF);
        text("NIV " + level, 3, 15, 0xFFFFFFFF);
        ctext(clock((int) time), W / 2, 15, 1, 0xFFFFEE9A);
        img(iCoin, 3, 23);
        text(String.valueOf(runCoins), 13, 25, 0xFFFFEE9A);
        if (potions > 0) {
            img(iPotion, 3, 33);
            text(String.valueOf(potions), 13, 35, 0xFFFF9A9A);
        }
        rtext(kills + " TUES", W - 20, 15, 0xFFE8E8FF);
    }

    private void drawLevelUp() {
        int h = 30 + nChoice * 38, y = (H - h) / 2;
        panel(6, y, W - 12, h, 0xFF14122B, 0xFFFFC62E);
        ctext("NIVEAU " + level + " !", W / 2, y + 6, 2, 0xFFFFC62E);
        ctext("CHOISIS UN POUVOIR", W / 2, y + 20, 1, 0xFFE8E8FF);
        for (int i = 0; i < nChoice; i++) {
            int c = choice[i], cy = y + 30 + i * 38;
            panel(10, cy, W - 20, 34, 0xFF2D2360, SPC[c]);
            rect(14, cy + 5, 20, cy + 11, SPC[c]);
            text(SPN[c], 24, cy + 5, 0xFFFFFFFF);
            rtext(sp[c] == 0 ? "NOUVEAU" : "NIV " + (sp[c] + 1), W - 14, cy + 5, 0xFFFFC62E);
            wrap(SPD[c], 14, cy + 15, 28, 0xFFB0A8D8);
            if (hit(10, cy, W - 20, 34)) {
                sp[c]++;
                pending--;
                if (pending > 0) rollChoices();
                else state = PLAY;
                return;
            }
        }
    }

    private void drawPause() {
        int y = H / 2 - 40;
        panel(14, y, W - 28, 80, 0xFF14122B, 0xFF8A70E0);
        ctext("PAUSE", W / 2, y + 8, 2, 0xFFFFFFFF);
        if (button("REPRENDRE", 22, y + 26, W - 44, 20, 0xFF1F6A3A, 0xFF4CC04C, 0xFFFFFFFF)) state = PLAY;
        else if (button("ABANDONNER", 22, y + 52, W - 44, 20, 0xFF4A1C1C, 0xFFFF5A5A, 0xFFFFFFFF)) endRun();
    }

    private void drawOver() {
        int y = H / 2 - 62;
        panel(10, y, W - 20, 124, 0xFF14122B, 0xFFFF5A5A);
        ctext("FIN DE PARTIE", W / 2, y + 8, 2, 0xFFFF5A5A);
        text("TEMPS", 18, y + 30, 0xFFB0A8D8);
        rtext(clock((int) time), W - 18, y + 30, 0xFFFFFFFF);
        text("NIVEAU", 18, y + 41, 0xFFB0A8D8);
        rtext(String.valueOf(level), W - 18, y + 41, 0xFFFFFFFF);
        text("ENNEMIS TUES", 18, y + 52, 0xFFB0A8D8);
        rtext(String.valueOf(kills), W - 18, y + 52, 0xFFFFFFFF);
        text("PIECES", 18, y + 63, 0xFFB0A8D8);
        rtext("+" + earned, W - 18, y + 63, 0xFFFFEE9A);
        text("GEMMES", 18, y + 74, 0xFFB0A8D8);
        rtext("+" + runGems, W - 18, y + 74, 0xFF7FE0FF);
        if ((int) time >= bestTime && time > 1) ctext("NOUVEAU RECORD !", W / 2, y + 86, 1, 0xFFFFC62E);
        if (button("CONTINUER", 22, y + 98, W - 44, 20, 0xFF2D2360, 0xFFFFC62E, 0xFFFFFFFF)) state = HOME;
    }
}
