package com.magicminediscover.game;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.view.MotionEvent;

import javax.imageio.ImageIO;
import java.io.File;
import java.util.Random;

/** Banc d'essai hors telephone : captures d'ecran et parties automatiques. */
public class Harness {
    static GameView v;
    static Bitmap screen;
    static Canvas canvas;
    static int W = 720, H = 1600;
    static Random r = new Random(4);
    /** Vrai : le robot ne fait que choisir et diriger, c'est l'ecran de jeu qui fait avancer la partie. */
    static boolean noUpdate;
    static int arenaFrames;

    /** Bouton « Jouer avec ... » de l'ecran du choix du pouvoir. */
    static boolean sevoDrop(Game g) {
        g.sbSpell(Data.S_STORM, 6);
        return g.spEvo[Data.S_STORM] == 0;
    }

    static void tapPlayWith() {
        float vh = v.VH, py = 138 + 4 * 124 + 12, by = Math.min(vh - 96, py + 418 + Math.max(16, (vh - py - 418 - 80) / 2));
        tap(250, by + 40);
    }

    static boolean has(Game g, int kind, float minLeft) {
        for (int k = 0; k < g.ffx.size(); k++) if ((int) g.ffx.get(k)[0] == kind && g.ffx.get(k)[4] < g.ffx.get(k)[5] * minLeft) return true;
        return false;
    }

    static void frame(float dt) {
        v.frame(canvas, dt);
    }

    static void shot(String name) throws Exception {
        java.awt.Graphics2D gg = screen.im.createGraphics();
        gg.setComposite(java.awt.AlphaComposite.Src);
        gg.setColor(java.awt.Color.BLACK);
        gg.fillRect(0, 0, W, H);
        gg.dispose();
        int keep = v.g.state;
        boolean anim = v.screen != GameView.PLAY || keep != Game.RUN || v.paused;
        for (int i = 0; anim && i < 110; i++) frame(0.016f);
        frame(0.016f);
        ImageIO.write(screen.im, "png", new File("shots/" + name + ".png"));
    }

    /** Capture immediate, sans attendre la fin des animations d'apparition. */
    static void shotNow(String name, int frames) throws Exception {
        for (int i = 0; i < frames; i++) frame(0.016f);
        ImageIO.write(screen.im, "png", new File("shots/" + name + ".png"));
    }

    /** Laisse passer du vrai temps (reseau) en continuant de dessiner. */
    static void netWait(int n) throws Exception {
        for (int i = 0; i < n; i++) {
            frame(0.016f);
            Thread.sleep(10);
        }
    }

    /** Ramene le robot dans l'arene s'il en sort. */
    static void stay(Game g) {
        float dx = g.px - g.arenaX, dy = g.py - g.arenaY, d = (float) Math.sqrt(dx * dx + dy * dy);
        if (g.arena > 0 && g.arena < 4 && d > g.arenaR - 60) {
            g.px = g.arenaX + dx / d * (g.arenaR - 60);
            g.py = g.arenaY + dy / d * (g.arenaR - 60);
        }
    }

    static boolean hasChest(Game g) {
        for (int i = 0; i < g.picks.size(); i++) if (g.picks.get(i).type == Game.PK_CHEST) return true;
        return false;
    }

    static void tap(float x, float y) {
        v.onTouchEvent(new MotionEvent(MotionEvent.ACTION_DOWN, x * v.sc, y * v.sc));
        v.onTouchEvent(new MotionEvent(MotionEvent.ACTION_UP, x * v.sc, y * v.sc));
        for (int i = 0; i < 4; i++) frame(0.016f);
    }

    static void drag(float x, float y0, float y1) {
        v.onTouchEvent(new MotionEvent(MotionEvent.ACTION_DOWN, x * v.sc, y0 * v.sc));
        for (int i = 1; i <= 8; i++) v.onTouchEvent(new MotionEvent(MotionEvent.ACTION_MOVE, x * v.sc, (y0 + (y1 - y0) * i / 8f) * v.sc));
        v.onTouchEvent(new MotionEvent(MotionEvent.ACTION_UP, x * v.sc, y1 * v.sc));
        frame(0.016f);
    }

    /** Robot : esquive les ennemis, les tirs et les dangers proches, va chercher l'experience, choisit au hasard. */
    static void bot(Game g, float dt, boolean god) {
        if (g.state == Game.LEVELUP) {
            g.choose(r.nextInt(g.nChoice));
            return;
        }
        if (g.state == Game.EVOLVE) {
            g.chooseEvo(r.nextInt(3));
            return;
        }
        if (g.state == Game.CHEST) {
            g.chooseArtifact(r.nextInt(g.nArt));
            return;
        }
        float ax = 0, ay = 0;
        for (int i = 0; i < g.enemies.size(); i++) {
            Game.Enemy e = g.enemies.get(i);
            float dx = g.px - e.x, dy = g.py - e.y, d2 = dx * dx + dy * dy;
            float rng = 95 + e.r * 2;
            if (d2 < rng * rng) {
                float d = (float) Math.sqrt(d2) + 1;
                float w = (rng - d) / rng;
                ax += dx / d * w * 3;
                ay += dy / d * w * 3;
            }
        }
        for (int i = 0; i < g.eshots.size(); i++) {
            Game.EShot e = g.eshots.get(i);
            float dx = g.px - e.x, dy = g.py - 24 - e.y, d2 = dx * dx + dy * dy;
            if (d2 < 90 * 90) {
                float d = (float) Math.sqrt(d2) + 1;
                ax += -e.vy / 200f * 1.5f + dx / d;
                ay += e.vx / 200f * 1.5f + dy / d;
            }
        }
        for (int i = 0; i < g.hazards.size(); i++) {
            Game.Hazard h = g.hazards.get(i);
            float dx = g.px - h.x, dy = g.py - h.y, d2 = dx * dx + dy * dy;
            if (d2 < (h.r + 30) * (h.r + 30)) {
                float d = (float) Math.sqrt(d2) + 1;
                ax += dx / d * 3;
                ay += dy / d * 3;
            }
        }
        float best = 1e9f, gx = 0, gy = 0;
        for (int i = 0; i < g.picks.size(); i++) {
            Game.Pick p = g.picks.get(i);
            float dx = p.x - g.px, dy = p.y - g.py, d2 = dx * dx + dy * dy;
            if (d2 < best && d2 < 450 * 450) {
                best = d2;
                gx = dx;
                gy = dy;
            }
        }
        if (best < 1e8f) {
            float d = (float) Math.sqrt(best) + 1;
            ax += gx / d * 0.8f;
            ay += gy / d * 0.8f;
        } else {
            ax += (float) Math.cos(g.time * 0.3f) * 0.3f;
            ay += (float) Math.sin(g.time * 0.3f) * 0.3f;
        }
        float d = (float) Math.sqrt(ax * ax + ay * ay) + 0.001f;
        g.joyX = ax / d;
        g.joyY = ay / d;
        if (god) {
            g.inv = 1f;
            g.hp = g.maxHp;
        }
        // arene de boss : le robot reste dans le cercle, et un combat qui s'eternise est abrege pour que les essais finissent
        stay(g);
        if (g.arena == 2 && g.boss != null) {
            if (++arenaFrames > 1800) g.boss.hp -= g.boss.maxHp * 0.01f;
        } else {
            arenaFrames = 0;
        }
        if (noUpdate) return;
        g.update(dt);
        if (Float.isNaN(g.px) || Float.isNaN(g.hp)) throw new RuntimeException("NaN at t=" + g.time);
    }

    static void sim(float seconds, boolean god) {
        Game g = v.g;
        while (g.time < seconds && g.state != Game.DEAD) bot(g, 0.0166f, god);
    }

