package com.magicminediscover.game;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.RectF;
import android.view.MotionEvent;
import android.view.View;

import java.util.Arrays;

/** Magic MineDiscover : boucle du jeu, commandes tactiles et tous les ecrans. */
public class GameView extends View {
    static final int HOME = 0, REALMS = 1, SHOP = 2, LAB = 3, CHARS = 4, WIKI = 5, OPTS = 6, PLAY = 7;
    static final float VW = 720f;
    private static final String[] WIKI_TAB = {"Guide", "Sorts", "Fusions", "Bestiaire", "Reliques"};
    private static final String[] QUALITY = {"Auto", "Haute", "Basse"};

    float VH = 1400f, sc = 1f;
    final Assets as;
    final Save sv;
    final Audio au;
    final Game g;
    final Render rd;
    final Ui ui;

    int screen = HOME;
    boolean paused;
    private float time, fadeT, scroll, maxScroll, toastT;
    private String toast = "";
    private int tab, sel = -1, wikiTab, viewCls, pickSlot = -1;
    private boolean confirmReset;
    private boolean down, moved, pendingTap, joyOn;
    private float downX, downY, lastY, curX, curY, tapX, tapY, joyAX, joyAY;
    volatile boolean updateAvailable;
    private float fpsAcc, fps = 60, slowT;
    private int fpsN;
    private boolean autoLow;
    private long last;
    private int clockS = -1;
    private String clockTxt = "00:00";
    private final Paint pb = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final Rect src = new Rect();
    private final RectF dst = new RectF();
    private final Bitmap[] icSp = new Bitmap[Data.N_SPELL], icPa = new Bitmap[Data.N_PASSIVE];
    private Bitmap icCoin, icSkull, icSun, icMoon, icPotion;
    private String crash;
    private int lastState = -1;
    private float stateT;

    public GameView(Context c) {
        super(c);
        as = new Assets(c.getAssets());
        sv = new Save(c.getSharedPreferences("magicminediscover", Context.MODE_PRIVATE));
        au = new Audio(c.getAssets());
        g = new Game(sv, au);
        rd = new Render(as);
        ui = new Ui(as);
        viewCls = sv.cls;
        for (int i = 0; i < Data.N_SPELL; i++) icSp[i] = as.get("ico/sp" + i);
        for (int i = 0; i < Data.N_PASSIVE; i++) icPa[i] = as.get("ico/pa" + i);
        icCoin = as.get("ico/ui_coin");
        icSkull = as.get("ico/ui_skull");
        icSun = as.get("ico/ui_sun");
        icMoon = as.get("ico/ui_moon");
        icPotion = as.get("ico/ui_potion");
        applySettings();
        au.music(0);
    }

    private void applySettings() {
        au.soundOn = sv.sound;
        au.musicOn = sv.music;
        au.refresh();
        boolean low = sv.quality == 2 || (sv.quality == 0 && autoLow);
        rd.quality = low ? 2 : 1;
        g.ps.cap = low ? 320 : Particles.MAX;
    }

    // ------------------------------------------------------------------ systeme

    @Override
    protected void onSizeChanged(int w, int h, int ow, int oh) {
        if (w <= 0 || h <= 0) return;
        sc = w / VW;
        VH = h / sc;
        g.viewW = VW;
        g.viewH = VH;
    }

    void onAppPause() {
        if (screen == PLAY && g.state == Game.RUN) paused = true;
        joyOn = false;
        down = false;
        last = 0;
        au.pause();
    }

    void onAppResume() {
        au.resume();
    }

    void onAppDestroy() {
        au.release();
    }

    /** Touche retour : true si le jeu l'a geree. */
    boolean onBack() {
        if (screen == HOME) return false;
        if (screen == PLAY) {
            if (g.state == Game.DEAD) go(HOME);
            else if (g.state == Game.RUN) paused = !paused;
        } else if (pickSlot >= 0) {
            pickSlot = -1;
        } else {
            go(HOME);
        }
        return true;
    }

    private void go(int s) {
        screen = s;
        fadeT = 0.22f;
        scroll = 0;
        sel = -1;
        pickSlot = -1;
        confirmReset = false;
        paused = false;
        au.music(s == PLAY ? 1 : 0);
    }

    private void say(String s) {
        toast = s;
        toastT = 1.8f;
    }

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        float x = e.getX() / sc, y = e.getY() / sc;
        int a = e.getActionMasked();
        boolean playing = screen == PLAY && !paused && g.state == Game.RUN;
        if (a == MotionEvent.ACTION_DOWN) {
            down = true;
            moved = false;
            downX = curX = x;
            downY = lastY = curY = y;
            if (playing) {
                if (x > VW - 120 && y < 140) {
                    paused = true;
                    au.play(Audio.CLICK, 0.6f);
                } else {
                    joyOn = true;
                    joyAX = x;
                    joyAY = y;
                }
            }
        } else if (a == MotionEvent.ACTION_MOVE) {
            curX = x;
            curY = y;
            if (!joyOn) {
                if (Math.abs(y - downY) > 14 || Math.abs(x - downX) > 14) moved = true;
                if (moved) scroll -= y - lastY;
                lastY = y;
            }
        } else if (a == MotionEvent.ACTION_UP || a == MotionEvent.ACTION_CANCEL) {
            if (down && !moved && !joyOn && a == MotionEvent.ACTION_UP) {
                pendingTap = true;
                tapX = x;
                tapY = y;
            }
            down = false;
            joyOn = false;
        }
        return true;
    }

    @Override
    protected void onDraw(Canvas canvas) {
        long now = System.nanoTime();
        float dt = last == 0 ? 0.016f : Math.min(0.05f, (now - last) / 1e9f);
        last = now;
        int count = canvas.save();
        try {
            if (crash == null) frame(canvas, dt);
        } catch (Throwable e) {
            crash = describe(e);
        } finally {
            canvas.restoreToCount(count);
        }
        if (crash != null) crashScreen(canvas);
        postInvalidateOnAnimation();
    }

    /** Resume d'une erreur inattendue, pour pouvoir l'afficher au lieu de fermer le jeu. */
    private static String describe(Throwable e) {
        StringBuilder b = new StringBuilder(String.valueOf(e));
        StackTraceElement[] st = e.getStackTrace();
        for (int i = 0; i < st.length && i < 7; i++) {
            b.append('\n').append(st[i].getFileName()).append(':').append(st[i].getLineNumber()).append(' ').append(st[i].getMethodName());
        }
        return b.toString();
    }

    /** Ecran de secours : montre l'erreur (a m'envoyer en capture) et repart de l'accueil au toucher. */
    private void crashScreen(Canvas canvas) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        canvas.drawColor(0xFF15181B);
        float u = getWidth() / 720f;
        p.setColor(0xFFE05454);
        p.setTextSize(40 * u);
        canvas.drawText("Oups, une erreur est survenue", 30 * u, 120 * u, p);
        p.setColor(0xFFE2E2DC);
        p.setTextSize(22 * u);
        float y = 190 * u;
        for (String line : crash.split("\n")) {
            for (int i = 0; i < line.length(); i += 58) {
                canvas.drawText(line.substring(i, Math.min(line.length(), i + 58)), 30 * u, y, p);
                y += 30 * u;
            }
        }
        p.setColor(0xFF30BE9A);
        p.setTextSize(30 * u);
        canvas.drawText("Fais une capture d'écran, puis touche pour continuer.", 30 * u, y + 50 * u, p);
        if (pendingTap) {
            pendingTap = false;
            crash = null;
            paused = false;
            joyOn = false;
            screen = HOME;
            au.music(0);
        }
    }

    /** Avance le jeu de dt secondes et dessine une image. */
    void frame(Canvas canvas, float dt) {
        time += dt;
        fpsAcc += dt;
        fpsN++;
        if (fpsAcc >= 0.5f) {
            fps = fpsN / fpsAcc;
            fpsAcc = 0;
            fpsN = 0;
            if (screen == PLAY && !paused && fps < 34) slowT += 0.5f;
            else slowT = Math.max(0, slowT - 0.25f);
            if (slowT > 4 && !autoLow) {
                autoLow = true;
                applySettings();
            }
        }
        if (toastT > 0) toastT -= dt;
        boolean playing = screen == PLAY && !paused && g.state == Game.RUN;
        if (playing) {
            if (joyOn) {
                float dx = curX - joyAX, dy = curY - joyAY, d = (float) Math.sqrt(dx * dx + dy * dy);
                if (d > 70) {
                    joyAX = curX - dx / d * 70;
                    joyAY = curY - dy / d * 70;
                    d = 70;
                    dx = curX - joyAX;
                    dy = curY - joyAY;
                }
                if (d > 6) {
                    float m = Math.min(1f, d / 46f);
                    g.joyX = dx / d * m;
                    g.joyY = dy / d * m;
                } else {
                    g.joyX = g.joyY = 0;
                }
            } else {
                g.joyX = g.joyY = 0;
            }
            g.update(dt);
        }
        canvas.save();
        canvas.scale(sc, sc);
        ui.begin(canvas, time);
        ui.tap = pendingTap;
        ui.tapX = tapX;
        ui.tapY = tapY;
        pendingTap = false;
        switch (screen) {
            case HOME: home(); break;
            case REALMS: realms(); break;
            case SHOP: shop(); break;
            case LAB: lab(); break;
            case CHARS: chars(); break;
            case WIKI: wiki(); break;
            case OPTS: opts(); break;
            default: play(canvas); break;
        }
        if (toastT > 0) {
            float a = Math.min(1f, toastT * 3);
            float w = ui.width(toast, 30, Ui.BOLD) + 60;
            ui.round((VW - w) / 2, VH * 0.5f - 34, w, 68, 12, Pal.alpha(Ui.INK, 0.92f * a));
            ui.rough((VW - w) / 2, VH * 0.5f - 34, w, 68, Pal.alpha(Ui.GOLD, a), 3);
            ui.text(toast, VW / 2, VH * 0.5f + 11, 30, Pal.alpha(Ui.WHITE, a), Ui.CENTER, Ui.BOLD);
        }
        if (fadeT > 0) {
            fadeT -= dt;
            ui.fill(0, 0, VW, VH, Pal.alpha(Ui.INK, Math.max(0f, fadeT / 0.22f)));
        }
        canvas.restore();
        if (ui.clicked) au.play(Audio.CLICK, 0.6f);
    }

    // ------------------------------------------------------------------ outils d'ecran

    private void backdrop(float dark) {
        rd.floor(ui.c, sv.realm, time * 14, time * 9, VW, VH);
        ui.fill(0, 0, VW, VH, Pal.alpha(Ui.INK, dark));
        dst.set(0, 0, VW, VH);
        pb.setAlpha(255);
        ui.c.drawBitmap(as.vignette, null, dst, pb);
    }

    private void header(String title) {
        backdrop(0.62f);
        ui.fill(0, 0, VW, 112, Pal.alpha(Ui.INK, 0.7f));
        ui.line(0, 112, VW, 112, Ui.PALE, 2.5f);
        ui.icon("ui_back", 54, 58, 56);
        if (ui.hit(0, 0, 120, 112)) go(HOME);
        ui.textO(title, 124, 78, 58, Ui.WHITE, Ui.LEFT, Ui.TITLE);
        ui.icon("ui_coin", VW - 40, 34, 36);
        ui.text(String.valueOf(sv.coins), VW - 66, 46, 30, Ui.GOLD, Ui.RIGHT, Ui.BOLD);
        ui.icon("ui_gem", VW - 40, 80, 36);
        ui.text(String.valueOf(sv.gems), VW - 66, 92, 30, 0xFF7CE8D4, Ui.RIGHT, Ui.BOLD);
    }

    /** Prix centre : pieces si positif, gemmes si negatif. */
    private void price(int p, float cx, float cy, float size, boolean ok) {
        String s = String.valueOf(Math.abs(p));
        float w = ui.width(s, size, Ui.BOLD) + size * 1.2f;
        ui.icon(p < 0 ? "ui_gem" : "ui_coin", cx - w / 2 + size * 0.5f, cy, size);
        ui.text(s, cx - w / 2 + size * 1.2f, cy + size * 0.34f, size, ok ? Ui.WHITE : Ui.RED, Ui.LEFT, Ui.BOLD);
    }

    private boolean canPay(int p) {
        return p < 0 ? sv.gems >= -p : sv.coins >= p;
    }

    private boolean pay(int p) {
        if (!canPay(p)) {
            say(p < 0 ? "Pas assez de gemmes" : "Pas assez de pièces");
            au.play(Audio.ERROR);
            return false;
        }
        if (p < 0) sv.gems += p;
        else sv.coins -= p;
        au.play(Audio.BUY);
        return true;
    }

    private void endScroll(float contentBottom, float viewBottom) {
        ui.scrollEnd();
        maxScroll = Math.max(0, contentBottom - viewBottom);
        if (scroll > maxScroll) scroll = maxScroll;
        if (scroll < 0) scroll = 0;
    }

    private void frame0(Bitmap sheet, float cx, float bottom, float size, float anchor, float alpha) {
        int fw = sheet.getWidth() / 4, fh = sheet.getHeight();
        src.set(0, 0, fw, fh);
        dst.set(cx - size / 2, bottom - size * anchor, cx + size / 2, bottom + size * (1 - anchor));
        pb.setAlpha((int) (255 * alpha));
        ui.c.drawBitmap(sheet, src, dst, pb);
    }

    // ------------------------------------------------------------------ accueil

    private void home() {
        backdrop(0.42f);
        Canvas c = ui.c;
        ui.icon("ui_coin", 46, 50, 46);
        ui.textO(String.valueOf(sv.coins), 80, 63, 36, Ui.GOLD, Ui.LEFT, Ui.BOLD);
        ui.icon("ui_gem", 46, 104, 46);
        ui.textO(String.valueOf(sv.gems), 80, 117, 36, 0xFF7CE8D4, Ui.LEFT, Ui.BOLD);
        ui.icon("ui_gear", VW - 56, 56, 64);
        if (ui.hit(VW - 112, 0, 112, 112)) go(OPTS);

        ui.textO("Magic", VW / 2, 196, 96, Ui.WHITE, Ui.CENTER, Ui.TITLE);
        ui.textO("MineDiscover", VW / 2, 278, 96, Data.CLASS_COL[sv.cls], Ui.CENTER, Ui.TITLE);
        float playY = VH - 340;
        float top = 300;
        if (updateAvailable) {
            if (ui.button("Mise à jour disponible !", 150, 300, 420, 58, 0xFF1F6A3A, Ui.WHITE, 28)) {
                Context ctx = getContext();
                if (ctx instanceof MainActivity) ((MainActivity) ctx).openUpdate();
            }
            top = 366;
        }
        float size = Math.min(560, playY - 50 - top);
        float cx = VW / 2, cy = top + (playY - 50 - top) / 2 + (float) Math.sin(time * 1.6f) * 6;
        float feet = cy + size * (Data.ANCHOR - 0.5f);
        pb.setColorFilter(Pal.F[Pal.WHITE]);
        pb.setAlpha(120);
        c.save();
        c.scale(1f, 0.34f, cx, feet);
        c.rotate(time * 14, cx, feet);
        dst.set(cx - size * 0.56f, feet - size * 0.56f, cx + size * 0.56f, feet + size * 0.56f);
        c.drawBitmap(as.circle, null, dst, pb);
        c.restore();
        pb.setColorFilter(null);
        ui.icon(as.get("spr/p" + sv.cls), cx, cy, size, 1f);
        for (int i = 0; i < 7; i++) {
            double a = time * 0.7 + i * 0.9;
            float x = cx + (float) Math.cos(a) * size * 0.46f, y = cy + (float) Math.sin(a * 1.4 + i) * size * 0.34f;
            float s = 16 + 10 * (float) Math.sin(time * 3 + i * 2);
            ui.icon(as.star, x, y, s, 0.9f);
        }
        ui.textO(Data.CLASS[sv.cls] + "  ·  maîtrise " + Data.classLevel(sv.clsXp[sv.cls]), VW / 2, playY - 26, 30, Ui.PALE, Ui.CENTER, Ui.BOLD);

        float pulse = 0.5f + 0.5f * (float) Math.sin(time * 3);
        ui.round(40, playY, 640, 124, 14, Pal.mix(Ui.TEAL_D, Ui.TEAL, pulse * 0.6f));
        ui.rough(40, playY, 640, 124, Ui.WHITE, 4);
        ui.icon("ui_star", 150, playY + 62, 60);
        ui.icon("ui_star", VW - 150, playY + 62, 60);
        ui.textO("JOUER", VW / 2, playY + 90, 86, Ui.WHITE, Ui.CENTER, Ui.TITLE);
        if (ui.hit(40, playY, 640, 124)) {
            go(REALMS);
            return;
        }
        String[] lab = {"Boutique", "ADN", "Persos", "Wiki"};
        String[] ic = {"ui_shop", "ui_dna", "ui_hat", "ui_book"};
        int[] target = {SHOP, LAB, CHARS, WIKI};
        float rowY = VH - 196;
        for (int i = 0; i < 4; i++) {
            float x = 18 + i * 172;
            ui.panel(x, rowY, 164, 172);
            ui.icon(ic[i], x + 82, rowY + 70, 88);
            ui.text(lab[i], x + 82, rowY + 152, 28, Ui.WHITE, Ui.CENTER, Ui.BOLD);
            if (ui.hit(x, rowY, 164, 172)) {
                viewCls = sv.cls;
                go(target[i]);
            }
        }
    }

    // ------------------------------------------------------------------ royaumes

    private void realms() {
        header("Royaumes");
        float y0 = 124;
        ui.scrollBegin(y0, VH - y0, VW, scroll);
        float y = y0 + 10;
        for (int i = 0; i < Data.N_REALM; i++) {
            boolean open = i < sv.realmsOpen;
            Bitmap fl = as.small("floor/f" + i, 2);
            src.set(0, 120, fl.getWidth(), 120 + fl.getWidth() * 196 / 680);
            dst.set(20, y, 700, y + 196);
            pb.setAlpha(255);
            pb.setColorFilter(null);
            ui.c.drawBitmap(fl, src, dst, pb);
            ui.fill(20, y, 680, 196, Pal.alpha(Ui.INK, open ? 0.42f : 0.78f));
            int bt = Data.REALM_BOSS[i];
            frame0(as.enemy[bt], 590, y + 180, 200, Data.ANCHOR_BOSS, open ? 1f : 0.35f);
            ui.rough(20, y, 680, 196, i == sv.realm && open ? Ui.GOLD : Ui.PALE, 3.5f);
            ui.textO(Data.REALM[i], 42, y + 58, 52, open ? Ui.WHITE : Ui.GREY, Ui.LEFT, Ui.TITLE);
            if (open) {
                ui.text(Data.REALM_DESC[i], 44, y + 92, 23, Ui.PALE, Ui.LEFT, Ui.BODY);
                for (int k = 0; k < 5; k++) ui.icon(as.get("ico/ui_star"), 58 + k * 34, y + 124, 30, k <= i ? 1f : 0.22f);
                String rec = sv.best[i] > 0 ? "Record " + Data.clock(sv.best[i]) : "Jamais exploré";
                if (sv.bossKills[i] > 0) rec += "  ·  boss vaincu";
                ui.text(rec, 44, y + 174, 24, Ui.GOLD, Ui.LEFT, Ui.BOLD);
                if (ui.hit(20, y, 680, 196)) {
                    sv.realm = i;
                    g.start(i);
                    go(PLAY);
                }
            } else {
                ui.icon("ui_lock", 70, y + 128, 56);
                ui.wrap("Vaincs le boss du royaume précédent (il arrive à 3:00).", 110, y + 118, 380, 23, Ui.GREY, Ui.BODY);
                if (ui.hit(20, y, 680, 196)) {
                    say("Royaume verrouillé");
                    au.play(Audio.ERROR);
                }
            }
            y += 210;
        }
        endScroll(y + 10, VH);
    }

    // ------------------------------------------------------------------ boutique

    private void shop() {
        header("Boutique");
        float y0 = 124;
        ui.scrollBegin(y0, VH - y0, VW, scroll);
        float y = y0 + 12;
        ui.text("Consommables", 28, y + 34, 36, Ui.GOLD, Ui.LEFT, Ui.TITLE);
        y += 50;
        for (int i = 0; i < 2; i++) {
            ui.panel(20, y, 680, 122);
            ui.icon(i == 0 ? "ui_potion" : "ui_coin", 84, y + 61, 86);
            ui.text(i == 0 ? "Potion de résurrection" : "Sac de pièces", 146, y + 44, 30, Ui.WHITE, Ui.LEFT, Ui.BOLD);
            ui.wrap(i == 0 ? "Te ramène à la vie une fois. En stock : " + sv.potions + "/3" : "Échange 10 gemmes contre 300 pièces.", 146, y + 76, 360, 22, Ui.GREY, Ui.BODY);
            int p = i == 0 ? -15 : -10;
            ui.round(528, y + 30, 156, 62, 10, canPay(p) ? Ui.TEAL_D : Ui.PANEL2);
            ui.rough(528, y + 30, 156, 62, Ui.PALE, 2.5f);
            price(p, 606, y + 61, 30, canPay(p));
            if (ui.hit(20, y, 680, 122)) {
                if (i == 0 && sv.potions >= 3) {
                    say("3 potions maximum");
                    au.play(Audio.ERROR);
                } else if (pay(p)) {
                    if (i == 0) sv.potions++;
                    else sv.coins += 300;
                    sv.save();
                    say(i == 0 ? "Potion achetée" : "+300 pièces");
                }
            }
            y += 134;
        }
        ui.text("Reliques", 28, y + 40, 36, Ui.GOLD, Ui.LEFT, Ui.TITLE);
        ui.text("À équiper dans l'écran Persos", VW - 28, y + 38, 22, Ui.GREY, Ui.RIGHT, Ui.BODY);
        y += 56;
        for (int i = 0; i < Data.N_RELIC; i++) {
            boolean own = sv.hasRelic(i);
            int p = Data.RELIC_PRICE[i];
            ui.panel(20, y, 680, 122, Ui.PANEL, own ? Ui.GOLD : Ui.PALE);
            ui.icon(as.get("ico/re" + i), 84, y + 61, 88, own || p != 0 ? 1f : 0.35f);
            ui.text(Data.RELIC[i], 146, y + 44, 30, Ui.WHITE, Ui.LEFT, Ui.BOLD);
            ui.wrap(Data.RELIC_DESC[i], 146, y + 76, 370, 22, Ui.GREY, Ui.BODY);
            if (own) {
                ui.icon("ui_check", 606, y + 61, 52);
            } else if (p == 0) {
                int realm = 0;
                for (int r = 0; r < Data.N_REALM; r++) if (Data.REALM_RELIC[r] == i) realm = r;
                ui.text("Butin du boss", 606, y + 52, 21, Ui.GREY, Ui.CENTER, Ui.BODY);
                ui.wrap(Data.REALM[realm], 530, y + 82, 160, 20, Ui.GREY, Ui.BODY);
            } else {
                ui.round(528, y + 30, 156, 62, 10, canPay(p) ? Ui.TEAL_D : Ui.PANEL2);
                ui.rough(528, y + 30, 156, 62, Ui.PALE, 2.5f);
                price(p, 606, y + 61, 30, canPay(p));
                if (ui.hit(20, y, 680, 122) && pay(p)) {
                    sv.relics |= 1 << i;
                    for (int k = 0; k < Data.RELIC_SLOTS; k++) {
                        if (sv.equip[k] < 0) {
                            sv.equip[k] = i;
                            break;
                        }
                    }
                    sv.save();
                    say(Data.RELIC[i] + " obtenue !");
                }
            }
            y += 134;
        }
        endScroll(y + 10, VH);
    }

    // ------------------------------------------------------------------ recherche ADN

    private boolean talentOpen(int i) {
        int r = Data.TALENT_REQ[i];
        return r < 0 || sv.talent[r] > 0;
    }

    private void lab() {
        header("Recherche ADN");
        ui.panel(20, 126, 680, 94);
        ui.icon("ui_dna", 68, 173, 64);
        ui.text("Points ADN : " + sv.adn, 112, 186, 34, Ui.GREEN, Ui.LEFT, Ui.BOLD);
        ui.round(420, 142, 268, 62, 10, canPay(Data.ADN_PRICE) ? Ui.TEAL_D : Ui.PANEL2);
        ui.rough(420, 142, 268, 62, Ui.PALE, 2.5f);
        ui.text("+1 point", 436, 184, 28, Ui.WHITE, Ui.LEFT, Ui.BOLD);
        price(Data.ADN_PRICE, 626, 173, 28, canPay(Data.ADN_PRICE));
        if (ui.hit(420, 142, 268, 62) && pay(Data.ADN_PRICE)) {
            sv.adn++;
            sv.save();
        }
        for (int i = 0; i < 4; i++) {
            float x = 20 + i * 171;
            ui.round(x, 232, 166, 58, 10, i == tab ? Ui.TEAL_D : Ui.PANEL);
            ui.rough(x, 232, 166, 58, i == tab ? Ui.WHITE : Ui.DIM, 2.5f);
            ui.text(Data.TAB[i], x + 83, 270, 25, i == tab ? Ui.WHITE : Ui.GREY, Ui.CENTER, Ui.BOLD);
            if (ui.hit(x, 232, 166, 58)) {
                tab = i;
                sel = -1;
                scroll = 0;
            }
        }
        int[] nodes = Data.TAB_NODES[tab];
        float y0 = 300, vh = VH - 264 - y0;
        ui.scrollBegin(y0, vh, VW, scroll);
        float[] nx = new float[nodes.length], ny = new float[nodes.length];
        for (int k = 0; k < nodes.length; k++) {
            nx[k] = 190 + (k % 2) * 340;
            ny[k] = y0 + 84 + (k / 2) * 164 + (k % 2) * 44;
        }
        for (int k = 0; k < nodes.length; k++) {
            int req = Data.TALENT_REQ[nodes[k]];
            for (int q = 0; q < nodes.length; q++) {
                if (nodes[q] == req) ui.line(nx[q], ny[q], nx[k], ny[k], talentOpen(nodes[k]) ? Ui.PALE : Ui.DIM, 4);
            }
        }
        for (int k = 0; k < nodes.length; k++) {
            int i = nodes[k], rank = sv.talent[i], max = Data.TALENT_MAX[i];
            boolean open = talentOpen(i), full = rank >= max;
            ui.circle(nx[k], ny[k], 54, i == sel ? Ui.TEAL_D : Ui.PANEL2);
            ui.ring(nx[k], ny[k], 54, full ? Ui.GOLD : open ? Ui.PALE : Ui.DIM, i == sel ? 5 : 3);
            ui.icon(as.get("ico/" + Data.TALENT_ICO[i]), nx[k], ny[k], 74, open ? 1f : 0.3f);
            if (!open) ui.icon("ui_lock", nx[k] + 34, ny[k] + 30, 34);
            float pw = max * 11f - 3;
            ui.pips(nx[k] - pw / 2, ny[k] + 60, rank, max, full ? Ui.GOLD : Ui.GREEN, 8);
            ui.text(Data.TALENT[i], nx[k], ny[k] + 96, 22, open ? Ui.WHITE : Ui.GREY, Ui.CENTER, Ui.BOLD);
            if (ui.hit(nx[k] - 80, ny[k] - 60, 160, 160)) sel = i;
        }
        endScroll(ny[nodes.length - 1] + 120, y0 + vh);
        float py = VH - 256;
        ui.panel(20, py, 680, 240);
        if (sel < 0) {
            ui.wrap("Touche un talent pour le voir. Les points ADN s'achètent avec tes pièces et les bonus sont permanents.", 44, py + 62, 630, 26, Ui.GREY, Ui.BODY);
        } else {
            int rank = sv.talent[sel], max = Data.TALENT_MAX[sel], cost = Data.talentCost(sel, rank);
            boolean open = talentOpen(sel), full = rank >= max;
            ui.icon(as.get("ico/" + Data.TALENT_ICO[sel]), 76, py + 64, 88, 1f);
            ui.text(Data.TALENT[sel], 134, py + 50, 34, Ui.WHITE, Ui.LEFT, Ui.BOLD);
            ui.text("Rang " + rank + "/" + max, 676, py + 50, 26, full ? Ui.GOLD : Ui.GREEN, Ui.RIGHT, Ui.BOLD);
            ui.wrap(Data.TALENT_DESC[sel], 134, py + 84, 540, 23, Ui.PALE, Ui.BODY);
            if (full) {
                ui.text("Rang maximum atteint", VW / 2, py + 204, 28, Ui.GOLD, Ui.CENTER, Ui.BOLD);
            } else if (!open) {
                ui.text("Nécessite : " + Data.TALENT[Data.TALENT_REQ[sel]], VW / 2, py + 204, 26, Ui.RED, Ui.CENTER, Ui.BOLD);
            } else if (ui.button("Rechercher  (" + cost + " ADN)", 150, py + 162, 420, 62, sv.adn >= cost ? Ui.TEAL_D : Ui.PANEL2, sv.adn >= cost ? Ui.WHITE : Ui.RED, 28)) {
                if (sv.adn >= cost) {
                    sv.adn -= cost;
                    sv.talent[sel]++;
                    sv.save();
                    au.play(Audio.BUY);
                } else {
                    say("Pas assez de points ADN");
                    au.play(Audio.ERROR);
                }
            }
        }
    }

    // ------------------------------------------------------------------ mages et reliques

    private void chars() {
        header("Personnages");
        for (int i = 0; i < Data.N_CLASS; i++) {
            float x = 16 + i * 116;
            boolean own = sv.hasClass(i);
            ui.round(x, 124, 108, 118, 10, i == viewCls ? Ui.TEAL_D : Ui.PANEL);
            ui.rough(x, 124, 108, 118, i == sv.cls ? Ui.GOLD : i == viewCls ? Ui.WHITE : Ui.DIM, 3);
            frame0(as.mage[i], x + 54, 228, 110, Data.ANCHOR, own ? 1f : 0.4f);
            if (!own) ui.icon("ui_lock", x + 84, 218, 34);
            if (ui.hit(x, 124, 108, 118)) viewCls = i;
        }
        int cl = viewCls;
        boolean own = sv.hasClass(cl);
        float y0 = 252, vh = VH - y0;
        ui.scrollBegin(y0, vh, VW, scroll);
        float y = y0 + 8;
        ui.panel(20, y, 680, 356);
        ui.icon(as.get("spr/p" + cl), 170, y + 180, 320, own ? 1f : 0.55f);
        ui.text(Data.CLASS[cl], 330, y + 60, 50, Data.CLASS_COL[cl], Ui.LEFT, Ui.TITLE);
        int lv = Data.classLevel(sv.clsXp[cl]);
        ui.text("Maîtrise " + lv + "/20", 330, y + 96, 24, Ui.GOLD, Ui.LEFT, Ui.BOLD);
        float need0 = lv * lv * 60f, need1 = (lv + 1) * (lv + 1) * 60f;
        ui.bar(330, y + 108, 340, 10, lv >= 20 ? 1f : (sv.clsXp[cl] - need0) / (need1 - need0), Ui.GOLD);
        float ty = ui.wrap(Data.CLASS_DESC[cl], 330, y + 152, 350, 23, Ui.PALE, Ui.BODY);
        int st = Data.CLASS_START[cl];
        ui.icon("sp" + st, 362, ty + 34, 60);
        ui.text("Sort de départ", 402, ty + 22, 20, Ui.GREY, Ui.LEFT, Ui.BODY);
        ui.text(Data.SPELL[st], 402, ty + 50, 25, Ui.WHITE, Ui.LEFT, Ui.BOLD);
        if (cl == sv.cls) {
            ui.text("Mage actuel", 505, y + 334, 28, Ui.GOLD, Ui.CENTER, Ui.BOLD);
        } else if (own) {
            if (ui.button("Choisir", 400, y + 284, 210, 60, Ui.TEAL_D, Ui.WHITE, 28)) {
                sv.cls = cl;
                sv.save();
            }
        } else {
            int p = Data.CLASS_PRICE[cl];
            ui.round(370, y + 284, 290, 60, 10, canPay(p) ? Ui.TEAL_D : Ui.PANEL2);
            ui.rough(370, y + 284, 290, 60, Ui.PALE, 2.5f);
            ui.text("Débloquer", 386, y + 324, 26, Ui.WHITE, Ui.LEFT, Ui.BOLD);
            price(p, 596, y + 314, 26, canPay(p));
            if (ui.hit(370, y + 284, 290, 60) && pay(p)) {
                sv.classes |= 1 << cl;
                sv.cls = cl;
                sv.save();
                say(Data.CLASS[cl] + " débloqué !");
            }
        }
        y += 370;
        // statistiques du mage affiche
        int keep = g.cls;
        g.cls = cl;
        Arrays.fill(g.pas, 0);
        g.maxHp = 0;
        g.recalc();
        ui.panel(20, y, 680, 124);
        String[] sn = {"Vie", "Dégâts", "Vitesse", "Critique", "Zone", "Recharge"};
        String[] sv2 = {String.valueOf((int) g.maxHp), "+" + Math.round((g.dmgMul - 1) * 100) + " %", String.valueOf((int) g.speed),
                Math.round(g.crit * 100) + " %", "+" + Math.round((g.areaMul - 1) * 100) + " %", "-" + Math.round((1 - g.cdMul) * 100) + " %"};
        for (int i = 0; i < 6; i++) {
            float x = 44 + (i % 3) * 222, yy = y + 46 + (i / 3) * 50;
            ui.text(sn[i], x, yy, 23, Ui.GREY, Ui.LEFT, Ui.BODY);
            ui.text(sv2[i], x + 196, yy, 25, Ui.WHITE, Ui.RIGHT, Ui.BOLD);
        }
        g.cls = keep;
        y += 138;
        ui.text("Reliques équipées", 28, y + 34, 36, Ui.GOLD, Ui.LEFT, Ui.TITLE);
        y += 48;
        for (int k = 0; k < Data.RELIC_SLOTS; k++) {
            float x = 20 + k * 230;
            int r = sv.equip[k];
            ui.panel(x, y, 220, 176, Ui.PANEL, k == pickSlot ? Ui.GOLD : Ui.PALE);
            if (r >= 0) {
                ui.icon("re" + r, x + 110, y + 68, 96);
                ui.wrap(Data.RELIC[r], x + 14, y + 138, 196, 21, Ui.WHITE, Ui.BOLD);
            } else {
                ui.text("+", x + 110, y + 100, 80, Ui.DIM, Ui.CENTER, Ui.BOLD);
                ui.text("Emplacement vide", x + 110, y + 150, 21, Ui.GREY, Ui.CENTER, Ui.BODY);
            }
            if (ui.hit(x, y, 220, 176)) pickSlot = pickSlot == k ? -1 : k;
        }
        y += 190;
        if (pickSlot >= 0) {
            ui.text("Choisis une relique pour cet emplacement", 28, y + 28, 24, Ui.PALE, Ui.LEFT, Ui.BODY);
            y += 42;
            if (sv.equip[pickSlot] >= 0) {
                if (ui.button("Retirer la relique", 20, y, 680, 58, Ui.RED_D, Ui.WHITE, 26)) {
                    sv.equip[pickSlot] = -1;
                    sv.save();
                    pickSlot = -1;
                }
                y += 70;
            }
            int shown = 0;
            for (int i = 0; i < Data.N_RELIC && pickSlot >= 0; i++) {
                if (!sv.hasRelic(i) || sv.equipped(i)) continue;
                shown++;
                ui.panel(20, y, 680, 100);
                ui.icon("re" + i, 74, y + 50, 76);
                ui.text(Data.RELIC[i], 126, y + 40, 27, Ui.WHITE, Ui.LEFT, Ui.BOLD);
                ui.wrap(Data.RELIC_DESC[i], 126, y + 70, 540, 21, Ui.GREY, Ui.BODY);
                if (ui.hit(20, y, 680, 100)) {
                    sv.equip[pickSlot] = i;
                    sv.save();
                    pickSlot = -1;
                    au.play(Audio.BUY);
                }
                y += 110;
            }
            if (shown == 0 && pickSlot >= 0) {
                ui.wrap("Aucune autre relique disponible. Achètes-en à la Boutique ou bats les boss.", 28, y + 28, 660, 23, Ui.GREY, Ui.BODY);
                y += 80;
            }
        }
        endScroll(y + 16, y0 + vh);
    }

    // ------------------------------------------------------------------ grimoire

    private void wiki() {
        header("Wiki");
        for (int i = 0; i < 5; i++) {
            float x = 14 + i * 139;
            ui.round(x, 124, 134, 56, 10, i == wikiTab ? Ui.TEAL_D : Ui.PANEL);
            ui.rough(x, 124, 134, 56, i == wikiTab ? Ui.WHITE : Ui.DIM, 2.5f);
            ui.text(WIKI_TAB[i], x + 67, 161, 24, i == wikiTab ? Ui.WHITE : Ui.GREY, Ui.CENTER, Ui.BOLD);
            if (ui.hit(x, 124, 134, 56)) {
                wikiTab = i;
                scroll = 0;
            }
        }
        float y0 = 190, vh = VH - y0;
        ui.scrollBegin(y0, vh, VW, scroll);
        float y = y0 + 10;
        if (wikiTab == 0) {
            String[] t = {"Survivre", "Tu incarnes un mage face à des vagues de monstres sans fin. Glisse le doigt n'importe où pour te déplacer : tes sorts se lancent tout seuls.",
                    "Monter en niveau", "Ramasse les cristaux d'expérience laissés par les monstres. À chaque niveau, choisis un nouveau sort, une amélioration ou un passif. Tu peux porter 6 sorts et 6 passifs, jusqu'au niveau 5.",
                    "Les huit éléments", "Feu : enflamme. Glace : ralentit et gèle. Foudre : frappe plus fort les ennemis trempés. Eau : trempe et repousse. Terre : étourdit et brise les ennemis gelés (dégâts doublés). Ombre : maudit (+25 % de dégâts subis). Lumière : critiques plus fréquents. Arcane : projectiles à tête chercheuse.",
                    "Sorts légendaires", "Deux sorts précis au niveau 3 débloquent une fusion légendaire, proposée au niveau suivant. Voir l'onglet Fusions.",
                    "Boss et royaumes", "Un boss arrive toutes les 3 minutes. Le vaincre ouvre le royaume suivant et donne une relique unique.",
                    "Événements", "Hordes, élites, coffres, sanctuaires (reste dans le cercle pour une bénédiction) et pluies de météores. La nuit, les monstres sont plus rapides mais donnent plus d'expérience. Sous la pluie, ils sont trempés.",
                    "Progression", "Les pièces servent à la Boutique, aux mages et aux points ADN. Les gemmes viennent des boss et tous les 10 niveaux."};
            for (int i = 0; i < t.length; i += 2) {
                ui.text(t[i], 28, y + 36, 38, Ui.GOLD, Ui.LEFT, Ui.TITLE);
                y = ui.wrap(t[i + 1], 28, y + 72, 664, 25, Ui.PALE, Ui.BODY) + 4;
            }
        } else if (wikiTab == 1) {
            for (int i = 0; i < Data.N_BASE; i++) {
                int el = Data.SPELL_ELEM[i];
                ui.panel(20, y, 680, 116);
                ui.icon("sp" + i, 80, y + 58, 84);
                ui.text(Data.SPELL[i], 138, y + 42, 29, Ui.WHITE, Ui.LEFT, Ui.BOLD);
                ui.text(Data.ELEM[el], 680, y + 42, 24, Data.ELEM_COL[el], Ui.RIGHT, Ui.BOLD);
                ui.wrap(Data.SPELL_DESC[i], 138, y + 72, 540, 22, Ui.GREY, Ui.BODY);
                y += 126;
            }
        } else if (wikiTab == 2) {
            for (int[] f : Data.FUSION) {
                ui.panel(20, y, 680, 168, Ui.PANEL, Ui.GOLD);
                ui.icon("sp" + f[0], 84, y + 62, 96);
                ui.text(Data.SPELL[f[0]], 146, y + 44, 30, Ui.GOLD, Ui.LEFT, Ui.BOLD);
                ui.icon("sp" + f[1], 166, y + 84, 44);
                ui.text("+", 200, y + 96, 30, Ui.WHITE, Ui.CENTER, Ui.BOLD);
                ui.icon("sp" + f[2], 234, y + 84, 44);
                ui.text(Data.SPELL[f[1]] + " + " + Data.SPELL[f[2]], 268, y + 94, 21, Ui.PALE, Ui.LEFT, Ui.BODY);
                ui.wrap(Data.SPELL_DESC[f[0]].substring(12), 146, y + 132, 540, 21, Ui.GREY, Ui.BODY);
                y += 178;
            }
        } else if (wikiTab == 3) {
            for (int i = 0; i < Data.N_ENEMY + Data.N_BOSS; i++) {
                boolean seen = sv.seen[i] > 0, bs = i >= Data.N_ENEMY;
                ui.panel(20, y, 680, 116, Ui.PANEL, bs ? Ui.RED : Ui.PALE);
                ui.round(30, y + 10, 96, 96, 8, 0xFF858B82);
                frame0(as.enemy[i], 78, y + 98, bs ? 104 : 92, bs ? Data.ANCHOR_BOSS : Data.ANCHOR, seen ? 1f : 0.35f);
                ui.text(seen ? Data.ENEMY[i] : "???", 142, y + 42, 29, seen ? Ui.WHITE : Ui.GREY, Ui.LEFT, Ui.BOLD);
                ui.text(seen ? Data.ENEMY_DESC[i] : "Pas encore rencontré.", 142, y + 72, 22, Ui.GREY, Ui.LEFT, Ui.BODY);
                if (seen) ui.text("Vaincus : " + sv.seen[i], 142, y + 100, 21, Ui.GOLD, Ui.LEFT, Ui.BODY);
                y += 126;
            }
        } else {
            for (int i = 0; i < Data.N_RELIC; i++) {
                boolean own = sv.hasRelic(i);
                ui.panel(20, y, 680, 116, Ui.PANEL, own ? Ui.GOLD : Ui.PALE);
                ui.icon(as.get("ico/re" + i), 80, y + 58, 84, own ? 1f : 0.45f);
                ui.text(Data.RELIC[i], 138, y + 42, 29, Ui.WHITE, Ui.LEFT, Ui.BOLD);
                ui.text(own ? "Possédée" : Data.RELIC_PRICE[i] == 0 ? "Butin de boss" : "Boutique", 680, y + 42, 22, own ? Ui.GOLD : Ui.GREY, Ui.RIGHT, Ui.BODY);
                ui.wrap(Data.RELIC_DESC[i], 138, y + 72, 540, 22, Ui.GREY, Ui.BODY);
                y += 126;
            }
        }
        endScroll(y + 20, y0 + vh);
    }

    // ------------------------------------------------------------------ parametres

    private boolean toggle(String label, String value, float y) {
        ui.panel(20, y, 680, 76);
        ui.text(label, 44, y + 49, 29, Ui.WHITE, Ui.LEFT, Ui.BOLD);
        ui.text(value, 676, y + 49, 29, Ui.TEAL, Ui.RIGHT, Ui.BOLD);
        return ui.hit(20, y, 680, 76);
    }

    private static String onOff(boolean b) {
        return b ? "Oui" : "Non";
    }

    private void opts() {
        header("Paramètres");
        float y = 136;
        if (toggle("Musique", onOff(sv.music), y)) sv.music = !sv.music;
        y += 86;
        if (toggle("Sons", onOff(sv.sound), y)) sv.sound = !sv.sound;
        y += 86;
        if (toggle("Joystick visible", onOff(sv.stick), y)) sv.stick = !sv.stick;
        y += 86;
        if (toggle("Chiffres de dégâts", onOff(sv.numbers), y)) sv.numbers = !sv.numbers;
        y += 86;
        if (toggle("Secousses de l'écran", onOff(sv.shake), y)) sv.shake = !sv.shake;
        y += 86;
        if (toggle("Qualité graphique", QUALITY[sv.quality], y)) sv.quality = (sv.quality + 1) % 3;
        y += 86;
        if (ui.clicked) {
            sv.save();
            applySettings();
        }
        y += 14;
        if (ui.button(confirmReset ? "Touche encore pour tout effacer" : "Effacer la sauvegarde", 20, y, 680, 72, Ui.RED_D, Ui.WHITE, 28)) {
            if (confirmReset) {
                sv.reset();
                viewCls = sv.cls;
                applySettings();
                say("Sauvegarde effacée");
                confirmReset = false;
            } else {
                confirmReset = true;
            }
        }
        y += 140;
        ui.text("Magic MineDiscover", VW / 2, y, 44, Ui.WHITE, Ui.CENTER, Ui.TITLE);
        Context ctx = getContext();
        String ver = ctx instanceof MainActivity ? ((MainActivity) ctx).versionLabel() : "test";
        ui.text("Version " + ver + "  ·  " + Math.round(fps) + " images/s", VW / 2, y + 38, 23, Ui.GREY, Ui.CENTER, Ui.BODY);
        ui.text("Polices Kalam et Caveat Brush (licence OFL)", VW / 2, y + 70, 20, Ui.DIM, Ui.CENTER, Ui.BODY);
    }

    // ------------------------------------------------------------------ partie

    private void play(Canvas canvas) {
        rd.world(canvas, g, VW, VH, time);
        hud();
        // court delai apres l'ouverture d'un panneau, pour ne pas choisir par accident en jouant
        int st = paused ? 9 : g.state;
        if (st != lastState) {
            lastState = st;
            stateT = time;
        }
        if (st != Game.RUN && time - stateT < 0.45f) ui.tap = false;
        if (g.state == Game.LEVELUP) levelUp();
        else if (g.state == Game.DEAD) over();
        else if (paused) pause();
    }

    private void hud() {
        ui.fill(0, 0, VW, 16, Pal.alpha(Ui.INK, 0.8f));
        ui.fill(0, 2, VW * Math.min(1f, g.xp / g.need()), 12, Ui.TEAL);
        ui.circle(44, 66, 21, Ui.INK);
        ui.circle(44, 66, 16, 0xFF3CC8F0);
        ui.textO(String.valueOf(g.level), 76, 80, 40, 0xFF7CE0FF, Ui.LEFT, Ui.TITLE);
        int s = (int) g.time;
        if (s != clockS) {
            clockS = s;
            clockTxt = Data.clock(s);
        }
        ui.textO(clockTxt, VW / 2, 84, 52, Ui.WHITE, Ui.CENTER, Ui.TITLE);
        ui.fill(VW - 76, 42, 15, 48, Ui.INK);
        ui.fill(VW - 48, 42, 15, 48, Ui.INK);
        ui.fill(VW - 73, 45, 9, 42, Ui.WHITE);
        ui.fill(VW - 45, 45, 9, 42, Ui.WHITE);
        ui.icon(icCoin, 38, 122, 30, 1f);
        ui.textO(String.valueOf(g.runCoins), 60, 133, 28, Ui.GOLD, Ui.LEFT, Ui.BOLD);
        ui.icon(icSkull, 38, 162, 30, 1f);
        ui.textO(String.valueOf(g.kills), 60, 173, 28, Ui.PALE, Ui.LEFT, Ui.BOLD);
        ui.icon(g.night > 0.5f ? icMoon : icSun, VW - 52, 128, 38, 1f);
        if (sv.potions + g.revives > 0) {
            ui.icon(icPotion, VW - 52, 176, 36, 1f);
            ui.textO(String.valueOf(sv.potions + g.revives), VW - 78, 187, 26, Ui.WHITE, Ui.RIGHT, Ui.BOLD);
        }
        if (g.boss != null) {
            ui.textO(Data.ENEMY[g.boss.type], VW / 2, 128, 28, Ui.WHITE, Ui.CENTER, Ui.BOLD);
            ui.bar(130, 138, 460, 14, g.boss.hp / g.boss.maxHp, Ui.RED);
        }
        int ns = 0;
        for (int i = 0; i < Data.N_SPELL; i++) if (g.sp[i] > 0) ns++;
        float step = Math.min(58f, (VW - 16) / Math.max(1, ns));
        float x = 10, y = VH - 66;
        for (int i = 0; i < Data.N_SPELL; i++) {
            if (g.sp[i] <= 0) continue;
            ui.icon(icSp[i], x + step / 2, y + 27, step - 4, 1f);
            if (i < Data.N_BASE && step >= 50) ui.pips(x + 6, y + 54, g.sp[i], Data.MAX_LV, Ui.TEAL, 6);
            x += step;
        }
        x = 10;
        for (int i = 0; i < Data.N_PASSIVE; i++) {
            if (g.pas[i] <= 0) continue;
            ui.icon(icPa[i], x + 21, y - 26, 40, 1f);
            x += 46;
        }
        if (g.bannerT > 0) {
            float a = Math.min(1f, g.bannerT * 2.5f);
            ui.textO(g.banner, VW / 2, VH * 0.27f, 46, Pal.alpha(g.bannerCol, a), Ui.CENTER, Ui.TITLE);
        }
        if (joyOn && sv.stick && g.state == Game.RUN && !paused) {
            ui.ring(joyAX, joyAY, 62, Pal.alpha(Ui.WHITE, 0.45f), 4);
            ui.circle(curX, curY, 24, Pal.alpha(Ui.WHITE, 0.6f));
        }
    }

    private void levelUp() {
        ui.fill(0, 0, VW, VH, Pal.alpha(Ui.INK, 0.72f));
        int n = g.nChoice;
        float ch = 176, total = n * (ch + 14) + 190;
        float y = Math.max(40, (VH - total) / 2);
        ui.textO("Niveau " + (g.level - g.pendingLv + 1) + " !", VW / 2, y + 70, 84, Ui.GOLD, Ui.CENTER, Ui.TITLE);
        ui.text("Choisis un pouvoir", VW / 2, y + 116, 30, Ui.PALE, Ui.CENTER, Ui.BOLD);
        y += 140;
        for (int i = 0; i < n; i++) {
            int id = g.choice[i];
            String name, desc, ico;
            int col = Ui.PALE, lv = 0, max = Data.MAX_LV;
            boolean legend = false;
            if (id < Data.N_SPELL) {
                name = Data.SPELL[id];
                lv = g.sp[id];
                desc = Data.upgradeText(id, lv + 1);
                ico = "sp" + id;
                col = Data.ELEM_COL[Data.SPELL_ELEM[id]];
                legend = id >= Data.N_BASE;
                if (legend) desc = desc.substring(12);
            } else if (id < Game.C_HEAL) {
                name = Data.PASSIVE[id - Game.C_PASSIVE];
                lv = g.pas[id - Game.C_PASSIVE];
                desc = Data.PASSIVE_DESC[id - Game.C_PASSIVE];
                ico = "pa" + (id - Game.C_PASSIVE);
            } else if (id == Game.C_HEAL) {
                name = "Repos";
                desc = "Rend 30 % de ta vie.";
                ico = "pa0";
                max = 0;
            } else {
                name = "Butin";
                desc = "+25 pièces.";
                ico = "ui_coin";
                max = 0;
            }
            ui.panel(40, y, 640, ch, Ui.PANEL, legend ? Ui.GOLD : col);
            ui.icon(ico, 116, y + ch / 2, 112);
            ui.text(name, 186, y + 50, 34, legend ? Ui.GOLD : Ui.WHITE, Ui.LEFT, Ui.BOLD);
            if (legend) ui.text("LÉGENDAIRE", 664, y + 46, 22, Ui.GOLD, Ui.RIGHT, Ui.BOLD);
            else if (max > 0 && lv == 0) ui.text("NOUVEAU", 664, y + 46, 22, Ui.GREEN, Ui.RIGHT, Ui.BOLD);
            else if (max > 0) ui.pips(664 - max * 15, y + 30, lv + 1, max, Ui.TEAL, 12);
            ui.wrap(desc, 186, y + 86, 478, 24, Ui.PALE, Ui.BODY);
            if (ui.hit(40, y, 640, ch)) {
                g.choose(i);
                return;
            }
            y += ch + 14;
        }
        if (g.rerolls > 0 && ui.button("Relancer  (" + g.rerolls + ")", 220, y + 4, 280, 60, Ui.PANEL2, Ui.WHITE, 27)) g.reroll();
    }

    private void pause() {
        ui.fill(0, 0, VW, VH, Pal.alpha(Ui.INK, 0.7f));
        float y = VH / 2 - 250;
        ui.panel(60, y, 600, 500);
        ui.textO("Pause", VW / 2, y + 86, 84, Ui.WHITE, Ui.CENTER, Ui.TITLE);
        ui.text(Data.REALM[g.realm] + "  ·  niveau " + g.level + "  ·  " + g.kills + " vaincus", VW / 2, y + 136, 25, Ui.PALE, Ui.CENTER, Ui.BODY);
        float x = 96;
        for (int i = 0; i < Data.N_SPELL && x < 600; i++) {
            if (g.sp[i] <= 0) continue;
            ui.icon("sp" + i, x + 26, y + 196, 52);
            x += 58;
        }
        if (ui.button("Reprendre", 110, y + 256, 500, 84, Ui.TEAL_D, Ui.WHITE, 36)) paused = false;
        if (ui.button("Abandonner la partie", 110, y + 362, 500, 84, Ui.RED_D, Ui.WHITE, 32)) {
            paused = false;
            g.finish();
        }
    }

    private void over() {
        ui.fill(0, 0, VW, VH, Pal.alpha(Ui.INK, 0.76f));
        float y = VH / 2 - 400;
        ui.panel(50, y, 620, 800, Ui.PANEL, g.bossKilled ? Ui.GOLD : Ui.RED);
        ui.textO(g.bossKilled ? "Royaume purifié" : "Fin de partie", VW / 2, y + 96, 78, g.bossKilled ? Ui.GOLD : Ui.RED, Ui.CENTER, Ui.TITLE);
        ui.text(Data.REALM[g.realm], VW / 2, y + 144, 28, Ui.PALE, Ui.CENTER, Ui.BOLD);
        String[] k = {"Temps survécu", "Niveau atteint", "Ennemis vaincus", "Pièces gagnées", "Gemmes gagnées"};
        String[] v = {Data.clock((int) g.time), String.valueOf(g.level), String.valueOf(g.kills), "+" + g.earned, "+" + g.runGems};
        int[] col = {Ui.WHITE, Ui.WHITE, Ui.WHITE, Ui.GOLD, 0xFF7CE8D4};
        for (int i = 0; i < 5; i++) {
            float yy = y + 220 + i * 58;
            ui.text(k[i], 96, yy, 30, Ui.GREY, Ui.LEFT, Ui.BODY);
            ui.text(v[i], 624, yy, 34, col[i], Ui.RIGHT, Ui.BOLD);
            ui.line(96, yy + 16, 624, yy + 16, Ui.DIM, 2);
        }
        float yy = y + 524;
        if (g.newRecord) {
            ui.text("Nouveau record !", VW / 2, yy, 34, Ui.GOLD, Ui.CENTER, Ui.BOLD);
            yy += 44;
        }
        if (g.relicFound) {
            int r = Data.REALM_RELIC[g.realm];
            ui.icon("re" + r, 170, yy + 14, 64);
            ui.text("Relique : " + Data.RELIC[r], 214, yy + 24, 28, Ui.GOLD, Ui.LEFT, Ui.BOLD);
        }
        if (ui.button("Rejouer", 90, y + 630, 260, 90, Ui.TEAL_D, Ui.WHITE, 36)) {
            g.start(g.realm);
            go(PLAY);
            return;
        }
        if (ui.button("Accueil", 370, y + 630, 260, 90, Ui.PANEL2, Ui.WHITE, 36)) go(HOME);
    }
}