    static String build(Game g) {
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < Data.N_SPELL; i++) if (g.sp[i] > 0) b.append(Data.SPELL[i]).append(' ').append(g.sp[i]).append(", ");
        return b.toString();
    }

    public static void main(String[] a) throws Exception {
        String mode = a.length > 0 ? a[0] : "shots";
        if (a.length > 2) {
            W = Integer.parseInt(a[1]);
            H = Integer.parseInt(a[2]);
        }
        if (mode.equals("loading")) {
            // ecran de chargement : une vue qui charge en arriere-plan, dessinee comme sur le telephone
            screen = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888);
            canvas = new Canvas(screen);
            GameView lv = new GameView(new Context());
            if (a.length > 3 && a[3].equals("fr")) Lang.set(Lang.FR);
            lv.onSizeChanged(W, H, 0, 0);
            float last = -1;
            boolean mono = true, s0 = false, s1 = false, s2 = false;
            int frames = 0;
            long t0 = System.currentTimeMillis();
            while (!lv.ready() && System.currentTimeMillis() - t0 < 60000) {
                lv.onDraw(canvas);
                frames++;
                float p = lv.loadProgress();
                if (p < last - 0.0001f) mono = false;
                last = p;
                if (!s0 && frames == 3) { s0 = true; javax.imageio.ImageIO.write(screen.im, "png", new java.io.File("shots/load_0.png")); }
                if (!s1 && p > 0.5f) { s1 = true; javax.imageio.ImageIO.write(screen.im, "png", new java.io.File("shots/load_1.png")); }
                if (!s2 && p > 0.93f) { s2 = true; javax.imageio.ImageIO.write(screen.im, "png", new java.io.File("shots/load_2.png")); }
                lv.onTouchEvent(new android.view.MotionEvent(0, 360, 700));      // un appui pendant le chargement ne doit rien casser
                lv.onBack();
                Thread.sleep(14);
            }
            long ms = System.currentTimeMillis() - t0;
            for (int i = 0; i < 12; i++) lv.onDraw(canvas);
            javax.imageio.ImageIO.write(screen.im, "png", new java.io.File("shots/load_3.png"));
            System.out.println("chargement : pret " + lv.ready() + " en " + ms + " ms, " + frames + " images dessinees, barre toujours croissante " + mono + ", arrivee a " + (int) (last * 100)
                    + " %, images lues " + Assets.count + " (attendu environ " + Assets.EXPECT + "), ecran ensuite " + lv.screen + " (0 = accueil), captures " + s0 + "/" + s1 + "/" + s2);
            System.exit(0);
        }
        GameView.syncLoad = true;
        v = new GameView(new Context());
        // les essais se font en francais, sauf demande contraire
        v.sv.lang = Lang.FR;
        Lang.set(Lang.FR);
        v.w = W;
        v.h = H;
        v.onSizeChanged(W, H, 0, 0);
        screen = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888);
        canvas = new Canvas(screen);
        canvas.setFast(!"slow".equals(System.getProperty("draw")));
        float VH = v.VH;
        if (mode.equals("bench")) {
            // vitesse d'affichage : temps moyen par image dans un menu, puis en partie a 1, 3 et 6 minutes
            v.sv.classes = 63;
            for (int i = 0; i < 60; i++) frame(0.016f);
            long t = System.nanoTime();
            for (int i = 0; i < 100; i++) frame(0.016f);
            System.out.printf("accueil : %.1f ms/image%n", (System.nanoTime() - t) / 1e8);
            v.g.start(0);
            v.screen = GameView.PLAY;
            Game g = v.g;
            for (int mark : new int[]{60, 180, 360}) {
                while (g.time < mark) bot(g, 0.0166f, true);
                for (int i = 0; i < 40; i++) { bot(g, 0.0166f, true); frame(0f); }
                t = System.nanoTime();
                long upd = 0;
                for (int i = 0; i < 100; i++) { long u = System.nanoTime(); bot(g, 0.0166f, true); upd += System.nanoTime() - u; frame(0f); }
                System.out.printf("partie %d s : %.1f ms/image (dont logique %.1f) ennemis=%d particules=%d%n", mark, (System.nanoTime() - t) / 1e8, upd / 1e8, g.enemies.size(), g.ps.n);
            }
            return;
        }
        if (mode.equals("sim")) {
            for (int realm = 0; realm < Data.N_REALM; realm++) {
                for (int cls = 0; cls < Data.N_CLASS; cls++) {
                    boolean god = (realm + cls) % 2 == 0;
                    v.sv.cls = cls;
                    v.sv.classes = 63;
                    long t0 = System.currentTimeMillis();
                    v.g.start(realm);
                    int maxE = 0, maxP = 0;
                    Game g = v.g;
                    while (g.time < (god ? 420 : 300) && g.state != Game.DEAD) {
                        bot(g, 0.0166f, god);
                        maxE = Math.max(maxE, g.enemies.size());
                        maxP = Math.max(maxP, g.ps.n);
                        if (((int) (g.time * 60)) % 600 == 0) frame(0.0f);
                    }
                    System.out.printf("realm %d cls %d god=%b t=%.0f lvl=%d kills=%d maxE=%d maxPart=%d bossKilled=%b coins=%d ms=%d | %s%n", realm, cls, god, g.time, g.level, g.kills, maxE, maxP,
                            g.bossKilled, g.runCoins, System.currentTimeMillis() - t0, build(g));
                }
            }
            return;
        }
        if (mode.equals("stats")) {
            int realm = Integer.parseInt(a[3]);
            boolean god = a[4].equals("god");
            for (int cls = 0; cls < Data.N_CLASS; cls++) {
                StringBuilder sb = new StringBuilder("cls " + cls + ": ");
                float sumT = 0;
                int runs = god ? 1 : 4;
                for (int k = 0; k < runs; k++) {
                    v.sv.cls = cls;
                    v.sv.classes = 63;
                    v.g.start(realm);
                    Game g = v.g;
                    int next = 60;
                    while (g.time < 600 && g.state != Game.DEAD) {
                        bot(g, 0.0166f, god);
                        if (g.time >= next && k == 0) {
                            sb.append(String.format("[%d:%02d L%d k%d e%d hp%.0f] ", next / 60, next % 60, g.level, g.kills, g.enemies.size(), g.hp));
                            next += next < 240 ? 60 : 120;
                        }
                    }
                    sumT += g.time;
                    if (k == 0) sb.append(" | ").append(build(g)).append(g.bossKilled ? " BOSS-KILLED" : "");
                }
                System.out.println(sb + String.format(" || avg survie %.0f s", sumT / runs));
            }
            return;
        }
        if (mode.equals("events")) {
            v.sv.classes = 63;
            v.sv.realmsOpen = 5;
            v.sv.potions = 1;
            for (int realm = 0; realm < 5; realm++) {
                v.sv.cls = (realm + 1) % 6;
                v.g.start(realm);
                v.screen = GameView.PLAY;
                Game g = v.g;
                sim(40, true);
                if (realm == 0) {
                    g.shrineOn = true;
                    g.shrineX = g.px + 120;
                    g.shrineY = g.py - 260;
                    g.shrineT = 30;
                    g.shrineHold = 1.2f;
                    g.pick(Game.PK_CHEST, g.px - 170, g.py - 120, 1);
                    g.pick(Game.PK_HEART, g.px - 60, g.py + 150, 20);
                    g.pick(Game.PK_MAGNET, g.px + 40, g.py + 190, 1);
                    g.pick(Game.PK_GEM, g.px + 120, g.py + 150, 2);
                    for (int i = 0; i < 4; i++) g.hazard(g.px - 200 + i * 130, g.py + 330, 80, 0.5f + i * 0.4f, 10, Data.FEU);
                    g.spawn(Data.ROSTER[realm][2], g.px + 230, g.py + 40, true);
                    Game.Enemy c = g.spawn(6, g.px - 220, g.py + 60, false);
                    c.state = 1;
                    c.st = 0.4f;
                    for (int i = 0; i < 6; i++) g.update(0.016f);
                } else {
                    sim(60 + realm * 25, true);
                    if (realm == 2) {
                        g.wTarget = g.wAmount = 1;
                        g.weather = 2;
                        g.weatherT = 60;
                    }
                    if (realm == 3) {
                        g.wTarget = g.wAmount = 0.8f;
                        g.weather = 1;
                        g.weatherT = 60;
                    }
                    if (realm == 4) {
                        g.wTarget = g.wAmount = 1;
                        g.weather = 2;
                        g.weatherT = 60;
                        g.dayT = 110;
                    }
                    sim(g.time + 4, true);
                }
                shot("ev" + realm);
            }
            v.g.inv = 0;
            v.g.hp = 1;
            v.g.revives = 0;
            Game g = v.g;
            g.spawn(0, g.px + 5, g.py, false);
            for (int i = 0; i < 30 && g.state == Game.RUN; i++) g.update(0.016f);
            System.out.println("apres coup fatal : state=" + g.state + " hp=" + g.hp + " potions=" + v.sv.potions + " banner=" + g.banner);
            shot("revive");
            return;
        }
        if (mode.equals("mp")) {
            // partie a deux contre un serveur relais local : l'hote et un invite, chacun avec son ecran et son robot
            String url = a.length > 3 ? a[3] : "ws://127.0.0.1:18123/";
            int secs = a.length > 4 ? Integer.parseInt(a[4]) : 60;
            final GameView[] vs = {v, new GameView(new Context())};
            vs[1].w = W;
            vs[1].h = H;
            vs[1].onSizeChanged(W, H, 0, 0);
            Bitmap scr2 = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888);
            Canvas[] cs = {canvas, new Canvas(scr2)};
            cs[1].setFast(true);
            Bitmap[] scr = {screen, scr2};
            String[] who = {"HOTE", "INVITE"};
            for (int k = 0; k < 2; k++) {
                vs[k].lobbyUrl = url;
                vs[k].sv.pseudo = who[k];
                vs[k].sv.mpDiff = 1;
            }
            java.util.function.IntConsumer run = n -> {
                for (int i = 0; i < n; i++) {
                    for (int k = 0; k < 2; k++) vs[k].frame(cs[k], 0.016f);
                    try { Thread.sleep(4); } catch (InterruptedException e) { }
                }
            };
            java.util.function.BiConsumer<Integer, float[]> tapK = (k, xy) -> {
                vs[k].onTouchEvent(new MotionEvent(MotionEvent.ACTION_DOWN, xy[0] * vs[k].sc, xy[1] * vs[k].sc));
                vs[k].onTouchEvent(new MotionEvent(MotionEvent.ACTION_UP, xy[0] * vs[k].sc, xy[1] * vs[k].sc));
                run.accept(5);
            };
            run.accept(3);
            tapK.accept(0, new float[]{360, VH - 254});
            tapK.accept(1, new float[]{360, VH - 254});
            run.accept(120);
            tapK.accept(0, new float[]{586, 336});
            tapK.accept(0, new float[]{360, 436});
            run.accept(60);
            vs[1].lobby.refresh();
            run.accept(60);
            tapK.accept(1, new float[]{300, 640});
            run.accept(60);
            System.out.println("salle : hote " + vs[0].lobby.inRoom() + " " + java.util.Arrays.toString(vs[0].lobby.names) + ", invite dedans " + vs[1].lobby.inRoom() + ", difficulte " + vs[0].lobby.diff);
            float by = Math.max(688 + 44 + 96 + 70, VH - 200);
            tapK.accept(0, new float[]{360, by + 40});
            run.accept(60);
            System.out.println("depart : ecrans " + vs[0].screen + "/" + vs[1].screen + " (7 = jeu), a plusieurs " + (vs[0].g.mp != null) + "/" + (vs[1].g.mp != null) + ", hote ? " + (vs[0].g.mp != null && vs[0].g.mp.host) + "/" + (vs[1].g.mp != null && vs[1].g.mp.host) + ", difficulte en jeu " + vs[0].g.diff + "/" + vs[1].g.diff);
            Game gh = vs[0].g, gg = vs[1].g;
            // l'invite porte des rochers et des etoiles, l'hote des etoiles : chacun doit voir ceux de l'autre
            gg.sp[Data.S_BOULDER] = 3;
            gg.star = 4;
            gh.star = 2;
            // l'invite est administrateur (sans invincibilite, pour l'essai de chute) : l'hote doit voir sa couronne et recevoir son Jugement
            gg.admin = true;
            gg.admGod = false;
            boolean admSeen = false;
            int admBefore = -1, admAfter = -1;
            float admT = -1;
            noUpdate = true;
            int next = 15, lvStops = 0;
            long t0 = System.currentTimeMillis();
            boolean downSeen = false, backSeen = false;
            while (gh.time < secs && gh.state != Game.DEAD && gg.state != Game.DEAD) {
                for (int k = 0; k < 2; k++) {
                    Game g = vs[k].g;
                    boolean god = !(k == 1 && gh.time > secs - 28 && !backSeen);
                    if (k == 1 && !god && !downSeen && !g.down) {
                        // on laisse tomber l'invite une fois pour verifier la chute et le retour
                        g.inv = 0;
                        g.hp = Math.min(g.hp, 3);
                        g.revives = 0;
                        vs[k].sv.potions = 0;
                        if (!g.enemies.isEmpty()) {
                            Game.Enemy e = g.enemies.get(0);
                            g.px = e.x;
                            g.py = e.y;
                        }
                    }
                    if (g.state != Game.RUN) lvStops++;
                    bot(g, 0.016f, god);
                    vs[k].keyX = g.joyX;
                    vs[k].keyY = g.joyY;
                }
                for (Mp.Mate m : gh.mp.mates) if (m.on && m.admin) admSeen = true;
                if (admT < 0 && gh.time > 8 && gg.state == Game.RUN && !gg.down && gg.enemies.size() > 6) {
                    admBefore = gh.enemies.size();
                    gg.admCd = 0;
                    gg.adminStrike();
                    admT = gh.time;
                } else if (admT > 0 && admAfter < 0 && gh.time > admT + 0.6f) admAfter = gh.enemies.size();
                if (gg.down) downSeen = true;
                if (downSeen && !gg.down) backSeen = true;
                run.accept(1);
                if (gh.time >= next) {
                    next += 15;
                    int match = 0;
                    double err = 0;
                    for (int i = 0; i < gg.enemies.size(); i++) {
                        Game.Enemy e = gg.enemies.get(i), o = gh.mp.byId[e.id];
                        if (o == null || e.dead) continue;
                        match++;
                        err += Math.hypot(e.x - o.x, e.y - o.y);
                    }
                    System.out.printf("t=%.0f/%.0f s  monstres %d/%d (ecart moyen %.0f)  niveaux %d/%d  vaincus %d/%d  etats recus %d  degats de l'invite recus %d coups, %.0f pts  joueurs vus %d/%d  ecart mage %.0f%n",
                            gh.time, gg.time, gh.enemies.size(), gg.enemies.size(), match == 0 ? 0 : err / match, gh.level, gg.level, gh.kills, gg.kills,
                            gg.mp.snaps, gh.mp.hitsIn, gh.mp.dmgIn, gh.mp.count(), gg.mp.count(), Math.hypot(gh.mp.mates[1].x - gg.px, gh.mp.mates[1].y - gg.py));
                }
            }
            System.out.println("effets autour de l'invite vus par l'hote : rochers niveau " + gh.mp.mates[1].rockLv + " (reel " + gg.sp[Data.S_BOULDER] + "), etoiles " + gh.mp.mates[1].star + " (reel " + gg.star + ") ; etoiles de l'hote vues par l'invite : " + gg.mp.mates[0].star + " (reel " + gh.star + ")");
            System.out.println("administrateur invite : couronne vue par l'hote " + admSeen + ", monstres chez l'hote avant son Jugement " + admBefore + ", 0,6 s apres " + admAfter);
            System.out.println("sorts des equipiers vus (max a la fois) : chez l'hote " + gh.mp.fxSeen + ", chez l'invite " + gg.mp.fxSeen);
            System.out.println("chute de l'invite vue : " + downSeen + ", retour en jeu : " + backSeen + ", temps reel " + (System.currentTimeMillis() - t0) / 1000 + " s, choix faits pendant que le monde continue : " + (lvStops > 0));
            run.accept(2);
            ImageIO.write(scr[0].im, "png", new File("shots/mp_hote.png"));
            ImageIO.write(scr[1].im, "png", new File("shots/mp_invite.png"));
            // l'hote abandonne : la partie de l'invite doit se terminer aussi
            gh.finish();
            run.accept(90);
            System.out.println("hote parti : etat hote " + gh.state + ", etat invite " + gg.state + " (2 = fin), connexions fermees " + (vs[0].lobby == null) + "/" + (vs[1].lobby == null));
            ImageIO.write(scr[1].im, "png", new File("shots/mp_fin.png"));
            System.exit(0);
        }
        if (mode.equals("new")) {
            // nouveautes : sacs de pieces, dissoudre, royaumes en grand, classique 12:00, limite de 8 pouvoirs, fusions
            v.sv.gems = 900;
            v.sv.coins = 100;
            frame(0.016f);
            tap(100, VH - 110);
            shot("n_boutique");
            // les sacs de pieces sont sous les cartes de classe
            float coinY = 674 + Math.max(250, Math.min(330, VH - 674 - 60)) / 2;
            tap(132, coinY);
            tap(360, coinY);
            tap(590, coinY);
            System.out.println("boutique : pieces=" + v.sv.coins + " (attendu 100+3000+22000+78000 = 103100), gemmes=" + v.sv.gems + " (attendu 900-825 = 75)");
            tap(590, 350);
            System.out.println("sans assez de gemmes : pieces=" + v.sv.coins + ", gemmes=" + v.sv.gems);
            tap(54, 58);
            // ADN
            v.sv.adn = 10;
            tap(270, VH - 110);
            { float[] at = v.labScreen(0); tap(at[0], at[1]); }
            for (int i = 0; i < 40; i++) frame(0.016f);
            tap(360, VH - 68);
            tap(200, VH - 68);
            int t0 = v.sv.talent[Data.TAB_NODES[0][0]];
            System.out.println("ADN apres 2 recherches : rang=" + t0 + " points=" + v.sv.adn);
            shot("n_adn");
            tap(525, VH - 68);
            System.out.println("apres Dissoudre : rang=" + v.sv.talent[Data.TAB_NODES[0][0]] + " points=" + v.sv.adn);
            tap(525, VH - 68);
            System.out.println("apres 2e Dissoudre : rang=" + v.sv.talent[Data.TAB_NODES[0][0]] + " points=" + v.sv.adn + " (points de depart : 10)");
            tap(54, 58);
            // royaumes
            tap(360, VH - 370);
            for (int qq = 0; qq < 30; qq++) frame(0.016f);
            tapPlayWith();
            shot("n_royaume0");
            float arrowY = 190;
            tap(630, arrowY);
            shot("n_royaume1");
            tap(90, arrowY);
            tap(200, VH - 105);
            Game g = v.g;
            System.out.println("Jouer classique : ecran=" + v.screen + " sans limite=" + g.endless);
            noUpdate = false;
            int maxP = 0;
            while (g.state != Game.DEAD && g.time < 800) {
                bot(g, 0.0166f, true);
                maxP = Math.max(maxP, g.powers());
                if (g.time > 30 && g.time < 30.02f) { frame(0.001f); shot("n_classique"); }
            }
            for (int i = 0; i < 20; i++) frame(0.016f);
            shot("n_victoire");
            System.out.println("classique : fin a " + Data.clock((int) g.time) + ", victoire=" + g.won + ", royaumes ouverts=" + v.sv.realmsOpen + ", pouvoirs max=" + maxP + " (plus de limite), niveau " + g.level);
            // infini : pas d'arret a 12:00
            g.endless = true;
            g.start(0);
            while (g.state != Game.DEAD && g.time < 760) { bot(g, 0.0166f, true); maxP = Math.max(maxP, g.powers()); }
            System.out.println("infini : a " + Data.clock((int) g.time) + " etat=" + g.state + " (0 = en jeu), pouvoirs max=" + maxP);
            // fusion : deux sorts au niveau 7, puis un niveau
            g.start(0);
            v.screen = GameView.PLAY;
            for (int i = 0; i < Data.N_SPELL; i++) g.sp[i] = 0;
            int[] f = Data.FUSION[0];
            g.sp[f[1]] = 6;
            g.sp[f[2]] = 7;
            g.level++;
            g.pendingLv++;
            g.rollChoices();
            System.out.println("un seul sort au max : fusions pretes=" + g.nFusion);
            g.sp[f[1]] = 7;
            g.rollChoices();
            for (int i = 0; i < 40; i++) frame(0.016f);
            shot("n_fusion_rang");
            tap(360, VH - 48);
            for (int i = 0; i < 40; i++) frame(0.016f);
            shot("n_livre");
            System.out.println("bouton Voir les fusions : etat du jeu " + g.state + " (1 = choix toujours ouvert)");
            tap(360, 60);
            int rows = Data.FUSION.length;
            float rhh = Math.max(112, Math.min(150, (VH - 300) / rows)), yb = Math.max(20, (VH - (150 + rows * (rhh + 10) + 90)) / 2) + 134 + rows * (rhh + 10);
            tap(360, Math.min(VH - 86, yb + 8) + 35);
            for (int i = 0; i < 30; i++) frame(0.016f);
            float y0 = (VH - 80 - (210 + g.nChoice * 222 + 232)) / 2, rowY = y0 + 210 + g.nChoice * 222;
            System.out.println("deux sorts au max : fusions pretes=" + g.nFusion + ", cartes=" + g.nChoice + ", pouvoirs=" + g.powers());
            tap(668 - 92 + 44, rowY + 48);
            for (int i = 0; i < 40; i++) frame(0.016f);
            shot("n_fusion_carte");
            tap(240, Math.max(20, VH / 2 - 470) + 330 + 250 + 274 + 44);
            for (int i = 0; i < 25; i++) frame(0.016f);
            shot("n_fusion_eclat");
            System.out.println("apres Fusionner : " + Data.SPELL[f[0]] + "=" + g.sp[f[0]] + ", " + Data.SPELL[f[1]] + "=" + g.sp[f[1]] + ", " + Data.SPELL[f[2]] + "=" + g.sp[f[2]] + ", etat=" + g.state + ", pouvoirs=" + g.powers());
            for (int i = 0; i < 600; i++) bot(g, 0.0166f, true);
            System.out.println("10 s de jeu avec la fusion : sans erreur, etat=" + g.state);
            System.exit(0);
        }
        if (mode.equals("ray")) {
            // rayon arcanique seul, a plusieurs moments de sa vie et pour chaque eveil
            Game g = v.g;
            g.start(0);
            v.screen = GameView.PLAY;
            for (int evo = 0; evo <= 3; evo++) {
                for (int i = 0; i < Data.N_SPELL; i++) g.sp[i] = 0;
                g.star = 0;
                g.ray = evo == 0 ? 5 : 7;
                g.rayEvo = evo;
                g.lasers.clear();
                int guard = 0;
                while (g.lasers.isEmpty() && guard++ < 3000) { g.inv = 1; g.hp = g.maxHp; g.joyX = g.joyY = 0; g.update(0.016f); if (g.state != Game.RUN) bot(g, 0.016f, true); }
                frame(0.001f);
                shot("rayA" + evo);
                for (int i = 0; i < (evo == 2 ? 30 : 20); i++) { g.inv = 1; g.update(0.016f); }
                frame(0.001f);
                shot("rayB" + evo);
            }
            System.exit(0);
        }
        if (mode.equals("demon")) {
            // dix demons autour du mage pendant 20 s : ils ne doivent plus tirer
            Game g = v.g;
            g.start(2);
            for (int i = 0; i < Data.N_SPELL; i++) g.sp[i] = 0;
            for (int i = 0; i < 10; i++) g.spawn(15, g.px + 260 * (float) Math.cos(i * 0.628), g.py + 260 * (float) Math.sin(i * 0.628), false);
            Game.Enemy d0 = g.enemies.get(g.enemies.size() - 1);
            System.out.println("demon : vie " + d0.maxHp + ", vitesse " + d0.spd + ", degats " + d0.dmg);
            int maxShots = 0;
            float x0 = d0.x, y0 = d0.y;
            for (int i = 0; i < 1200; i++) {
                g.inv = 1;
                g.hp = g.maxHp;
                g.joyX = 1;
                g.joyY = 0;
                g.update(0.0166f);
                if (g.state != Game.RUN) bot(g, 0.0166f, true);
                int n = 0;
                for (int j = 0; j < g.enemies.size(); j++) if (g.enemies.get(j).type == 15) n++;
                if (n > 0 && i < 300) maxShots = Math.max(maxShots, g.eshots.size());
            }
            System.out.println("projectiles ennemis vus pendant les 5 premieres secondes (demons seuls) : " + maxShots);
            System.exit(0);
        }
        if (mode.equals("langcheck")) {
            // en anglais : liste des textes du code que la traduction laisse tels quels
            Lang.set(Lang.EN);
            java.util.List<String> all = java.nio.file.Files.readAllLines(java.nio.file.Paths.get(a[3]), java.nio.charset.StandardCharsets.UTF_8);
            int same = 0;
            java.io.PrintStream o = new java.io.PrintStream(System.out, true, "UTF-8");
            for (String t : all) {
                String e = Lang.tr(t);
                if (e.equals(t)) { same++; o.println("= " + t); }
                else if (a.length > 4) o.println(t + "  ->  " + e);
            }
            o.println(all.size() + " textes, " + same + " inchanges");
            System.exit(0);
        }
        if (mode.equals("lang")) {
            // tous les ecrans en anglais
            v.sv.lang = Lang.EN;
            Lang.set(Lang.EN);
            v.sv.adn = 12;
            v.sv.best[0] = 431;
            int[] scr = {GameView.HOME, GameView.REALMS, GameView.SHOP, GameView.LAB, GameView.CHARS, GameView.WIKI, GameView.OPTS};
            for (int k = 0; k < scr.length; k++) {
                v.screen = scr[k];
                for (int i = 0; i < 40; i++) frame(0.016f);
                if (scr[k] == GameView.LAB) { float[] at = v.labScreen(0); tap(at[0], at[1]); for (int i = 0; i < 40; i++) frame(0.016f); }
                shot("en" + k);
            }
            for (int t = 1; t < 6; t++) {
                tap(12 + t * 116 + 58, 180);
                shot("en_wiki" + t);
            }
            Game g = v.g;
            g.endless = false;
            g.start(0);
            v.screen = GameView.PLAY;
            for (int i = 0; i < 900; i++) bot(g, 0.0166f, true);
            g.say("Roi liche approche !", 0xFFFFFFFF);
            for (int i = 0; i < 5; i++) frame(0.016f);
            shot("en_play");
            g.level++;
            g.pendingLv++;
            g.rollChoices();
            for (int i = 0; i < 40; i++) frame(0.016f);
            shot("en_level");
            g.choose(0);
            g.chestQueue = 1;
            g.rollArtifacts();
            for (int i = 0; i < 40; i++) frame(0.016f);
            shot("en_chest");
            g.chooseArtifact(0);
            v.onBack();
            for (int i = 0; i < 40; i++) frame(0.016f);
            shot("en_pause");
            v.onBack();
            g.finish();
            for (int i = 0; i < 40; i++) frame(0.016f);
            shot("en_over");
            System.exit(0);
        }
        if (mode.equals("save")) {
            // butin, cristaux poses sur la carte, puis sauvegarde et reprise d'une partie
            Game g = v.g;
            g.endless = true;
            g.start(0);
            v.screen = GameView.PLAY;
            g.update(0.016f);
            int ground = 0;
            for (int i = 0; i < g.picks.size(); i++) if (g.picks.get(i).type == Game.PK_XP) ground++;
            frame(0.016f);
            shot("s_depart");
            System.out.println("cristaux poses sur la carte au depart : " + ground);
            int kills0 = 0, orbs = 0, hearts = 0, magnets = 0;
            for (int n = 0; n < 4000; n++) {
                g.picks.clear();
                Game.Enemy e = g.spawn(0, g.px + 3000, g.py, false);
                g.netKill(e);
                g.removeEnemy(g.enemies.indexOf(e));
                kills0++;
                for (int i = 0; i < g.picks.size(); i++) {
                    int t = g.picks.get(i).type;
                    if (t == Game.PK_XP) orbs++;
                    else if (t == Game.PK_HEART) hearts++;
                    else if (t == Game.PK_MAGNET) magnets++;
                }
            }
            System.out.printf("sur %d monstres : cristaux %.1f %%, coeurs %.2f %%, aimants %.2f %%%n", kills0, orbs * 100f / kills0, hearts * 100f / kills0, magnets * 100f / kills0);
            g.start(1);
            for (int i = 0; i < 9000; i++) bot(g, 0.0166f, true);
            v.screen = GameView.PLAY;
            v.saveRun();
            String before = g.snapshot();
            System.out.println("avant : " + Data.clock((int) g.time) + " niveau " + g.level + " vie " + (int) g.hp + "/" + (int) g.maxHp + " pouvoirs " + g.powers() + " artefacts " + g.artCount + " sauvegarde ecrite : " + (v.sv.run.length() > 0));
            // comme si le jeu avait ete ferme : nouvel ecran, sauvegarde relue depuis le fichier
            v = new GameView(new Context());
            v.w = W;
            v.h = H;
            v.onSizeChanged(W, H, 0, 0);
            v.sv.lang = Lang.FR;
            Lang.set(Lang.FR);
            for (int i = 0; i < 5; i++) frame(0.016f);
            tap(360, VH - 370);
            for (int qq = 0; qq < 30; qq++) frame(0.016f);
            tapPlayWith();
            for (int i = 0; i < 30; i++) frame(0.016f);
            shot("s_reprendre");
            tap(360, VH / 2 - 250 + 334);
            g = v.g;
            String after = g.snapshot();
            System.out.println("apres : ecran " + v.screen + " (7 = jeu) " + Data.clock((int) g.time) + " niveau " + g.level + " vie " + (int) g.hp + "/" + (int) g.maxHp + " pouvoirs " + g.powers() + " artefacts " + g.artCount + " royaume " + g.realm);
            // tout doit etre identique, sauf l'horloge qui a avance des trois images de l'appui
            String[] fb = before.split(";"), fa = after.split(";");
            boolean same = fb.length == fa.length;
            for (int q = 0; same && q < fb.length; q++) if (q != 4 && !fb[q].equals(fa[q])) same = false;
            System.out.println("progression identique (hors horloge) : " + same + ", horloge " + fb[4] + " -> " + fa[4]);
            if (!before.equals(after)) System.out.println(before + "\n" + after);
            noUpdate = false;
            for (int i = 0; i < 1800; i++) bot(g, 0.0166f, true);
            System.out.println("30 s de jeu apres la reprise : sans erreur, monstres " + g.enemies.size() + ", etat " + g.state);
            g.finish();
            System.out.println("fin de partie : sauvegarde effacee = " + (v.sv.run.length() == 0));
            v.screen = GameView.HOME;
            for (int i = 0; i < 5; i++) frame(0.016f);
            tap(360, VH - 370);
            System.out.println("JOUER sans partie gardee : ecran " + v.screen + " (9 = choix du pouvoir)");
            System.exit(0);
        }
        if (mode.equals("arena")) {
            // combat de boss en arene : chrono arrete, zone noire, vague, pilier, artefact
            Game g = v.g;
            g.endless = true;
            g.start(0);
            v.screen = GameView.PLAY;
            while (g.arena == 0 && g.time < 200) bot(g, 0.0166f, true);
            float t0 = g.time;
            System.out.println("arene ouverte a " + Data.clock((int) g.time) + ", phase " + g.arena + ", boss present " + (g.boss != null));
            for (int i = 0; i < 20; i++) { g.inv = 1; g.joyX = g.joyY = 0; g.update(0.0166f); }
            frame(0.001f);
            shot("a_entree");
            int n0 = g.enemies.size(), maxN = n0;
            for (int i = 0; i < 900; i++) { bot(g, 0.0166f, true); maxN = Math.max(maxN, g.enemies.size()); }
            System.out.println("15 s de combat : monstres " + n0 + " au debut, " + g.enemies.size() + " a la fin, jamais plus de " + maxN);
            frame(0.001f);
            shot("a_combat");
            // hors du cercle : la vie doit baisser
            float ox = g.px, oy = g.py;
            g.px = g.arenaX + g.arenaR + 80;
            g.hp = g.maxHp;
            float hp0 = g.hp;
            for (int i = 0; i < 120; i++) { g.joyX = g.joyY = 0; g.update(0.0166f); if (g.state != Game.RUN) bot(g, 0.0166f, false); }
            frame(0.001f);
            shot("a_dehors");
            System.out.println("2 s dans la zone noire : vie " + (int) hp0 + " -> " + (int) g.hp);
            g.px = ox;
            g.py = oy;
            int guard = 0;
            while (g.arena == 2 && guard++ < 20000) { if (g.boss != null) g.boss.hp -= 12; bot(g, 0.0166f, true); stay(g); }
            System.out.println("boss vaincu : phase " + g.arena + " (3 = vague), chrono " + Data.clock((int) g.time) + " (arrete depuis " + Data.clock((int) t0) + "), coffre au sol : " + hasChest(g));
            float w0 = g.waveLeft;
            int k0 = g.kills;
            long steps = 0;
            for (int i = 0; i < 300; i++) { bot(g, 0.0166f, true); stay(g); steps++; }
            frame(0.001f);
            shot("a_vague");
            System.out.printf("vague : 5 s plus tard il reste %.1f s sur %.0f (%d monstres vaincus)%n", g.waveLeft, w0, g.kills - k0);
            while (g.arena == 3 && steps++ < 20000) { bot(g, 0.0166f, true); stay(g); }
            System.out.printf("vague finie en %.1f s de jeu, phase %d (4 = totem), chrono %s, attente avant la chute %.1f s%n", steps * 0.0166f, g.arena, Data.clock((int) g.time), g.pillarWait);
            // le totem : trois secondes d'attente pendant lesquelles le mage s'eloigne, puis la chute tout pres de lui
            float wx = g.px, wy = g.py, waited = 0;
            g.joyX = g.joyY = 0;
            while (g.pillarWait > 0 && waited < 6) {
                g.inv = 1; g.hp = g.maxHp;
                g.px += 150 * 0.0166f;                       // le mage marche pendant l'attente
                g.update(0.0166f);
                if (g.state != Game.RUN) bot(g, 0.0166f, true);
                waited += 0.0166f;
                if (waited > 1.4f && waited < 1.42f) { frame(0.001f); shot("a_totem_attente"); }
            }
            float dxl = g.pillarX - g.px, dyl = g.pillarY - g.py;
            System.out.printf("attente %.2f s, le mage a marche %.0f ; point de chute a %.0f du mage (pas de l'endroit ou la vague a fini : %.0f)%n",
                    waited, Math.hypot(g.px - wx, g.py - wy), Math.hypot(dxl, dyl), Math.hypot(g.pillarX - wx, g.pillarY - wy));
            float fell = 0;
            boolean shotFall = false;
            while (g.pillarDrop > 0 && fell < 3) {
                g.inv = 1; g.hp = g.maxHp;
                g.update(0.0166f);
                if (g.state != Game.RUN) bot(g, 0.0166f, true);
                fell += 0.0166f;
                if (!shotFall && g.pillarDrop < Game.TOTEM_DROP * 0.45f && g.pillarDrop > 0) { shotFall = true; frame(0.001f); shot("a_totem_chute"); }
            }
            int stunned = 0;
            for (int i = 0; i < g.enemies.size(); i++) if (g.enemies.get(i).stun > 1f) stunned++;
            System.out.printf("chute en %.2f s, monstres sonnes autour : %d, ramassage impossible avant la chute : %b%n", fell, stunned, g.arena == 4);
            for (int i = 0; i < 70; i++) { g.inv = 1; g.hp = g.maxHp; g.joyX = g.joyY = 0; g.update(0.0166f); if (g.state != Game.RUN) bot(g, 0.0166f, true); frame(0.0166f); }
            shot("a_totem");
            int before = g.artCount;
            g.px = g.pillarX;
            g.py = g.pillarY;
            for (int i = 0; i < 8 && g.arena == 4; i++) { g.update(0.0166f); if (g.state == Game.LEVELUP || g.state == Game.EVOLVE) bot(g, 0.0166f, true); }
            for (int i = 0; i < 40; i++) frame(0.016f);
            shot("a_artefact");
            System.out.println("sur le totem : etat " + g.state + " (3 = choix d'artefact), phase " + g.arena + ", chrono reparti : " + (g.time > t0));
            g.chooseArtifact(0);
            System.out.println("artefacts : " + before + " -> " + g.artCount);
            for (int i = 0; i < 12000 && g.state != Game.DEAD; i++) bot(g, 0.0166f, true);
            System.out.println("suite de la partie : " + Data.clock((int) g.time) + ", phase " + g.arena + ", boss vaincus " + g.bossCount);
            System.exit(0);
        }
        if (mode.equals("cultist")) {
            Game g = v.g;
            g.start(2);
            for (int i = 0; i < Data.N_SPELL; i++) g.sp[i] = 0;
            g.enemies.clear();
            Game.Enemy c = g.spawn(14, g.px + 250, g.py, false);
            c.cd = 0.1f;
            int most = 0;
            for (int i = 0; i < 120; i++) { g.inv = 1; g.joyX = g.joyY = 0; g.update(0.0166f); most = Math.max(most, g.eshots.size()); }
            float d0 = 250, d1 = (float) Math.hypot(c.x - g.px, c.y - g.py);
            System.out.println("cultiste : tirs = " + most + " (attendu 0), il avance vers le mage : " + (int) d0 + " -> " + (int) d1);
            System.exit(0);
        }
        if (mode.equals("sevo")) {
            // eveils des sorts : chaque sort de base, sans eveil puis avec chacun des trois ; degats sur 10 s, objets crees, captures
            Game g = v.g;
            v.screen = GameView.PLAY;
            int only = a.length > 3 ? Integer.parseInt(a[3]) : -1, errors = 0;
            for (int sp = 0; sp < Data.N_BASE; sp++) {
                if (sp == Data.S_BOULDER || (only >= 0 && sp != only)) continue;
                float base = 0;
                for (int ev = 0; ev <= 3; ev++) {
                    g.endless = true;
                    g.start(0);
                    for (int i = 0; i < Data.N_SPELL; i++) g.sp[i] = 0;
                    g.star = g.ray = 0;
                    g.sbNoSpawn = true;
                    g.sandbox = true;
                    g.sp[sp] = 7;
                    g.spEvo[sp] = ev;
                    g.enemies.clear();
                    for (int i = 0; i < 30; i++) {
                        double an = i * 0.2417 * 2 + 0.3;
                        float d = 90 + (i % 6) * 50;
                        Game.Enemy e = g.spawn(3, g.px + (float) Math.cos(an) * d, g.py + (float) Math.sin(an) * d, false);
                        e.hp = e.maxHp = 100000;
                        e.spd = 0;
                        e.dmg = sp == Data.S_SHIELD ? 4 : 0;
                        if (sp == Data.S_SHIELD) e.spd = 60;
                    }
                    int maxShots = 0, maxStrikes = 0, maxZones = 0, casts = 0, zk = 0, looks = 0, fxKinds = 0, shieldMax = 0, kills0 = g.kills;
                    boolean shotDone = false;
                    try {
                        for (int i = 0; i < 600; i++) {
                            g.hp = g.maxHp;
                            g.joyX = g.joyY = 0;
                            g.update(0.0166f);
                            if (g.state != Game.RUN) bot(g, 0.0166f, true);
                            maxShots = Math.max(maxShots, g.shots.size());
                            maxStrikes = Math.max(maxStrikes, g.strikes.size());
                            maxZones = Math.max(maxZones, g.zones.size());
                            shieldMax = Math.max(shieldMax, g.shieldN);
                            for (int k = 0; k < g.zones.size(); k++) { zk |= 1 << g.zones.get(k).kind; looks |= 1 << g.zones.get(k).look; }
                            for (int k = 0; k < g.shots.size(); k++) looks |= 1 << g.shots.get(k).look;
                            for (int k = 0; k < g.ffx.size(); k++) fxKinds |= 1 << (int) g.ffx.get(k)[0];
                            // capture : un instant ou le sort est bien visible
                            boolean busy = g.shots.size() + g.strikes.size() + g.zones.size() > 0 || g.ffx.size() > 1;
                            boolean mid = false;
                            for (int k = 0; k < g.ffx.size(); k++) { float[] f = g.ffx.get(k); if (f[3] >= 40 && f[4] < f[5] * 0.8f && f[4] > f[5] * 0.45f) mid = true; }
                            if (!shotDone && i > 120 && (mid || (busy && i > 300) || i > 520)) { shotDone = true; frame(0.001f); shot("sevo_" + sp + "_" + ev); }
                        }
                    } catch (Throwable t) {
                        errors++;
                        System.out.println("ERREUR " + Data.SPELL[sp] + " eveil " + ev + " : " + t);
                        t.printStackTrace(System.out);
                    }
                    float lost = 0;
                    for (int i = 0; i < g.enemies.size(); i++) lost += 100000 - g.enemies.get(i).hp;
                    lost += (g.kills - kills0) * 100000f;
                    if (ev == 0) base = Math.max(1, lost);
                    System.out.println(String.format("%-18s %-20s degats %7d (x%.2f) tirs %2d frappes %2d zones %2d types de zone %4s variantes %4s effets %6s%s",
                            Data.SPELL[sp], ev == 0 ? "sans eveil" : Data.SEVO[sp][ev - 1], (int) lost, lost / base, maxShots, maxStrikes, maxZones,
                            Integer.toBinaryString(zk), Integer.toBinaryString(looks), Integer.toBinaryString(fxKinds), sp == Data.S_SHIELD ? " charges " + shieldMax : ""));
                }
            }
            System.out.println("erreurs : " + errors);
            System.exit(0);
        }
        if (mode.equals("sevoflow")) {
            // eveils des sorts : declenchement au niveau 7, choix, partie gardee, fusion, bac a sable, regles propres a certains eveils
            Game g = v.g;
            v.screen = GameView.PLAY;
            int bad = 0;
            // 1. chaque sort, chaque eveil : niveau 6 -> 7 ouvre l'ecran d'eveil, le choix est retenu, le jeu reprend
            for (int sp = 0; sp < Data.N_BASE; sp++) {
                if (sp == Data.S_BOULDER) continue;
                for (int e = 0; e < 3; e++) {
                    g.endless = true;
                    g.start(0);
                    g.sbNoSpawn = true;
                    g.sp[sp] = 6;
                    g.state = Game.LEVELUP; g.pendingLv = 1; g.nChoice = 1; g.choice[0] = sp;
                    g.choose(0);
                    boolean open = g.state == Game.EVOLVE && g.evoWhich == 10 + sp && g.sp[sp] == 7;
                    g.chooseEvo(e);
                    boolean kept = g.spEvo[sp] == e + 1 && g.state == Game.RUN;
                    // partie gardee : l'eveil revient a la reprise
                    String snap = g.snapshot();
                    g.start(0);
                    boolean back = g.restore(snap) && g.spEvo[sp] == e + 1 && g.sp[sp] == 7 && g.state == Game.RUN;
                    if (!open || !kept || !back) { bad++; System.out.println("ECHEC " + Data.SPELL[sp] + " eveil " + (e + 1) + " : ouvert " + open + " retenu " + kept + " repris " + back); }
                }
            }
            System.out.println("1. niveau 7 -> eveil -> choix -> reprise, 15 sorts x 3 eveils : " + (bad == 0 ? "OK" : bad + " echecs"));
            // 2. ecran d'eveil avec de vrais appuis (Boule de feu), capture
            g.endless = true; g.start(0); g.sbNoSpawn = true;
            g.sp[Data.S_FIREBALL] = 6; g.sp[Data.S_CHAIN] = 7; g.spEvo[Data.S_CHAIN] = 1; g.ray = 7; g.rayEvo = 1;
            g.state = Game.LEVELUP; g.pendingLv = 1; g.nChoice = 1; g.choice[0] = Data.S_FIREBALL;
            g.choose(0);
            for (int i = 0; i < 12; i++) frame(0.05f);
            shot("sevo_ecran0");
            float top = Math.max(90, VH * 0.11f), cy = top + 250, R = 150;
            double an = Math.toRadians(-90 + 1 * 120);
            tap(360 + (float) Math.cos(an) * R * 1.15f, cy + 30 + (float) Math.sin(an) * R);
            for (int i = 0; i < 6; i++) frame(0.05f);
            shot("sevo_ecran1");
            float ty = cy + R + 150, by = Math.min(VH - 108, ty + 430);
            tap(360, by + 40);
            for (int i = 0; i < 6; i++) frame(0.05f);
            System.out.println("2. ecran d'eveil au doigt : Comete choisie " + (g.spEvo[Data.S_FIREBALL] == 2) + ", jeu repris " + (g.state == Game.RUN));
            // 3. partie gardee avant les eveils de sorts (4 blocs) : les sorts au niveau 7 choisissent leur eveil a la reprise
            g.endless = true; g.start(0); g.sbNoSpawn = true;
            g.sp[Data.S_METEOR] = 7; g.sp[Data.S_NOVA] = 7; g.sp[Data.S_WAVE] = 4;
            String old = g.snapshot();
            old = old.substring(0, old.lastIndexOf('|'));
            g.start(0);
            boolean r3 = g.restore(old);
            boolean first = g.state == Game.EVOLVE && g.evoWhich == 10 + Data.S_METEOR;
            g.chooseEvo(1);
            boolean second = g.state == Game.EVOLVE && g.evoWhich == 10 + Data.S_NOVA;
            g.chooseEvo(2);
            System.out.println("3. ancienne partie gardee : reprise " + r3 + ", eveil du Meteore demande " + first + ", puis Nova " + second + ", puis jeu " + (g.state == Game.RUN)
                    + ", eveils " + g.spEvo[Data.S_METEOR] + "/" + g.spEvo[Data.S_NOVA] + ", Raz-de-maree (niv. 4) sans eveil " + (g.spEvo[Data.S_WAVE] == 0));
            // 4. fusion : les sorts fusionnes perdent leur eveil
            g.endless = true; g.start(0); g.sbNoSpawn = true;
            g.sp[Data.S_FIREBALL] = 7; g.spEvo[Data.S_FIREBALL] = 2; g.sp[Data.S_CHAIN] = 7; g.spEvo[Data.S_CHAIN] = 3;
            g.state = Game.LEVELUP; g.pendingLv = 1; g.rollChoices();
            int at = -1;
            for (int k = 0; k < g.nFusion; k++) if (g.fusion[k] < 100 && Data.FUSION[g.fusion[k]][0] == Data.F_PLASMA) at = k;
            if (at >= 0) g.fuse(at);
            System.out.println("4. fusion Lance plasma proposee " + (at >= 0) + ", prise " + (g.sp[Data.F_PLASMA] == 1) + ", eveils des parents remis a zero " + (g.spEvo[Data.S_FIREBALL] == 0 && g.spEvo[Data.S_CHAIN] == 0));
            // 5. bouclier : Double rempart charge deux boucliers, le bouclier simple un seul
            for (int e = 0; e <= 2; e += 2) {
                g.endless = true; g.start(0); g.sbNoSpawn = true; g.sandbox = true;
                for (int i = 0; i < Data.N_SPELL; i++) g.sp[i] = 0;
                g.sp[Data.S_SHIELD] = 7; g.spEvo[Data.S_SHIELD] = e;
                g.enemies.clear();
                int max = 0; float t2 = -1;
                for (int i = 0; i < 1500; i++) { g.update(0.0166f); if (g.shieldN > max) { max = g.shieldN; if (max == 2) t2 = i * 0.0166f; } }
                System.out.println("5. bouclier " + (e == 0 ? "sans eveil" : "Double rempart") + " : charges max " + max + (t2 > 0 ? " (2e charge a " + String.format("%.1f", t2) + " s)" : ""));
                if (e == 2) { frame(0.001f); shot("sevo_bouclier2"); }
            }
            // 6. brise-glace : un ennemi gele encaisse le triple ; 7. sentence : un ennemi sous 30 % meurt ; 8. peste : le miasme se propage
            g.endless = true; g.start(0); g.sbNoSpawn = true; g.sandbox = true;
            for (int i = 0; i < Data.N_SPELL; i++) g.sp[i] = 0;
            g.sp[Data.S_NOVA] = 7; g.spEvo[Data.S_NOVA] = 3;
            g.enemies.clear();
            Game.Enemy a1 = g.spawn(3, g.px + 60, g.py, false), a2 = g.spawn(3, g.px - 60, g.py, false);
            a1.hp = a1.maxHp = a2.hp = a2.maxHp = 100000; a1.spd = a2.spd = 0; a1.dmg = a2.dmg = 0;
            float first1 = 0, second1 = 0; int casts = 0; float prev = 100000;
            for (int i = 0; i < 700 && casts < 2; i++) {
                g.update(0.0166f);
                if (a1.hp < prev - 1) { casts++; if (casts == 1) first1 = prev - a1.hp; else second1 = prev - a1.hp; prev = a1.hp; }
            }
            System.out.println("6. brise-glace : 1re onde " + (int) first1 + ", 2e onde sur l'ennemi gele " + (int) second1 + " (x" + String.format("%.2f", second1 / Math.max(1, first1)) + "), degele ensuite " + (a1.freeze <= 0));
            g.start(0); g.sbNoSpawn = true; g.sandbox = true;
            for (int i = 0; i < Data.N_SPELL; i++) g.sp[i] = 0;
            g.sp[Data.S_BEAM] = 7; g.spEvo[Data.S_BEAM] = 3;
            g.enemies.clear();
            Game.Enemy weak = g.spawn(3, g.px + 80, g.py, false), strong = g.spawn(3, g.px - 80, g.py, false);
            weak.maxHp = 1000000; weak.hp = 290000; strong.hp = strong.maxHp = 1000000; weak.spd = strong.spd = 0; weak.dmg = strong.dmg = 0;
            int k0 = g.kills;
            for (int i = 0; i < 400; i++) g.update(0.0166f);
            System.out.println("7. sentence : l'ennemi a 29 % de vie est acheve " + (g.kills - k0 >= 1 && !g.enemies.contains(weak)) + ", l'ennemi en pleine vie survit " + g.enemies.contains(strong));
            g.start(0); g.sbNoSpawn = true; g.sandbox = true;
            for (int i = 0; i < Data.N_SPELL; i++) g.sp[i] = 0;
            g.sp[Data.S_MIASMA] = 7; g.spEvo[Data.S_MIASMA] = 1;
            g.enemies.clear();
            for (int i = 0; i < 6; i++) { Game.Enemy e = g.spawn(3, g.px + 40 + i * 6, g.py + (i - 3) * 14, false); e.hp = e.maxHp = 60; e.spd = 0; e.dmg = 0; }
            int zmax = 0;
            for (int i = 0; i < 300; i++) { g.update(0.0166f); zmax = Math.max(zmax, g.zones.size()); }
            System.out.println("8. peste : nuages de miasme en meme temps " + zmax + " (un seul sans la peste), ennemis morts " + (6 - g.enemies.size()));
            // 9. bac a sable : le panneau pose un eveil d'un appui
            g.endless = true; g.startSandbox(0);
            g.sbSpEvo(Data.S_STORM, 2);
            System.out.println("9. bac a sable : Orage niveau " + g.sp[Data.S_STORM] + ", eveil " + g.spEvo[Data.S_STORM] + " ; retour sous le niveau 7 retire l'eveil : "
                    + sevoDrop(g));
            System.exit(0);
        }
        if (mode.equals("champ")) {
            // Champ d'orage : sans eveil, Surtension, Paralysie, puis avec un sort absorbe (teinte de l'element) ; captures au repos et a la decharge
            Game g = v.g;
            v.screen = GameView.PLAY;
            int errors = 0;
            for (int var = 0; var < 4; var++) {
                g.endless = true;
                g.start(0);
                for (int i = 0; i < Data.N_SPELL; i++) g.sp[i] = 0;
                g.star = g.ray = 0;
                g.sbNoSpawn = true;
                g.sandbox = true;
                g.field = 7;
                g.fieldEvo = var < 3 ? var : 0;
                String label = var == 0 ? "sans eveil" : var == 1 ? "Surtension" : var == 2 ? "Paralysie" : "";
                if (var == 3) {
                    for (int k = 0; k < Data.XFUSION.length; k++) if (Data.XFUSION[k][0] == 3 && Data.XFUSION[k][1] != 3) { g.fieldEvo = Data.XFUSION[k][1]; g.xf[3] = k + 1; label = "fusion " + Data.XFUSION_NAME[k]; break; }
                }
                g.enemies.clear();
                for (int i = 0; i < 26; i++) {
                    double an = i * 0.2417 * 2 + 0.3;
                    float d = 70 + (i % 6) * 34;
                    Game.Enemy e = g.spawn(3, g.px + (float) Math.cos(an) * d, g.py + (float) Math.sin(an) * d * 0.8f, false);
                    e.hp = e.maxHp = 100000;
                    e.spd = 0;
                    e.dmg = 0;
                }
                int maxFx = 0, strikes = 0, stuns = 0;
                boolean idle = false, hot = false;
                try {
                    for (int i = 0; i < 360; i++) {
                        g.hp = g.maxHp;
                        g.joyX = g.joyY = 0;
                        int before = g.ffx.size();
                        g.update(0.0166f);
                        for (int k = before; k < g.ffx.size(); k++) if ((int) g.ffx.get(k)[0] == Game.FF_STRIKE) strikes++;
                        maxFx = Math.max(maxFx, g.ffx.size());
                        for (int k = 0; k < g.enemies.size(); k++) if (g.enemies.get(k).stun > 0.5f) stuns++;
                        frame(0.0166f);
                        if (i > 120 && !hot && g.fieldPulse > 0.1f) { hot = true; frame(0.02f); frame(0.02f); shot("champ_" + var + "_decharge"); }
                        if (i > 150 && hot && !idle && g.fieldPulse <= 0 && g.ffx.isEmpty()) { idle = true; shot("champ_" + var + "_repos"); }
                    }
                } catch (Throwable t) {
                    errors++;
                    System.out.println("ERREUR " + label + " : " + t);
                    t.printStackTrace(System.out);
                }
                float lost = 0;
                for (int i = 0; i < g.enemies.size(); i++) lost += 100000 - g.enemies.get(i).hp;
                System.out.println(String.format("%-28s rayon %3d  degats en 6 s %6d  eclairs tombes %3d  effets max %2d  ennemis figes (images) %4d  captures %s/%s",
                        label, (int) g.fieldR(), (int) lost, strikes, maxFx, stuns, hot, idle));
            }
            System.out.println("erreurs : " + errors);
            System.exit(0);
        }
        if (mode.equals("equil")) {
            // equilibre : parties automatiques sans invincibilite (duree de survie), puis avec (monstres vaincus, niveau, monstres en vie, tirs ennemis)
            int n = a.length > 3 ? Integer.parseInt(a[3]) : 6;
            float sumT = 0;
            int sumK = 0, sumL = 0, shots = 0, bosses = 0;
            long sumE = 0, samples = 0;
            for (int k = 0; k < n; k++) {
                v.sv.cls = k % 3;
                v.sv.classes = 63;
                v.g.start(k % Data.N_REALM);
                Game g = v.g;
                while (g.time < 420 && g.state != Game.DEAD) { bot(g, 0.0166f, false); shots = Math.max(shots, g.eshots.size()); }
                sumT += g.time;
                System.out.printf("  sans invincibilite : royaume %d, tient %.0f s, niveau %d, %d vaincus%n", k % Data.N_REALM, g.time, g.level, g.kills);
            }
            for (int k = 0; k < n; k++) {
                v.sv.cls = k % 3;
                v.sv.classes = 63;
                v.g.start(k % Data.N_REALM);
                Game g = v.g;
                while (g.time < 360 && g.state != Game.DEAD) { bot(g, 0.0166f, true); sumE += g.enemies.size(); samples++; shots = Math.max(shots, g.eshots.size()); }
                sumK += g.kills;
                sumL += g.level;
                bosses += g.bossCount;
                System.out.printf("  invincible : royaume %d, niveau %d a 6:00, %d vaincus, boss vaincus %d%n", k % Data.N_REALM, g.level, g.kills, g.bossCount);
            }
            System.out.printf("MOYENNES sur %d parties : survie %.0f s | a 6:00 invincible : %d vaincus, niveau %d, %d monstres en vie en moyenne, %.1f boss vaincus | tirs ennemis a l'ecran (max) %d%n",
                    n, sumT / n, sumK / n, sumL / n, sumE / Math.max(1, samples), bosses / (float) n, shots);
            System.exit(0);
        }
        if (mode.equals("totem")) {
            // totem magique seul a l'ecran : attente, chute, pose (captures pour juger son dessin)
            Game g = v.g;
            v.screen = GameView.PLAY;
            g.endless = true;
            g.start(0);
            for (int i = 0; i < Data.N_SPELL; i++) g.sp[i] = 0;
            g.star = 0;
            g.sbNoSpawn = true;
            g.sandbox = true;
            for (int i = 0; i < 30; i++) { g.update(0.0166f); frame(0.0166f); }
            g.enemies.clear();
            g.arena = 4;
            g.pillarWait = 0.05f;
            g.pillarDrop = g.pillarAge = 0;
            boolean a1 = false, a2 = false;
            for (int i = 0; i < 400; i++) {
                g.hp = g.maxHp; g.joyX = g.joyY = 0;
                g.update(0.0166f);
                frame(0.0166f);
                if (!a1 && g.pillarDrop > 0 && g.pillarDrop < Game.TOTEM_DROP * 0.3f) { a1 = true; shot("totem_chute"); }
                if (!a2 && g.pillarWait <= 0 && g.pillarDrop <= 0 && g.pillarAge > 1.6f) { a2 = true; shot("totem_pose"); }
            }
            System.out.println("totem : chute vue " + a1 + ", pose vu " + a2 + ", distance au mage " + (int) Math.hypot(g.pillarX - g.px, g.pillarY - g.py));
            System.exit(0);
        }
        if (mode.equals("abyss")) {
            // Abysses englouties : royaume ouvert sans rien avoir debloque, ses sept monstres, son boss, captures
            Game g = v.g;
            // verrou : ferme tant que les Monts geles (5e carte) n'ont pas ete tenus 12:00
            StringBuilder lk = new StringBuilder();
            for (int open = 1; open <= 6; open++) lk.append(open).append(" ouverts -> ").append(Data.realmOpen(Data.ABYSS, open) ? "ouvert" : "ferme").append(open < 6 ? ", " : "");
            System.out.println("Abysses englouties selon les royaumes debloques : " + lk);
            v.sv.realmsOpen = 5;
            v.sv.realm = 0;
            v.screen = GameView.REALMS;
            for (int i = 0; i < 5; i++) frame(0.05f);
            for (int k = 0; k < 5; k++) { tap(620, 190); for (int i = 0; i < 3; i++) frame(0.05f); }
            for (int i = 0; i < 6; i++) frame(0.05f);
            shot("abyss_verrou");
            tap(195, VH - 100);
            for (int i = 0; i < 6; i++) frame(0.05f);
            System.out.println("5 royaumes debloques, appui sur Jouer devant les Abysses : ecran " + v.screen + " (1 = on reste sur les royaumes)");
            // tenir 12:00 dans les Monts geles ouvre les Abysses
            g.endless = true;
            g.start(4);
            g.time = Data.CLASSIC - 0.5f;
            g.bossNext = 99999;                              // pas de boss pendant l'essai : son arene arrete le chrono
            for (int i = 0; i < 120 && v.sv.realmsOpen < 6; i++) { g.hp = g.maxHp; g.inv = 1; g.update(0.0166f); if (g.state != Game.RUN) bot(g, 0.0166f, true); }
            System.out.println("12:00 tenues dans les Monts geles : royaumes debloques " + v.sv.realmsOpen + " (6 attendu)");
            // une sauvegarde qui avait deja fini les Monts geles avant l'arrivee des Abysses
            v.sv.realmsOpen = 5;
            v.sv.best[4] = Data.CLASSIC + 30;
            v.sv.save();
            v.sv.load();
            int afterDone = v.sv.realmsOpen;
            v.sv.realmsOpen = 5;
            v.sv.best[4] = 300;
            v.sv.save();
            v.sv.load();
            System.out.println("ancienne sauvegarde : Monts geles deja finis -> " + afterDone + " royaumes (6 attendu) ; pas finis -> " + v.sv.realmsOpen + " (5 attendu)");
            v.sv.realmsOpen = 6;
            v.screen = GameView.REALMS;
            for (int i = 0; i < 5; i++) frame(0.05f);
            for (int k = 0; k < 5; k++) { tap(620, 190); for (int i = 0; i < 3; i++) frame(0.05f); }
            for (int i = 0; i < 6; i++) frame(0.05f);
            shot("abyss_royaume");
            tap(195, VH - 100);
            for (int i = 0; i < 6; i++) frame(0.05f);
            System.out.println("6 royaumes debloques, Jouer classique : ecran " + v.screen + " (7 = jeu), royaume de la partie " + g.realm);
            g.endless = true;
            g.start(Data.ABYSS);
            v.screen = GameView.PLAY;
            int[] seenType = new int[Data.N_TYPE];
            int errors = 0, bossType = -1;
            boolean s1 = false, s2 = false, s3 = false;
            try {
                while (g.time < 400 && g.state != Game.DEAD) {
                    bot(g, 0.0166f, true);
                    for (int i = 0; i < g.enemies.size(); i++) seenType[g.enemies.get(i).type]++;
                    if (g.boss != null) bossType = g.boss.type;
                    if (!s1 && g.time > 70) { s1 = true; frame(0.001f); shot("abyss_debut"); }
                    if (!s2 && g.boss != null && g.arena == 2 && g.time > 0) { float d = (float) Math.hypot(g.boss.x - g.px, g.boss.y - g.py); if (d < 260) { s2 = true; frame(0.001f); shot("abyss_boss"); } }
                    if (!s3 && g.time > 300) { s3 = true; frame(0.001f); shot("abyss_foule"); }
                    if (g.arena == 2 && g.boss != null && s2) g.boss.hp -= 30;
                }
            } catch (Throwable t) { errors++; System.out.println("ERREUR : " + t); t.printStackTrace(System.out); }
            StringBuilder sb = new StringBuilder();
            for (int t = 21; t <= 27; t++) sb.append(Data.ENEMY[t]).append(seenType[t] > 0 ? " oui, " : " NON, ");
            System.out.println("monstres vus : " + sb);
            System.out.println("boss : " + (bossType >= 0 ? Data.ENEMY[bossType] : "aucun") + ", vaincu " + g.bossCount + " fois ; partie a " + Data.clock((int) g.time) + ", niveau " + g.level + ", " + g.kills + " vaincus, erreurs " + errors);
            // bestiaire et sauvegarde des monstres vus
            System.out.println("vus enregistres : meduse " + v.sv.seen[21] + ", kraken " + v.sv.seen[28] + " ; relique du royaume : " + Data.REALM_RELIC[Data.ABYSS] + " (aucune), relique trouvee " + g.relicFound);
            System.exit(0);
        }
        if (mode.equals("admin")) {
            // acces administrateur : le code est donne en argument (jamais ecrit dans le depot)
            String code = a.length > 3 ? a[3] : "";
            Game g = v.g;
            v.screen = GameView.OPTS;
            for (int i = 0; i < 4; i++) frame(0.05f);
            for (int i = 0; i < 16; i++) frame(0.05f);
            shot("admin_reglages");
            float rowY = 150 + 98 * 10;
            tap(360, rowY + 38);
            for (int i = 0; i < 4; i++) frame(0.05f);
            for (int i = 0; i < 8; i++) v.typeKey((char) ('0' + (i % 10)));
            for (int i = 0; i < 4; i++) frame(0.05f);
            System.out.println("mauvais code (01234567) : acces ouvert " + v.adminUnlocked() + ", pouvoir actif en jeu " + g.admin);
            for (int i = 0; i < 5; i++) v.typeKey((char) code.charAt(i));
            for (int i = 0; i < 3; i++) frame(0.05f);
            shot("admin_code");
            v.typeKey('\n');
            for (int i = 0; i < 3; i++) frame(0.05f);
            System.out.println("code incomplet valide : acces ouvert " + v.adminUnlocked());
            for (int i = 0; i < code.length(); i++) v.typeKey(code.charAt(i));
            for (int i = 0; i < 6; i++) frame(0.05f);
            shot("admin_cadre");
            System.out.println("bon code : acces ouvert " + v.adminUnlocked() + ", pouvoir actif " + g.admin + ", invincible " + g.admGod + ", degats x" + g.admMul);
            float py = Math.max(150, (VH - 980) / 2f);
            tap(360, py + 236 + 180 + 39);
            for (int i = 0; i < 3; i++) frame(0.05f);
            System.out.println("appui sur Degats : x" + g.admMul);
            // en partie : couronne, bouton, Jugement
            v.screen = GameView.PLAY;
            g.endless = true;
            g.start(0);
            g.sbNoSpawn = false;
            for (int i = 0; i < 1500 && g.time < 200; i++) bot(g, 0.0166f, false);
            while (g.state != Game.RUN) bot(g, 0.0166f, false);
            int near = 0;
            for (int i = 0; i < g.enemies.size(); i++) { Game.Enemy e = g.enemies.get(i); if (Math.hypot(e.x - g.px, e.y - g.py) < 1000 && e.hp > 0) near++; }
            float hp0 = g.hp;
            g.hp = g.maxHp * 0.4f;
            int k0 = g.kills;
            frame(0.016f);
            shot("admin_jeu");
            tap(720 - 70, VH - 200);
            for (int i = 0; i < 12; i++) { g.update(0.0166f); frame(0.0166f); if (g.state != Game.RUN) bot(g, 0.0166f, false); }
            shot("admin_jugement");
            System.out.println("Jugement : monstres a l'ecran " + near + ", vaincus juste apres " + (g.kills - k0) + ", vie " + (int) (100 * g.hp / g.maxHp) + " %, recharge " + String.format("%.1f", g.admCd) + " s");
            tap(720 - 70, VH - 200);
            System.out.println("second appui pendant la recharge : recharge " + String.format("%.1f", g.admCd) + " s (inchangee)");
            // invincible : dix secondes au milieu des monstres sans bouger
            float hpA = g.hp;
            for (int i = 0; i < 900; i++) { g.joyX = g.joyY = 0; g.update(0.0166f); if (g.state != Game.RUN) bot(g, 0.0166f, false); }
            System.out.println("15 s immobile au milieu des monstres : vie " + (int) hpA + " -> " + (int) g.hp + ", en vie " + (g.state != Game.DEAD && !g.down));
            // boss : un quart de sa vie
            Game.Enemy b = g.spawn(Data.REALM_BOSS[0], g.px + 200, g.py, false);
            float bh = b.hp;
            g.admCd = 0;
            g.adminStrike();
            System.out.println("boss : vie " + (int) bh + " -> " + (int) b.hp + " (" + (int) (100 * (bh - b.hp) / b.maxHp) + " % de sa vie max)");
            // quitter le jeu : tout est referme
            v.onAppPause();
            System.out.println("apres avoir quitte le jeu : acces ouvert " + v.adminUnlocked() + ", pouvoir actif " + g.admin);
            System.exit(0);
        }
        if (mode.equals("ffx")) {
            // chaque fusion seule, avec des monstres autour, capturee au moment de son effet
            Game g = v.g;
            v.screen = GameView.PLAY;
            int[] fus = {Data.F_ERUPTION, Data.F_BLIZZARD, Data.F_BLACKHOLE, Data.F_JUDGMENT, Data.F_PLASMA, Data.F_AVALANCHE};
            int[] want = {Game.FF_ERUPT, 0, Game.FF_HOLE, Game.FF_JUDGE, Game.FF_PLASMA, Game.FF_SNOW};
            for (int q = 0; q < fus.length; q++) {
                g.endless = true;
                g.start(0);
                for (int i = 0; i < Data.N_SPELL; i++) g.sp[i] = 0;
                g.star = g.ray = 0;
                g.sp[fus[q]] = 1;
                g.enemies.clear();
                for (int i = 0; i < 26; i++) {
                    double an = i * 0.2417 * 2 + 0.3;
                    Game.Enemy e = g.spawn(3, g.px + (float) Math.cos(an) * (150 + (i % 5) * 45), g.py + (float) Math.sin(an) * (150 + (i % 5) * 45), false);
                    e.hp = e.maxHp = 100000;
                    e.spd = 0;
                }
                int kills0 = g.kills, seen = 0, hit = 0;
                boolean shotDone = false;
                float dmg0 = 0;
                for (int i = 0; i < 420; i++) {
                    g.inv = 1;
                    g.hp = g.maxHp;
                    g.joyX = g.joyY = 0;
                    g.update(0.0166f);
                    if (g.state != Game.RUN) bot(g, 0.0166f, true);
                    boolean now = want[q] == 0 ? i == 120 : false;
                    for (int k = 0; k < g.ffx.size(); k++) if ((int) g.ffx.get(k)[0] == want[q] && g.ffx.get(k)[4] < g.ffx.get(k)[5] * 0.75f) now = true;
                    if (q == 2 && i == 90 && !shotDone) { frame(0.001f); shot("ffx" + q + "a"); }
                    if (q == 4 && !g.shots.isEmpty() && seen == 0) { seen = 1; frame(0.001f); shot("ffx" + q + "a"); }
                    if (now && !shotDone) { shotDone = true; frame(0.001f); shot("ffx" + q); }
                }
                float lost = 0;
                for (int i = 0; i < g.enemies.size(); i++) lost += 100000 - g.enemies.get(i).hp;
                System.out.println(Data.SPELL[fus[q]] + " : effet vu " + shotDone + ", degats infliges en 7 s " + (int) lost + ", sans autre sort");
            }
            System.exit(0);
        }
        if (mode.equals("killxp")) {
            Game g = v.g;
            g.start(0);
            g.enemies.clear();
            g.picks.clear();
            Game.Enemy e = g.spawn(3, g.px + 600, g.py, false);
            float before = g.xp, blue = Data.EN[3][4];
            g.netKill(e);
            System.out.println("XP d'un bleu pour ce monstre " + blue + ", XP gagnee au kill " + (g.xp - before) + ", multiplicateur d'XP " + g.xpMul);
            System.exit(0);
        }
        if (mode.equals("heroes")) {
            Game g = v.g;
            v.sv.gems = 130;
            v.sv.classes = 1 | 2 | 8;
            v.sv.cls = 0;
            v.screen = GameView.CHARS;
            for (int i = 0; i < 20; i++) frame(0.05f);
            shot("h_salle");
            // mage 7 (Alchimiste) : deuxieme rang, deuxieme case
            tap(18 + 116 + 52, 140 + 118 + 54);
            for (int i = 0; i < 6; i++) frame(0.05f);
            shot("h_alchimiste");
            System.out.println("mage regarde : prix " + (-Data.CLASS_PRICE[7]) + " gemmes, gemmes " + v.sv.gems + ", possede " + v.sv.hasClass(7));
            tap(510, 386 + 16 + 347);
            for (int i = 0; i < 4; i++) frame(0.05f);
            System.out.println("apres achat : gemmes " + v.sv.gems + ", possede " + v.sv.hasClass(7) + ", mage actuel " + Data.CLASS[v.sv.cls]);
            tap(18 + 5 * 116 + 52, 140 + 118 + 54);
            for (int i = 0; i < 4; i++) frame(0.05f);
            tap(510, 386 + 16 + 347);
            for (int i = 0; i < 4; i++) frame(0.05f);
            shot("h_trop_cher");
            System.out.println("achat sans assez de gemmes (" + Data.CLASS[11] + ") : gemmes " + v.sv.gems + ", possede " + v.sv.hasClass(11));
            // chaque mage demarre et joue 20 s
            for (int cl = 0; cl < Data.N_CLASS; cl++) {
                v.sv.cls = cl;
                g.start(0);
                for (int i = 0; i < 1200; i++) { g.update(0.0166f); if (g.state != Game.RUN) bot(g, 0.0166f, true); }
                String sp0 = "";
                for (int k = 0; k < Data.N_SPELL; k++) if (g.sp[k] > 0) sp0 += Data.SPELL[k] + " " + g.sp[k] + ", ";
                System.out.println(Data.CLASS[cl] + " : vie " + (int) g.maxHp + " recharge " + g.cdMul + " zone " + g.areaMul + " crit " + g.crit + " xp " + g.xpMul + " armure " + g.armor + " etoiles " + g.star + " | " + sp0);
            }
            // fusion : les deux sorts consommes ne reviennent jamais
            v.sv.cls = 0;
            g.start(0);
            for (int k = 0; k < Data.N_SPELL; k++) g.sp[k] = 0;
            int[] f = Data.FUSION[0];
            g.sp[f[1]] = g.sp[f[2]] = Data.SPELL_MAX;
            g.pendingLv = 1;
            g.state = Game.LEVELUP;
            g.rollChoices();
            g.fuse(0);
            int bad = 0, rolls = 0;
            for (int i = 0; i < 2000; i++) {
                g.rollChoices();
                rolls++;
                for (int k = 0; k < g.nChoice; k++) if (g.choice[k] == f[1] || g.choice[k] == f[2]) bad++;
            }
            System.out.println("apres " + Data.SPELL[f[0]] + " : " + rolls + " tirages, " + Data.SPELL[f[1]] + " ou " + Data.SPELL[f[2]] + " reproposes " + bad + " fois");
            System.exit(0);
        }
        if (mode.equals("pouvoirs")) {
            // pouvoirs a cartes : choix avant de jouer, ouverture de cartes, niveaux, bonus en jeu, reprise d'une sauvegarde 2.39
            Game g = v.g;
            int MIS = Data.S_MISSILE, FB = Data.S_FIREBALL;
            for (int c = 0; c < Data.PW_N; c++) { v.sv.pwLv[c] = c == MIS ? 1 : 0; v.sv.pwCards[c] = 0; }
            v.sv.power = MIS; v.sv.cls = 0; v.sv.gems = 1000; v.sv.run = "";
            v.screen = GameView.HOME;
            for (int i = 0; i < 20; i++) frame(0.05f);
            tap(200, VH - 430 + 60);
            for (int i = 0; i < 12; i++) frame(0.05f);
            System.out.println("JOUER : ecran " + v.screen + " (" + GameView.PICK + " = choix du pouvoir), personnage inchange : " + Data.CLASS[v.sv.cls]);
            shot("p_choix");
            // un pouvoir pas encore obtenu : on peut le regarder, pas le choisir
            tap(20 + 2 * 136 + 68, 138 + 62);
            for (int i = 0; i < 6; i++) frame(0.05f);
            shot("p_verrou");
            System.out.println("pouvoir verrouille touche : pouvoir choisi = " + Data.pwName(v.sv.power));
            float py = 138 + 4 * 124 + 12, by = Math.min(VH - 96, py + 418 + Math.max(16, (VH - py - 418 - 80) / 2));
            tap(250, by + 40);
            for (int i = 0; i < 12; i++) frame(0.05f);
            System.out.println("bouton Jouer avec : ecran " + v.screen + " (" + GameView.REALMS + " = royaumes)");
            // boutique : une carte, puis dix
            v.screen = GameView.SHOP;
            for (int i = 0; i < 20; i++) frame(0.05f);
            shot("p_boutique");
            tap(24 + 165, 140 + 62 + 150);
            shotNow("p_carte1", 70);
            int sum1 = 0;
            for (int c = 0; c < Data.PW_N; c++) sum1 += v.sv.pwLv[c] + v.sv.pwCards[c];
            System.out.println("1 carte : gemmes " + v.sv.gems + " (980 attendu), pouvoirs et cartes en tout " + sum1 + " (2 attendu), personnages possedes " + Integer.bitCount(v.sv.classes));
            tap(360, 700);
            for (int i = 0; i < 8; i++) frame(0.05f);
            tap(24 + 342 + 165, 140 + 62 + 150);
            shotNow("p_carte10", 200);
            String lv = "";
            int owned = 0;
            for (int c = 0; c < Data.PW_N; c++) { lv += v.sv.pwLv[c] + ":" + v.sv.pwCards[c] + " "; if (v.sv.pwLv[c] > 0) owned++; }
            System.out.println("10 cartes : gemmes " + v.sv.gems + " (800 attendu), pouvoirs obtenus " + owned + ", niveau:jauge = " + lv);
            tap(360, 700);
            for (int i = 0; i < 8; i++) frame(0.05f);
            tap(720 - 145, 140 + 28);
            for (int i = 0; i < 10; i++) frame(0.05f);
            System.out.println("Voir mes pouvoirs : ecran " + v.screen + " (" + GameView.PICK + ")");
            // un pouvoir possede se choisit d'un appui
            int firstOwned = -1;
            for (int k = 1; k < Data.PW_N && firstOwned < 0; k++) if (v.sv.pwLv[Data.PW_ORDER[k]] > 0) firstOwned = k;
            tap(20 + (firstOwned % 5) * 136 + 68, 138 + (firstOwned / 5) * 124 + 62);
            for (int i = 0; i < 6; i++) frame(0.05f);
            shot("p_mes_pouvoirs");
            System.out.println("pouvoir possede touche : choisi = " + Data.pwName(v.sv.power) + " (attendu " + Data.pwName(Data.PW_ORDER[firstOwned]) + ")");
            // seuils : 1 carte debloque, puis 3, 6, 9 et 12 cartes
            for (int c = 0; c < Data.PW_N; c++) { v.sv.pwLv[c] = c == MIS ? 1 : 0; v.sv.pwCards[c] = 0; }
            String steps = "";
            for (int k = 1; k <= 33; k++) { v.sv.addCard(FB); if (k == 1 || k == 4 || k == 10 || k == 19 || k == 31 || k == 33) steps += k + " cartes -> niveau " + v.sv.pwLv[FB] + "  "; }
            System.out.println("seuils : " + steps);
            // bonus en jeu : Boule de feu choisie, personnage Archimage
            for (int cardLv = 1; cardLv <= 5; cardLv++) {
                v.sv.pwLv[FB] = cardLv;
                v.sv.power = FB;
                v.sv.cls = 0;
                g.endless = true;
                g.start(0);
                g.enemies.clear();
                Game.Enemy e = g.spawn(3, g.px + 200, g.py, false);
                e.hp = e.maxHp = 1000000; e.spd = 0;
                int lv0 = g.sp[FB], mis0 = g.sp[MIS];
                g.sp[MIS] = 0;
                g.sp[FB] = 3;
                float hp0 = e.hp, lastCd = 0;
                for (int i = 0; i < 1800; i++) { g.inv = 1; g.sbNoSpawn = true; g.sandbox = true; float c0 = g.cd[FB]; g.update(0.0166f); if (g.cd[FB] > c0 + 0.3f) lastCd = g.cd[FB]; if (g.state != Game.RUN) bot(g, 0.0166f, true); }
                v.sv.power = MIS;
                g.start(0);
                System.out.println("Boule de feu carte niveau " + cardLv + " : au depart Boule de feu " + lv0 + " et Projectile arcane " + mis0 + ", degats en 30 s (niveau 3) " + (int) (hp0 - e.hp) + ", recharge " + lastCd + " s ; feu dans une partie sans ce pouvoir x" + g.elemMul[Data.FEU]);
            }
            // niveaux de depart des autres familles
            String st = "";
            for (int cardLv : new int[]{1, 2, 5}) {
                for (int c = 0; c < Data.PW_N; c++) v.sv.pwLv[c] = cardLv;
                v.sv.cls = 0; v.sv.power = MIS; g.start(0); st += " carte " + cardLv + " : Projectile arcane (Archimage) " + g.sp[MIS];
                v.sv.power = 16; g.start(0); st += ", etoiles " + g.star;
                v.sv.power = 17; g.start(0); st += ", rayon " + g.ray;
                v.sv.power = 18; g.start(0); st += ", champ " + g.field;
                v.sv.power = 19; g.start(0); st += ", eclat " + g.slash;
                v.sv.cls = 11; v.sv.power = 16; g.start(0); st += ", etoiles avec l'Astromancienne " + g.star + " |";
            }
            System.out.println("niveaux de depart :" + st);
            // 15 s de jeu avec chacun des vingt pouvoirs au niveau 5, personnage Pyromancien
            int okRun = 0;
            v.sv.cls = 1;
            for (int pw = 0; pw < Data.PW_N; pw++) {
                v.sv.power = pw;
                g.endless = true;
                g.start(0);
                for (int i = 0; i < 900; i++) { g.update(0.0166f); if (g.state != Game.RUN) bot(g, 0.0166f, true); }
                okRun++;
            }
            System.out.println("15 s de jeu avec chacun des pouvoirs au niveau 5 : " + okRun + "/" + Data.PW_N + " sans erreur");
            // tout au maximum : la boutique ne vend plus de cartes
            v.sv.gems = 500;
            v.screen = GameView.SHOP;
            for (int i = 0; i < 10; i++) frame(0.05f);
            tap(24 + 165, 140 + 62 + 150);
            for (int i = 0; i < 6; i++) frame(0.05f);
            System.out.println("tout au maximum : gemmes " + v.sv.gems + " (500 attendu, rien n'est vendu)");
            // sauvegarde de la 2.39 : les niveaux ranges par personnage passent au pouvoir de ce personnage
            v.sv.cls = 0; v.sv.power = MIS; v.sv.classes = 1 | 2 | 16 | 2048;
            v.sv.save();
            v.sv.p.edit().putString("pwLv", "").putString("pwCards", "").putString("clsLv", "1,3,0,0,2,0,0,0,0,0,0,1").putString("clsCards", "0,2,0,0,1,0,0,0,0,0,0,0").apply();
            v.sv.load();
            System.out.println("reprise 2.39 : Projectile arcane " + v.sv.pwLv[MIS] + ", Boule de feu " + v.sv.pwLv[FB] + " (jauge " + v.sv.pwCards[FB] + "), Portail d'ombre " + v.sv.pwLv[Data.S_PORTAL] + " (jauge " + v.sv.pwCards[Data.S_PORTAL] + "), etoiles " + v.sv.pwLv[16] + ", Pics de glace " + v.sv.pwLv[Data.S_SHARDS] + ", personnages gardes " + Integer.toBinaryString(v.sv.classes));
            System.exit(0);
        }
        if (mode.equals("shake")) {
            // part de secousse sur 60 s avec les deux eveils qui secouaient sans fin, puis avec chaque fusion
            Game g = v.g;
            for (int q = 0; q < 8; q++) {
                g.endless = true;
                g.start(0);
                if (q == 0) { g.ray = 7; g.rayEvo = 2; }
                else if (q == 1) { g.star = 7; g.starEvo = 2; }
                else g.sp[Data.F_ERUPTION + q - 2] = 1;
                int on = 0, n = 3600;
                float max = 0;
                for (int i = 0; i < n; i++) {
                    g.inv = 1;
                    g.hp = g.maxHp;
                    g.update(0.0166f);
                    if (g.state != Game.RUN) bot(g, 0.0166f, true);
                    if (g.shake > 0) on++;
                    max = Math.max(max, g.shake);
                }
                System.out.println((q == 0 ? "Rayon eveille" : q == 1 ? "Etoiles eveillees" : Data.SPELL[Data.F_ERUPTION + q - 2]) + " : ecran secoue " + (100 * on / n) + " % du temps, secousse la plus longue " + max + " s");
            }
            System.exit(0);
        }
        if (mode.equals("bossresume")) {
            Game g = v.g;
            float[] quit = {100, 250, 400, 185};
            for (int q = 0; q < quit.length; q++) {
                g.endless = true;
                g.start(0);
                int spawns = 0;
                boolean had = false;
                String log = "";
                while (g.time < quit[q] || (q == 3 && g.boss == null && g.time < 181)) {
                    g.inv = 1; g.hp = g.maxHp;
                    g.update(0.0166f);
                    if (g.state != Game.RUN) bot(g, 0.0166f, true);
                    if (g.boss != null && !had) log += " boss a " + (int) g.time + " s,";
                    had = g.boss != null;
                    if (q == 3 && g.boss != null) break;
                    if (g.boss != null) { g.boss.hp = 1; }
                }
                boolean inFight = g.boss != null;
                String snap = g.snapshot();
                float tq = g.time;
                g.start(0);
                boolean ok = g.restore(snap);
                had = false;
                String after = "";
                float realT = 0;
                while (g.time < tq + 200 && realT < 400) {
                    g.inv = 1; g.hp = g.maxHp;
                    g.update(0.0166f);
                    realT += 0.0166f;
                    if (g.state != Game.RUN) bot(g, 0.0166f, true);
                    if (g.boss != null && !had) after += " boss a " + (int) g.time + " s,";
                    had = g.boss != null;
                    if (g.boss != null) g.boss.hp = 1;
                }
                System.out.println("quitte a " + (int) tq + " s" + (inFight ? " (en plein boss)" : "") + " | avant :" + log + " | apres reprise (" + ok + ") :" + after);
            }
            System.exit(0);
        }
        if (mode.equals("powers")) {
            // etoiles fixes, champ d'orage et eclat fulgurant : chaque eveil seul, degats sur 10 s et capture
            Game g = v.g;
            v.screen = GameView.PLAY;
            String[] nm = {"etoiles niv 4", "champ niv 3", "champ Surtension", "champ Paralysie", "champ Onde de braise", "eclat niv 3", "eclat Coeur blanc", "eclat Deluge", "eclat Griffes", "eclat niv 6"};
            for (int q = 0; q < nm.length; q++) {
                g.endless = true;
                g.start(0);
                for (int i = 0; i < Data.N_SPELL; i++) g.sp[i] = 0;
                g.star = g.ray = 0;
                if (q == 0) g.star = 4;
                else if (q == 1) g.field = 3;
                else if (q <= 4) { g.field = 7; g.fieldEvo = q - 1; }
                else if (q == 5) g.slash = 3;
                else if (q == 9) g.slash = 6;
                else { g.slash = 7; g.slashEvo = q - 5; }
                g.enemies.clear();
                for (int i = 0; i < 30; i++) {
                    double an = i * 0.2094 * 2 + 0.3;
                    Game.Enemy e = g.spawn(3, g.px + (float) Math.cos(an) * (110 + (i % 5) * 50), g.py + (float) Math.sin(an) * (110 + (i % 5) * 50), false);
                    e.hp = e.maxHp = 1000000;
                    e.spd = 0;
                }
                float hp0 = 0;
                for (int i = 0; i < g.enemies.size(); i++) hp0 += g.enemies.get(i).hp;
                float sx0 = g.starX(0) - g.px, sy0 = g.starY(0) - g.py, drift = 0, dirOk = 0, dirN = 0;
                int stunned = 0, shots = 0;
                for (int i = 0; i < 600; i++) {
                    g.inv = 1;
                    g.hp = g.maxHp;
                    // le mage marche en rond : l'eclat doit partir dans le sens de la marche
                    g.joyX = (float) Math.cos(i * 0.012);
                    g.joyY = (float) Math.sin(i * 0.012);
                    int before = g.flashes.size();
                    g.update(0.0166f);
                    if (g.state != Game.RUN) bot(g, 0.0166f, true);
                    if (g.flashes.size() > before && (q == 5 || q == 6 || q == 9)) {
                        Game.Flash f = g.flashes.get(g.flashes.size() - 1);
                        dirN++;
                        if (f.ux * g.faceX + f.uy * g.faceY > 0.98f) dirOk++;
                    }
                    if (q == 0) drift = Math.max(drift, Math.abs(g.starX(0) - g.px - sx0) + Math.abs(g.starY(0) - g.py - sy0));
                    for (int k = 0; k < g.enemies.size(); k++) if (g.enemies.get(k).stun > 0) { stunned++; break; }
                    boolean flying = false;
                    for (int k = 0; k < g.flashes.size(); k++) if (g.flashes.get(k).life < 0.5f && g.flashes.get(k).life > 0.3f) flying = true;
                    boolean want = q == 0 ? i == 200 : q <= 4 ? (q == 4 ? has(g, Game.FF_WAVE, 0.5f) : i == 200) : flying;
                    if (want && shots == 0) { shots++; frame(0.001f); shot("pw" + q); }
                }
                float hp1 = 0;
                for (int i = 0; i < g.enemies.size(); i++) hp1 += g.enemies.get(i).hp;
                System.out.println(nm[q] + " : degats en 10 s " + (int) (hp0 - hp1) + (q == 0 ? ", deplacement des etoiles " + drift : "") + (q == 3 ? ", images avec un ennemi etourdi " + stunned : "") + (dirN > 0 ? ", eclats partis dans le sens de la marche " + (int) dirOk + "/" + (int) dirN : "") + ", capture " + shots);
            }
            System.exit(0);
        }
        if (mode.equals("xfus")) {
            // chaque fusion d'eveil : proposee au bon moment, prise, sort absorbe jamais repropose, effets en jeu
            Game g = v.g;
            v.screen = GameView.PLAY;
            int okAll = 0;
            for (int q = 0; q < Data.XFUSION.length; q++) {
                int[] x = Data.XFUSION[q];
                g.endless = true;
                g.start(0);
                for (int i = 0; i < Data.N_SPELL; i++) g.sp[i] = 0;
                g.star = g.ray = 0;
                if (x[0] == 0) { g.star = 7; g.starEvo = x[1]; }
                else if (x[0] == 1) { g.ray = 7; g.rayEvo = x[1]; }
                else if (x[0] == 2) { g.sp[Data.S_BOULDER] = 7; g.rockEvo = x[1]; }
                else if (x[0] == 3) { g.field = 7; g.fieldEvo = x[1]; }
                else { g.slash = 7; g.slashEvo = x[1]; }
                // sort a absorber au niveau 6 : pas encore de fusion ; au niveau 7 : fusion proposee
                g.sp[x[2]] = 6;
                g.pendingLv = 1; g.state = Game.LEVELUP; g.rollChoices();
                boolean early = false;
                for (int k = 0; k < g.nFusion; k++) if (g.fusion[k] == 100 + q) early = true;
                g.sp[x[2]] = 7;
                g.rollChoices();
                int at = -1, wrong = 0;
                for (int k = 0; k < g.nFusion; k++) { if (g.fusion[k] == 100 + q) at = k; else if (g.fusion[k] >= 100 && Data.XFUSION[g.fusion[k] - 100][1] != x[1]) wrong++; }
                if (q == 7) { for (int i = 0; i < 8; i++) frame(0.05f); shot("xf_rang"); float y0 = (VH - 80 - (210 + g.nChoice * 222 + 232)) / 2, rowY = y0 + 210 + g.nChoice * 222; tap(360, rowY + 60); for (int i = 0; i < 20; i++) frame(0.05f); shot("xf_carte"); tap(360, VH + 9999); }
                if (at >= 0) g.fuse(at);
                boolean taken = g.xf[x[0]] == q + 1 && g.sp[x[2]] == 0 && g.fused(x[2]);
                int again = 0;
                g.pendingLv = 1; g.state = Game.LEVELUP;
                for (int i = 0; i < 300; i++) { g.rollChoices(); for (int k = 0; k < g.nChoice; k++) if (g.choice[k] == x[2]) again++; for (int k = 0; k < g.nFusion; k++) if (g.fusion[k] == 100 + q) again++; }
                g.state = Game.RUN; g.pendingLv = 0;
                // en jeu : 12 s au milieu de monstres
                g.enemies.clear();
                for (int i = 0; i < 30; i++) {
                    double an = i * 0.2094 * 2 + 0.3;
                    Game.Enemy e = g.spawn(3, g.px + (float) Math.cos(an) * (110 + (i % 5) * 50), g.py + (float) Math.sin(an) * (110 + (i % 5) * 50), false);
                    e.hp = e.maxHp = 1000000;
                    e.spd = 0;
                }
                float hp0 = 0;
                for (int i = 0; i < g.enemies.size(); i++) hp0 += g.enemies.get(i).hp;
                int procs0 = g.xprocs, shook = 0, shots = 0;
                for (int i = 0; i < 720; i++) {
                    g.inv = 1;
                    g.hp = g.maxHp;
                    g.joyX = (float) Math.cos(i * 0.012);
                    g.joyY = (float) Math.sin(i * 0.012);
                    g.update(0.0166f);
                    if (g.state != Game.RUN) bot(g, 0.0166f, true);
                    if (g.shake > 0) shook++;
                    if (i == 300 && (q == 1 || q == 4 || q == 6 || q == 7 || q == 9 || q == 11 || q == 14 || q == 18)) { shots++; frame(0.001f); shot("xf" + q); }
                }
                float hp1 = 0;
                for (int i = 0; i < g.enemies.size(); i++) hp1 += g.enemies.get(i).hp;
                String snap = g.snapshot();
                g.start(0);
                g.restore(snap);
                boolean kept = g.xf[x[0]] == q + 1;
                boolean ok = !early && at >= 0 && wrong == 0 && taken && again == 0 && g.xprocs - procs0 > 3 && kept;
                if (ok) okAll++;
                System.out.println((ok ? "OK  " : "ECHEC ") + Data.XFUSION_NAME[q] + " : proposee trop tot " + early + ", proposee au niveau 7 " + (at >= 0) + ", prise " + taken + ", reproposee " + again + ", sorts relaches en 12 s " + (g.xprocs - procs0) + ", degats " + (int) (hp0 - hp1) + ", ecran secoue " + (100 * shook / 720) + " %, gardee apres reprise " + kept);
            }
            System.out.println("fusions d'eveil correctes : " + okAll + "/" + Data.XFUSION.length);
            // ecran d'eveil : toucher chaque anneau montre ses fusions
            g.start(0);
            g.ray = 6; g.sp[Data.S_FIREBALL] = 7; g.sp[Data.S_SINGULARITY] = 3;
            g.pendingLv = 1; g.state = Game.LEVELUP; g.nChoice = 1; g.choice[0] = Game.C_RAY;
            g.choose(0);
            float top = Math.max(90, VH * 0.11f), cy = top + 250;
            for (int i = 0; i < 3; i++) {
                double ra = Math.toRadians(-90 + i * 120);
                tap(360 + (float) Math.cos(ra) * 150 * 1.15f, cy + 30 + (float) Math.sin(ra) * 150);
                for (int k = 0; k < 6; k++) frame(0.05f);
                shot("xf_eveil" + i);
            }
            float ty = cy + 150 + 150, by = Math.min(VH - 108, ty + 430);
            tap(360, by + 40);
            for (int k = 0; k < 4; k++) frame(0.05f);
            System.out.println("eveil appris par le bouton : eveil du rayon = " + g.rayEvo + " (3 attendu), etat " + g.state);
            // livre des fusions : onglet du rayon
            g.pendingLv = 1; g.state = Game.LEVELUP; g.rollChoices();
            for (int k = 0; k < 20; k++) frame(0.05f);
            tap(360, VH - 48);
            for (int k = 0; k < 12; k++) frame(0.05f);
            shot("xf_livre0");
            tap(66 + 2 * 117.6f, Math.max(14, (VH - 1210) / 2) + 128);
            for (int k = 0; k < 6; k++) frame(0.05f);
            shot("xf_livre2");
            tap(66 + 4 * 117.6f, Math.max(14, (VH - 1210) / 2) + 128);
            for (int k = 0; k < 6; k++) frame(0.05f);
            shot("xf_livre4");
            System.out.println("livre ouvert : onglet " + v.bookTabForTest());
            System.exit(0);
        }
        if (mode.equals("sandbox")) {
            // bac a sable : code d'acces (donne en argument, jamais ecrit ici), panneau, outils, et rien d'enregistre
            String good = a.length > 3 ? a[3] : "";
            Game g = v.g;
            v.sv.coins = 1234; v.sv.gems = 56; v.sv.realm = 0;
            v.sv.save();
            String before = v.sv.coins + "/" + v.sv.gems + "/" + v.sv.totalKills + "/" + v.sv.runs + "/" + v.sv.realmsOpen + "/" + v.sv.relics + "/" + java.util.Arrays.toString(v.sv.best) + java.util.Arrays.toString(v.sv.clsXp) + java.util.Arrays.toString(v.sv.seen) + java.util.Arrays.toString(v.sv.bossKills) + "/" + v.sv.run + "/" + v.sv.potions;
            v.screen = GameView.OPTS;
            for (int i = 0; i < 20; i++) frame(0.05f);
            shot("sb_reglages");
            float rowY = 150 + 98 * 9 + 38;
            tap(360, rowY);
            for (int i = 0; i < 10; i++) frame(0.05f);
            shot("sb_code");
            float y0 = Math.max(410, VH - 640);
            String[] tries = {"111111", "25100", good};
            for (int q = 0; q < tries.length; q++) {
                for (int i = 0; i < tries[q].length(); i++) {
                    int d = tries[q].charAt(i) - '0', k = d == 0 ? 10 : d - 1;
                    tap(105 + (k % 3) * 170 + 85, y0 + (k / 3) * 104 + 52);
                }
                if (tries[q].length() < 6) tap(105 + 2 * 170 + 85, y0 + 3 * 104 + 52);
                for (int i = 0; i < 4; i++) frame(0.05f);
                System.out.println("essai " + (q + 1) + " (" + (q == 2 ? "bon code" : q == 0 ? "mauvais code" : "code incomplet valide") + ") : bac a sable ouvert = " + v.sandboxUnlocked());
            }
            for (int i = 0; i < 10; i++) frame(0.05f);
            // on quitte le jeu puis on revient : le code est redemande
            v.onAppPause();
            v.onAppResume();
            System.out.println("apres avoir quitte le jeu : bac a sable ouvert = " + v.sandboxUnlocked());
            tap(360, rowY);
            for (int i = 0; i < 8; i++) frame(0.05f);
            System.out.println("appui sur la ligne : partie d'essai lancee = " + (v.screen == GameView.PLAY) + " (le pave du code revient)");
            for (int i = 0; i < good.length(); i++) {
                int d = good.charAt(i) - '0', k = d == 0 ? 10 : d - 1;
                tap(105 + (k % 3) * 170 + 85, y0 + (k / 3) * 104 + 52);
            }
            for (int i = 0; i < 10; i++) frame(0.05f);
            System.out.println("code retape : bac a sable ouvert = " + v.sandboxUnlocked());
            // une nouvelle ouverture du jeu (nouvelle vue, meme sauvegarde) demande aussi le code
            GameView fresh = new GameView(new Context());
            System.out.println("jeu relance : bac a sable ouvert = " + fresh.sandboxUnlocked());
            tap(360, rowY);
            for (int i = 0; i < 14; i++) frame(0.05f);
            System.out.println("lancement : ecran de jeu " + (v.screen == GameView.PLAY) + ", partie d'essai " + g.sandbox + ", en pause " + v.paused + ", invincible " + g.sbGod);
            shot("sb_sorts");
            float py0 = Math.max(10, (VH - 1250) / 2), top = py0 + 180, room = VH - 104 - top;
            // onglet Sorts : + sur la boule de feu (case 1), appui sur le nom du meteore (case 2) -> niveau 7
            float hs = Math.min(124, room / 8), eh = Math.min(38, hs * 0.34f);
            int fb0 = g.sp[1];
            tap(14 + 348 + 344 - 35, top + 40);
            tap(14 + 348 + 344 - 35, top + 40);
            tap(14 + 100, top + hs + 40);
            System.out.println("sorts : boule de feu " + fb0 + " -> " + g.sp[1] + ", meteore -> " + g.sp[2]);
            // eveils des sorts : 2e eveil de la Nova (case 3, niveau 0 -> 7 d'un appui), puis un second appui le retire ; 3e eveil des rochers (case 9)
            float ey3 = top + hs + hs - 8 - eh / 2, ey9 = top + 4 * hs + hs - 8 - eh / 2;
            tap(14 + 348 + 115 + 56, ey3);
            int nv = g.sp[Data.S_NOVA], ne = g.spEvo[Data.S_NOVA];
            for (int i = 0; i < 3; i++) frame(0.05f);
            shot("sb_eveils");
            tap(14 + 348 + 115 + 56, ey3);
            int ne2 = g.spEvo[Data.S_NOVA];
            tap(14 + 348 + 115 + 56, ey3);
            tap(14 + 348 + 2 * 115 + 56, ey9);
            System.out.println("eveils des sorts : Nova niveau " + nv + " eveil " + ne + ", second appui -> " + ne2 + ", repose -> " + g.spEvo[Data.S_NOVA] + " ; rochers eveil " + g.rockEvo + " niveau " + g.sp[Data.S_BOULDER]);
            // onglet Pouvoirs : eveil 2 du rayon (ligne 1, puce 2), puis sa fusion
            tap(14 + 139 + 67, py0 + 137);
            float hp = Math.min(190, room / 5), ch = Math.min(52, (hp - 76) / 2);
            tap(22 + 228 + 111, top + hp + 64 + ch / 2);
            for (int i = 0; i < 4; i++) frame(0.05f);
            tap(22 + 150, top + hp + 68 + ch + ch / 2);
            System.out.println("pouvoirs : rayon niveau " + g.ray + ", eveil " + g.rayEvo + ", fusion d'eveil " + (g.xf[1] > 0 ? Data.XFUSION_NAME[g.xf[1] - 1] : "aucune"));
            // etoiles : + trois fois
            for (int i = 0; i < 3; i++) tap(660, top + 8 + 25);
            System.out.println("pouvoirs : etoiles niveau " + g.star);
            shot("sb_pouvoirs");
            // onglet Fusions : trou noir (ligne 3)
            tap(14 + 2 * 139 + 67, py0 + 137);
            float hf = Math.min(120, room / 6);
            tap(360, top + 2 * hf + hf / 2);
            System.out.println("fusions : " + Data.SPELL[Data.FUSION[2][0]] + " = " + g.sp[Data.FUSION[2][0]]);
            shot("sb_fusions");
            // onglet Passifs : puissance au maximum d'un appui sur le nom
            tap(14 + 3 * 139 + 67, py0 + 137);
            float hpa = Math.min(110, room / 4);
            tap(14 + 100, top + hpa + hpa / 2);
            System.out.println("passifs : " + Data.PASSIVE[2] + " = " + g.pas[2] + ", degats x" + g.dmgMul);
            shot("sb_passifs");
            // onglet Outils : monstres coupes, cibles, boss appele
            tap(14 + 4 * 139 + 67, py0 + 137);
            float ht = Math.min(84, room / 10);
            tap(360, top + 1 * ht + ht / 2);
            tap(360, top + 2 * ht + ht / 2);
            int dummies = g.enemies.size();
            shot("sb_outils");
            tap(300, VH - 54);
            for (int i = 0; i < 6; i++) frame(0.05f);
            System.out.println("outils : monstres coupes " + g.sbNoSpawn + ", cibles posees " + dummies + ", retour en jeu " + (!v.paused));
            v.screen = GameView.PLAY;
            float hpMin = g.maxHp;
            int e0 = g.enemies.size();
            for (int i = 0; i < 900; i++) {
                g.joyX = (float) Math.cos(i * 0.01); g.joyY = (float) Math.sin(i * 0.01);
                g.update(0.0166f);
                if (g.state != Game.RUN) bot(g, 0.0166f, true);
                hpMin = Math.min(hpMin, g.hp);
                if (i == 500) { frame(0.001f); shot("sb_jeu"); }
            }
            g.picks.clear();
            System.out.println("compteurs pendant la partie d'essai : pieces " + g.runCoins + ", gemmes " + g.runGems);
            System.out.println("15 s de jeu, monstres coupes : monstres " + e0 + " -> " + g.enemies.size() + " (aucun nouveau), vie minimale " + (int) hpMin + "/" + (int) g.maxHp);
            g.sbBoss();
            for (int i = 0; i < 120; i++) { g.update(0.0166f); if (g.state != Game.RUN) bot(g, 0.0166f, true); }
            System.out.println("boss appele monstres coupes : boss present " + (g.boss != null) + ", arene " + g.arena);
            g.sbClear();
            if (g.boss != null) { g.boss.hp = 1; }
            g.sbNoSpawn = false;
            g.time = Data.CLASSIC - 2;
            int open0 = v.sv.realmsOpen;
            for (int i = 0; i < 1500; i++) { g.update(0.0166f); if (g.state != Game.RUN) bot(g, 0.0166f, true); stay(g); if (g.boss != null) g.boss.hp = Math.min(g.boss.hp, 5); }
            System.out.println("apres 12:00 en bac a sable : temps " + (int) g.time + " s, tues " + g.kills + ", royaumes ouverts " + open0 + " -> " + v.sv.realmsOpen + ", partie toujours en cours " + (g.state != Game.DEAD));
            // 12:00 franchi pour de bon, sans boss pour arreter l'horloge
            g.startSandbox(0);
            g.sbNoSpawn = true;
            g.time = Data.CLASSIC - 1;
            g.bossNext = 99999;
            for (int i = 0; i < 240; i++) { g.update(0.0166f); if (g.state != Game.RUN) bot(g, 0.0166f, true); }
            System.out.println("12:00 franchi en bac a sable : temps " + (int) g.time + " s, royaumes ouverts " + open0 + " -> " + v.sv.realmsOpen + ", partie toujours en cours " + (g.state == Game.RUN) + ", victoire " + g.won);
            g.sbNoSpawn = false;
            v.saveRun();
            // mort sans invincibilite
            g.sbGod = false;
            g.revives = 0;
            for (int i = 0; i < 4000 && g.state != Game.DEAD; i++) { g.hp = Math.min(g.hp, 1); g.inv = 0; g.update(0.0166f); if (g.state == Game.LEVELUP || g.state == Game.CHEST || g.state == Game.EVOLVE) bot(g, 0.0166f, true); }
            for (int i = 0; i < 20; i++) frame(0.05f);
            shot("sb_fin");
            String after = v.sv.coins + "/" + v.sv.gems + "/" + v.sv.totalKills + "/" + v.sv.runs + "/" + v.sv.realmsOpen + "/" + v.sv.relics + "/" + java.util.Arrays.toString(v.sv.best) + java.util.Arrays.toString(v.sv.clsXp) + java.util.Arrays.toString(v.sv.seen) + java.util.Arrays.toString(v.sv.bossKills) + "/" + v.sv.run + "/" + v.sv.potions;
            System.out.println("mort : etat fin " + (g.state == Game.DEAD) + ", pieces gagnees " + g.earned + ", gemmes " + g.runGems);
            System.out.println("sauvegarde identique avant et apres : " + before.equals(after));
            if (!before.equals(after)) { System.out.println(" avant " + before); System.out.println(" apres " + after); }
            System.exit(0);
        }
        if (mode.equals("multi")) {
            // salon multijoueur avec de vrais appuis, contre un serveur relais local (argument : son adresse)
            v.lobbyUrl = a.length > 3 ? a[3] : "ws://127.0.0.1:18123/";
            v.sv.pseudo = "";
            frame(0.016f);
            shot("m0_accueil");
            tap(360, VH - 254);
            System.out.println("ecran multijoueur : " + (v.screen == GameView.MULTI));
            shot("m1_clavier");
            float ky = Math.max(400, VH - 620);
            String[] rows = {"1234567890", "AZERTYUIOP", "QSDFGHJKLM", "WXCVBN-_"};
            for (char ch : "MARTIN5".toCharArray()) {
                for (int r = 0; r < 4; r++) {
                    int i = rows[r].indexOf(ch);
                    if (i >= 0) tap((720 - rows[r].length() * 66) / 2f + i * 66 + 33, ky + r * 88 + 40);
                }
            }
            tap(190, ky + 4 * 88 + 50);
            tap(530, ky + 4 * 88 + 50);
            System.out.println("pseudo saisi (MARTIN5 moins un efface) : " + v.sv.pseudo);
            netWait(200);
            System.out.println("connecte : " + (v.lobby != null && v.lobby.online()) + ", pseudo confirme : " + (v.lobby == null ? "" : v.lobby.pseudo));
            shot("m2_salon");
            Lobby lea = new Lobby(v.lobbyUrl, "Léa"), tom = new Lobby(v.lobbyUrl, "Tom");
            for (int i = 0; i < 100; i++) { lea.update(0.016f); tom.update(0.016f); Thread.sleep(10); }
            lea.create(2, 1);
            for (int i = 0; i < 60; i++) { lea.update(0.016f); Thread.sleep(10); }
            v.lobby.refresh();
            netWait(80);
            System.out.println("parties vues : " + v.lobby.rooms.size() + (v.lobby.rooms.isEmpty() ? "" : " (" + v.lobby.rooms.get(0).name + ", " + v.lobby.rooms.get(0).players + "/4)"));
            shot("m3_liste");
            tap(300, 640);
            netWait(80);
            for (int i = 0; i < 30; i++) lea.update(0.016f);
            System.out.println("entre dans la partie de Léa : " + v.lobby.inRoom() + ", place " + v.lobby.slot + ", hote ? " + v.lobby.isHost() + ", vu par Léa : " + java.util.Arrays.toString(lea.names));
            shot("m4_salle");
            tap(586, 770);
            netWait(60);
            System.out.println("un invite ne peut pas changer la difficulte : " + (v.lobby.diff == 2));
            float by = Math.max(688 + 44 + 96 + 70, VH - 200);
            tap(360, by + 138);
            netWait(60);
            System.out.println("quitte : " + !v.lobby.inRoom());
            lea.leave();
            for (int i = 0; i < 30; i++) { lea.update(0.016f); Thread.sleep(10); }
            tap(130, 336);
            tap(360, 436);
            netWait(80);
            System.out.println("cree sa partie : " + v.lobby.inRoom() + ", hote ? " + v.lobby.isHost() + ", code " + v.lobby.code + ", difficulte " + v.lobby.diff);
            lea.join(v.lobby.code);
            tom.join(v.lobby.code.toLowerCase());
            for (int i = 0; i < 60; i++) { lea.update(0.016f); tom.update(0.016f); Thread.sleep(10); }
            netWait(60);
            tap(586, 770);
            netWait(60);
            for (int i = 0; i < 30; i++) { lea.update(0.016f); tom.update(0.016f); Thread.sleep(5); }
            System.out.println("joueurs : " + java.util.Arrays.toString(v.lobby.names) + ", difficulte changee par l'hote et vue par Léa : " + v.lobby.diff + " / " + lea.diff);
            v.sv.realmsOpen = 3;
            tap(500, 858);
            netWait(50);
            for (int i = 0; i < 30; i++) { lea.update(0.016f); Thread.sleep(5); }
            System.out.println("royaume change par l'hote : " + Data.REALM[v.lobby.realm] + ", vu par Lea : " + Data.REALM[lea.realm]);
            tap(70, 858);
            tap(70, 858);
            netWait(50);
            System.out.println("deux fois en arriere : " + Data.REALM[v.lobby.realm]);
            shot("m5_hote");
            v.onBack();
            for (int i = 0; i < 60; i++) { lea.update(0.016f); frame(0.016f); Thread.sleep(10); }
            System.out.println("l'hote quitte : hote hors partie " + !v.lobby.inRoom() + ", Léa hors partie " + !lea.inRoom() + " (" + lea.error + ")");
            v.onBack();
            System.out.println("retour accueil : " + (v.screen == GameView.HOME) + ", connexion fermee : " + (v.lobby == null));
            // serveur injoignable
            v.lobbyUrl = "ws://127.0.0.1:1/";
            tap(360, VH - 254);
            netWait(60);
            System.out.println("serveur injoignable : " + v.lobby.error);
            shot("m7_erreur");
            System.exit(0);
        }
        if (mode.equals("flow")) {
            // enchainement d'une partie avec de vrais appuis : accueil, royaume, joystick, pause, abandon, rejouer
            frame(0.016f);
            v.updateAvailable = true;
            shot("home_update");
            v.updateAvailable = false;
            tap(360, VH - 370);
            for (int qq = 0; qq < 30; qq++) frame(0.016f);
            tapPlayWith();
            float arrowY = 190;
            shot("r0_royaume");
            tap(630, arrowY);
            tap(200, VH - 105);
            shotNow("toast", 2);
            System.out.println("royaume verrouille touche : ecran=" + v.screen + " (1 = toujours sur les royaumes)");
            tap(90, arrowY);
            tap(200, VH - 105);
            System.out.println("classique : sans limite ? " + v.g.endless);
            Game g = v.g;
            System.out.println("partie lancee : ecran=" + v.screen + " etat=" + g.state);
            float x0 = g.px, y0 = g.py;
            v.onTouchEvent(new MotionEvent(MotionEvent.ACTION_DOWN, 300 * v.sc, 1200 * v.sc));
            v.onTouchEvent(new MotionEvent(MotionEvent.ACTION_MOVE, 380 * v.sc, 1200 * v.sc));
            for (int i = 0; i < 60; i++) frame(0.016f);
            shotNow("stick", 1);
            v.onTouchEvent(new MotionEvent(MotionEvent.ACTION_UP, 380 * v.sc, 1200 * v.sc));
            System.out.println("joystick vers la droite pendant 1 s : dx=" + Math.round(g.px - x0) + " dy=" + Math.round(g.py - y0));
            v.onTouchEvent(new MotionEvent(MotionEvent.ACTION_DOWN, (VW() - 56) * v.sc, 68 * v.sc));
            v.onTouchEvent(new MotionEvent(MotionEvent.ACTION_UP, (VW() - 56) * v.sc, 68 * v.sc));
            for (int i = 0; i < 40; i++) frame(0.016f);
            System.out.println("bouton pause : pause=" + v.paused);
            float t0 = g.time;
            for (int i = 0; i < 30; i++) frame(0.016f);
            System.out.println("temps fige pendant la pause : " + (g.time == t0));
            tap(360, VH / 2 + 273);
            System.out.println("apres Reprendre : pause=" + v.paused);
            v.onBack();
            for (int i = 0; i < 40; i++) frame(0.016f);
            tap(360, VH / 2 + 363);
            for (int i = 0; i < 40; i++) frame(0.016f);
            System.out.println("apres Abandonner : etat=" + g.state + " (2 = fin de partie)");
            shot("flow_over");
            tap(215, VH / 2 + 314);
            System.out.println("apres Rejouer : ecran=" + v.screen + " etat=" + g.state + " temps=" + g.time);
            // coffre : trois artefacts proposes, appui sur la deuxieme carte
            int coins = g.runCoins;
            float hp0 = g.maxHp;
            g.chestQueue = 1;
            for (int i = 0; i < 50; i++) frame(0.016f);
            String offered = g.nArt + " cartes : " + Data.ART[g.artChoice[0]] + " / " + Data.ART[g.artChoice[1]] + " / " + Data.ART[g.artChoice[2]];
            int want = g.artChoice[1];
            float y = Math.max(8, (VH - (210 + 3 * 222)) / 2) + 210;
            System.out.println("coffre : etat=" + g.state + " (3 = choix d'artefact), " + offered);
            tap(360, y + 222 + 98);
            System.out.println("appui carte 2 -> etat=" + g.state + ", artefact obtenu=" + (g.art[want] ? Data.ART[want] : "AUCUN") + ", total=" + g.artCount + ", pieces gagnees=" + (g.runCoins - coins));
            return;
        }
        if (mode.equals("ui")) {
            v.sv.coins = 90000;
            v.sv.gems = 4000;
            frame(0.016f);
            // boutique : potion, sac, puis toutes les reliques en faisant defiler
            tap(100, VH - 110);
            tap(600, 250);
            tap(600, 380);
            for (int k = 0; k < 9; k++) {
                for (int yy = 300; yy < VH - 60; yy += 120) tap(600, yy);
                drag(360, VH - 200, VH - 700);
            }
            System.out.println("boutique : potions=" + v.sv.potions + " reliques=" + Integer.toBinaryString(v.sv.relics) + " pieces=" + v.sv.coins + " gemmes=" + v.sv.gems);
            tap(54, 58);
            // recherche ADN : points, puis recherches dans chaque onglet
            tap(270, VH - 110);
            int coins0 = v.sv.coins;
            for (int k = 0; k < 10; k++) tap(560, 172);
            System.out.println("achat de points ADN : adn=" + v.sv.adn + " pieces depensees=" + (coins0 - v.sv.coins) + " (attendu 60+65+...+105 = 825), prix suivant=" + Data.adnPrice(v.sv.adnBought));
            v.sv.adn = 5000;
            shot("ui_lab0");
            // glisser d'un doigt deplace la carte ; les boutons + et - changent le zoom
            float[] p0 = v.labScreen(0);
            v.onTouchEvent(new MotionEvent(MotionEvent.ACTION_DOWN, 300 * v.sc, 700 * v.sc));
            for (int q = 1; q <= 10; q++) { v.onTouchEvent(new MotionEvent(MotionEvent.ACTION_MOVE, (300 + q * 12) * v.sc, (700 + q * 6) * v.sc)); frame(0.016f); }
            v.onTouchEvent(new MotionEvent(MotionEvent.ACTION_UP, 420 * v.sc, 760 * v.sc));
            for (int i = 0; i < 10; i++) frame(0.016f);
            float[] p1 = v.labScreen(0);
            System.out.printf("carte glissee de (120, 60) : un talent passe de (%.0f, %.0f) a (%.0f, %.0f)%n", p0[0], p0[1], p1[0], p1[1]);
            tap(664, 236 + 60);
            for (int i = 0; i < 40; i++) frame(0.016f);
            float[] p2 = v.labScreen(1), p3 = v.labScreen(3);
            tap(664, 236 + 146);
            tap(664, 236 + 146);
            for (int i = 0; i < 40; i++) frame(0.016f);
            float[] p4 = v.labScreen(1), p5 = v.labScreen(3);
            System.out.printf("ecart entre deux talents : %.0f apres +, %.0f apres deux fois -%n", Math.abs(p2[0] - p3[0]), Math.abs(p4[0] - p5[0]));
            tap(664, 236 + 232);
            for (int i = 0; i < 40; i++) frame(0.016f);
            // l'ordre suit les dependances : chaque talent est touche sur la carte, puis recherche cinq fois
            for (int t = 0; t < Data.TAB_NODES.length; t++) {
                for (int k : Data.TAB_NODES[t]) {
                    float[] at = v.labScreen(k);
                    if (at[1] < 250 || at[1] > VH - 280 || at[0] < 20 || at[0] > 600) {
                        // hors de l'ecran : retour a la vue d'ensemble
                        tap(664, 236 + 232);
                        for (int i = 0; i < 40; i++) frame(0.016f);
                        at = v.labScreen(k);
                    }
                    tap(at[0], at[1]);
                    for (int i = 0; i < 40; i++) frame(0.016f);
                    for (int q = 0; q < 5; q++) tap(200, VH - 62);
                }
            }
            shot("ui_lab");
            System.out.println("adn=" + v.sv.adn + " talents=" + java.util.Arrays.toString(v.sv.talent));
            tap(54, 58);
            // personnages : voir, choisir, equiper puis retirer une relique
            v.sv.classes = 4095;
            v.sv.relics = 7;
            tap(440, VH - 110);
            for (int c = 0; c < 6; c++) {
                tap(16 + c * 116 + 50, 180);
                shot("ui_cls" + c);
            }
            tap(16 + 2 * 116 + 50, 180);
            tap(505, 402 + 318 + 28);
            shot("ui_chars");
            System.out.println("personnage choisi d'un appui sur Choisir : cls=" + v.sv.cls + " (2 attendu), equip=" + java.util.Arrays.toString(v.sv.equip));
            // premier emplacement de relique (titre a 970, cases de 1032 a 1208), puis la premiere relique de la liste (a partir de 1288)
            tap(130, 1120);
            shot("ui_pick");
            tap(360, 1340);
            System.out.println("apres choix : equip=" + java.util.Arrays.toString(v.sv.equip));
            tap(130, 1120);
            tap(360, 1316);
            System.out.println("apres retrait : equip=" + java.util.Arrays.toString(v.sv.equip));
            shot("ui_pick2");
            System.out.println("equip=" + java.util.Arrays.toString(v.sv.equip));
            tap(54, 58);
            // parametres : bascules puis effacement
            tap(VW() - 56, 56);
            for (int k = 0; k < 6; k++) tap(360, 188 + k * 98);
            shot("ui_opts");
            for (int k = 0; k < 3; k++) tap(468, 188);
            for (int k = 0; k < 12; k++) tap(468, 286);
            tap(660, 286);
            shot("ui_volume");
            System.out.println("reglages : musique=" + v.sv.musicVol + " % (3 appuis sur -) sons=" + v.sv.soundVol + " % (12 appuis sur - puis 1 sur +) qualite=" + v.sv.quality);
            tap(360, 776);
            System.out.println("sorts des coequipiers apres un appui : " + v.sv.mateFx);
            tap(360, 776);
            tap(360, 874);
            System.out.println("effets des coequipiers apres un appui : " + v.sv.mateAura);
            tap(360, 874);
            tap(360, 972);
            int l1 = v.sv.lang;
            tap(360, 972);
            System.out.println("langue : un appui -> " + Lang.NAME[l1] + ", un autre -> " + Lang.NAME[v.sv.lang]);
            tap(360, 1178);
            shot("ui_reset");
            tap(360, 1178);
            System.out.println("apres effacement : pieces=" + v.sv.coins + " reliques=" + v.sv.relics + " classes=" + v.sv.classes);
            // retour, pause, abandon
            v.onBack();
            tap(360, VH - 370);
            for (int qq = 0; qq < 30; qq++) frame(0.016f);
            tapPlayWith();
            tap(520, VH - 105);
            System.out.println("ecran=" + v.screen + " etat=" + v.g.state);
            for (int i = 0; i < 120; i++) frame(0.016f);
            v.onBack();
            for (int i = 0; i < 40; i++) frame(0.016f);
            shot("ui_pause");
            tap(360, VH / 2 + 363);
            for (int i = 0; i < 40; i++) frame(0.016f);
            System.out.println("apres abandon : etat=" + v.g.state + " ecran=" + v.screen);
            tap(500, VH / 2 + 310);
            System.out.println("apres Accueil : ecran=" + v.screen);
            // ecran de niveau : Relancer, Repos, puis choix d'une carte, avec de vrais appuis
            tap(360, VH - 370);
            for (int qq = 0; qq < 30; qq++) frame(0.016f);
            tapPlayWith();
            tap(520, VH - 105);
            Game g = v.g;
            for (int round = 0; round < 3; round++) {
                while (g.state != Game.LEVELUP && g.state != Game.DEAD && g.time < 400) bot(g, 0.0166f, true);
                for (int i = 0; i < 40; i++) frame(0.016f);
                int n = g.nChoice;
                float y = Math.max(8, (VH - 80 - (210 + n * 222 + 90)) / 2) + 210;
                float yb = y + n * 222 + 6 + 33;
                int sum = 0;
                for (int q : g.sp) sum += q;
                for (int q : g.pas) sum += q;
                g.hp = g.maxHp * 0.5f;
                String before = "niveau=" + g.level + " attente=" + g.pendingLv + " relances=" + g.rerolls + " vie=" + Math.round(g.hp / g.maxHp * 100) + "% total=" + sum + " cartes=" + n;
                if (round == 0) {
                    shot("ui_level");
                    tap(190, yb);
                } else if (round == 1) {
                    tap(g.rerolls > 0 ? 530 : 360, yb);
                } else {
                    tap(360, y + 222 + 98);
                }
                for (int i = 0; i < 40; i++) frame(0.016f);
                if (round == 0) tap(530 - (g.rerolls > 0 ? 0 : 170), yb);
                sum = 0;
                for (int q : g.sp) sum += q;
                for (int q : g.pas) sum += q;
                System.out.println((round == 0 ? "Relancer puis Repos" : round == 1 ? "Repos" : "Carte 2") + " : " + before + "  ->  etat=" + g.state + " attente=" + g.pendingLv + " relances=" + g.rerolls
                        + " vie=" + Math.round(g.hp / g.maxHp * 100) + "% total=" + sum);
                while (g.state == Game.LEVELUP) g.choose(0);
            }
            return;
        }
        // ---- captures
        frame(0.016f);
        shot("home");
        v.sv.coins = 4200;
        v.sv.gems = 130;
        v.sv.realmsOpen = 3;
        v.sv.best[0] = 205;
        v.sv.bossKills[0] = 1;
        v.sv.seen[0] = 120;
        v.sv.seen[2] = 44;
        v.sv.seen[19] = 1;
        v.sv.relics = (1 << 11) | (1 << 0) | (1 << 2);
        v.sv.equip[0] = 11;
        v.sv.talent[0] = 3;
        v.sv.talent[1] = 1;
        v.sv.talent[6] = 4;
        v.sv.adn = 7;
        v.sv.clsXp[0] = 800;
        tap(360, VH - 370);
        for (int qq = 0; qq < 30; qq++) frame(0.016f);
        tapPlayWith();
        shot("realms");
        tap(54, 58);
        tap(100, VH - 110);
        shotNow("anim_shop", 6);
        shot("shop");
        drag(360, 1200, 500);
        shot("shop2");
        tap(54, 58);
        tap(270, VH - 110);
        tap(190, 384);
        shot("lab");
        tap(620, 260);
        shot("lab2");
        tap(54, 58);
        tap(440, VH - 110);
        shot("chars");
        tap(306, 180);
        shot("chars2");
        tap(54, 58);
        tap(620, VH - 110);
        shot("wiki");
        tap(186, 150);
        shot("wiki1");
        tap(302, 150);
        shot("wiki2");
        tap(418, 150);
        shot("wiki3");
        tap(650, 150);
        tap(92 + 2 * 134, 218 + 182 + 62 + 4 * 134);
        shot("wiki5");
        tap(54, 58);
        tap(VW() - 56, 56);
        shot("opts");
        tap(54, 58);
        // ---- partie
        int realm = a.length > 3 ? Integer.parseInt(a[3]) : 0;
        v.sv.cls = a.length > 4 ? Integer.parseInt(a[4]) : 0;
        v.sv.classes = 63;
        v.sv.realmsOpen = 5;
        tap(360, VH - 370);
        for (int qq = 0; qq < 30; qq++) frame(0.016f);
        tapPlayWith();
        v.g.start(realm);
        v.screen = GameView.PLAY;
        sim(12, true);
        v.onTouchEvent(new MotionEvent(MotionEvent.ACTION_DOWN, 300 * v.sc, 1200 * v.sc));
        v.onTouchEvent(new MotionEvent(MotionEvent.ACTION_MOVE, 340 * v.sc, 1170 * v.sc));
        shot("play_early");
        v.onTouchEvent(new MotionEvent(MotionEvent.ACTION_UP, 340 * v.sc, 1170 * v.sc));
        boolean lv = false;
        Game g = v.g;
        while (g.time < 80) {
            if (g.state == Game.LEVELUP && !lv && g.level > 3) {
                shotNow("anim_level", 9);
                shot("levelup");
                // doigt pose sur la deuxieme carte, sans relacher : elle doit s'eclaircir
                v.onTouchEvent(new MotionEvent(MotionEvent.ACTION_DOWN, 360 * v.sc, (VH / 2 + 40) * v.sc));
                shot("press");
                v.onTouchEvent(new MotionEvent(MotionEvent.ACTION_CANCEL, 360 * v.sc, (VH / 2 + 40) * v.sc));
                lv = true;
            }
            bot(g, 0.0166f, true);
        }
        shot("play_mid");
        sim(128, true);
        g.dayT = 105;
        sim(133, true);
        shot("play_night");
        sim(190, true);
        shot("play_boss");
        sim(300, true);
        g.sp[Data.S_METEOR] = 3;
        g.sp[Data.S_QUAKE] = 3;
        g.sp[Data.S_NOVA] = 3;
        g.sp[Data.S_WHIRL] = 3;
        g.pendingLv++;
        g.choices = 4;
        g.rollChoices();
        shot("legend");
        while (g.state == Game.LEVELUP) g.choose(0);
        // etoiles gardiennes : six etoiles, l'ecran d'eveil, puis chacun des trois eveils en jeu
        g.star = 6;
        sim(g.time + 3, true);
        shot("stars6");
        g.star = 7;
        g.evoWhich = 0;
        g.state = Game.EVOLVE;
        shot("evo0");
        tap(360 + (float) Math.cos(Math.toRadians(30)) * 172, Math.max(90, VH * 0.11f) + 280 + 75);
        shot("evo1");
        tap(360, Math.min(VH - 130, Math.max(90, VH * 0.11f) + 250 + 300 + 280) + 40);
        System.out.println("eveil choisi par appuis : " + g.starEvo + " (2 = constellation) etat=" + g.state);
        for (int evo = 1; evo <= 3; evo++) {
            g.starEvo = evo;
            g.novaT = evo == 3 ? 4.2f : 0;
            sim(g.time + (evo == 3 ? 0.15f : 2f), true);
            shot("star_evo" + evo);
        }
        // rayon arcanique et rochers : chaque eveil en jeu, et leurs ecrans de choix
        for (int evo = 0; evo <= 3; evo++) {
            g.ray = evo == 0 ? 5 : 7;
            g.rayEvo = evo;
            g.sp[Data.S_BOULDER] = evo == 0 ? 5 : 7;
            g.rockEvo = evo;
            sim(g.time + 2.05f, true);
            shot("ray_evo" + evo);
        }
        for (int w = 1; w <= 2; w++) {
            g.evoWhich = w;
            g.state = Game.EVOLVE;
            for (int i = 0; i < 40; i++) frame(0.016f);
            tap(360, Math.max(90, VH * 0.11f) + 280 - 150);
            shot("evo_w" + w);
            g.state = Game.RUN;
        }
        for (int i = 0; i < 12; i++) g.pick(Game.PK_XP, g.px - 150 + i * 28, g.py + 120, 2);
        for (int i = 0; i < 8; i++) g.picks.get(g.picks.size() - 1 - i).tier = i < 4 ? 1 : 2;
        shot("xp_rares");
        g.chestQueue = 1;
        g.rollArtifacts();
        shot("chest");
        g.chooseArtifact(0);
        for (int q = 20; q < 28; q++) g.art[q] = true;
        g.artCount += 8;
        v.onBack();
        shot("pause_art");
        v.onBack();
        g.choose(0);
        g.sp[Data.F_BLIZZARD] = 1;
        g.sp[Data.F_BLACKHOLE] = 1;
        g.sp[Data.F_JUDGMENT] = 1;
        g.sp[Data.S_BOULDER] = 4;
        g.sp[Data.S_SHIELD] = 2;
        g.wTarget = 1;
        g.weather = 2;
        g.weatherT = 60;
        sim(330, true);
        shot("play_late");
        System.out.println("late: t=" + g.time + " lvl=" + g.level + " kills=" + g.kills + " enemies=" + g.enemies.size() + " parts=" + g.ps.n + " | " + build(g));
        v.paused = true;
        shot("pause");
        v.paused = false;
        g.finish();
        shot("over");
    }

    static float VW() {
        return GameView.VW;
    }
}
