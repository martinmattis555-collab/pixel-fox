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
    static final int HOME = 0, REALMS = 1, SHOP = 2, LAB = 3, CHARS = 4, WIKI = 5, OPTS = 6, PLAY = 7, MULTI = 8, PICK = 9;
    static final float VW = 720f;
    private static final String[] WIKI_TAB = {"Guide", "Sorts", "Fusions", "Bestiaire", "Reliques", "Artefacts"};
    private static final String[] QUALITY = {"Auto", "Haute", "Basse"};

    float VH = 1400f, sc = 1f;
    // charges en arriere-plan pendant l'ecran de chargement (sauf la sauvegarde, lue tout de suite) : a ne pas toucher avant ready()
    Assets as;
    final Save sv;
    Audio au;
    Game g;
    Render rd;
    Ui ui;
    /** Essais : tout charger d'un coup dans le constructeur, sans ecran de chargement. */
    static boolean syncLoad;
    private volatile boolean loaded, ready, dead;
    private volatile String loadError;
    private volatile int loadStep;
    private float loadShown, loadT;
    private android.graphics.Typeface loadFont, loadBody;
    private Bitmap loadGem, loadGlow, loadRing;
    private final Paint lp = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final android.graphics.RectF lr = new android.graphics.RectF();
    private static final String[] LOAD_STEP = {"Chargement des monstres…", "Chargement des sorts…", "Chargement des sons…", "Préparation des royaumes…", "C'est prêt !"};
    private static final String[] LOAD_TIP = {"Au niveau 7, chaque sort s'éveille : trois pouvoirs au choix.", "Deux sorts au niveau 7 peuvent fusionner.",
            "Après chaque vague, rejoins le totem : il attire tout le butin.", "Les cartes de la boutique font monter tes pouvoirs de départ.",
            "Un boss arrive toutes les trois minutes."};

    int screen = HOME;
    boolean paused;
    private float time, fadeT, scroll, maxScroll, toastT, screenT;
    private String toast = "";
    private int tab, sel = -1, wikiTab, viewCls, pickSlot = -1;
    private boolean relicView;
    /** Vrai quand l'ecran des classes a ete ouvert par JOUER : un bouton mene ensuite aux royaumes. */
    private boolean playPick;
    private int viewPw;
    /** Cartes de classe qui viennent d'etre ouvertes : classe, resultat (0 nouvelle, 1 carte, 2 niveau), niveau et jauge apres. */
    private final int[] drawCls = new int[10], drawKind = new int[10], drawLv = new int[10], drawCards = new int[10];
    private int drawN;
    private float drawT;
    private boolean confirmReset;
    private boolean down, moved, pendingTap, joyOn;
    private float downX, downY, lastY, curX, curY, tapX, tapY, joyAX, joyAY;
    volatile boolean updateAvailable;
    /** Texte du bouton de mise a jour (la version PC le change quand la mise a jour est deja telechargee). */
    volatile String updateLabel = "Mise à jour disponible !";
    /** Direction donnee au clavier (version PC), utilisee quand le joystick tactile est relache. */
    float keyX, keyY;
    private boolean keyHeld;
    private float fpsAcc, fps = 60, slowT;
    private int fpsN;
    private boolean autoLow;
    private long last;
    private int clockS = -1, levelN = -1;
    private String clockTxt = "00:00", levelTxt = "1";
    private final Paint pb = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final Rect src = new Rect();
    private final RectF dst = new RectF();
    private final Bitmap[] icSp = new Bitmap[Data.N_SPELL], icPa = new Bitmap[Data.N_PASSIVE];
    private Bitmap icCoin, icSkull, icSun, icMoon, icPotion;
    private String crash;
    private int lastState = -1;
    private float stateT;
    private float guideH = 1300;
    private int evoSel = -1;
    /** Royaume affiche sur l'ecran des royaumes ; fusion ouverte pendant un choix de niveau (-1 = aucune). */
    private int realmView = -1, fuseSel = -1;
    /** Question « reprendre la partie ? » ouverte sur l'accueil ; delai avant la prochaine sauvegarde de la partie. */
    private boolean resumeAsk;
    /** Livre des fusions ouvert par-dessus la pause ou le choix de niveau. */
    private boolean fusionBook;
    private float runSaveT;
    /** Multijoueur : connexion au salon, clavier du pseudo ouvert ou non, texte en cours de saisie. */
    Lobby lobby;
    /** Adresse du serveur (remplacee pendant les essais). */
    String lobbyUrl = Lobby.URL;
    private boolean typing;
    /** Bac a sable : saisie du code d'acces, panneau ouvert en jeu, onglet du panneau. */
    private boolean codeEntry, sandboxOpen;
    /** Code d'acces saisi : vrai seulement en memoire, jusqu'a ce qu'on quitte le jeu. Jamais enregistre. */
    private boolean sandboxOk;
    private String code = "";
    private int sbTab;
    /** Empreinte du code d'acces : le code lui-meme n'est ecrit nulle part dans le jeu. */
    private static final String CODE_HASH = "41fca9233fafa9693bbcad634618ee6dd3856cbceb598aa9ee95bb4a6d3bebf9";
    /** Acces administrateur : meme principe (empreinte seule), code a huit chiffres. Ouvert en memoire seulement : a redonner apres avoir quitte le jeu. */
    private static final String ADMIN_HASH = "37c7d9e32d3c75296c088263ed44a5fbc7decb182a21189e7166d4e7c1da4649";
    private boolean adminOk, adminOpen, adminOn = true, adminGod = true, codeAdmin;
    private int adminPow = 1;
    private final android.graphics.RectF admR = new android.graphics.RectF();
    private final Paint admP = new Paint(Paint.FILTER_BITMAP_FLAG);
    private static final float[] ADMIN_MUL = {1f, 3f, 10f};
    private String typed = "";
    private final int[] numV = {-1, -1, -1};
    private final String[] numS = {"", "", ""};

    public GameView(final Context c) {
        super(c);
        sv = new Save(c.getSharedPreferences("magicminediscover", Context.MODE_PRIVATE));
        Lang.load(c);
        Lang.set(sv.lang);
        viewCls = sv.cls;
        if (syncLoad) {
            loadAll(c);
            finishLoad();
            return;
        }
        // de quoi dessiner l'ecran de chargement tout de suite : les polices et trois petites images
        try {
            loadFont = android.graphics.Typeface.createFromAsset(c.getAssets(), "fonts/ProtestRevolution-Regular.ttf");
            loadBody = android.graphics.Typeface.createFromAsset(c.getAssets(), "fonts/Kalam-Bold.ttf");
            loadGem = loadPic(c, "vfx/relic.png");
            loadGlow = loadPic(c, "vfx/relic_glow.png");
            loadRing = loadPic(c, "vfx/runering.png");
        } catch (Throwable e) {
            // l'ecran de chargement se passera de decor
        }
        Assets.count = 0;
        Thread th = new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    loadAll(c);
                } catch (Throwable e) {
                    loadError = describe(e);
                }
                // le jeu a ete ferme pendant le chargement : on rend les sons tout de suite
                if (dead && au != null) au.release();
                loaded = true;
            }
        }, "chargement");
        th.setDaemon(true);
        th.start();
    }

    private static Bitmap loadPic(Context c, String path) throws java.io.IOException {
        java.io.InputStream in = c.getAssets().open(path);
        try {
            return android.graphics.BitmapFactory.decodeStream(in, null, null);
        } finally {
            in.close();
        }
    }

    /** Tout le chargement lourd : images, sons, moteur. Tourne en arriere-plan pendant que l'ecran de chargement s'affiche. */
    private void loadAll(Context c) {
        loadStep = 0;
        as = new Assets(c.getAssets());
        loadStep = 1;
        rd = new Render(as);
        ui = new Ui(as);
        for (int i = 0; i < Data.N_SPELL; i++) icSp[i] = as.get("ico/sp" + i);
        for (int i = 0; i < Data.N_PASSIVE; i++) icPa[i] = as.get("ico/pa" + i);
        icCoin = as.get("ico/ui_coin");
        icSkull = as.get("ico/ui_skull");
        icSun = as.get("ico/ui_sun");
        icMoon = as.get("ico/ui_moon");
        icPotion = as.get("ico/ui_potion");
        loadStep = 2;
        au = new Audio(c.getAssets());
        loadStep = 3;
        g = new Game(sv, au);
        loadStep = 4;
    }

    /** Fin du chargement, sur le fil de l'affichage : reglages, taille de l'ecran, musique. */
    private void finishLoad() {
        g.viewW = VW;
        g.viewH = VH;
        applySettings();
        au.music(0);
        ready = true;
    }

    /** Pour les essais : avancement affiche par la barre de chargement (0 a 1). */
    float loadProgress() {
        return loadShown;
    }

    /** Le jeu est-il charge ? Avant cela, seul l'ecran de chargement repond. */
    boolean ready() {
        return ready;
    }

    private void loadText(Canvas c, String t, float x, float y, float size, int color, android.graphics.Typeface f) {
        lp.setShader(null);
        lp.setStyle(Paint.Style.FILL);
        lp.setTypeface(f);
        lp.setTextSize(size);
        lp.setTextAlign(Paint.Align.CENTER);
        lp.setColor(color);
        c.drawText(t, x, y, lp);
    }

    /** Ecran de chargement : cristal qui flotte dans son anneau de runes, titre, barre de progression, pourcentage, etape en cours, astuce. */
    private void loadingScreen(Canvas c, float dt) {
        loadT += dt;
        float target = loaded ? 1f : Math.min(0.97f, (Assets.count / (float) Assets.EXPECT) * 0.86f + loadStep * 0.03f);
        loadShown = Math.min(target, loadShown + dt * 1.1f);
        float cx = VW / 2f, t = loadT;
        c.drawColor(0xFF0B0C11);
        c.save();
        c.scale(sc, sc);
        lp.setAlpha(255);
        lp.setColorFilter(null);
        // lueur derriere le cristal
        float gy = VH * 0.36f, bob = 10 * (float) Math.sin(t * 2.2f), pulse = 0.6f + 0.4f * (float) Math.sin(t * 3.4f);
        lp.setStyle(Paint.Style.FILL);
        for (int k = 5; k >= 1; k--) {
            lp.setColor(0xFF2B8FA8);
            lp.setAlpha((int) (14 + 6 * pulse));
            c.drawCircle(cx, gy + bob, 60 + k * 46, lp);
        }
        lp.setAlpha(255);
        // anneau de runes vu de biais : la moitie arriere, le cristal, puis la moitie avant
        for (int pass = 0; pass < 2; pass++) {
            if (loadRing != null) {
                c.save();
                if (pass == 0) c.clipRect(0, 0, VW, gy + bob + 30);
                else c.clipRect(0, gy + bob + 30, VW, VH);
                c.scale(1f, 0.32f, cx, gy + bob + 30);
                c.rotate(t * 50, cx, gy + bob + 30);
                lr.set(cx - 190, gy + bob + 30 - 190, cx + 190, gy + bob + 30 + 190);
                lp.setAlpha(230);
                c.drawBitmap(loadRing, null, lr, lp);
                c.restore();
            }
            if (pass == 0 && loadGem != null) {
                lr.set(cx - 70, gy + bob - 147, cx + 70, gy + bob + 147);
                lp.setAlpha(255);
                c.drawBitmap(loadGem, null, lr, lp);
                if (loadGlow != null) {
                    lp.setAlpha((int) (120 + 135 * pulse));
                    c.drawBitmap(loadGlow, null, lr, lp);
                }
            }
        }
        lp.setAlpha(255);
        // titre
        float ty = VH * 0.58f;
        loadText(c, "Magic MineDiscover", cx, ty, 68, 0xFFF4F1E6, loadFont);
        loadText(c, Lang.tr("Communauté MineDiscover"), cx, ty + 44, 26, 0xFF53E6CF, loadBody);
        // barre de progression
        float bw = 560, bh = 30, bx = cx - bw / 2, by = VH * 0.72f, p = Math.max(0f, Math.min(1f, loadShown));
        lp.setStyle(Paint.Style.FILL);
        lp.setColor(0xFF05060A);
        lr.set(bx - 6, by - 6, bx + bw + 6, by + bh + 6);
        c.drawRoundRect(lr, 21, 21, lp);
        lp.setStyle(Paint.Style.STROKE);
        lp.setStrokeWidth(3);
        lp.setColor(0xFFE8C45A);
        c.drawRoundRect(lr, 21, 21, lp);
        lp.setStyle(Paint.Style.FILL);
        if (p > 0.01f) {
            lp.setColor(0xFF1C7F8C);
            lr.set(bx, by, bx + Math.max(bh, bw * p), by + bh);
            c.drawRoundRect(lr, 15, 15, lp);
            lp.setColor(0xFF53E6CF);
            lr.set(bx, by, bx + Math.max(bh, bw * p), by + bh * 0.55f);
            c.drawRoundRect(lr, 15, 15, lp);
            // reflet qui court sur la barre, et tete lumineuse
            float sweep = bx + ((t * 0.7f) % 1f) * Math.max(bh, bw * p);
            lp.setColor(0xFFFFFFFF);
            lp.setAlpha(70);
            lr.set(Math.max(bx, sweep - 40), by + 3, Math.min(bx + Math.max(bh, bw * p), sweep + 40), by + bh - 3);
            if (lr.right > lr.left) c.drawRoundRect(lr, 12, 12, lp);
            lp.setColor(0xFFFFF3C4);
            lp.setAlpha((int) (150 + 100 * pulse));
            c.drawCircle(bx + Math.max(bh, bw * p) - bh / 2, by + bh / 2, bh * 0.42f, lp);
            lp.setAlpha(255);
        }
        loadText(c, (int) (p * 100) + " %", cx, by + 84, 44, 0xFFE8C45A, loadFont);
        String step = loadError != null ? "Erreur de chargement" : LOAD_STEP[loaded && p > 0.98f ? 4 : p < 0.45f ? 0 : p < 0.8f ? 1 : p < 0.92f ? 2 : 3];
        loadText(c, Lang.tr(step), cx, by - 26, 26, 0xFFB9BCC6, loadBody);
        // astuce, qui change toutes les trois secondes
        String tip = LOAD_TIP[((int) (t / 3f)) % LOAD_TIP.length];
        loadText(c, Lang.tr("Astuce"), cx, VH - 170, 24, 0xFFE8C45A, loadFont);
        String tt = Lang.tr(tip);
        lp.setTypeface(loadBody);
        float size = 25;
        lp.setTextSize(size);
        while (size > 15 && lp.measureText(tt) > VW - 60) {
            size -= 1;
            lp.setTextSize(size);
        }
        loadText(c, tt, cx, VH - 132, size, 0xFFD6D8DE, loadBody);
        loadText(c, Lang.tr("Éditeur et créateur") + " : Martin Mattis", cx, VH - 56, 22, 0xFF7E828E, loadBody);
        c.restore();
        if (loadError != null) crash = loadError;
        else if (loaded && loadShown >= 1f) finishLoad();
    }

    private void applySettings() {
        au.soundVol = sv.soundVol / 100f;
        au.musicVol = sv.musicVol / 100f;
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
        if (g != null) {
            g.viewW = VW;
            g.viewH = VH;
        }
    }

    void onAppPause() {
        if (!ready) return;
        // on quitte le jeu : le bac a sable se referme, il faudra retaper le code (une partie d'essai en cours reste jouable)
        sandboxOk = false;
        adminOk = false;
        adminOpen = false;
        applyAdmin();
        codeEntry = false;
        code = "";
        runSaveT = 0;
        saveRun();
        if (screen == PLAY && g.state == Game.RUN) paused = true;
        joyOn = false;
        down = false;
        last = 0;
        au.pause();
    }

    void onAppResume() {
        if (ready) au.resume();
    }

    void onAppDestroy() {
        dead = true;
        if (au != null) au.release();
    }

    /** Touche retour : true si le jeu l'a geree. */
    boolean onBack() {
        if (!ready || screen == HOME) return false;
        if (screen == PLAY) {
            if (g.state == Game.DEAD) go(HOME);
            else if (g.state == Game.RUN && sandboxOpen) sandboxOpen = false;
            else if (g.state == Game.RUN) paused = !paused;
        } else if (pickSlot >= 0) {
            pickSlot = -1;
        } else if (codeEntry) {
            codeEntry = false;
        } else if (screen == CHARS && relicView) {
            relicView = false;
            scroll = 0;
        } else if (screen == MULTI && typing && sv.pseudo.length() >= 2) {
            typing = false;
        } else if (screen == MULTI && lobby != null && lobby.inRoom()) {
            lobby.leave();
        } else {
            go(HOME);
        }
        return true;
    }

    /** Molette de la souris (version PC) : fait defiler la liste affichee. */
    void wheel(float d) {
        if (!ready) return;
        if (screen == LAB) labZoomTo(labZ * (d > 0 ? 0.88f : 1.14f));
        scroll += d;
    }

    /** Touches 1 a 4 (version PC) : choisit une carte de l'ecran de niveau, avec le meme delai de securite qu'au toucher. */
    void pickCard(int i) {
        if (!ready || screen != PLAY || paused || time - stateT < 0.45f) return;
        if (g.state == Game.LEVELUP && i < g.nChoice) {
            g.choose(i);
            stateT = time;
            au.play(Audio.CLICK, 0.6f);
        } else if (g.state == Game.CHEST && i < g.nArt) {
            g.chooseArtifact(i);
            stateT = time;
        } else if (g.state == Game.EVOLVE && i < 3) {
            // premier appui : on regarde l'eveil ; deuxieme appui sur le meme : on l'apprend
            if (evoSel == i) {
                g.chooseEvo(i);
                evoSel = -1;
                stateT = time;
            } else {
                evoSel = i;
            }
        }
    }

    private void go(int s) {
        if (s != MULTI && s != PLAY && lobby != null) {
            lobby.close();
            lobby = null;
        }
        typing = false;
        if (s == LAB) {
            labPX = labPY = labTX = labTY = 0;
            labZ = labTZ = labFit();
            sel = -1;
        }
        screen = s;
        fadeT = 0.22f;
        scroll = 0;
        sel = -1;
        pickSlot = -1;
        confirmReset = false;
        paused = false;
        playPick = false;
        drawN = 0;
        codeEntry = false;
        sandboxOpen = false;
        screenT = time;
        toastT = 0;
        au.music(s == PLAY ? 1 : 0);
    }

    /** Garde la partie solo en cours pour pouvoir la reprendre si le jeu se ferme. */
    void saveRun() {
        runSaveT = 5f;
        if (!ready || screen != PLAY || g.mp != null || g.sandbox || g.state == Game.DEAD || g.time < 5) return;
        sv.run = g.snapshot();
        sv.save();
    }

    private void say(String s) {
        toast = s;
        toastT = 1.8f;
    }

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        if (!ready) return true;
        float x = e.getX() / sc, y = e.getY() / sc;
        int a = e.getActionMasked();
        if (screen == LAB && e.getPointerCount() >= 2) {
            // deux doigts sur la carte ADN : pincer pour zoomer
            float dx = (e.getX(0) - e.getX(1)) / sc, dy = (e.getY(0) - e.getY(1)) / sc;
            float d = (float) Math.sqrt(dx * dx + dy * dy);
            if (pinch > 0 && d > 10) labZoomTo(labZ * d / pinch);
            pinch = d;
            moved = true;
            lastX = x;
            lastY = y;
            return true;
        }
        pinch = 0;
        boolean playing = screen == PLAY && !paused && g.state == Game.RUN;
        if (a == MotionEvent.ACTION_DOWN) {
            down = true;
            moved = false;
            downX = curX = lastX = x;
            downY = lastY = curY = y;
            if (playing) {
                if (x > VW - 120 && y < 140) {
                    paused = true;
                    au.play(Audio.CLICK, 0.6f);
                } else if (g.sandbox && x < 176 && y > 226 && y < 296) {
                    paused = true;
                    sandboxOpen = true;
                    au.play(Audio.CLICK, 0.6f);
                } else if (g.admin && x > VW - 136 && y > VH - 262 && y < VH - 130) {
                    // la couronne : Jugement de l'administrateur
                    if (!g.adminStrike()) au.play(Audio.ERROR, 0.4f);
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
                if (moved && screen == LAB && downY > 236 && downY < VH - 266) {
                    labPX = labTX = Math.max(-950, Math.min(950, labPX - (x - lastX) / labZ));
                    labPY = labTY = Math.max(-950, Math.min(950, labPY - (y - lastY) / labZ));
                }
                lastX = x;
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
            if (!ready && crash == null) {
                loadingScreen(canvas, dt);
                canvas.restoreToCount(count);
                postInvalidateOnAnimation();
                return;
            }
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
                g.joyX = keyX;
                g.joyY = keyY;
            }
            if (g.mp == null) g.update(dt);
        }
        if (screen == PLAY && g.mp == null && g.state != Game.DEAD && (runSaveT -= dt) <= 0) saveRun();
        if (screen == PLAY && g.mp != null) {
            // partie a plusieurs : le monde ne s'arrete jamais, meme en pause ou pendant un choix
            if (!playing) g.joyX = g.joyY = 0;
            if (lobby != null) {
                lobby.update(dt);
                if (g.state != Game.DEAD && !lobby.inRoom()) {
                    say(lobby.net.state == Net.CLOSED ? "Connexion perdue" : "L'hôte a quitté la partie");
                    g.finish();
                }
            }
            g.tick(dt, paused);
            if (g.state == Game.DEAD && lobby != null) {
                lobby.close();
                lobby = null;
            }
        }
        canvas.save();
        canvas.scale(sc, sc);
        ui.begin(canvas, time);
        ui.t0 = screenT;
        ui.tap = pendingTap;
        ui.tapX = tapX;
        ui.tapY = tapY;
        ui.down = down && !moved && !joyOn;
        ui.downX = curX;
        ui.downY = curY;
        pendingTap = false;
        switch (screen) {
            case HOME: home(); break;
            case REALMS: realms(); break;
            case SHOP: shop(); break;
            case LAB: lab(); break;
            case CHARS: chars(); break;
            case WIKI: wiki(); break;
            case OPTS: opts(); break;
            case MULTI: multi(dt); break;
            case PICK: pick(); break;
            default: play(canvas); break;
        }
        ui.a = 1f;
        if (toastT > 0) {
            ui.a = Math.min(1f, toastT * 3);
            float w = ui.width(toast, 34, Ui.TITLE) + 70;
            ui.panel((VW - w) / 2, VH * 0.5f - 36, w, 72, Ui.GOLD);
            ui.text(toast, VW / 2, VH * 0.5f + 12, 34, Ui.GOLD, Ui.CENTER, Ui.TITLE);
            ui.a = 1f;
        }
        if (fadeT > 0) {
            fadeT -= dt;
            ui.fill(0, 0, VW, VH, Pal.alpha(Ui.INK, Math.max(0f, fadeT / 0.22f)));
        }
        canvas.restore();
        if (ui.clicked) au.play(Audio.CLICK, 0.6f);
    }

    // ------------------------------------------------------------------ outils d'ecran

    private void backdrop(float dark, int vignette) {
        rd.floor(ui.c, sv.realm, time * 14, time * 9, VW, VH);
        ui.fill(0, 0, VW, VH, Pal.alpha(Ui.INK, dark));
        dst.set(0, 0, VW, VH);
        pb.setAlpha(vignette);
        pb.setColorFilter(null);
        ui.c.drawBitmap(as.vignette, null, dst, pb);
    }

    private void header(String title) {
        backdrop(0.44f, 190);
        ui.banner(VW, 122);
        ui.icon("ui_back", 54, 56, 62);
        if (ui.hit(0, 0, 124, 112)) go(HOME);
        String coins = String.valueOf(sv.coins), gems = String.valueOf(sv.gems);
        float money = Math.max(ui.width(coins, 34, Ui.TITLE), ui.width(gems, 34, Ui.TITLE));
        ui.text(title, 118, 78, ui.fit(title, 58, VW - 66 - money - 118 - 24, Ui.TITLE), Ui.WHITE, Ui.LEFT, Ui.TITLE);
        ui.icon("ui_coin", VW - 38, 34, 40, Ui.GOLD);
        ui.text(coins, VW - 66, 47, 34, Ui.GOLD, Ui.RIGHT, Ui.TITLE);
        ui.icon("ui_gem", VW - 38, 80, 40, Ui.TEAL);
        ui.text(gems, VW - 66, 93, 34, Ui.TEAL, Ui.RIGHT, Ui.TITLE);
    }

    /** Etiquette de prix (pieces si positif, gemmes si negatif) : coup de pinceau si on peut payer. */
    private void tag(int p, float cx, float cy, float w) {
        boolean ok = canPay(p);
        if (ok) ui.stroke(cx - w / 2, cy - 26, w, 52, Ui.BTN);
        String s = String.valueOf(Math.abs(p));
        float tw = ui.width(s, 32, Ui.TITLE) + 44;
        ui.icon(p < 0 ? "ui_gem" : "ui_coin", cx - tw / 2 + 18, cy, 36, ok ? Ui.WHITE : Ui.DIM);
        ui.text(s, cx - tw / 2 + 44, cy + 11, 32, ok ? Ui.WHITE : Ui.RED, Ui.LEFT, Ui.TITLE);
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
        pb.setColorFilter(null);
        pb.setAlpha((int) (255 * alpha * ui.a));
        ui.c.drawBitmap(sheet, src, dst, pb);
    }

    /** Onglet : texte seul, sur un coup de pinceau s'il est actif. */
    private boolean tabBtn(String label, float x, float y, float w, boolean on) {
        if (on) ui.stroke(x + 4, y + 8, w - 8, 44, Ui.BTN);
        ui.text(label, x + w / 2, y + 41, ui.fit(label, 28, w - 24, Ui.TITLE), on ? Ui.WHITE : Ui.GREY, Ui.CENTER, Ui.TITLE);
        return ui.hit(x, y, w, 60);
    }

    // ------------------------------------------------------------------ accueil

    /** Accueil : le sol du royaume en clair, une grande masse d'encre en bas et a gauche, le mage debout au bord. */
    private void home() {
        Canvas c = ui.c;
        int accent = Data.CLASS_COL[sv.cls];
        rd.floor(c, sv.realm, time * 10, time * 6, VW, VH);
        ui.fill(0, 0, VW, VH, Pal.alpha(Ui.INK, 0.08f));
        float edge = VH - 470;
        // le mage, sur son cercle de runes, les pieds au bord de l'encre
        float size = Math.max(300, Math.min(620, (edge - 330) * 1.05f));
        float cx = 452, feet = edge - 6, cy = feet - size * (Data.ANCHOR - 0.5f) + (float) Math.sin(time * 1.6f) * 5;
        c.save();
        c.scale(1f, 0.34f, cx, feet);
        c.rotate(time * 14, cx, feet);
        ui.icon(as.circle, cx, feet, size * 1.1f, Pal.alpha(Ui.INK, 0.55f));
        c.restore();
        // masse d'encre : bord dechire en bas, puis une courbe qui remonte a gauche
        for (int i = 0; i < 9; i++) ui.blot(i * 96 - 20, edge + 70 + 18 * (float) Math.sin(i * 1.7f), 250, Ui.INK);
        ui.fill(0, edge + 90, VW, VH - edge - 90, Ui.INK);
        float[] lobe = {-60, 90, 560, -90, -110, 470, -130, -310, 400, -150, -500, 330, -170, -670, 270, -190, -820, 210};
        for (int i = 0; i < lobe.length; i += 3) ui.blot(lobe[i] + 40, edge + lobe[i + 1], lobe[i + 2] * 1.25f, Ui.INK);
        ui.image(as.get("spr/p" + sv.cls), cx, cy, size, 1f);
        for (int i = 0; i < 7; i++) {
            double a = time * 0.7 + i * 0.9;
            float x = cx + (float) Math.cos(a) * size * 0.46f, y = cy + (float) Math.sin(a * 1.4 + i) * size * 0.34f;
            float sz = 16 + 10 * (float) Math.sin(time * 3 + i * 2);
            ui.icon(as.star, x, y, sz, Pal.alpha(i % 2 == 0 ? Ui.WHITE : accent, 0.9f));
        }
        // monnaies, reglages, titre
        ui.stroke(10, 22, 250, 58, Pal.alpha(Ui.INK, 0.9f));
        ui.stroke(10, 78, 250, 58, Pal.alpha(Ui.INK, 0.9f));
        ui.icon("ui_coin", 46, 52, 50, Ui.GOLD);
        ui.text(String.valueOf(sv.coins), 82, 67, 42, Ui.GOLD, Ui.LEFT, Ui.TITLE);
        ui.icon("ui_gem", 46, 108, 50, Ui.TEAL);
        ui.text(String.valueOf(sv.gems), 82, 123, 42, Ui.TEAL, Ui.LEFT, Ui.TITLE);
        ui.blot(VW - 58, 58, 112, Ui.INK);
        ui.icon("ui_gear", VW - 58, 58, 64);
        if (ui.hit(VW - 116, 0, 116, 116)) go(OPTS);
        ui.stroke(352, 132, 356, 84, Pal.alpha(Ui.INK, 0.92f));
        ui.stroke(262, 222, 446, 76, Pal.alpha(Ui.INK, 0.92f));
        ui.text("MAGIC", 690, 206, ui.fit("MAGIC", 96, 320, Ui.TITLE), Ui.WHITE, Ui.RIGHT, Ui.TITLE);
        ui.text("MineDiscover", 690, 284, ui.fit("MineDiscover", 72, 410, Ui.TITLE), accent, Ui.RIGHT, Ui.TITLE);
        if (updateAvailable) {
            if (ui.button(updateLabel, 14, 150, 330, 56, Ui.GREEN_D, ui.fit(updateLabel, 30, 290, Ui.TITLE))) {
                Context ctx = getContext();
                if (ctx instanceof MainActivity) ((MainActivity) ctx).openUpdate();
            }
        }
        // sur l'encre : jouer, multijoueur, puis les quatre icones
        float playY = VH - 430;
        ui.text(Data.CLASS[sv.cls] + "  ·  maîtrise " + Data.classLevel(sv.clsXp[sv.cls]), 60, playY + 6, 28, Ui.GREY, Ui.LEFT, Ui.BOLD);
        float pulse = 1f + 0.02f * (float) Math.sin(time * 3.2f);
        c.save();
        c.scale(pulse, pulse, 60, playY + 80);
        ui.text("JOUER", 56, playY + 108, ui.fit("JOUER", 110, 400, Ui.TITLE), Ui.WHITE, Ui.LEFT, Ui.TITLE);
        c.restore();
        ui.rule(60, playY + 124, 300, 5, accent);
        ui.text("MULTIJOUEUR", 60, VH - 240, ui.fit("MULTIJOUEUR", 46, 330, Ui.TITLE), 0xFF7FB2F0, Ui.LEFT, Ui.TITLE);
        ui.icon("ui_hat", 60 + ui.width("MULTIJOUEUR", ui.fit("MULTIJOUEUR", 46, 330, Ui.TITLE), Ui.TITLE) + 44, VH - 256, 44, Ui.GOLD);
        if (resumeAsk) {
            resumeCard();
            return;
        }
        if (ui.hit(30, playY, 460, 132)) {
            if (Game.peek(sv.run) != null) {
                resumeAsk = true;
                stateT = time;
            } else {
                pickPower();
            }
            return;
        }
        if (ui.hit(30, VH - 296, 460, 84)) {
            go(MULTI);
            return;
        }
        String[] lab = {"Boutique", "ADN", "Persos", "Wiki"};
        String[] ic = {"ui_shop", "ui_dna", "ui_hat", "ui_book"};
        int[] target = {SHOP, LAB, CHARS, WIKI};
        float rowY = VH - 196;
        for (int i = 0; i < 4; i++) {
            float x = 20 + i * 172;
            ui.enter(i);
            ui.icon(ic[i], x + 80, rowY + 66, 100);
            ui.text(lab[i], x + 80, rowY + 150, 28, Ui.GREY, Ui.CENTER, Ui.TITLE);
            ui.leave();
            if (ui.hit(x, rowY, 160, 172)) {
                viewCls = sv.cls;
                go(target[i]);
            }
        }
    }

    // ------------------------------------------------------------------ royaumes

    /** Une partie a ete gardee (jeu ferme en pleine partie) : la reprendre ou en commencer une autre. */
    private void resumeCard() {
        int[] k = Game.peek(sv.run);
        if (k == null) {
            resumeAsk = false;
            return;
        }
        ui.fill(0, 0, VW, VH, Pal.alpha(Ui.INK, 0.72f));
        float y = VH / 2 - 250;
        ui.panel(50, y, 620, 500, Ui.GOLD);
        ui.textO("Partie en cours", VW / 2, y + 96, 60, Ui.GOLD, Ui.CENTER, Ui.TITLE);
        ui.text(Data.REALM[k[0]], VW / 2, y + 160, 38, Ui.WHITE, Ui.CENTER, Ui.TITLE);
        ui.text(Data.clock(k[1]) + "  ·  niveau " + k[2], VW / 2, y + 206, 30, Ui.PALE, Ui.CENTER, Ui.TITLE);
        ui.text("Les monstres repartent, ton mage garde tout.", VW / 2, y + 250, 24, Ui.GREY, Ui.CENTER, Ui.BODY);
        if (ui.button("Reprendre", 110, y + 290, 500, 88, Ui.BTN, 46)) {
            resumeAsk = false;
            if (g.restore(sv.run)) {
                go(PLAY);
            } else {
                sv.run = "";
                sv.save();
                pickPower();
            }
            return;
        }
        if (ui.dark("Nouvelle partie", 160, y + 394, 400, 70, Ui.RED, 32)) {
            resumeAsk = false;
            sv.run = "";
            sv.save();
            pickPower();
        }
    }

    /** JOUER : on choisit d'abord le pouvoir avec lequel on commence, puis le royaume. Le personnage, lui, se choisit sur son propre ecran. */
    private void pickPower() {
        go(PICK);
        playPick = true;
        viewPw = sv.power;
    }

    /** Choix du pouvoir de depart : vingt pouvoirs en grille ; ceux qu'on n'a pas encore s'obtiennent dans les cartes de la boutique. */
    private void pick() {
        header(playPick ? "Choisis ton pouvoir" : "Pouvoirs");
        float gy = 138, cw = 136, chh = 124;
        for (int k = 0; k < Data.PW_N; k++) {
            int i = Data.PW_ORDER[k], lv = sv.pwLv[i];
            float x = 20 + (k % 5) * cw, y = gy + (k / 5) * chh;
            boolean own = lv > 0;
            if (i == viewPw) ui.panel(x + 4, y + 4, cw - 8, chh - 8, Ui.TEAL);
            else if (i == sv.power) ui.panel(x + 4, y + 4, cw - 8, chh - 8, Ui.GOLD);
            else ui.panel(x + 4, y + 4, cw - 8, chh - 8);
            ui.icon(Data.pwIco(i), x + cw / 2, y + 56, 78, own ? Data.ELEM_COL[Data.pwElem(i)] : 0xFF6A7078);
            if (!own) ui.icon("ui_lock", x + cw - 32, y + chh - 34, 34);
            else ui.textO(String.valueOf(lv), x + cw - 28, y + chh - 20, 28, lv >= Data.PW_MAX ? Ui.GOLD : Ui.WHITE, Ui.CENTER, Ui.TITLE);
            if (ui.hit(x, y, cw, chh)) {
                viewPw = i;
                // toucher un pouvoir possede le choisit tout de suite
                if (own && sv.power != i) {
                    sv.power = i;
                    sv.save();
                }
            }
        }
        // le pouvoir regarde : niveau de carte, jauge vers le niveau suivant, cinq bonus (allumes une fois atteints)
        int p = viewPw, cv = sv.pwLv[p], need = Data.cardNeed(Math.max(1, cv)), ec = Data.ELEM_COL[Data.pwElem(p)];
        float py = gy + 4 * chh + 12;
        ui.panel(24, py, 672, 418, cv >= Data.PW_MAX ? Ui.GOLD : cv > 0 ? Ui.TEAL : 0xFF3A4352);
        ui.blot(92, py + 72, 150, 0xFF39414C);
        ui.icon(Data.pwIco(p), 92, py + 72, 96, cv > 0 ? ec : Ui.GREY);
        ui.text(Data.pwName(p), 170, py + 58, ui.fit(Data.pwName(p), 42, 350, Ui.TITLE), cv > 0 ? Ui.WHITE : Ui.GREY, Ui.LEFT, Ui.TITLE);
        ui.text(Data.ELEM[Data.pwElem(p)], 672, py + 54, 26, ec, Ui.RIGHT, Ui.TITLE);
        ui.text(Lang.RAW + Lang.tr("Niveau") + " " + cv + "/" + Data.PW_MAX, 170, py + 100, 28, cv >= Data.PW_MAX ? Ui.GOLD : cv > 0 ? Ui.TEAL : Ui.GREY, Ui.LEFT, Ui.TITLE);
        if (cv >= Data.PW_MAX) {
            ui.text("Niveau max", 672, py + 100, 26, Ui.GOLD, Ui.RIGHT, Ui.TITLE);
        } else if (cv > 0) {
            ui.bar(360, py + 84, 220, 14, sv.pwCards[p] / (float) need, Ui.TEAL);
            ui.text(sv.pwCards[p] + "/" + need, 672, py + 100, 26, Ui.TEAL, Ui.RIGHT, Ui.TITLE);
        } else {
            ui.text("S'obtient dans une carte", 672, py + 100, 22, Ui.GREY, Ui.RIGHT, Ui.BODY);
        }
        for (int k = 1; k <= Data.PW_MAX; k++) {
            boolean on = cv >= k;
            float ly = py + 118 + k * 44;
            ui.circle(60, ly - 9, 15, on ? Ui.TEAL : 0xFF2A2F3A);
            ui.text(String.valueOf(k), 60, ly, 22, on ? Ui.INK : Ui.GREY, Ui.CENTER, Ui.TITLE);
            String b = Data.pwBonus(p, k);
            ui.text(b, 88, ly, ui.fit(b, 23, 584, Ui.BODY), on ? Ui.WHITE : Ui.DIM, Ui.LEFT, Ui.BODY);
            if (k == Data.PW_MAX) {
                String b2 = Data.pwBonusAll(p);
                ui.text(b2, 88, ly + 34, ui.fit(b2, 23, 584, Ui.BODY), on ? Ui.GOLD : Ui.DIM, Ui.LEFT, Ui.BODY);
            }
        }
        float by = Math.min(VH - 96, py + 418 + Math.max(16, (VH - py - 418 - 80) / 2));
        if (playPick) {
            String go = Lang.tr("Jouer avec") + " " + Lang.tr(Data.pwName(sv.power));
            if (ui.button(Lang.RAW + go, 60, by, 380, 80, Ui.BTN, ui.fit(Lang.RAW + go, 36, 340, Ui.TITLE))) {
                go(REALMS);
                return;
            }
            if (ui.dark("Boutique", 470, by + 8, 200, 64, Ui.TEAL, 30)) go(SHOP);
        } else if (ui.button("Boutique", 210, by, 300, 80, Ui.BTN, 40)) {
            go(SHOP);
        }
    }

    /** Royaumes : un seul a l'ecran. Nom entre deux fleches, image de la carte, barre des 12:00, description, deux boutons. */
    private void realms() {
        header("Royaumes");
        if (realmView < 0 || realmView >= Data.N_REALM) realmView = Math.max(0, Math.min(Data.N_REALM - 1, sv.realm));
        int i = realmView;
        boolean open = Data.realmOpen(i, sv.realmsOpen), done = sv.best[i] >= Data.CLASSIC;
        int acc = Data.REALM_ACCENT[i];
        ui.fill(0, 120, VW, VH - 120, Pal.alpha(Ui.INK, 0.86f));
        // nom et fleches
        float ny = 150;
        ui.textO(Data.REALM[i], VW / 2, ny + 60, ui.fit(Data.REALM[i], 60, 440, Ui.TITLE), open ? Ui.WHITE : Ui.GREY, Ui.CENTER, Ui.TITLE);
        ui.icon("ui_back", 84, ny + 40, 64, i > 0 ? Ui.WHITE : Ui.OFF);
        ui.c.save();
        ui.c.scale(-1, 1, VW / 2, 0);
        ui.icon("ui_back", 84, ny + 40, 64, i < Data.N_REALM - 1 ? Ui.WHITE : Ui.OFF);
        ui.c.restore();
        boolean prev = i > 0 && ui.hit(20, ny - 10, 150, 110), next = i < Data.N_REALM - 1 && ui.hit(550, ny - 10, 150, 110);
        // sur PC : fleches du clavier, une case par appui
        if (keyX < -0.5f && !keyHeld && i > 0) prev = true;
        if (keyX > 0.5f && !keyHeld && i < Data.N_REALM - 1) next = true;
        keyHeld = Math.abs(keyX) > 0.5f;
        if (prev || next) {
            realmView += next ? 1 : -1;
            au.play(Audio.CLICK);
            return;
        }
        // image de la carte seule
        float top = ny + 110, ih = Math.max(280, Math.min(820, VH - top - 470));
        ui.panel(52, top - 8, 616, ih + 16, open ? acc : Ui.DIM);
        Bitmap fl = as.small("floor/f" + i, 2);
        float sw = fl.getWidth(), sh = Math.min(fl.getHeight(), sw * ih / 600);
        src.set(0, 0, (int) sw, (int) sh);
        dst.set(60, top, 660, top + ih);
        pb.setColorFilter(null);
        pb.setAlpha(255);
        ui.c.drawBitmap(fl, src, dst, pb);
        if (!open) {
            ui.fill(60, top, 600, ih, Pal.alpha(Ui.INK, 0.8f));
            ui.icon("ui_lock", VW / 2, top + ih / 2, 130, Ui.GREY);
        }
        if (ui.hit(52, top, 616, ih) && !open) {
            say("Royaume verrouillé");
            au.play(Audio.ERROR);
        }
        // barre jaune : meilleur temps sur les 12:00 a tenir
        float y = top + ih + 44;
        float f = Math.max(0f, Math.min(1f, sv.best[i] / (float) Data.CLASSIC));
        ui.rule(110, y, 500, 6, Ui.GREY);
        if (f > 0) ui.rule(110, y - 1, 500 * f, 8, Ui.GOLD);
        String tm = Data.clock(Math.min(sv.best[i], 5999)) + " / " + Data.clock(Data.CLASSIC);
        float tw = ui.width(tm, 34, Ui.TITLE);
        ui.icon("ui_clock", VW / 2 - tw / 2 - 26, y + 52, 38, done ? Ui.GOLD : Ui.GREEN);
        ui.text(tm, VW / 2 + 22, y + 64, 34, done ? Ui.GOLD : Ui.GREEN, Ui.CENTER, Ui.TITLE);
        y += 104;
        String story = open ? Data.REALM_STORY[i] : "Tiens 12:00 dans « " + Data.REALM[Math.max(0, i - 1)] + " » pour ouvrir ce royaume.";
        y = wrapC(story, VW / 2, y + 26, 600, 27, open ? Ui.PALE : Ui.GREY) + 10;
        if (open && !done) ui.text(i < Data.N_CHAIN - 1 ? "Tiens 12:00 pour ouvrir le royaume suivant." : "Tiens 12:00 pour terminer le dernier royaume.", VW / 2, y + 26, 24, Ui.GREY, Ui.CENTER, Ui.BODY);
        else if (open) ui.text("Royaume terminé.", VW / 2, y + 26, 24, Ui.GOLD, Ui.CENTER, Ui.BODY);
        if (!open) return;
        // boutons
        float by = VH - 150;
        ui.text("Jouer classique", 195, by + 58, ui.fit("Jouer classique", 46, 310, Ui.TITLE), Ui.WHITE, Ui.CENTER, Ui.TITLE);
        ui.text("Jouer infini", 525, by + 58, ui.fit("Jouer infini", 46, 300, Ui.TITLE), Ui.GOLD, Ui.CENTER, Ui.TITLE);
        boolean classic = ui.hit(30, by, 330, 100), infinite = ui.hit(370, by, 320, 100);
        if (classic || infinite) {
            sv.realm = i;
            g.endless = infinite;
            g.start(i);
            go(PLAY);
        }
    }

    /** Texte sur plusieurs lignes, chaque ligne centree. Renvoie le bas du texte. */
    private float wrapC(String text, float cx, float y, float w, float size, int color) {
        text = Lang.tr(text);
        String[] words = text.split(" ");
        String line = "";
        for (int k = 0; k <= words.length; k++) {
            String t = k == words.length ? null : line.isEmpty() ? words[k] : line + " " + words[k];
            if (t != null && ui.width(t, size, Ui.BODY) <= w) {
                line = t;
                continue;
            }
            ui.text(line, cx, y, size, color, Ui.CENTER, Ui.BODY);
            y += size * 1.35f;
            line = k == words.length ? "" : words[k];
            if (k == words.length) break;
            if (k == words.length - 1) {
                ui.text(line, cx, y, size, color, Ui.CENTER, Ui.BODY);
                y += size * 1.35f;
                break;
            }
        }
        return y;
    }

    // ------------------------------------------------------------------ boutique

    /** Sacs de pieces de la boutique : prix en gemmes, pieces obtenues, et dessin du tas (x, y, taille par piece). */
    private static final int[] GOLD_GEMS = {25, 180, 620}, GOLD_COINS = {3000, 22000, 78000};
    private static final float[][] GOLD_PILE = {
            {-34, 14, 52, 34, 20, 52, 0, -16, 62},
            {-58, 30, 44, -20, 36, 46, 22, 32, 46, 60, 28, 44, -40, 0, 48, 0, 2, 50, 40, -2, 48, -18, -34, 50, 20, -36, 50},
            {-72, 44, 38, -36, 48, 40, 0, 50, 40, 36, 48, 40, 72, 44, 38, -56, 18, 40, -18, 22, 42, 18, 22, 42, 56, 18, 40, -38, -8, 42, 0, -6, 44, 38, -8, 42,
                    -20, -36, 42, 20, -36, 42, 0, -64, 46}};

    /** Ouvre n cartes de pouvoir : chacune tombe au hasard sur un pouvoir qui n'est pas encore au niveau maximum. */
    private void openCards(int n) {
        drawN = 0;
        for (int k = 0; k < n && sv.cardsLeft(); k++) {
            int left = 0;
            for (int c = 0; c < Data.PW_N; c++) if (sv.pwLv[c] < Data.PW_MAX) left++;
            int pick = (int) (Math.random() * left), cls = 0;
            for (int c = 0; c < Data.PW_N; c++) {
                if (sv.pwLv[c] >= Data.PW_MAX) continue;
                if (pick-- == 0) cls = c;
            }
            drawCls[drawN] = cls;
            drawKind[drawN] = sv.addCard(cls);
            drawLv[drawN] = sv.pwLv[cls];
            drawCards[drawN] = sv.pwCards[cls];
            drawN++;
        }
        drawT = time;
        sv.save();
    }

    /** Dos d'une carte de pouvoir : encre sombre, sceau qui tourne, etoile. */
    private void cardBack(float x, float y, float w, float h, int n) {
        Canvas c = ui.c;
        for (int k = n - 1; k >= 0; k--) {
            float ox = k * 12, oy = -k * 9;
            ui.stroke(x + ox, y + oy, w, h, 0xFF0C0E12);
            ui.stroke(x + ox + 6, y + oy + 6, w - 12, h - 12, k == 0 ? 0xFF1B2230 : 0xFF161B26);
        }
        float cx = x + w / 2, cy = y + h / 2;
        c.save();
        c.rotate(time * 14, cx, cy);
        ui.icon(as.circle, cx, cy, w * 0.74f, Pal.alpha(Ui.GOLD, 0.8f));
        c.restore();
        ui.icon(as.star, cx, cy, w * 0.22f + 4 * (float) Math.sin(time * 4), Ui.GOLD);
    }

    private void shop() {
        header("Boutique");
        if (drawN > 0) {
            cardReveal();
            return;
        }
        float y = 140;
        // cartes de pouvoir : un pouvoir de depart au hasard par carte ; les doublons le font monter de niveau
        ui.text("Cartes de pouvoir", 30, y + 42, 44, Ui.TEAL, Ui.LEFT, Ui.TITLE);
        if (ui.dark("Voir mes pouvoirs", VW - 270, y + 2, 250, 52, Ui.TEAL, 25)) {
            go(PICK);
            viewPw = sv.power;
            return;
        }
        y += 62;
        boolean left = sv.cardsLeft();
        for (int i = 0; i < 2; i++) {
            float x = 24 + i * 342, cx = x + 165;
            int n = i == 0 ? 1 : 10, price = i == 0 ? Data.CARD_GEMS_1 : Data.CARD_GEMS_10;
            ui.enter(10 + i);
            ui.panel(x, y, 330, 318, Ui.TEAL);
            ui.text(i == 0 ? "1 carte" : "10 cartes", cx, y + 52, 38, Ui.WHITE, Ui.CENTER, Ui.TITLE);
            cardBack(cx - 60 - (i == 0 ? 0 : 12), y + 78 + (i == 0 ? 0 : 14), 120, 168, i == 0 ? 1 : 3);
            if (left) tag(-price, cx, y + 280, 190);
            else ui.text("Tout est au maximum", cx, y + 290, 24, Ui.GOLD, Ui.CENTER, Ui.TITLE);
            ui.leave();
            if (left && ui.hit(x, y, 330, 318) && pay(-price)) openCards(n);
        }
        y += 332;
        ui.wrap("Un pouvoir de départ au hasard par carte. Les doublons le font monter : 3, 6, 9 puis 12 cartes jusqu'au niveau 5.", 30, y + 22, 660, 22, Ui.GREY, Ui.BLUE, Ui.BODY);
        y += 78;
        // pieces contre gemmes : trois sacs cote a cote
        ui.text("Pièces", 30, y + 42, 44, Ui.GOLD, Ui.LEFT, Ui.TITLE);
        ui.text("S'achètent avec des gemmes", VW - 30, y + 40, 24, Ui.GREY, Ui.RIGHT, Ui.BODY);
        y += 62;
        float ph = Math.max(250, Math.min(330, VH - y - 60));
        for (int i = 0; i < 3; i++) {
            float x = 24 + i * 228, cx = x + 108;
            int price = GOLD_GEMS[i], gain = GOLD_COINS[i];
            ui.enter(i);
            ui.panel(x, y, 216, ph, Ui.GOLD);
            ui.text(String.valueOf(gain), cx, y + 58, 42, Ui.GOLD, Ui.CENTER, Ui.TITLE);
            float[] pile = GOLD_PILE[i];
            float ps = (ph - 150) / 180f;
            for (int k = 0; k < pile.length; k += 3) ui.icon("ui_coin", cx + pile[k] * ps, y + ph * 0.5f + pile[k + 1] * ps, pile[k + 2] * ps, k % 2 == 0 ? Ui.GOLD : 0xFFE0B040);
            tag(-price, cx, y + ph - 44, 176);
            ui.leave();
            if (ui.hit(x, y, 216, ph) && pay(-price)) {
                sv.coins += gain;
                sv.save();
                say("+" + gain + " pièces");
            }
        }
        y += ph + 10;
        ui.text("Les gemmes se gagnent en battant les boss.", VW / 2, y + 26, 23, Ui.GREY, Ui.CENTER, Ui.BODY);
    }

    /** Texte du resultat d'une carte ouverte. */
    private String cardLabel(int k, boolean small) {
        if (drawKind[k] == 0) return small ? "Nouveau" : "Nouveau pouvoir !";
        if (drawKind[k] == 2) return Lang.RAW + Lang.tr("Niveau") + " " + drawLv[k] + (small ? "" : " !");
        if (drawLv[k] >= Data.PW_MAX) return "Niveau max";
        return Lang.RAW + (small ? "" : Lang.tr("Carte") + " ") + drawCards[k] + "/" + Data.cardNeed(drawLv[k]);
    }

    /** Cartes ouvertes : une grande carte, ou dix petites qui se retournent l'une apres l'autre. Un appui pour continuer. */
    private void cardReveal() {
        ui.fill(0, 124, VW, VH - 124, Pal.alpha(Ui.INK, 0.96f));
        float t = time - drawT;
        boolean one = drawN == 1, done = t > (one ? 0.7f : 0.25f + drawN * 0.16f + 0.4f);
        ui.textO(one ? "Pouvoir obtenu" : "Cartes ouvertes", VW / 2, 226, 60, Ui.WHITE, Ui.CENTER, Ui.TITLE);
        if (one) {
            int c = drawCls[0], col = Data.ELEM_COL[Data.pwElem(c)];
            float sc0 = Math.min(1f, t / 0.35f), w = 380 * sc0, h = 560 * sc0, cx = VW / 2, cy = Math.max(600, VH / 2 + 10);
            if (drawKind[0] != 1) ui.blot(cx, cy, 700 + 30 * (float) Math.sin(time * 4), Pal.alpha(Ui.GOLD, 0.22f));
            ui.stroke(cx - w / 2, cy - h / 2, w, h, 0xFF0C0E12);
            ui.panel(cx - w / 2 + 6, cy - h / 2 + 6, w - 12, h - 12, col);
            if (sc0 >= 1f) {
                ui.blot(cx, cy - 96, 280, 0xFF39414C);
                ui.icon(Data.pwIco(c), cx, cy - 96, 200 + 8 * (float) Math.sin(time * 3), col);
                ui.text(Data.pwName(c), cx, cy + 96, ui.fit(Data.pwName(c), 44, 340, Ui.TITLE), Ui.WHITE, Ui.CENTER, Ui.TITLE);
                String lab = cardLabel(0, false);
                ui.text(lab, cx, cy + 148, 34, drawKind[0] == 1 ? Ui.TEAL : Ui.GOLD, Ui.CENTER, Ui.TITLE);
                if (drawLv[0] < Data.PW_MAX) ui.bar(cx - 130, cy + 170, 260, 14, drawCards[0] / (float) Data.cardNeed(drawLv[0]), Ui.TEAL);
                String bo = Data.pwBonus(c, drawLv[0]);
                if (drawKind[0] != 1) ui.text(bo, cx, cy + 226, ui.fit(bo, 22, 330, Ui.BODY), Ui.PALE, Ui.CENTER, Ui.BODY);
            }
        } else {
            float cw = 136, chh = 240, gx = (VW - 5 * cw) / 2, gy = Math.max(280, VH / 2 - chh - 20);
            // d'abord tous les cadres, puis tous les contenus : un cadre ne recouvre jamais le texte de la carte voisine
            for (int pass = 0; pass < 2; pass++) {
                for (int k = 0; k < drawN; k++) {
                    float a = Math.max(0f, Math.min(1f, (t - 0.25f - k * 0.16f) / 0.22f));
                    float x = gx + (k % 5) * cw, y = gy + (k / 5) * (chh + 14);
                    int c = drawCls[k], col = Data.ELEM_COL[Data.pwElem(c)];
                    if (pass == 0) {
                        if (a <= 0) {
                            cardBack(x + 10, y + 10, cw - 20, chh - 20, 1);
                        } else if (a < 1f) {
                            float w = (cw - 20) * a;
                            ui.stroke(x + cw / 2 - w / 2, y + 10, w, chh - 20, 0xFF0C0E12);
                        } else {
                            ui.panel(x + 12, y + 12, cw - 24, chh - 24, drawKind[k] == 1 ? 0xFF3A4352 : Ui.GOLD);
                        }
                    } else if (a >= 1f) {
                        ui.icon(Data.pwIco(c), x + cw / 2, y + 86, 78, col);
                        ui.text(Data.pwName(c), x + cw / 2, y + 170, ui.fit(Data.pwName(c), 20, cw - 36, Ui.BODY), Ui.WHITE, Ui.CENTER, Ui.BODY);
                        String lab = cardLabel(k, true);
                        ui.text(lab, x + cw / 2, y + 206, ui.fit(lab, 25, cw - 36, Ui.TITLE), drawKind[k] == 1 ? Ui.TEAL : Ui.GOLD, Ui.CENTER, Ui.TITLE);
                    }
                }
            }
        }
        if (done) {
            float bl = 0.55f + 0.45f * (float) Math.sin(time * 4);
            ui.text("Touche pour continuer", VW / 2, VH - 70, 32, Pal.alpha(Ui.PALE, bl), Ui.CENTER, Ui.TITLE);
        }
        if (ui.hit(0, 124, VW, VH - 124)) {
            if (done) drawN = 0;
            else drawT = time - 10f;
        }
    }

    // ------------------------------------------------------------------ recherche ADN

    private boolean talentOpen(int i) {
        int r = Data.TALENT_REQ[i];
        return r < 0 || sv.talent[r] > 0;
    }

    // ---- carte ADN : tous les talents sur un seul grand arbre, autour d'un noyau ; on glisse pour se deplacer, on pince pour zoomer
    private final float[] labX = new float[Data.N_TALENT], labY = new float[Data.N_TALENT];
    private final int[] labBranch = new int[Data.N_TALENT], labLink = new int[Data.N_TALENT];
    private boolean labReady;
    private float labPX, labPY, labTX, labTY, labZ = 0.36f, labTZ = 0.36f, lastX, pinch;
    private final Paint labPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private static final float LAB_R0 = 205, LAB_DR = 215;
    private static final float[] LAB_ANGLE = {-90, 30, 150};

    /** Zoom de la vue d'ensemble : tout l'arbre tient dans l'ecran. */
    private float labFit() {
        return Math.min(0.44f, (VH - 266 - 236) / 2f / 1060f);
    }

    private void labZoomTo(float z) {
        labZ = labTZ = Math.max(0.3f, Math.min(1.25f, z));
    }

    private int labLeaves(int node) {
        int n = 0;
        for (int j = 0; j < Data.N_TALENT; j++) if (Data.TALENT_REQ[j] == node) n += labLeaves(j);
        return Math.max(1, n);
    }

    private void labPlace(int node, float a0, float a1, int depth) {
        double a = Math.toRadians((a0 + a1) / 2);
        float r = LAB_R0 + depth * LAB_DR;
        labX[node] = (float) Math.cos(a) * r;
        labY[node] = (float) Math.sin(a) * r;
        int total = 0;
        for (int j = 0; j < Data.N_TALENT; j++) if (Data.TALENT_REQ[j] == node) total += labLeaves(j);
        float at = a0;
        for (int j = 0; j < Data.N_TALENT; j++) {
            if (Data.TALENT_REQ[j] != node) continue;
            float span = (a1 - a0) * labLeaves(j) / total;
            labPlace(j, at, at + span, depth + 1);
            at += span;
        }
    }

    /** Place une fois pour toutes les talents : une branche par direction, les talents lies de plus en plus loin du noyau. */
    private void labBuild() {
        if (labReady) return;
        labReady = true;
        for (int b = 0; b < Data.TAB.length; b++) {
            int[] nodes = Data.TAB_NODES[b];
            int roots = 0;
            for (int i : nodes) {
                labBranch[i] = b;
                labLink[i] = Data.TALENT_REQ[i];
                if (Data.TALENT_REQ[i] < 0) roots++;
            }
            float A = LAB_ANGLE[b];
            if (roots == 1) {
                for (int i : nodes) if (Data.TALENT_REQ[i] < 0) labPlace(i, A - 40, A + 40, 0);
                continue;
            }
            // branche sans dependances : trois arcs de plus en plus larges (2, 3 puis le reste) ; les traits ne sont que decoratifs
            int[] count = {2, 3, nodes.length - 5};
            float[] half = {19, 28, 35};
            int k = 0;
            for (int ring = 0; ring < 3; ring++) {
                for (int j = 0; j < count[ring] && k < nodes.length; j++, k++) {
                    float t = count[ring] == 1 ? 0.5f : j / (count[ring] - 1f);
                    double a = Math.toRadians(A - half[ring] + 2 * half[ring] * t);
                    float r = LAB_R0 + ring * LAB_DR;
                    int i = nodes[k];
                    labX[i] = (float) Math.cos(a) * r;
                    labY[i] = (float) Math.sin(a) * r;
                    // lie visuellement au talent le plus proche de l'arc precedent
                    labLink[i] = -1;
                    if (ring > 0) {
                        float best = Float.MAX_VALUE;
                        for (int q = 0; q < k; q++) {
                            int o = nodes[q];
                            float d = (labX[o] - labX[i]) * (labX[o] - labX[i]) + (labY[o] - labY[i]) * (labY[o] - labY[i]);
                            float ro = (float) Math.sqrt(labX[o] * labX[o] + labY[o] * labY[o]);
                            if (ro < r - 50 && ro > r - LAB_DR - 50 && d < best) {
                                best = d;
                                labLink[i] = o;
                            }
                        }
                    }
                }
            }
        }
    }

    /** Position a l'ecran d'un talent de la carte (x, y), avec le deplacement et le zoom en cours. */
    float[] labScreen(int i) {
        labBuild();
        float cy = (236 + VH - 266) / 2f;
        return new float[]{VW / 2 + (labX[i] - labPX) * labZ, cy + (labY[i] - labPY) * labZ};
    }

    /** Double helice d'ADN a l'encre, de x0 a x1 le long de l'axe horizontal passant par cy. */
    private void helix(float x0, float x1, float cy, float amp, int col, float speed) {
        for (int pass = 0; pass < 2; pass++) {
            for (float x = x0; x <= x1; x += 20) {
                double ph = x * 0.021 + time * speed;
                float s = (float) Math.sin(ph), cz = (float) Math.cos(ph);
                if (pass == 0) {
                    if (((int) (x / 20)) % 2 == 0) ui.line(x, cy + s * amp, x, cy - s * amp, Pal.alpha(col, 0.22f), 4);
                    continue;
                }
                ui.circle(x, cy + s * amp * (cz > 0 ? -1 : 1), 5.5f, Pal.alpha(col, 0.35f));
                ui.circle(x, cy + s * amp * (cz > 0 ? 1 : -1), 9f, cz > 0 ? col : Ui.PALE);
            }
        }
    }

    private void labRing(float r, int color, float width) {
        labPaint.setStyle(Paint.Style.STROKE);
        labPaint.setStrokeWidth(width);
        labPaint.setColor(color);
        ui.c.drawCircle(0, 0, r, labPaint);
    }

    /** Recherche ADN : une seule grande carte. Le noyau au centre, une branche par direction, la fiche du talent en bas. */
    private void lab() {
        header("Recherche ADN");
        labBuild();
        Canvas c = ui.c;
        int col = sel >= 0 ? Data.TAB_COL[labBranch[sel]] : Ui.TEAL;
        ui.fill(0, 124, VW, VH - 124, 0xFF0B0D10);
        // la vue glisse en douceur vers sa cible (talent choisi, boutons de zoom)
        float ease = 0.18f;
        labPX += (labTX - labPX) * ease;
        labPY += (labTY - labPY) * ease;
        labZ += (labTZ - labZ) * ease;
        float top = 236, bot = VH - 266, cy = (top + bot) / 2;
        c.save();
        c.clipRect(0, top, VW, bot);
        c.translate(VW / 2, cy);
        c.scale(labZ, labZ);
        c.translate(-labPX, -labPY);
        // fond : halos des branches, grille de points, cercles de profondeur, helices le long des axes
        for (int b = 0; b < Data.TAB.length; b++) {
            double a = Math.toRadians(LAB_ANGLE[b]);
            ui.blot((float) Math.cos(a) * 520, (float) Math.sin(a) * 520, 1250, Pal.alpha(Data.TAB_COL[b], 0.10f));
        }
        for (int gx = -1080; gx <= 1080; gx += 120) {
            for (int gy = -1080; gy <= 1080; gy += 120) ui.circle(gx, gy, 3, 0x30FFFFFF);
        }
        for (int d = 0; d < 4; d++) labRing(LAB_R0 + d * LAB_DR, 0x26FFFFFF, 3);
        labRing(LAB_R0 + 3 * LAB_DR + 150, 0x18FFFFFF, 8);
        for (int b = 0; b < Data.TAB.length; b++) {
            c.save();
            c.rotate(LAB_ANGLE[b], 0, 0);
            helix(100, 1000, 0, 30, Pal.alpha(Data.TAB_COL[b], 0.45f), 1.1f);
            c.restore();
            c.save();
            c.rotate(LAB_ANGLE[b] + 60, 0, 0);
            ui.line(120, 0, 1060, 0, 0x1EFFFFFF, 3);
            c.restore();
        }
        c.save();
        c.rotate(time * 6, 0, 0);
        ui.icon(as.circle, 0, 0, 620, 0x30FFFFFF);
        c.restore();
        // liens
        for (int i = 0; i < Data.N_TALENT; i++) {
            if (Data.talentGone(i)) continue;
            int bc = Data.TAB_COL[labBranch[i]], from = labLink[i];
            float fx = from >= 0 ? labX[from] : 0, fy = from >= 0 ? labY[from] : 0;
            boolean inner = (float) Math.sqrt(labX[i] * labX[i] + labY[i] * labY[i]) < LAB_R0 + 60;
            if (from < 0 && !inner) continue;
            boolean live = talentOpen(i) && (from < 0 || Data.TALENT_REQ[i] < 0 || sv.talent[from] > 0);
            ui.line(fx, fy, labX[i], labY[i], Ui.INK, 16);
            ui.line(fx, fy, labX[i], labY[i], live ? bc : Ui.DIM, sv.talent[i] > 0 ? 7 : 4);
        }
        // noyau
        int got = 0, all = 0;
        for (int i = 0; i < Data.N_TALENT; i++) {
            if (Data.talentGone(i)) continue;
            got += sv.talent[i];
            all += Data.TALENT_MAX[i];
        }
        ui.blot(0, 0, 250 + 10 * (float) Math.sin(time * 3), Pal.alpha(Ui.GOLD, 0.35f));
        ui.blot(0, 0, 210, Ui.INK);
        ui.circle(0, 0, 86, Ui.GOLD);
        ui.circle(0, 0, 77, 0xFF15181C);
        ui.icon("ui_dna", 0, -12, 84, Ui.GOLD);
        ui.text(got + "/" + all, 0, 56, 26, Ui.GOLD, Ui.CENTER, Ui.TITLE);
        // noms des branches, au bout de chaque branche (ecrits le long de l'axe pour les branches de gauche et de droite)
        for (int b = 0; b < Data.TAB.length; b++) {
            double a = Math.toRadians(LAB_ANGLE[b]);
            float far = 0;
            int g2 = 0, a2 = 0;
            for (int k : Data.TAB_NODES[b]) {
                g2 += sv.talent[k];
                a2 += Data.TALENT_MAX[k];
                far = Math.max(far, (float) Math.sqrt(labX[k] * labX[k] + labY[k] * labY[k]));
            }
            float r = far + 150, bx = (float) Math.cos(a) * r, by = (float) Math.sin(a) * r;
            c.save();
            ui.stroke(bx - 190, by - 52, 380, 104, Pal.alpha(Ui.INK, 0.9f));
            ui.text(Data.TAB[b], bx, by + 6, ui.fit(Data.TAB[b], 58, 330, Ui.TITLE), Data.TAB_COL[b], Ui.CENTER, Ui.TITLE);
            ui.text(g2 + "/" + a2, bx, by + 40, 28, Ui.PALE, Ui.CENTER, Ui.TITLE);
            c.restore();
        }
        // talents
        boolean names = labZ > 0.52f;
        for (int i = 0; i < Data.N_TALENT; i++) {
            if (Data.talentGone(i)) continue;
            int rank = sv.talent[i], max = Data.TALENT_MAX[i], bc = Data.TAB_COL[labBranch[i]];
            boolean open = talentOpen(i), full = rank >= max;
            float x = labX[i], y = labY[i];
            int ring = !open ? Ui.DIM : full ? Ui.GOLD : bc;
            if (i == sel) ui.blot(x, y, 176 + 8 * (float) Math.sin(time * 5), Pal.alpha(ring, 0.55f));
            ui.blot(x, y, 140, Ui.INK);
            ui.circle(x, y, 57, ring);
            ui.circle(x, y, 50, 0xFF15181C);
            ui.icon(Data.TALENT_ICO[i], x, y, 66, !open ? Ui.DIM : full ? Ui.GOLD : Ui.WHITE);
            if (!open) ui.icon("ui_lock", x + 40, y + 36, 40, Ui.GREY);
            for (int j = 0; j < max; j++) {
                double a = -Math.PI / 2 + (j + 0.5) * Math.PI * 2 / max;
                ui.circle(x + (float) Math.cos(a) * 72, y + (float) Math.sin(a) * 72, 6.5f, j < rank ? (full ? Ui.GOLD : bc) : 0xFF3A4046);
            }
            if (!names && i != sel) continue;
            String nm = Lang.tr(Data.TALENT[i]);
            int cut = nm.length() > 13 ? nm.lastIndexOf(' ') : -1;
            int tc = open ? Ui.WHITE : Ui.GREY;
            if (cut > 0) {
                ui.textO(nm.substring(0, cut), x, y + 108, ui.fit(nm.substring(0, cut), 23, 180, Ui.TITLE), tc, Ui.CENTER, Ui.TITLE);
                ui.textO(nm.substring(cut + 1), x, y + 132, ui.fit(nm.substring(cut + 1), 23, 180, Ui.TITLE), tc, Ui.CENTER, Ui.TITLE);
            } else {
                ui.textO(nm, x, y + 112, ui.fit(nm, 25, 180, Ui.TITLE), tc, Ui.CENTER, Ui.TITLE);
            }
        }
        c.restore();
        // appuis sur les talents, en coordonnees d'ecran
        float hr = Math.max(40, 66 * labZ);
        for (int i = 0; i < Data.N_TALENT; i++) {
            if (Data.talentGone(i)) continue;
            float sx = VW / 2 + (labX[i] - labPX) * labZ, sy = cy + (labY[i] - labPY) * labZ;
            if (sy < top + 10 || sy > bot - 10) continue;
            if (ui.hit(sx - hr, sy - hr, hr * 2, hr * 2)) {
                sel = i;
                // la vue se recentre sur le talent choisi et se rapproche
                labTX = labX[i];
                labTY = labY[i];
                labTZ = Math.max(labTZ, 0.8f);
            }
        }
        // zoom et vue d'ensemble
        ui.blot(664, top + 60, 84, Ui.INK);
        ui.text("+", 664, top + 78, 54, Ui.WHITE, Ui.CENTER, Ui.TITLE);
        ui.blot(664, top + 146, 84, Ui.INK);
        ui.text("−", 664, top + 162, 54, Ui.WHITE, Ui.CENTER, Ui.TITLE);
        ui.blot(664, top + 232, 84, Ui.INK);
        ui.icon("ui_dna", 664, top + 232, 46, Ui.GOLD);
        if (ui.hit(622, top + 18, 84, 84)) labTZ = Math.min(1.25f, labTZ * 1.4f);
        if (ui.hit(622, top + 104, 84, 84)) labTZ = Math.max(0.3f, labTZ / 1.4f);
        if (ui.hit(622, top + 190, 84, 84)) {
            labTX = labTY = 0;
            labTZ = labFit();
        }
        // bandeau : points disponibles et achat d'un point
        ui.fill(0, 128, VW, 108, 0xFF0B0D10);
        helix(-10, VW + 10, 184, 36, col, 1.3f);
        ui.stroke(14, 140, 340, 88, Pal.alpha(Ui.INK, 0.94f));
        ui.blot(62, 184, 92, Pal.alpha(col, 0.3f));
        ui.icon("ui_dna", 62, 184, 60, col);
        String pts = String.valueOf(sv.adn);
        ui.text(pts, 108, 206, 60, Ui.WHITE, Ui.LEFT, Ui.TITLE);
        ui.text("Points ADN", 108 + ui.width(pts, 60, Ui.TITLE) + 14, 202, 24, Ui.GREY, Ui.LEFT, Ui.TITLE);
        int price = Data.adnPrice(sv.adnBought);
        ui.stroke(416, 140, 284, 88, Pal.alpha(Ui.INK, 0.94f));
        ui.text("+1", 462, 200, 44, col, Ui.CENTER, Ui.TITLE);
        tag(price, 592, 184, 180);
        if (ui.hit(420, 140, 276, 84) && pay(price)) {
            sv.adnBought++;
            sv.adn++;
            sv.save();
        }
        float py = VH - 258;
        ui.panel(24, py, 672, 236, sel < 0 ? Ui.DIM : col);
        if (sel < 0) {
            ui.wrap("Touche un talent pour le voir. Glisse pour te déplacer, pince ou utilise + et − pour zoomer. Les bonus sont permanents.", 50, py + 66, 620, 26, Ui.GREY, Ui.BODY);
        } else {
            int rank = sv.talent[sel], max = Data.TALENT_MAX[sel], cost = Data.talentCost(sel, rank);
            boolean open = talentOpen(sel), full = rank >= max;
            ui.blot(82, py + 66, 110, Pal.alpha(col, 0.3f));
            ui.icon(Data.TALENT_ICO[sel], 82, py + 66, 84);
            ui.text(Data.TALENT[sel], 142, py + 56, ui.fit(Data.TALENT[sel], 38, 380, Ui.TITLE), Ui.WHITE, Ui.LEFT, Ui.TITLE);
            ui.text("Rang " + rank + "/" + max, 672, py + 56, 30, full ? Ui.GOLD : col, Ui.RIGHT, Ui.TITLE);
            ui.wrap(Data.TALENT_DESC[sel], 142, py + 90, 530, 23, Ui.PALE, Ui.BLUE, Ui.BODY);
            // dissoudre : retire un rang et rend ses points, sauf si un autre talent en depend encore
            boolean undo = rank > 0;
            float bw = undo ? 318 : 440, bx = undo ? 36 : 140;
            if (full) {
                ui.text("Rang maximum", 36 + 159, py + 202, 30, Ui.GOLD, Ui.CENTER, Ui.TITLE);
            } else if (!open) {
                ui.text("Nécessite : " + Data.TALENT[Data.TALENT_REQ[sel]], VW / 2, py + 204, 30, Ui.RED, Ui.CENTER, Ui.TITLE);
            } else if (ui.button("Rechercher (" + cost + ")", bx, py + 160, bw, 62, sv.adn >= cost ? Ui.BTN : Ui.OFF, 30)) {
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
            if (undo) {
                int back = Data.talentCost(sel, rank - 1);
                if (ui.dark("Dissoudre (+" + back + ")", 366, py + 160, 318, 62, Ui.RED, 30)) {
                    int dep = -1;
                    if (rank == 1) for (int j = 0; j < Data.N_TALENT; j++) if (j != sel && Data.TALENT_REQ[j] == sel && sv.talent[j] > 0) dep = j;
                    if (dep >= 0) {
                        say("Dissous d'abord : " + Data.TALENT[dep]);
                        au.play(Audio.ERROR);
                    } else {
                        sv.talent[sel]--;
                        sv.adn += back;
                        sv.save();
                        au.play(Audio.CLICK);
                    }
                }
            }
        }
    }

    // ------------------------------------------------------------------ mages et reliques

    private final java.util.HashMap<Integer, android.graphics.PorterDuffColorFilter> filters = new java.util.HashMap<>();

    /** Filtre de teinte garde en memoire : jamais de creation a chaque image. */
    private android.graphics.PorterDuffColorFilter cf(int color) {
        android.graphics.PorterDuffColorFilter f = filters.get(color);
        if (f == null) {
            f = new android.graphics.PorterDuffColorFilter(color, android.graphics.PorterDuff.Mode.SRC_IN);
            filters.put(color, f);
        }
        return f;
    }

    private void chars() {
        header("Personnages");
        // les douze mages, sur deux rangs de six
        for (int i = 0; i < Data.N_CLASS; i++) {
            float x = 18 + (i % 6) * 116, ty0 = 140 + (i / 6) * 118;
            boolean own = sv.hasClass(i);
            if (i == viewCls) ui.panel(x, ty0, 104, 108, Ui.TEAL);
            else if (i == sv.cls) ui.panel(x, ty0, 104, 108, Ui.GOLD);
            else ui.panel(x, ty0, 104, 108);
            ui.blot(x + 52, ty0 + 54, 92, 0xFF7C827A);
            frame0(as.mage[i], x + 52, ty0 + 98, 104, Data.ANCHOR, own ? 1f : 0.45f);
            if (!own) ui.icon("ui_lock", x + 80, ty0 + 84, 38);
            if (ui.hit(x, ty0 - 4, 108, 116)) viewCls = i;
        }
        int cl = viewCls;
        boolean own = sv.hasClass(cl);
        float y0 = 386, vh = VH - y0;
        ui.scrollBegin(y0, vh, VW, scroll);
        float y = y0 + 16;
        ui.panel(24, y, 672, 388);
        ui.blot(172, y + 186, 290, 0xFF59625E);
        ui.image(as.get("spr/p" + cl), 172, y + 180, 320, own ? 1f : 0.55f);
        ui.text(Data.CLASS[cl], 330, y + 64, ui.fit(Data.CLASS[cl], 50, 350, Ui.TITLE), Data.CLASS_COL[cl], Ui.LEFT, Ui.TITLE);
        int lv = Data.classLevel(sv.clsXp[cl]);
        ui.text("Maîtrise " + lv + "/20", 330, y + 100, 26, Ui.GOLD, Ui.LEFT, Ui.TITLE);
        float need0 = lv * lv * 60f, need1 = (lv + 1) * (lv + 1) * 60f;
        ui.bar(332, y + 110, 336, 12, lv >= 20 ? 1f : (sv.clsXp[cl] - need0) / (need1 - need0), Ui.GOLD);
        float ty = ui.wrap(Data.CLASS_DESC[cl], 330, y + 158, 350, 23, Ui.PALE, Ui.BLUE, Ui.BODY);
        int st = Data.CLASS_START[cl];
        ui.icon(st < 0 ? "ui_star" : "sp" + st, 362, ty + 30, 64);
        ui.text("Sort de départ", 402, ty + 20, 20, Ui.GREY, Ui.LEFT, Ui.BODY);
        String sn0 = st < 0 ? Data.STAR : Data.SPELL[st];
        ui.text(sn0, 402, ty + 50, ui.fit(sn0, 28, 280, Ui.TITLE), Ui.WHITE, Ui.LEFT, Ui.TITLE);
        if (cl == sv.cls) {
            ui.text("Mage actuel", 505, y + 366, 32, Ui.GOLD, Ui.CENTER, Ui.TITLE);
        } else if (own) {
            if (ui.button("Choisir", 400, y + 318, 210, 56, Ui.BTN, 32)) {
                sv.cls = cl;
                sv.save();
            }
        } else {
            int p = Data.CLASS_PRICE[cl];
            ui.text("Débloquer", 470, y + 357, 28, Ui.WHITE, Ui.RIGHT, Ui.TITLE);
            tag(p, 580, y + 346, 180);
            if (ui.hit(340, y + 312, 340, 70) && pay(p)) {
                sv.classes |= 1 << cl;
                sv.cls = cl;
                sv.save();
                say(Data.CLASS[cl] + " débloqué !");
            }
        }
        y += 418;
        // statistiques du mage affiche
        int keep = g.cls;
        g.cls = cl;
        Arrays.fill(g.pas, 0);
        g.maxHp = 0;
        g.recalc();
        ui.panel(24, y, 672, 124);
        String[] sn = {"Vie", "Dégâts", "Vitesse", "Critique", "Zone", "Recharge"};
        String[] sv2 = {String.valueOf((int) g.maxHp), "+" + Math.round((g.dmgMul - 1) * 100) + " %", String.valueOf((int) g.speed),
                Math.round(g.crit * 100) + " %", "+" + Math.round((g.areaMul - 1) * 100) + " %", "-" + Math.round((1 - g.cdMul) * 100) + " %"};
        for (int i = 0; i < 6; i++) {
            float x = 48 + (i % 3) * 220, yy = y + 50 + (i / 3) * 50;
            ui.text(sn[i], x, yy, 23, Ui.GREY, Ui.LEFT, Ui.BODY);
            ui.text(sv2[i], x + 190, yy, 28, Ui.BLUE, Ui.RIGHT, Ui.TITLE);
        }
        g.cls = keep;
        y += 150;
        ui.text("Reliques équipées", 30, y + 38, 40, Ui.TEAL, Ui.LEFT, Ui.TITLE);
        y += 62;
        for (int k = 0; k < Data.RELIC_SLOTS; k++) {
            float x = 24 + k * 230;
            int r = sv.equip[k];
            if (k == pickSlot) ui.panel(x, y, 212, 176, Ui.TEAL);
            else ui.panel(x, y, 212, 176);
            if (r >= 0) {
                ui.icon("re" + r, x + 106, y + 68, 100, Ui.GOLD);
                ui.wrap(Data.RELIC[r], x + 14, y + 140, 190, 21, Ui.WHITE, Ui.BOLD);
            } else {
                ui.text("+", x + 106, y + 104, 90, Ui.DIM, Ui.CENTER, Ui.TITLE);
                ui.text("Emplacement vide", x + 106, y + 152, 21, Ui.GREY, Ui.CENTER, Ui.BODY);
            }
            if (ui.hit(x, y, 212, 176)) pickSlot = pickSlot == k ? -1 : k;
        }
        y += 204;
        if (pickSlot >= 0) {
            ui.text("Choisis une relique pour cet emplacement", 30, y + 28, 24, Ui.PALE, Ui.LEFT, Ui.BODY);
            y += 52;
            if (sv.equip[pickSlot] >= 0) {
                if (ui.button("Retirer la relique", 40, y, 640, 56, Ui.RED_D, 30)) {
                    sv.equip[pickSlot] = -1;
                    sv.save();
                    pickSlot = -1;
                }
                y += 84;
            }
            int shown = 0;
            for (int i = 0; i < Data.N_RELIC && pickSlot >= 0; i++) {
                if (!sv.hasRelic(i) || sv.equipped(i)) continue;
                shown++;
                ui.panel(24, y, 672, 104);
                ui.icon("re" + i, 80, y + 52, 80);
                ui.text(Data.RELIC[i], 132, y + 44, 30, Ui.WHITE, Ui.LEFT, Ui.TITLE);
                ui.wrap(Data.RELIC_DESC[i], 132, y + 74, 540, 21, Ui.GREY, Ui.BLUE, Ui.BODY);
                if (ui.hit(24, y, 672, 104)) {
                    sv.equip[pickSlot] = i;
                    sv.save();
                    pickSlot = -1;
                    au.play(Audio.BUY);
                }
                y += 126;
            }
            if (shown == 0 && pickSlot >= 0) {
                ui.wrap("Aucune autre relique disponible. Bats les boss pour en gagner.", 30, y + 28, 660, 23, Ui.GREY, Ui.BODY);
                y += 80;
            }
        }
        endScroll(y + 16, y0 + vh);
    }

    // ------------------------------------------------------------------ wiki

    private void wiki() {
        header("Wiki");
        for (int i = 0; i < 6; i++) {
            if (tabBtn(WIKI_TAB[i], 12 + i * 116, 130, 116, i == wikiTab)) {
                wikiTab = i;
                scroll = 0;
                screenT = time;
            }
        }
        float y0 = 200, vh = VH - y0;
        ui.scrollBegin(y0, vh, VW, scroll);
        float y = y0 + 18;
        if (wikiTab == 0) {
            String[] t = {"Survivre", "Tu incarnes un mage face à des vagues de monstres sans fin. Glisse le doigt n'importe où pour te déplacer : tes sorts se lancent tout seuls.",
                    "Monter en niveau", "Ramasse les cristaux d'expérience laissés par les monstres. À chaque niveau, choisis un nouveau sort, une amélioration ou un passif. Tu peux apprendre autant de pouvoirs que tu veux, mais les bonus qui s'empilent rapportent de moins en moins. Les sorts montent jusqu'au niveau 7, les passifs jusqu'au niveau 5. Les cristaux jaunes valent le double des bleus, les blancs le triple.",
                    "Les huit éléments", "Feu : enflamme. Glace : ralentit et gèle. Foudre : frappe plus fort les ennemis trempés. Eau : trempe et repousse. Terre : étourdit et brise les ennemis gelés (dégâts doublés). Ombre : maudit (+25 % de dégâts subis). Lumière : critiques plus fréquents. Arcane : projectiles à tête chercheuse.",
                    "Éveils", "Chaque sort s'éveille au niveau 7 : il te propose trois pouvoirs et tu en gardes un. Le sort change alors de forme et d'effet.",
                    "Sorts légendaires", "Deux sorts précis au niveau maximal (7) préparent une fusion : au niveau suivant, une rangée dorée te la propose. La prendre remplace les deux sorts. Voir l'onglet Fusions.",
                    "Coffres et artefacts", "Chaque coffre propose trois artefacts : choisis-en un. Son bonus dure jusqu'à la fin de la partie. Il existe quatre raretés, et les coffres des boss sont plus généreux.",
                    "Boss et royaumes", "Un boss arrive toutes les 3 minutes et donne une relique unique. Tiens 12:00 dans un royaume pour ouvrir le suivant.",
                    "Événements", "Hordes, élites, coffres, sanctuaires (reste dans le cercle pour une bénédiction) et pluies de météores. La nuit, les monstres sont plus rapides mais donnent plus d'expérience. Sous la pluie, ils sont trempés.",
                    "Progression", "Les pièces servent aux points ADN. Les gemmes viennent des boss et tous les 10 niveaux : elles achètent les personnages et, à la Boutique, ouvrent des cartes de pouvoir ou s'échangent contre des pièces. Chaque carte donne un pouvoir de départ au hasard ; les doublons le font monter jusqu'au niveau 5. Avant chaque partie, tu choisis le pouvoir avec lequel tu commences."};
            float top = y;
            ui.panel(24, top, 672, guideH);
            y += 16;
            for (int i = 0; i < t.length; i += 2) {
                ui.text(t[i], 48, y + 40, 40, Ui.TEAL, Ui.LEFT, Ui.TITLE);
                y = ui.wrap(t[i + 1], 48, y + 76, 624, 25, Ui.PALE, Ui.GOLD, Ui.BODY) + 6;
            }
            guideH = y - top;
            y += 30;
        } else if (wikiTab == 1) {
            for (int i = 0; i < Data.N_BASE; i++) {
                int el = Data.SPELL_ELEM[i];
                ui.enter(i);
                ui.panel(24, y, 672, 154);
                ui.icon("sp" + i, 84, y + 59, 88);
                ui.text(Data.SPELL[i], 142, y + 48, 32, Ui.WHITE, Ui.LEFT, Ui.TITLE);
                ui.text(Data.ELEM[el], 676, y + 46, 26, Data.ELEM_COL[el], Ui.RIGHT, Ui.TITLE);
                ui.wrap(Data.SPELL_DESC[i], 142, y + 80, 530, 22, Ui.GREY, Ui.BLUE, Ui.BODY);
                String ev = Lang.RAW + Lang.tr("Éveils") + " : " + Lang.tr(Data.SEVO[i][0]) + ", " + Lang.tr(Data.SEVO[i][1]) + ", " + Lang.tr(Data.SEVO[i][2]);
                ui.text(ev, 48, y + 138, ui.fit(ev, 21, 626, Ui.BODY), Ui.GOLD, Ui.LEFT, Ui.BODY);
                ui.leave();
                y += 178;
            }
            ui.panel(24, y, 672, 190, Ui.GOLD);
            ui.icon("ui_star", 84, y + 62, 88, Data.ELEM_COL[Data.LUMIERE]);
            ui.text(Data.STAR, 142, y + 48, 32, Ui.WHITE, Ui.LEFT, Ui.TITLE);
            ui.text("Lumière", 676, y + 46, 26, Data.ELEM_COL[Data.LUMIERE], Ui.RIGHT, Ui.TITLE);
            ui.wrap("Une étoile de plus à chaque niveau, jusqu'à 6. Au niveau 7, choisis un éveil : " + Data.EVO[0][0] + ", " + Data.EVO[0][1] + " ou " + Data.EVO[0][2] + ".", 142, y + 80, 530, 22, Ui.GREY, Ui.BLUE, Ui.BODY);
            y += 214;
            ui.panel(24, y, 672, 190, Ui.GOLD);
            ui.icon("ray", 84, y + 62, 88, 0xFFFF5A5A);
            ui.text(Data.RAY, 142, y + 48, 32, Ui.WHITE, Ui.LEFT, Ui.TITLE);
            ui.text("Arcane", 676, y + 46, 26, Data.ELEM_COL[Data.ARCANE], Ui.RIGHT, Ui.TITLE);
            ui.wrap("Des lasers rouges qui transpercent tout sur leur ligne. Au niveau 7, choisis un éveil : " + Data.EVO[1][0] + ", " + Data.EVO[1][1] + " ou " + Data.EVO[1][2] + ".", 142, y + 80, 530, 22, Ui.GREY, Ui.BLUE, Ui.BODY);
            y += 214;
            String[] pn = {Data.FIELD, Data.SLASH}, pi = {"zone", "flash"}, pe = {"Foudre", "Lumière"};
            String[] pd = {"Un cercle d'éclairs autour de toi, qui frappe sans arrêt.", "Un éclat de lumière qui file là où tu marches et fauche tout sur son passage."};
            for (int q = 0; q < 2; q++) {
                int ec = Data.ELEM_COL[q == 0 ? Data.FOUDRE : Data.LUMIERE];
                ui.panel(24, y, 672, 190, Ui.GOLD);
                ui.icon(pi[q], 84, y + 62, 88, ec);
                ui.text(pn[q], 142, y + 48, 32, Ui.WHITE, Ui.LEFT, Ui.TITLE);
                ui.text(pe[q], 676, y + 46, 26, ec, Ui.RIGHT, Ui.TITLE);
                ui.wrap(pd[q] + " Au niveau 7, choisis un éveil : " + Data.EVO[3 + q][0] + ", " + Data.EVO[3 + q][1] + " ou " + Data.EVO[3 + q][2] + ".", 142, y + 80, 530, 22, Ui.GREY, Ui.BLUE, Ui.BODY);
                y += 214;
            }
            ui.wrap("Chaque sort s'éveille au niveau 7 : il propose trois pouvoirs, tu en choisis un.", 40, y + 20, 640, 23, Ui.PALE, Ui.GOLD, Ui.BODY);
            y += 90;
        } else if (wikiTab == 2) {
            int n = 0;
            for (int[] f : Data.FUSION) {
                ui.enter(n++);
                ui.panel(24, y, 672, 170, Ui.GOLD);
                ui.icon("sp" + f[0], 88, y + 64, 100, Ui.GOLD);
                ui.text(Data.SPELL[f[0]], 150, y + 50, 34, Ui.GOLD, Ui.LEFT, Ui.TITLE);
                ui.icon("sp" + f[1], 170, y + 88, 48);
                ui.text("+", 204, y + 100, 32, Ui.WHITE, Ui.CENTER, Ui.TITLE);
                ui.icon("sp" + f[2], 238, y + 88, 48);
                ui.text(Data.SPELL[f[1]] + " + " + Data.SPELL[f[2]], 272, y + 97, 21, Ui.PALE, Ui.LEFT, Ui.BODY);
                ui.wrap(Data.SPELL_DESC[f[0]].substring(12), 150, y + 136, 530, 21, Ui.GREY, Ui.BLUE, Ui.BODY);
                ui.leave();
                y += 194;
            }
            ui.text("Fusions d'éveil", 30, y + 40, 40, Ui.GOLD, Ui.LEFT, Ui.TITLE);
            ui.wrap("Un pouvoir éveillé au niveau 7 peut absorber un sort de niveau 7. Chaque éveil ouvre ses propres fusions.", 30, y + 76, 660, 22, Ui.PALE, Ui.BLUE, Ui.BODY);
            y += 138;
            for (int k = 0; k < Data.XFUSION.length; k++) {
                int[] x = Data.XFUSION[k];
                ui.enter(n++);
                ui.panel(24, y, 672, 138, Ui.GOLD);
                ui.icon(Data.POWER_ICO[x[0]], 84, y + 69, 84, Ui.GOLD);
                ui.text(Data.XFUSION_NAME[k], 146, y + 44, ui.fit(Data.XFUSION_NAME[k], 32, 520, Ui.TITLE), Ui.GOLD, Ui.LEFT, Ui.TITLE);
                ui.icon("sp" + x[2], 164, y + 76, 36, Data.ELEM_COL[Data.SPELL_ELEM[x[2]]]);
                String how = Lang.tr(Data.EVO[x[0]][x[1] - 1]) + " (" + Lang.tr(Data.POWER[x[0]]) + ") + " + Lang.tr(Data.SPELL[x[2]]);
                ui.text(Lang.RAW + how, 190, y + 84, ui.fit(Lang.RAW + how, 21, 480, Ui.BODY), Ui.PALE, Ui.LEFT, Ui.BODY);
                ui.text(Data.XFUSION_DESC[k], 146, y + 118, ui.fit(Data.XFUSION_DESC[k], 21, 530, Ui.BODY), Ui.GREY, Ui.LEFT, Ui.BODY);
                ui.leave();
                y += 152;
            }
        } else if (wikiTab == 3) {
            for (int q = 0; q < Data.BESTIARY.length; q++) {
                int i = Data.BESTIARY[q];
                boolean seen = sv.seen[i] > 0, bs = Data.isBoss(i);
                ui.enter(i);
                if (bs) ui.panel(24, y, 672, 118, Ui.RED);
                else ui.panel(24, y, 672, 118);
                ui.blot(83, y + 59, 100, seen ? 0xFF7C827A : 0xFF4A514E);
                frame0(as.enemy[i], 83, y + 98, bs ? 100 : 90, bs ? Data.ANCHOR_BOSS : Data.ANCHOR, seen ? 1f : 0.3f);
                ui.text(seen ? Data.ENEMY[i] : "???", 148, y + 48, 32, seen ? Ui.WHITE : Ui.GREY, Ui.LEFT, Ui.TITLE);
                ui.text(seen ? Data.ENEMY_DESC[i] : "Pas encore rencontré.", 148, y + 78, 22, Ui.GREY, Ui.LEFT, Ui.BODY);
                if (seen) ui.text("Vaincus : " + sv.seen[i], 148, y + 106, 22, Ui.GOLD, Ui.LEFT, Ui.BOLD);
                ui.leave();
                y += 142;
            }
        } else if (wikiTab == 5) {
            // grille des artefacts, rangee par rarete ; un appui affiche le detail en haut
            int a0 = sel >= 0 && sel < Data.N_ART ? sel : 0;
            ui.panel(24, y, 672, 150, Data.RARITY_COL[Data.ART_RARITY[a0]]);
            artTile(a0, 96, y + 75, 108, true);
            ui.text(Data.ART[a0], 172, y + 56, 36, Ui.WHITE, Ui.LEFT, Ui.TITLE);
            ui.text(Data.RARITY[Data.ART_RARITY[a0]], 676, y + 54, 24, Data.RARITY_COL[Data.ART_RARITY[a0]], Ui.RIGHT, Ui.BOLD);
            ui.wrap(Data.ART_DESC[a0], 172, y + 92, 500, 23, Ui.PALE, Ui.BLUE, Ui.BODY);
            y += 182;
            for (int i = 0; i < Data.N_ART; i++) {
                float tx = 92 + (i % 5) * 134, ty = y + 62 + (i / 5) * 134;
                ui.enter(i / 5);
                if (i == a0) ui.blot(tx, ty, 150, Pal.alpha(Data.RARITY_COL[Data.ART_RARITY[i]], 0.45f));
                artTile(i, tx, ty, 112, true);
                ui.leave();
                if (ui.hit(tx - 62, ty - 62, 124, 124)) sel = i;
            }
            y += ((Data.N_ART + 4) / 5) * 134 + 10;
        } else {
            for (int i = 0; i < Data.N_RELIC; i++) {
                boolean own = sv.hasRelic(i);
                ui.enter(i);
                if (own) ui.panel(24, y, 672, 118, Ui.GOLD);
                else ui.panel(24, y, 672, 118);
                ui.icon("re" + i, 84, y + 59, 88, own ? Ui.GOLD : Ui.DIM);
                ui.text(Data.RELIC[i], 142, y + 48, 32, Ui.WHITE, Ui.LEFT, Ui.TITLE);
                ui.text(own ? "Possédée" : Data.RELIC_PRICE[i] == 0 ? "Butin de boss" : "Boutique", 676, y + 46, 22, own ? Ui.GOLD : Ui.GREY, Ui.RIGHT, Ui.BODY);
                ui.wrap(Data.RELIC_DESC[i], 142, y + 80, 530, 22, Ui.GREY, Ui.BLUE, Ui.BODY);
                ui.leave();
                y += 142;
            }
        }
        endScroll(y + 20, y0 + vh);
    }

    // ------------------------------------------------------------------ parametres

    private boolean toggle(int i, String label, String value, float y) {
        ui.enter(i);
        ui.panel(24, y, 672, 76);
        ui.text(label, 50, y + 51, 32, Ui.WHITE, Ui.LEFT, Ui.TITLE);
        ui.text(value, 672, y + 51, 32, value.equals("Non") ? Ui.RED : Ui.TEAL, Ui.RIGHT, Ui.TITLE);
        ui.leave();
        return ui.hit(24, y, 672, 76);
    }

    /** Ligne de reglage d'un volume : boutons - et + par pas de 10 %. Renvoie la nouvelle valeur. */
    private int volume(int i, String label, int v, float y) {
        ui.enter(i);
        ui.panel(24, y, 672, 76);
        ui.text(label, 50, y + 51, 32, Ui.WHITE, Ui.LEFT, Ui.TITLE);
        ui.bar(250, y + 32, 170, 14, v / 100f, v == 0 ? Ui.RED : Ui.TEAL);
        ui.text("−", 468, y + 56, 54, v > 0 ? Ui.WHITE : Ui.DIM, Ui.CENTER, Ui.TITLE);
        ui.text(v == 0 ? "Coupé" : v + " %", 564, y + 51, 30, v == 0 ? Ui.RED : Ui.TEAL, Ui.CENTER, Ui.TITLE);
        ui.text("+", 660, y + 56, 54, v < 100 ? Ui.WHITE : Ui.DIM, Ui.CENTER, Ui.TITLE);
        ui.leave();
        if (ui.hit(424, y, 88, 76)) v = Math.max(0, v - 10);
        if (ui.hit(616, y, 88, 76)) v = Math.min(100, v + 10);
        return v;
    }

    private static String onOff(boolean b) {
        return b ? "Oui" : "Non";
    }

    private void opts() {
        header("Paramètres");
        if (codeEntry) {
            codePad();
            return;
        }
        if (adminOpen) {
            adminPanel();
            return;
        }
        ui.scrollBegin(134, VH - 134, VW, scroll);
        float y = 150;
        int was = sv.soundVol;
        sv.musicVol = volume(0, "Musique", sv.musicVol, y);
        y += 98;
        sv.soundVol = volume(1, "Sons", sv.soundVol, y);
        if (sv.soundVol != was) {
            // on fait entendre le nouveau volume tout de suite
            au.soundVol = sv.soundVol / 100f;
            au.play(Audio.XP, 0.9f);
        }
        y += 98;
        if (toggle(2, "Joystick visible", onOff(sv.stick), y)) sv.stick = !sv.stick;
        y += 98;
        if (toggle(3, "Chiffres de dégâts", onOff(sv.numbers), y)) sv.numbers = !sv.numbers;
        y += 98;
        if (toggle(4, "Secousses de l'écran", onOff(sv.shake), y)) sv.shake = !sv.shake;
        y += 98;
        if (toggle(5, "Qualité graphique", QUALITY[sv.quality], y)) sv.quality = (sv.quality + 1) % 3;
        y += 98;
        if (toggle(7, "Sorts des coéquipiers", onOff(sv.mateFx), y)) sv.mateFx = !sv.mateFx;
        y += 98;
        if (toggle(8, "Effets des coéquipiers", onOff(sv.mateAura), y)) sv.mateAura = !sv.mateAura;
        y += 98;
        if (toggle(6, "Langue", Lang.RAW + Lang.NAME[sv.lang], y)) {
            sv.lang = 1 - sv.lang;
            Lang.set(sv.lang);
        }
        y += 98;
        if (toggle(9, "Bac à sable", sandboxOk ? "Lancer" : "Code", y)) {
            if (sandboxOk) {
                // partie d'essai dans le dernier royaume joue : rien n'y est gagne ni enregistre
                g.startSandbox(Math.max(0, Math.min(Data.N_REALM - 1, sv.realm)));
                go(PLAY);
                paused = true;
                sandboxOpen = true;
                return;
            }
            codeEntry = true;
            codeAdmin = false;
            code = "";
        }
        y += 98;
        if (toggle(10, "Administrateur", adminOk ? "Ouvrir" : "Code", y)) {
            if (adminOk) adminOpen = true;
            else {
                codeEntry = true;
                codeAdmin = true;
                code = "";
            }
        }
        y += 98;
        if (ui.clicked) {
            sv.save();
            applySettings();
        }
        y += 14;
        if (ui.button(confirmReset ? "Touche encore pour tout effacer" : "Effacer la sauvegarde", 40, y, 640, 68, Ui.RED_D, 32)) {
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
        y += 150;
        ui.text("Magic MineDiscover", VW / 2, y, 50, Ui.WHITE, Ui.CENTER, Ui.TITLE);
        Context ctx = getContext();
        String ver = ctx instanceof MainActivity ? ((MainActivity) ctx).versionLabel() : "test";
        ui.text(Lang.RAW + Lang.tr("Éditeur et créateur") + " : Martin Mattis", VW / 2, y + 42, 26, Ui.GOLD, Ui.CENTER, Ui.TITLE);
        ui.text("Communauté MineDiscover", VW / 2, y + 74, 24, Ui.TEAL, Ui.CENTER, Ui.TITLE);
        ui.text("Version " + ver + "  ·  " + Math.round(fps) + " images/s", VW / 2, y + 108, 23, Ui.GREY, Ui.CENTER, Ui.BODY);
        ui.text("Polices Protest Revolution et Kalam (licence OFL)", VW / 2, y + 140, 20, Ui.DIM, Ui.CENTER, Ui.BODY);
        endScroll(y + 180, VH);
    }

    // ------------------------------------------------------------------ multijoueur

    private static final String[] KEYS = {"1234567890", "AZERTYUIOP", "QSDFGHJKLM", "WXCVBN-_"};

    /** Touche du clavier de l'ordinateur pendant la saisie du pseudo (version PC). Renvoie vrai si elle a servi. */
    boolean typeKey(char ch) {
        if (!ready) return false;
        if (codeEntry) {
            if (ch == '\b') codeKey(-1);
            else if (ch == '\n') codeKey(-2);
            else if (ch >= '0' && ch <= '9') codeKey(ch - '0');
            return true;
        }
        if (!typing) return false;
        if (ch == '\b') {
            if (typed.length() > 0) typed = typed.substring(0, typed.length() - 1);
        } else if (ch == '\n') {
            endTyping();
        } else if ((Character.isLetterOrDigit(ch) || ch == '-' || ch == '_' || ch == ' ') && typed.length() < 12) {
            typed += ch;
        }
        return true;
    }

    /** Empreinte SHA-256 d'un code saisi, pour le comparer sans jamais ecrire le bon code dans le jeu. */
    private static String codeHash(String c) {
        return codeHash("bac-a-sable", c);
    }

    private static String codeHash(String what, String c) {
        try {
            byte[] d = java.security.MessageDigest.getInstance("SHA-256").digest(("MagicMineDiscover/" + what + "/" + c).getBytes("UTF-8"));
            StringBuilder sb = new StringBuilder();
            for (byte b : d) sb.append(Character.forDigit((b >> 4) & 15, 16)).append(Character.forDigit(b & 15, 16));
            return sb.toString();
        } catch (Exception e) {
            return "";
        }
    }

    /** Une touche du pave du code : chiffre 0 a 9, -1 effacer, -2 valider. */
    private void codeKey(int k) {
        if (k == -1) {
            if (code.length() > 0) code = code.substring(0, code.length() - 1);
        } else if (k >= 0 && code.length() < (codeAdmin ? 8 : 6)) {
            code += (char) ('0' + k);
        }
        if (k == -2 || code.length() == (codeAdmin ? 8 : 6)) {
            if (codeAdmin) {
                if (ADMIN_HASH.equals(codeHash("administrateur", code))) {
                    adminOk = true;
                    adminOpen = true;
                    codeEntry = false;
                    applyAdmin();
                    say("Accès administrateur ouvert");
                    au.play(Audio.LEGEND, 0.6f);
                } else {
                    say("Code incorrect");
                    au.play(Audio.ERROR);
                }
            } else if (CODE_HASH.equals(codeHash(code))) {
                sandboxOk = true;
                codeEntry = false;
                say("Bac à sable ouvert");
                au.play(Audio.LEGEND, 0.6f);
            } else {
                say("Code incorrect");
                au.play(Audio.ERROR);
            }
            code = "";
        }
    }

    /** Pave de chiffres pour le code d'acces du bac a sable. */
    private void codePad() {
        int digits = codeAdmin ? 8 : 6;
        ui.text(codeAdmin ? "Administrateur" : "Bac à sable", VW / 2, 210, 56, Ui.GOLD, Ui.CENTER, Ui.TITLE);
        ui.text(codeAdmin ? "Entre le code d'accès à huit chiffres." : "Entre le code d'accès à six chiffres.", VW / 2, 256, 26, Ui.PALE, Ui.CENTER, Ui.BODY);
        for (int i = 0; i < digits; i++) {
            float x = (VW - digits * 78 + 14) / 2f + i * 78;
            if (i < code.length()) ui.panel(x, 292, 64, 80, Ui.GOLD);
            else ui.panel(x, 292, 64, 80);
            if (i < code.length()) ui.circle(x + 32, 332, 12, Ui.GOLD);
        }
        float y0 = Math.max(410, VH - 640), kw = 170, kh = 104;
        for (int k = 0; k < 12; k++) {
            float x = (VW - 3 * kw) / 2 + (k % 3) * kw, y = y0 + (k / 3) * kh;
            int key = k < 9 ? k + 1 : k == 9 ? -1 : k == 10 ? 0 : -2;
            ui.panel(x + 5, y + 5, kw - 10, kh - 10);
            if (key >= 0) ui.text("" + Lang.RAW + key, x + kw / 2, y + 70, 52, Ui.WHITE, Ui.CENTER, Ui.TITLE);
            else ui.text(key == -1 ? "Effacer" : "Valider", x + kw / 2, y + 64, 30, key == -1 ? Ui.RED : Ui.TEAL, Ui.CENTER, Ui.TITLE);
            if (ui.hit(x, y, kw, kh)) codeKey(key);
        }
        if (ui.dark("Annuler", 210, y0 + 4 * kh + 16, 300, 72, Ui.WHITE, 34)) codeEntry = false;
    }

    // ------------------------------------------------------------------ administrateur

    /** Pour les essais : l'acces administrateur est-il ouvert ? */
    boolean adminUnlocked() {
        return adminOk;
    }

    /** Reporte les reglages de l'administrateur dans la partie : rien n'est actif tant que le code n'a pas ete donne. */
    private void applyAdmin() {
        g.admin = adminOk && adminOn;
        g.admGod = adminGod;
        g.admMul = ADMIN_MUL[adminPow];
    }

    /** Une ligne du cadre administrateur : libelle a gauche, valeur a droite ; vrai quand on la touche. */
    private boolean adminRow(String label, String value, boolean on, float y) {
        ui.panel(56, y, 608, 78);
        ui.text(label, 84, y + 52, ui.fit(label, 31, 380, Ui.TITLE), Ui.WHITE, Ui.LEFT, Ui.TITLE);
        ui.text(value, 640, y + 52, 32, on ? Ui.GOLD : Ui.RED, Ui.RIGHT, Ui.TITLE);
        return ui.hit(56, y, 608, 78);
    }

    /** Cadre administrateur des Parametres : pouvoir, invincibilite, puissance, verrouillage. */
    private void adminPanel() {
        float y = Math.max(150, (VH - 980) / 2f);
        ui.panel(24, y, 672, 900, Ui.GOLD);
        admP.setAlpha(255);
        admR.set(VW / 2f - 52, y + 35, VW / 2f + 52, y + 113);
        ui.c.drawBitmap(as.vCrown, null, admR, admP);
        ui.text("Administrateur", VW / 2, y + 168, 54, Ui.GOLD, Ui.CENTER, Ui.TITLE);
        ui.text("Accès ouvert jusqu'à la fermeture du jeu.", VW / 2, y + 204, 23, Ui.GREY, Ui.CENTER, Ui.BODY);
        float ry = y + 236;
        if (adminRow("Pouvoir d'administrateur", onOff(adminOn), adminOn, ry)) adminOn = !adminOn;
        ry += 90;
        if (adminRow("Invincible", onOff(adminGod), adminGod, ry)) adminGod = !adminGod;
        ry += 90;
        String pw = Lang.RAW + "×" + (int) ADMIN_MUL[adminPow];
        if (adminRow("Dégâts", pw, true, ry)) adminPow = (adminPow + 1) % ADMIN_MUL.length;
        ry += 104;
        ui.wrap("En partie, seul ou à plusieurs : une couronne flotte au-dessus de ton mage, visible de tes coéquipiers. Touche la couronne en bas à droite pour lancer le Jugement : tout ce qui est à l'écran est foudroyé, un boss perd un quart de sa vie, et tu es soigné.",
                64, ry + 24, 592, 24, Ui.PALE, Ui.GOLD, Ui.BODY);
        float by = y + 900 - 190;
        if (ui.dark("Verrouiller l'accès", 110, by, 500, 70, Ui.RED, 32)) {
            adminOk = false;
            adminOpen = false;
            say("Accès administrateur fermé");
        }
        if (ui.dark("Retour", 210, by + 86, 300, 70, Ui.WHITE, 34)) adminOpen = false;
        if (ui.clicked) applyAdmin();
    }

    // ------------------------------------------------------------------ bac a sable

    private static final String[] SB_TAB = {"Sorts", "Pouvoirs", "Fusions", "Passifs", "Outils"};

    /** Petit bouton carre du panneau (signe - ou +). */
    private boolean sbKey(String sign, float x, float y, float w, float h, int col) {
        ui.panel(x, y, w, h);
        ui.text(Lang.RAW + sign, x + w / 2, y + h / 2 + 13, 38, col, Ui.CENTER, Ui.TITLE);
        return ui.hit(x, y, w, h);
    }

    /** Case d'un sort ou d'un passif : icone, nom, niveau, boutons - et +. Renvoie le nouveau niveau. */
    private int sbCell(float x, float y, float w, float h, Bitmap ico, int col, String name, int lv, int max) {
        if (lv > 0) ui.panel(x, y, w, h, lv >= max ? Ui.GOLD : Ui.TEAL);
        else ui.panel(x, y, w, h);
        ui.icon(ico, x + 36, y + h / 2, Math.min(52, h - 20), lv > 0 ? col : Ui.GREY);
        ui.text(name, x + 68, y + h / 2 - 4, ui.fit(name, 22, w - 196, Ui.BODY), lv > 0 ? Ui.WHITE : Ui.GREY, Ui.LEFT, Ui.BODY);
        ui.text(lv + "/" + max, x + 68, y + h / 2 + 24, 22, lv >= max ? Ui.GOLD : lv > 0 ? Ui.TEAL : Ui.GREY, Ui.LEFT, Ui.TITLE);
        float bw = 58, bh = Math.min(64, h - 14), by = y + (h - bh) / 2;
        if (sbKey("-", x + w - 2 * bw - 12, by, bw, bh, Ui.RED)) return Math.max(0, lv - 1);
        if (sbKey("+", x + w - bw - 6, by, bw, bh, Ui.TEAL)) return Math.min(max, lv + 1);
        // un appui sur le nom : tout de suite au maximum, ou retour a zero
        if (ui.hit(x, y, w - 2 * bw - 14, h)) return lv >= max ? 0 : max;
        return lv;
    }

    /** Panneau du bac a sable : chaque sort, pouvoir, eveil, fusion et passif se regle a la main ; le monde est en pause. */
    private void sandbox() {
        ui.fill(0, 0, VW, VH, Pal.alpha(Ui.INK, 0.93f));
        float y = Math.max(10, (VH - 1250) / 2);
        ui.textO("Bac à sable", VW / 2, y + 58, 58, Ui.GOLD, Ui.CENTER, Ui.TITLE);
        ui.text("Partie d'essai : rien n'est gagné ni enregistré.", VW / 2, y + 92, 22, Ui.GREY, Ui.CENTER, Ui.BODY);
        for (int i = 0; i < SB_TAB.length; i++) {
            float x = 14 + i * 139;
            boolean on = i == sbTab;
            if (on) ui.panel(x, y + 108, 134, 58, Ui.GOLD);
            else ui.panel(x, y + 108, 134, 58);
            ui.text(SB_TAB[i], x + 67, y + 147, ui.fit(SB_TAB[i], 27, 122, Ui.TITLE), on ? Ui.GOLD : Ui.PALE, Ui.CENTER, Ui.TITLE);
            if (ui.hit(x, y + 106, 134, 62)) sbTab = i;
        }
        float top = y + 180, room = VH - 104 - top;
        if (sbTab == 0) {
            // les seize sorts de base, sur deux colonnes
            float h = Math.min(124, room / 8), eh = Math.min(38, h * 0.34f);
            for (int i = 0; i < Data.N_BASE; i++) {
                float cx = 14 + (i % 2) * 348, cy = top + (i / 2) * h;
                int lv = sbCell(cx, cy, 344, h - 6 - eh, icSp[i], Data.ELEM_COL[Data.SPELL_ELEM[i]], Data.SPELL[i], g.sp[i], Data.SPELL_MAX);
                if (lv != g.sp[i]) g.sbSpell(i, lv);
                // les trois eveils du sort : un appui pose l'eveil (le sort passe au niveau 7), un second le retire
                int evo = i == Data.S_BOULDER ? g.rockEvo : g.spEvo[i];
                for (int k = 0; k < 3; k++) {
                    float ex = cx + k * 115;
                    boolean on = evo == k + 1;
                    if (on) ui.panel(ex, cy + h - 8 - eh, 113, eh, Data.EVO_COL[k]);
                    else ui.panel(ex, cy + h - 8 - eh, 113, eh);
                    String en = Data.SEVO[i][k];
                    ui.text(en, ex + 56, cy + h - 8 - eh / 2 + 7, ui.fit(en, 18, 104, Ui.BODY), on ? Data.EVO_COL[k] : Ui.GREY, Ui.CENTER, Ui.BODY);
                    if (ui.hit(ex, cy + h - 9 - eh, 113, eh + 2)) {
                        if (i == Data.S_BOULDER) g.sbEvo(2, on ? 0 : k + 1);
                        else g.sbSpEvo(i, on ? 0 : k + 1);
                    }
                }
            }
        } else if (sbTab == 1) {
            // les cinq pouvoirs a eveil : niveau, eveil au choix, puis les fusions de cet eveil
            float h = Math.min(190, room / 5);
            for (int p = 0; p < 5; p++) {
                float py = top + p * h;
                int lv = g.powerLv(p), evo = g.evoOf(p), ec = Data.ELEM_COL[Data.POWER_ELEM[p]];
                if (lv > 0) ui.panel(14, py, 692, h - 6, g.xf[p] > 0 ? Ui.GOLD : Ui.TEAL);
                else ui.panel(14, py, 692, h - 6);
                ui.icon(Data.POWER_ICO[p], 50, py + 34, 46, lv > 0 ? ec : Ui.GREY);
                ui.text(Data.POWER[p], 84, py + 42, ui.fit(Data.POWER[p], 27, 330, Ui.TITLE), lv > 0 ? Ui.WHITE : Ui.GREY, Ui.LEFT, Ui.TITLE);
                ui.text(lv + "/" + Data.STAR_MAX, 520, py + 42, 26, lv >= Data.STAR_MAX ? Ui.GOLD : lv > 0 ? Ui.TEAL : Ui.GREY, Ui.RIGHT, Ui.TITLE);
                if (sbKey("-", 534, py + 8, 80, 50, Ui.RED)) g.sbPower(p, lv - 1);
                if (sbKey("+", 620, py + 8, 80, 50, Ui.TEAL)) g.sbPower(p, lv + 1);
                float ch = Math.min(52, (h - 76) / 2);
                for (int k = 0; k < 3; k++) {
                    float x = 22 + k * 228;
                    boolean on = evo == k + 1;
                    if (on) ui.panel(x, py + 64, 222, ch, Data.EVO_COL[k]);
                    else ui.panel(x, py + 64, 222, ch);
                    String en = Data.EVO[p][k];
                    ui.text(en, x + 111, py + 64 + ch / 2 + 9, ui.fit(en, 23, 206, Ui.BODY), on ? Data.EVO_COL[k] : Ui.GREY, Ui.CENTER, Ui.BODY);
                    if (ui.hit(x, py + 62, 222, ch + 2)) g.sbEvo(p, on ? 0 : k + 1);
                }
                // fusions de l'eveil choisi : un appui pose ou retire la fusion
                if (evo == 0) {
                    ui.text("Choisis un éveil pour voir ses fusions.", 360, py + 68 + ch + ch / 2 + 8, 21, Ui.DIM, Ui.CENTER, Ui.BODY);
                } else {
                    int n = 0;
                    for (int[] x : Data.XFUSION) if (x[0] == p && x[1] == evo) n++;
                    float fw = 684f / Math.max(2, n), fx = 22;
                    for (int k = 0; k < Data.XFUSION.length; k++) {
                        int[] x = Data.XFUSION[k];
                        if (x[0] != p || x[1] != evo) continue;
                        boolean on = g.xf[p] == k + 1;
                        if (on) ui.panel(fx, py + 68 + ch, fw - 6, ch, Ui.GOLD);
                        else ui.panel(fx, py + 68 + ch, fw - 6, ch);
                        String fn = Lang.tr("Fusion :") + " " + Lang.tr(Data.XFUSION_NAME[k]);
                        ui.text(Lang.RAW + fn, fx + (fw - 6) / 2, py + 68 + ch + ch / 2 + 9, ui.fit(Lang.RAW + fn, 22, fw - 24, Ui.BODY), on ? Ui.GOLD : Ui.PALE, Ui.CENTER, Ui.BODY);
                        if (ui.hit(fx, py + 66 + ch, fw - 6, ch + 2)) g.sbXf(k);
                        fx += fw;
                    }
                }
            }
        } else if (sbTab == 2) {
            // les six fusions de deux sorts : un appui les donne ou les retire
            float h = Math.min(120, room / Data.FUSION.length);
            for (int k = 0; k < Data.FUSION.length; k++) {
                int[] f = Data.FUSION[k];
                float fy = top + k * h;
                boolean on = g.sp[f[0]] > 0;
                if (on) ui.panel(14, fy, 692, h - 8, Ui.GOLD);
                else ui.panel(14, fy, 692, h - 8);
                ui.icon(icSp[f[0]], 64, fy + (h - 8) / 2, Math.min(72, h - 34), on ? Ui.GOLD : Ui.GREY);
                ui.text(Data.SPELL[f[0]], 116, fy + (h - 8) / 2 - 2, ui.fit(Data.SPELL[f[0]], 32, 400, Ui.TITLE), on ? Ui.GOLD : Ui.WHITE, Ui.LEFT, Ui.TITLE);
                String par = Lang.tr(Data.SPELL[f[1]]) + " + " + Lang.tr(Data.SPELL[f[2]]);
                ui.text(Lang.RAW + par, 116, fy + (h - 8) / 2 + 28, ui.fit(Lang.RAW + par, 21, 400, Ui.BODY), Ui.GREY, Ui.LEFT, Ui.BODY);
                ui.text(on ? "Oui" : "Non", 680, fy + (h - 8) / 2 + 10, 32, on ? Ui.TEAL : Ui.RED, Ui.RIGHT, Ui.TITLE);
                if (ui.hit(14, fy, 692, h - 8)) g.sbSpell(f[0], on ? 0 : 1);
            }
        } else if (sbTab == 3) {
            float h = Math.min(110, room / 4);
            for (int i = 0; i < Data.N_PASSIVE; i++) {
                float cx = 14 + (i % 2) * 348, cy = top + (i / 2) * h;
                int lv = sbCell(cx, cy, 344, h - 6, icPa[i], Ui.WHITE, Data.PASSIVE[i], g.pas[i], Data.MAX_LV);
                if (lv != g.pas[i]) g.sbPassive(i, lv);
            }
            ui.wrap("Les artefacts se gagnent avec le bouton « Coffre d'artefact » de l'onglet Outils.", 30, top + 4 * h + 40, 660, 23, Ui.GREY, Ui.BLUE, Ui.BODY);
        } else {
            float h = Math.min(84, room / 10);
            String[] lab = {"Invincible", "Monstres", "Cibles d'entraînement", "Vider l'écran", "Faire venir le boss", "Niveau +1", "Temps +1 min", "Coffre d'artefact", "Tout au niveau max", "Tout enlever"};
            for (int i = 0; i < lab.length; i++) {
                float ty = top + i * h;
                String val = i == 0 ? (g.sbGod ? "Oui" : "Non") : i == 1 ? (g.sbNoSpawn ? "Non" : "Oui") : i == 6 ? Lang.RAW + Data.clock((int) g.time) : "";
                ui.panel(14, ty, 692, h - 8);
                ui.text(lab[i], 40, ty + (h - 8) / 2 + 11, 30, Ui.WHITE, Ui.LEFT, Ui.TITLE);
                ui.text(val, 680, ty + (h - 8) / 2 + 11, 30, val.equals("Non") ? Ui.RED : Ui.TEAL, Ui.RIGHT, Ui.TITLE);
                if (!ui.hit(14, ty, 692, h - 8)) continue;
                if (i == 0) g.sbGod = !g.sbGod;
                else if (i == 1) g.sbNoSpawn = !g.sbNoSpawn;
                else if (i == 2) g.sbDummies();
                else if (i == 3) g.sbClear();
                else if (i == 4) g.sbBoss();
                else if (i == 6) g.time += 60;
                else if (i == 8) g.sbAll(true);
                else if (i == 9) g.sbAll(false);
                if (i == 5 || i == 7) {
                    // le choix de niveau ou d'artefact s'ouvre tout de suite, comme en partie
                    if (i == 5) g.sbLevel();
                    else g.sbChest();
                    sandboxOpen = false;
                    paused = false;
                    return;
                }
                if (i == 2 || i == 3 || i == 4) say(i == 2 ? "Cibles posées" : i == 3 ? "Écran vidé" : "Le boss arrive");
            }
        }
        if (ui.button("Jouer", 150, VH - 92, 300, 76, Ui.BTN, 42)) {
            sandboxOpen = false;
            paused = false;
        }
        if (ui.dark("Quitter", 480, VH - 88, 210, 68, Ui.RED, 32)) {
            g.finish();
            go(HOME);
        }
    }

    private void endTyping() {
        String t = typed.trim();
        if (t.length() < 2) {
            say("2 lettres au minimum");
            au.play(Audio.ERROR);
            return;
        }
        typing = false;
        sv.pseudo = t;
        sv.save();
        if (lobby == null) lobby = new Lobby(lobbyUrl, t);
        else lobby.setPseudo(t);
    }

    /** Clavier a l'ecran pour choisir son pseudo (2 a 12 caracteres). */
    private void keyboard() {
        ui.text("Choisis ton pseudo", VW / 2, 200, 44, Ui.WHITE, Ui.CENTER, Ui.TITLE);
        ui.text("Les autres joueurs le verront.", VW / 2, 240, 25, Ui.GREY, Ui.CENTER, Ui.BODY);
        ui.panel(90, 268, 540, 96, Ui.TEAL);
        boolean blink = (int) (time * 2) % 2 == 0;
        ui.text(Lang.RAW + typed + (blink && typed.length() < 12 ? "_" : ""), VW / 2, 334, 52, Ui.TEAL, Ui.CENTER, Ui.TITLE);
        float y = Math.max(400, VH - 620);
        for (int r = 0; r < KEYS.length; r++) {
            String row = KEYS[r];
            float kw = 66, x0 = (VW - row.length() * kw) / 2;
            for (int i = 0; i < row.length(); i++) {
                float x = x0 + i * kw;
                ui.panel(x + 2, y + 2, kw - 4, 80);
                ui.text(row.substring(i, i + 1), x + kw / 2, y + 56, 38, Ui.WHITE, Ui.CENTER, Ui.TITLE);
                if (ui.hit(x, y, kw, 84)) typeKey(row.charAt(i));
            }
            y += 88;
        }
        if (ui.dark("Effacer", 40, y + 10, 300, 80, Ui.RED, 34)) typeKey('\b');
        if (ui.button("Valider", 380, y + 10, 300, 80, Ui.BTN, 38)) endTyping();
    }

    private void multi(float dt) {
        header("Multijoueur");
        if (!typing && sv.pseudo.length() < 2) {
            typing = true;
            typed = "";
        }
        if (typing) {
            keyboard();
            return;
        }
        if (lobby == null) lobby = new Lobby(lobbyUrl, sv.pseudo);
        Lobby lb = lobby;
        lb.update(dt);
        if (lb.inRoom() && lb.started) {
            // l'hote a lance : tout le monde entre en jeu en meme temps
            lb.bins.clear();
            g.startMp(lb.realm, new Mp(lb));
            go(PLAY);
            return;
        }
        if (lb.inRoom()) {
            room(lb);
            return;
        }
        float y = 144;
        ui.panel(24, y, 672, 92);
        ui.text("Pseudo", 50, y + 38, 24, Ui.GREY, Ui.LEFT, Ui.BODY);
        ui.text(Lang.RAW + lb.pseudo, 50, y + 76, 38, Ui.TEAL, Ui.LEFT, Ui.TITLE);
        ui.text("Changer", 672, y + 60, 30, Ui.WHITE, Ui.RIGHT, Ui.TITLE);
        if (ui.hit(24, y, 672, 92)) {
            typing = true;
            typed = lb.pseudo;
            return;
        }
        y += 110;
        if (!lb.online()) {
            ui.panel(24, y, 672, 300);
            if (lb.connecting()) {
                String dots = "...".substring(0, 1 + (int) (time * 2) % 3);
                ui.text("Connexion au serveur" + dots, VW / 2, y + 100, 40, Ui.WHITE, Ui.CENTER, Ui.TITLE);
                ui.wrap("Si personne n'a joué depuis un moment, le serveur dort : il lui faut jusqu'à une minute pour se réveiller.", 70, y + 150, 580, 26, Ui.GREY, Ui.BODY);
            } else {
                ui.text(lb.error.length() > 0 ? lb.error : "Pas de connexion.", VW / 2, y + 90, ui.fit(lb.error, 36, 620, Ui.TITLE), Ui.RED, Ui.CENTER, Ui.TITLE);
                ui.text("Vérifie ta connexion Internet.", VW / 2, y + 132, 26, Ui.GREY, Ui.CENTER, Ui.BODY);
                if (ui.button("Réessayer", 180, y + 180, 360, 80, Ui.BTN, 38)) lb.connect();
            }
            return;
        }
        // creation : difficulte puis bouton
        ui.text("Difficulté de ta partie", 40, y + 28, 28, Ui.PALE, Ui.LEFT, Ui.TITLE);
        y += 44;
        for (int i = 0; i < 3; i++) {
            float x = 24 + i * 226;
            boolean on = sv.mpDiff == i;
            if (on) ui.panel(x, y, 220, 76, Lobby.DIFF_COL[i]);
            else ui.panel(x, y, 220, 76);
            ui.text(Lobby.DIFF[i], x + 110, y + 51, 32, on ? Lobby.DIFF_COL[i] : Ui.GREY, Ui.CENTER, Ui.TITLE);
            if (ui.hit(x, y, 220, 76)) {
                sv.mpDiff = i;
                sv.save();
            }
        }
        y += 92;
        if (ui.button("Créer une partie", 40, y, 640, 92, Ui.BTN, 46)) {
            lb.error = "";
            lb.create(sv.mpDiff, sv.realm);
        }
        y += 116;
        ui.rule(40, y, 640, 4, Ui.DIM);
        y += 22;
        ui.text("Parties ouvertes", 40, y + 30, 34, Ui.WHITE, Ui.LEFT, Ui.TITLE);
        ui.text("Actualiser", 680, y + 28, 28, Ui.TEAL, Ui.RIGHT, Ui.TITLE);
        if (ui.hit(480, y - 10, 220, 60)) lb.refresh();
        y += 56;
        if (lb.error.length() > 0) {
            ui.text(lb.error, VW / 2, y + 26, ui.fit(lb.error, 28, 660, Ui.TITLE), Ui.RED, Ui.CENTER, Ui.TITLE);
            y += 48;
        }
        float y0 = y;
        ui.scrollBegin(y0, VH - y0, VW, scroll);
        if (lb.rooms.isEmpty()) {
            ui.text(lb.listed ? "Aucune partie pour l'instant." : "Recherche...", VW / 2, y + 70, 32, Ui.GREY, Ui.CENTER, Ui.TITLE);
            if (lb.listed) ui.text("Crée la tienne : les autres joueurs la verront ici.", VW / 2, y + 108, 25, Ui.DIM, Ui.CENTER, Ui.BODY);
            y += 140;
        }
        for (int i = 0; i < lb.rooms.size(); i++) {
            Lobby.Room r = lb.rooms.get(i);
            ui.panel(24, y, 672, 112);
            ui.text(r.name, 50, y + 50, ui.fit(r.name, 36, 430, Ui.TITLE), Ui.WHITE, Ui.LEFT, Ui.TITLE);
            ui.text(Lobby.DIFF[r.diff] + "  ·  " + Data.REALM[r.realm], 50, y + 88, 25, Lobby.DIFF_COL[r.diff], Ui.LEFT, Ui.BODY);
            ui.text(r.players + "/" + Lobby.MAX, 560, y + 54, 40, Ui.GOLD, Ui.RIGHT, Ui.TITLE);
            ui.stroke(574, y + 24, 108, 64, Ui.BTN);
            ui.text("Entrer", 628, y + 67, 30, Ui.WHITE, Ui.CENTER, Ui.TITLE);
            if (ui.hit(24, y, 672, 112)) {
                lb.error = "";
                lb.join(r.code);
            }
            y += 124;
        }
        endScroll(y + 10, VH);
    }

    /** Salle d'attente d'une partie : les quatre places, la difficulte, le depart. */
    private void room(Lobby lb) {
        float y = 144;
        ui.text(lb.name, VW / 2, y + 44, ui.fit(lb.name, 50, 660, Ui.TITLE), Ui.WHITE, Ui.CENTER, Ui.TITLE);
        ui.text("Code " + lb.code + "  ·  " + lb.count() + "/" + Lobby.MAX + " joueurs", VW / 2, y + 84, 27, Ui.GREY, Ui.CENTER, Ui.BODY);
        y += 112;
        for (int i = 0; i < Lobby.MAX; i++) {
            String n = lb.names[i];
            boolean here = n.length() > 0;
            ui.enter(i);
            if (i == lb.slot) ui.panel(24, y, 672, 96, Ui.TEAL);
            else ui.panel(24, y, 672, 96);
            ui.icon("ui_hat", 78, y + 48, 60, here ? Data.CLASS_COL[i % Data.N_CLASS] : Ui.OFF);
            ui.text(here ? Lang.RAW + n : "Place libre", 128, y + 62, 38, here ? Ui.WHITE : Ui.DIM, Ui.LEFT, Ui.TITLE);
            if (here && i == lb.host) ui.text("Hôte", 672, y + 60, 30, Ui.GOLD, Ui.RIGHT, Ui.TITLE);
            else if (here && i == lb.slot) ui.text("Toi", 672, y + 60, 30, Ui.TEAL, Ui.RIGHT, Ui.TITLE);
            ui.leave();
            y += 106;
        }
        y += 8;
        ui.text(lb.isHost() ? "Difficulté (touche pour changer)" : "Difficulté choisie par l'hôte", 40, y + 28, 27, Ui.PALE, Ui.LEFT, Ui.TITLE);
        y += 44;
        for (int i = 0; i < 3; i++) {
            float x = 24 + i * 226;
            boolean on = lb.diff == i;
            if (on) ui.panel(x, y, 220, 76, Lobby.DIFF_COL[i]);
            else ui.panel(x, y, 220, 76);
            ui.text(Lobby.DIFF[i], x + 110, y + 51, 32, on ? Lobby.DIFF_COL[i] : Ui.DIM, Ui.CENTER, Ui.TITLE);
            if (ui.hit(x, y, 220, 76) && lb.isHost() && !on) {
                sv.mpDiff = i;
                sv.save();
                lb.set(i, lb.realm);
            }
        }
        y += 90;
        // royaume : l'hote choisit parmi ceux qu'il a debloques
        int open = Math.max(1, Math.min(Data.N_CHAIN, sv.realmsOpen));
        boolean pick = lb.isHost() && open > 1;
        ui.panel(24, y, 672, 80, Data.REALM_ACCENT[lb.realm]);
        ui.text(Data.REALM[lb.realm], VW / 2, y + 54, ui.fit(Data.REALM[lb.realm], 36, 440, Ui.TITLE), Data.REALM_ACCENT[lb.realm], Ui.CENTER, Ui.TITLE);
        if (pick) {
            ui.text("<", 70, y + 56, 46, Ui.WHITE, Ui.CENTER, Ui.TITLE);
            ui.text(">", 650, y + 56, 46, Ui.WHITE, Ui.CENTER, Ui.TITLE);
            // royaumes ouverts : ceux que l'hote a deja debloques
            int dir = ui.hit(24, y, 200, 80) ? -1 : ui.hit(224, y, 472, 80) ? 1 : 0, r = lb.realm;
            for (int q = 0; q < Data.N_REALM && dir != 0; q++) {
                r = (r + dir + Data.N_REALM) % Data.N_REALM;
                if (Data.realmOpen(r, sv.realmsOpen)) break;
            }
            if (dir != 0) lb.set(lb.diff, r);
        }
        y += 88;
        String hint = lb.isHost() && open < Data.N_CHAIN ? "Tiens 12:00 en solo pour débloquer d'autres royaumes." : "Plus il y a de joueurs, plus les monstres sont nombreux et solides.";
        ui.wrap(hint, 40, y + 22, 640, 24, Ui.GREY, Ui.BODY);
        float by = Math.max(y + 70, VH - 200);
        if (lb.isHost()) {
            if (ui.button("Lancer la partie", 40, by, 640, 88, Ui.BTN, 44)) lb.start();
        } else {
            String dots = "...".substring(0, 1 + (int) (time * 2) % 3);
            ui.text("En attente de l'hôte" + dots, VW / 2, by + 56, 36, Ui.GOLD, Ui.CENTER, Ui.TITLE);
        }
        if (ui.dark("Quitter la partie", 140, by + 104, 440, 68, Ui.RED, 30)) lb.leave();
    }

    // ------------------------------------------------------------------ partie

    private void play(Canvas canvas) {
        if (g.mp != null) {
            // les sorts des equipiers sont glisses dans les listes le temps du dessin
            g.mp.showFx = sv.mateFx;
            g.mp.showAura = sv.mateAura;
            g.mp.ghostsIn(g);
        }
        rd.world(canvas, g, VW, VH, time);
        if (g.mp != null) g.mp.ghostsOut(g);
        hud();
        // court delai apres l'ouverture d'un panneau, pour ne pas choisir par accident en jouant
        int st = paused ? 9 : g.state;
        if (st != lastState) {
            lastState = st;
            stateT = time;
        }
        ui.t0 = stateT;
        if (st != Game.RUN && time - stateT < 0.45f) ui.tap = false;
        if (g.mp != null && g.down && g.state == Game.RUN && !paused) {
            ui.textO("À terre", VW / 2, VH * 0.4f, 84, Ui.RED, Ui.CENTER, Ui.TITLE);
            ui.textO("Retour près d'un équipier dans " + Math.max(1, (int) Math.ceil(g.downT)) + " s", VW / 2, VH * 0.4f + 52, 32, Ui.WHITE, Ui.CENTER, Ui.TITLE);
        }
        fuseFx();
        if (fusionBook && (g.state == Game.LEVELUP || (paused && g.state == Game.RUN))) {
            fusionBook();
            return;
        }
        fusionBook = false;
        if (g.state == Game.LEVELUP) levelUp();
        else if (g.state == Game.CHEST) chest();
        else if (g.state == Game.EVOLVE) evolve();
        else if (g.state == Game.DEAD) over();
        else if (paused && g.sandbox && sandboxOpen) sandbox();
        else if (paused) pause();
    }

    /** Nombre du HUD converti en texte une seule fois tant qu'il ne change pas. */
    private String num(int slot, int v) {
        if (numV[slot] != v) {
            numV[slot] = v;
            numS[slot] = String.valueOf(v);
        }
        return numS[slot];
    }

    private void hud() {
        Canvas c = ui.c;
        ui.bar(-10, 6, VW + 20, 18, g.xp / g.need(), Ui.TEAL);
        ui.blot(46, 72, 54, Ui.INK);
        ui.blot(46, 72, 44, Ui.TEAL);
        if (g.level != levelN) {
            levelN = g.level;
            levelTxt = String.valueOf(levelN);
        }
        ui.text(levelTxt, 46, 84, levelN > 99 ? 26 : 34, Ui.INK, Ui.CENTER, Ui.TITLE);
        int s = (int) g.time;
        if (s != clockS) {
            clockS = s;
            clockTxt = Data.clock(s);
        }
        if (!g.endless && g.mp == null) ui.textO("/ " + Data.clock(Data.CLASSIC), VW / 2 + 88, 90, 28, Ui.GOLD, Ui.LEFT, Ui.TITLE);
        ui.textO(clockTxt, VW / 2, 92, 58, g.arena > 0 && g.arena < 4 ? Ui.RED : Ui.WHITE, Ui.CENTER, Ui.TITLE);
        for (int k = 0; k < 2; k++) {
            float bx = VW - 70 + k * 28;
            c.save();
            c.rotate(90, bx, 68);
            ui.rule(bx - 30, 68, 60, 9, Ui.INK);
            ui.rule(bx - 26, 68, 52, 6, Ui.WHITE);
            c.restore();
        }
        ui.icon(icCoin, 38, 132, 34, Ui.GOLD);
        ui.textO(num(0, g.runCoins), 62, 144, 32, Ui.GOLD, Ui.LEFT, Ui.TITLE);
        ui.icon(icSkull, 38, 174, 34, Ui.PALE);
        ui.textO(num(1, g.kills), 62, 186, 32, Ui.PALE, Ui.LEFT, Ui.TITLE);
        if (g.admin) {
            // la couronne de l'administrateur : bouton du Jugement, avec son temps de recharge
            float bx = VW - 126, by = VH - 252;
            boolean ready = g.admCd <= 0;
            if (ready) ui.panel(bx, by, 108, 108, Ui.GOLD);
            else ui.panel(bx, by, 108, 108);
            admP.setAlpha(ready ? 255 : 90);
            admR.set(bx + 18, by + 22, bx + 90, by + 76);
            ui.c.drawBitmap(as.vCrown, null, admR, admP);
            if (!ready) ui.text("" + Lang.RAW + (int) Math.ceil(g.admCd), bx + 54, by + 72, 44, Ui.WHITE, Ui.CENTER, Ui.TITLE);
            else ui.text("Jugement", bx + 54, by + 98, 19, Ui.GOLD, Ui.CENTER, Ui.TITLE);
        }
        if (g.sandbox) {
            ui.panel(14, 232, 160, 58, Ui.GOLD);
            ui.text("Bac à sable", 94, 270, ui.fit("Bac à sable", 25, 140, Ui.TITLE), Ui.GOLD, Ui.CENTER, Ui.TITLE);
        }
        ui.icon(g.night > 0.5f ? icMoon : icSun, VW - 54, 136, 44, g.night > 0.5f ? Ui.BLUE : Ui.GOLD);
        if (sv.potions + g.revives > 0) {
            ui.icon(icPotion, VW - 54, 188, 42, Ui.RED);
            ui.textO(num(2, sv.potions + g.revives), VW - 82, 200, 30, Ui.WHITE, Ui.RIGHT, Ui.TITLE);
        }
        if (g.boss != null || g.arena == 3) {
            // barre du boss, puis de la vague : bandeau d'encre, crane, nom, jauge
            boolean wave = g.boss == null;
            int col = wave ? 0xFFB06CFF : Ui.RED;
            String name = wave ? "Vague de monstres" : Data.ENEMY[g.boss.type];
            float f = wave ? g.waveLeft / g.waveMax : g.boss.hp / g.boss.maxHp;
            ui.stroke(132, 126, 500, 96, Pal.alpha(Ui.INK, 0.94f));
            ui.blot(180, 174, 84, Ui.INK);
            ui.icon("ui_skull", 180, 174, 58 + 4 * (float) Math.sin(time * 6f), col);
            ui.text(name, 228, 166, ui.fit(name, 34, wave ? 300 : 380, Ui.TITLE), Ui.WHITE, Ui.LEFT, Ui.TITLE);
            if (wave) ui.text(Math.max(0, (int) Math.ceil(g.waveLeft)) + " s", 612, 166, 30, col, Ui.RIGHT, Ui.TITLE);
            ui.bar(228, 180, 384, 20, Math.max(0f, Math.min(1f, f)), col);
        } else if (g.arena == 4) {
            // le totem arrive trois secondes apres la vague, puis il faut le rejoindre
            if (g.pillarWait > 0) ui.textO(Lang.RAW + Lang.tr("Le totem arrive") + " · " + (int) Math.ceil(g.pillarWait), VW / 2, 168, 38, Ui.GOLD, Ui.CENTER, Ui.TITLE);
            else if (g.pillarDrop <= 0) ui.textO("Rejoins le totem", VW / 2, 168, 38, Ui.GOLD, Ui.CENTER, Ui.TITLE);
        }
        if (g.bannerT > 0 && g.state == Game.RUN) {
            float a = Math.min(1f, g.bannerT * 2.5f);
            ui.textO(g.banner, VW / 2, VH * 0.27f, 50, Pal.alpha(g.bannerCol, a), Ui.CENTER, Ui.TITLE);
        }
        if (joyOn && sv.stick && g.state == Game.RUN && !paused) {
            ui.icon(as.ring[0], joyAX, joyAY, 140, Pal.alpha(Ui.WHITE, 0.5f));
            ui.blot(curX, curY, 46, Pal.alpha(Ui.WHITE, 0.75f));
        }
    }

    private void levelUp() {
        Canvas c = ui.c;
        ui.fill(0, 0, VW, VH, Pal.alpha(Ui.INK, 0.68f));
        int n = g.nChoice;
        // sur un ecran court (tablette) ou avec quatre cartes, l'en-tete et les cartes se resserrent
        if (fuseSel >= g.nFusion) fuseSel = -1;
        if (fuseSel >= 0) {
            fusionCard();
            return;
        }
        float head = 210, gap = 26, foot = g.nFusion > 0 ? 232 : 90, ch = 196;
        // 80 unites restent libres en bas pour le bouton des fusions
        if (head + n * (ch + gap) + foot > VH - 104) {
            head = 168;
            gap = 14;
            ch = Math.max(128f, Math.min(196f, (VH - 104 - head - foot - n * gap) / n));
        }
        float u = ch / 196f, ts = Math.max(0.82f, u), hs = head / 210f;
        float y = Math.max(8, (VH - 80 - (head + n * (ch + gap) + foot)) / 2);
        if (ui.dark("Voir les fusions", 200, VH - 78, 320, 60, Ui.GOLD, 30)) {
            fusionBook = true;
            stateT = time;
            return;
        }
        c.save();
        c.rotate(time * 8, VW / 2, VH / 2);
        ui.icon(as.circle, VW / 2, VH / 2, 900, Pal.alpha(Ui.TEAL, 0.12f));
        c.restore();
        ui.textO("Niveau actuel : " + (g.level - g.pendingLv + 1), VW / 2, y + 56 * hs, 40 * hs, Ui.GOLD, Ui.CENTER, Ui.TITLE);
        ui.textO("Choisis ta magie", VW / 2, y + 150 * hs, ui.fit("Choisis ta magie", 90 * hs, 660, Ui.TITLE), Ui.TEAL, Ui.CENTER, Ui.TITLE);
        ui.rule(190, y + 172 * hs, 340, 6, Ui.TEAL);
        y += head;
        for (int i = 0; i < n; i++) {
            int id = g.choice[i];
            String name, desc, ico, kind;
            int col = Ui.GREY, lv = 0, el = -1;
            boolean legend = false, leveled = true;
            int maxLv = Data.MAX_LV;
            if (id == Game.C_STAR) {
                name = Data.STAR;
                lv = g.star;
                desc = Data.starText(lv + 1);
                ico = "ui_star";
                el = Data.LUMIERE;
                col = Data.ELEM_COL[el];
                kind = Data.ELEM[el];
                maxLv = Data.STAR_MAX;
            } else if (id == Game.C_FIELD) {
                name = Data.FIELD;
                lv = g.field;
                desc = Data.fieldText(lv + 1);
                ico = "zone";
                el = Data.FOUDRE;
                col = Data.ELEM_COL[el];
                kind = Data.ELEM[el];
                maxLv = Data.STAR_MAX;
            } else if (id == Game.C_SLASH) {
                name = Data.SLASH;
                lv = g.slash;
                desc = Data.slashText(lv + 1);
                ico = "flash";
                el = Data.LUMIERE;
                col = Data.ELEM_COL[el];
                kind = Data.ELEM[el];
                maxLv = Data.STAR_MAX;
            } else if (id == Game.C_RAY) {
                name = Data.RAY;
                lv = g.ray;
                desc = Data.rayText(lv + 1);
                ico = "ray";
                el = Data.ARCANE;
                col = 0xFFFF5A5A;
                kind = Data.ELEM[el];
                maxLv = Data.STAR_MAX;
            } else if (id < Data.N_SPELL) {
                maxLv = Data.SPELL_MAX;
                name = Data.SPELL[id];
                lv = g.sp[id];
                desc = Data.upgradeText(id, lv + 1);
                ico = "sp" + id;
                el = Data.SPELL_ELEM[id];
                col = Data.ELEM_COL[el];
                kind = Data.ELEM[el];
                legend = id >= Data.N_BASE;
                if (legend) {
                    desc = desc.substring(12);
                    kind = "Fusion légendaire";
                    col = Ui.GOLD;
                }
            } else if (id < Game.C_HEAL) {
                name = Data.PASSIVE[id - Game.C_PASSIVE];
                lv = g.pas[id - Game.C_PASSIVE];
                desc = Data.PASSIVE_DESC[id - Game.C_PASSIVE];
                ico = "pa" + (id - Game.C_PASSIVE);
                kind = "Passif";
            } else if (id == Game.C_HEAL) {
                name = "Méditation";
                desc = "Rend 30 % de ta vie.";
                ico = "pa0";
                kind = "Soin";
                leveled = false;
            } else {
                name = "Butin";
                desc = "+25 pièces.";
                ico = "ui_coin";
                kind = "Trésor";
                leveled = false;
            }
            ui.enter(i);
            if (legend) ui.panel(40, y, 640, ch, Ui.GOLD);
            else ui.panel(40, y, 640, ch);
            ui.blot(128, y + ch / 2, 150 * u, Pal.alpha(col, 0.3f));
            ui.icon(ico, 128, y + ch / 2, 124 * u, legend ? Ui.GOLD : Ui.WHITE);
            String tagTxt = legend || !leveled ? "" : lv == 0 ? "NOUVEAU" : "Niv " + (lv + 1);
            float tw = legend ? 50 : leveled ? Math.max(70, ui.width(tagTxt, 30 * ts, Ui.TITLE)) : 0;
            ui.text(name, 214, y + 62 * u, ui.fit(name, 44 * ts, 430 - tw, Ui.TITLE), Ui.WHITE, Ui.LEFT, Ui.TITLE);
            if (legend) {
                ui.icon("ui_star", 636, y + 48 * u, 48 * ts, Ui.GOLD);
            } else if (leveled) {
                int tc = lv > 0 ? Ui.GOLD : Ui.GREEN;
                ui.text(tagTxt, 662, y + 52 * u, 30 * ts, tc, Ui.RIGHT, Ui.TITLE);
                ui.pips(662 - maxLv * 14 + 4, y + 66 * u, lv + 1, maxLv, tc, 10);
            }
            float kx = 216;
            if (el >= 0 && !legend) {
                ui.icon("el" + el, 230, y + 85 * u, 30 * ts, col);
                kx = 252;
            }
            ui.text(kind, kx, y + 94 * u, 24 * ts, col, Ui.LEFT, Ui.BOLD);
            ui.wrap(desc, 216, y + 132 * u, 446, 25 * ts, Ui.PALE, Ui.BLUE, Ui.BODY);
            ui.leave();
            if (ui.hit(40, y, 640, ch)) {
                g.choose(i);
                // un autre niveau attend peut-etre : nouvelle apparition et court delai anti double appui
                stateT = time;
                return;
            }
            y += ch + gap;
        }
        if (g.nFusion > 0) {
            // rangee des fusions : bandeau dore qui pulse, eclat qui le balaie, et pour chaque fusion ses deux sorts qui tournent autour d'elle
            ui.enter(n);
            float rh = 132, beat = 0.5f + 0.5f * (float) Math.sin(time * 4);
            ui.stroke(26, y - 8, 668, rh + 16, Pal.alpha(Ui.GOLD, 0.18f + 0.14f * beat));
            ui.panel(40, y, 640, rh, Ui.GOLD);
            float sweep = (time * 0.55f) % 1.4f;
            if (sweep < 1f) ui.stroke(50 + sweep * 520, y + 10, 110, rh - 20, 0x24FFFFFF);
            ui.textO("FUSION PRÊTE", 64, y + 62, ui.fit("FUSION PRÊTE", 44, 330, Ui.TITLE), Ui.GOLD, Ui.LEFT, Ui.TITLE);
            ui.text("Touche pour fusionner", 64, y + 98, 23, Ui.PALE, Ui.LEFT, Ui.BODY);
            for (int k = 0; k < 4; k++) ui.icon(as.star, 70 + k * 84 + 10 * (float) Math.sin(time * 2 + k), y + 18 + 6 * (float) Math.cos(time * 3 + k * 2), 12 + 6 * (float) Math.sin(time * 5 + k), Ui.GOLD);
            int shown = Math.min(g.nFusion, 2);
            for (int k = 0; k < shown; k++) {
                int fid = g.fusion[k];
                float cx = 680 - (shown - k) * 150 + 62, cy = y + rh / 2;
                for (int j = 1; j <= 2; j++) {
                    double a = time * 2.2 + j * Math.PI;
                    float px = cx + (float) Math.cos(a) * 58, py = cy + (float) Math.sin(a) * 40;
                    int ec = fuCol(fid, j);
                    for (int q = 0; q < 3; q++) {
                        float fl = (time * 1.4f + q / 3f) % 1f;
                        ui.circle(px + (cx - px) * fl, py + (cy - py) * fl, 4, Pal.alpha(ec, 0.9f - 0.6f * fl));
                    }
                    ui.blot(px, py, 46, Ui.INK);
                    ui.icon(fuIco(fid, j), px, py, 28, ec);
                }
                ui.blot(cx, cy, 120 + 10 * beat, Pal.alpha(Ui.GOLD, 0.4f));
                ui.blot(cx, cy, 96, Ui.INK);
                ui.circle(cx, cy, 39, Ui.GOLD);
                ui.circle(cx, cy, 34, 0xFF15181C);
                ui.icon(fuIco(fid, 0), cx, cy, 54 + 5 * beat, Ui.GOLD);
                if (g.nFusion > 1 && ui.hit(cx - 75, y, 150, rh)) {
                    fuseSel = k;
                    stateT = time;
                }
            }
            if (g.nFusion == 1 && ui.hit(40, y, 640, rh)) {
                fuseSel = 0;
                stateT = time;
            }
            ui.leave();
            y += rh + 10;
        }
        ui.enter(n);
        boolean re = g.rerolls > 0;
        boolean reroll = re && ui.dark("Relancer (" + g.rerolls + ")", 40, y + 6, 300, 66, Ui.TEAL, 32);
        boolean rest = ui.dark("Repos : +20 % de vie", re ? 380 : 170, y + 6, re ? 300 : 380, 66, Ui.GREEN, re ? 28 : 32);
        ui.leave();
        if (reroll) {
            g.reroll();
            stateT = time;
        } else if (rest) {
            g.rest();
            stateT = time;
        }
    }

    /** Livre des fusions, consultable en pleine partie : chaque fusion, ses deux sorts et ou tu en es. */
    private void fusionBook() {
        ui.fill(0, 0, VW, VH, Pal.alpha(Ui.INK, 0.92f));
        float y = Math.max(14, (VH - 1210) / 2);
        ui.textO("Fusions", VW / 2, y + 62, 64, Ui.GOLD, Ui.CENTER, Ui.TITLE);
        // onglets : les fusions de deux sorts, puis les cinq pouvoirs a eveil
        for (int i = 0; i < 6; i++) {
            float x = 66 + i * 117.6f;
            boolean on = i == bookTab;
            if (on) ui.blot(x, y + 128, 108, Pal.alpha(Ui.GOLD, 0.35f));
            ui.icon(i == 0 ? "sp16" : Data.POWER_ICO[i - 1], x, y + 128, on ? 66 : 52, on ? Ui.GOLD : Ui.GREY);
            if (on) ui.rule(x - 34, y + 168, 68, 5, Ui.GOLD);
            if (ui.hit(x - 56, y + 84, 112, 92)) bookTab = i;
        }
        float ly = y + 190;
        if (bookTab == 0) {
            String hint = "Monte les deux sorts au niveau 7 : la fusion les remplace.";
            ui.text(hint, VW / 2, ly + 20, ui.fit(hint, 24, 660, Ui.BODY), Ui.PALE, Ui.CENTER, Ui.BODY);
            ly += 44;
            int n = Data.FUSION.length;
            float rh = Math.max(104, Math.min(140, (VH - ly - 96) / n - 10));
            for (int k = 0; k < n; k++) {
                int[] f = Data.FUSION[k];
                boolean have = g.sp[f[0]] > 0, ready = !have && g.sp[f[1]] >= Data.SPELL_MAX && g.sp[f[2]] >= Data.SPELL_MAX;
                ui.enter(k);
                if (have || ready) ui.panel(24, ly, 672, rh, Ui.GOLD);
                else ui.panel(24, ly, 672, rh);
                ui.icon("sp" + f[0], 84, ly + rh / 2, Math.min(86, rh - 30), have || ready ? Ui.GOLD : Ui.GREY);
                String name = Data.SPELL[f[0]];
                ui.text(name, 144, ly + 44, ui.fit(name, 34, 360, Ui.TITLE), have || ready ? Ui.GOLD : Ui.WHITE, Ui.LEFT, Ui.TITLE);
                if (have) ui.text("Obtenue", 672, ly + 42, 26, Ui.GOLD, Ui.RIGHT, Ui.TITLE);
                else if (ready) ui.text("Prête", 672, ly + 42, 26, Ui.GOLD, Ui.RIGHT, Ui.TITLE);
                for (int j = 1; j <= 2; j++) {
                    float x = j == 1 ? 144 : 420;
                    int lv = g.sp[f[j]];
                    int col = lv >= Data.SPELL_MAX ? Ui.GREEN : lv > 0 ? Ui.WHITE : Ui.GREY;
                    ui.icon("sp" + f[j], x + 18, ly + rh - 38, 40, lv > 0 ? Data.ELEM_COL[Data.SPELL_ELEM[f[j]]] : Ui.GREY);
                    String sn = Data.SPELL[f[j]];
                    ui.text(sn, x + 44, ly + rh - 42, ui.fit(sn, 23, 200, Ui.BODY), col, Ui.LEFT, Ui.BODY);
                    ui.text(lv + "/" + Data.SPELL_MAX, x + 44, ly + rh - 16, 22, col, Ui.LEFT, Ui.TITLE);
                }
                ui.text("+", 396, ly + rh - 28, 30, Ui.GOLD, Ui.CENTER, Ui.TITLE);
                ui.leave();
                ly += rh + 10;
            }
        } else {
            // fusions d'un pouvoir : chacune demande un eveil precis, puis un sort au niveau 7
            int p = bookTab - 1, evo = g.evoOf(p), plv = g.powerLv(p);
            ui.text(Data.POWER[p], 40, ly + 24, 34, Data.ELEM_COL[Data.POWER_ELEM[p]], Ui.LEFT, Ui.TITLE);
            ui.text(Math.min(plv, Data.STAR_MAX) + "/" + Data.STAR_MAX, 680, ly + 24, 30, plv >= Data.STAR_MAX ? Ui.GREEN : Ui.GREY, Ui.RIGHT, Ui.TITLE);
            String hint = "Éveille ce pouvoir au niveau 7, puis monte le sort au niveau 7.";
            ui.text(hint, 40, ly + 58, ui.fit(hint, 23, 640, Ui.BODY), Ui.PALE, Ui.LEFT, Ui.BODY);
            ly += 78;
            int n = 0;
            for (int[] x : Data.XFUSION) if (x[0] == p) n++;
            float rh = Math.max(104, Math.min(140, (VH - ly - 96) / n - 10));
            for (int k = 0; k < Data.XFUSION.length; k++) {
                int[] x = Data.XFUSION[k];
                if (x[0] != p) continue;
                boolean have = g.xf[p] == k + 1, other = evo != 0 && evo != x[1] || (g.xf[p] != 0 && !have);
                int lv = g.sp[x[2]];
                boolean ready = !have && !other && evo == x[1] && lv >= Data.SPELL_MAX;
                ui.enter(k);
                if (have || ready) ui.panel(24, ly, 672, rh, Ui.GOLD);
                else ui.panel(24, ly, 672, rh);
                ui.icon(Data.POWER_ICO[p], 84, ly + rh / 2, Math.min(80, rh - 34), have || ready ? Ui.GOLD : other ? 0xFF4A4F55 : Ui.GREY);
                String name = Data.XFUSION_NAME[k];
                ui.text(name, 144, ly + 42, ui.fit(name, 32, 360, Ui.TITLE), have || ready ? Ui.GOLD : other ? Ui.GREY : Ui.WHITE, Ui.LEFT, Ui.TITLE);
                if (have) ui.text("Obtenue", 672, ly + 40, 25, Ui.GOLD, Ui.RIGHT, Ui.TITLE);
                else if (ready) ui.text("Prête", 672, ly + 40, 25, Ui.GOLD, Ui.RIGHT, Ui.TITLE);
                else if (other) ui.text("Autre éveil choisi", 672, ly + 40, 21, Ui.RED, Ui.RIGHT, Ui.BODY);
                // l'eveil demande, puis le sort a absorber
                int ecol = evo == x[1] ? Ui.GREEN : evo == 0 ? Ui.WHITE : Ui.GREY;
                ui.icon(Data.EVO_ICO[p][x[1] - 1], 162, ly + rh - 38, 38, evo == x[1] ? Data.EVO_COL[x[1] - 1] : Ui.GREY);
                String en = Data.EVO[p][x[1] - 1];
                ui.text(en, 188, ly + rh - 42, ui.fit(en, 23, 190, Ui.BODY), ecol, Ui.LEFT, Ui.BODY);
                ui.text(evo == x[1] ? "Éveil choisi" : "Éveil du niveau 7", 188, ly + rh - 16, 20, ecol, Ui.LEFT, Ui.BODY);
                ui.text("+", 404, ly + rh - 28, 30, Ui.GOLD, Ui.CENTER, Ui.TITLE);
                int scol = have || lv >= Data.SPELL_MAX ? Ui.GREEN : lv > 0 ? Ui.WHITE : Ui.GREY;
                ui.icon("sp" + x[2], 446, ly + rh - 38, 40, have || lv > 0 ? Data.ELEM_COL[Data.SPELL_ELEM[x[2]]] : Ui.GREY);
                String sn = Data.SPELL[x[2]];
                ui.text(sn, 472, ly + rh - 42, ui.fit(sn, 23, 200, Ui.BODY), scol, Ui.LEFT, Ui.BODY);
                ui.text(have ? "Absorbé" : lv + "/" + Data.SPELL_MAX, 472, ly + rh - 16, have ? 20 : 22, scol, Ui.LEFT, have ? Ui.BODY : Ui.TITLE);
                ui.leave();
                ly += rh + 10;
            }
        }
        if (ui.button("Retour", 210, Math.min(VH - 86, ly + 8), 300, 70, Ui.BTN, 38)) {
            fusionBook = false;
            stateT = time;
        }
    }

    private float fuseFxT = -9;
    private int fuseFxId, bookTab;

    boolean sandboxUnlocked() {
        return sandboxOk;
    }

    int bookTabForTest() {
        return fusionBook ? bookTab : -1;
    }

    private String fuName(int id) {
        return id >= 100 ? Data.XFUSION_NAME[id - 100] : Data.SPELL[Data.FUSION[id][0]];
    }

    /** Icone du resultat (j = 0) ou d'un des deux parents (j = 1, 2). Pour une fusion d'eveil : le pouvoir, puis le sort absorbe. */
    private String fuIco(int id, int j) {
        if (id < 100) return "sp" + Data.FUSION[id][j];
        int[] x = Data.XFUSION[id - 100];
        return j == 2 ? "sp" + x[2] : Data.POWER_ICO[x[0]];
    }

    private int fuCol(int id, int j) {
        if (id < 100) return Data.ELEM_COL[Data.SPELL_ELEM[Data.FUSION[id][j]]];
        int[] x = Data.XFUSION[id - 100];
        return Data.ELEM_COL[j == 2 ? Data.SPELL_ELEM[x[2]] : Data.POWER_ELEM[x[0]]];
    }

    /** Fusion choisie dans la rangee : les deux sorts tournent autour d'elle et s'y deversent ; puis le bouton pour la prendre. */
    private void fusionCard() {
        int fid = g.fusion[fuseSel];
        Canvas c = ui.c;
        float y = Math.max(20, VH / 2 - 470), cx = VW / 2, cy = y + 330;
        ui.fill(0, 0, VW, VH, Pal.alpha(Ui.INK, 0.6f));
        // rayons dores qui tournent, puis deux cercles de runes en sens inverse
        for (int k = 0; k < 12; k++) {
            c.save();
            c.rotate(time * 14 + k * 30, cx, cy);
            ui.stroke(cx + 60, cy - 16, 420, 32, Pal.alpha(Ui.GOLD, 0.10f + 0.05f * (float) Math.sin(time * 3 + k)));
            c.restore();
        }
        c.save();
        c.rotate(time * 16, cx, cy);
        ui.icon(as.circle, cx, cy, 560, Pal.alpha(Ui.GOLD, 0.4f));
        c.restore();
        c.save();
        c.rotate(-time * 24, cx, cy);
        ui.icon(as.circle, cx, cy, 400, Pal.alpha(Ui.TEAL, 0.3f));
        c.restore();
        // les deux sorts d'origine tournent autour et envoient leur energie au centre
        for (int j = 1; j <= 2; j++) {
            double a = time * 1.1 + j * Math.PI;
            float px = cx + (float) Math.cos(a) * 214, py = cy + (float) Math.sin(a) * 150;
            int ec = fuCol(fid, j);
            for (int q = 0; q < 7; q++) {
                float u = (time * 0.9f + q / 7f) % 1f;
                ui.circle(px + (cx - px) * u, py + (cy - py) * u, 9 * (1 - u) + 3, Pal.alpha(ec, 0.9f - 0.5f * u));
            }
            ui.blot(px, py, 128, Ui.INK);
            ui.circle(px, py, 50, ec);
            ui.circle(px, py, 44, 0xFF15181C);
            ui.icon(fuIco(fid, j), px, py, 62, ec);
        }
        float pulse = 1f + 0.05f * (float) Math.sin(time * 4);
        ui.blot(cx, cy, 330 * pulse, Pal.alpha(Ui.GOLD, 0.4f));
        ui.blot(cx, cy, 250, Ui.INK);
        ui.circle(cx, cy, 104, Ui.GOLD);
        ui.circle(cx, cy, 95, 0xFF15181C);
        ui.icon(fuIco(fid, 0), cx, cy, 150 * pulse, Ui.GOLD);
        for (int k = 0; k < 8; k++) {
            double a = -time * 0.8 + k * Math.PI / 4;
            ui.icon(as.star, cx + (float) Math.cos(a) * 128, cy + (float) Math.sin(a) * 128, 16 + 6 * (float) Math.sin(time * 5 + k), Ui.GOLD);
        }
        // textes
        ui.stroke(150, y + 14, 420, 70, Pal.alpha(Ui.INK, 0.92f));
        ui.text(fid >= 100 ? "Fusion d'éveil" : "Fusion légendaire", cx, y + 62, 38, Ui.GOLD, Ui.CENTER, Ui.TITLE);
        float ty = cy + 250;
        ui.textO(fuName(fid), cx, ty, ui.fit(fuName(fid), 74, 620, Ui.TITLE), Ui.WHITE, Ui.CENTER, Ui.TITLE);
        ui.rule(210, ty + 16, 300, 6, Ui.GOLD);
        ui.panel(40, ty + 36, 640, 218, Ui.GOLD);
        String lose;
        if (fid >= 100) {
            // le pouvoir reste : il absorbe le sort et le relache la ou il frappe
            int[] x = Data.XFUSION[fid - 100];
            float by = ui.wrap(Data.XFUSION_DESC[fid - 100], 70, ty + 82, 580, 27, Ui.PALE, Ui.BLUE, Ui.BODY);
            ui.text("Dégâts du pouvoir +40 %", 70, by + 40, 26, Ui.BLUE, Ui.LEFT, Ui.BOLD);
            lose = Lang.tr("Absorbe ton sort :") + " " + Lang.tr(Data.SPELL[x[2]]);
        } else {
            int[] f = Data.FUSION[fid];
            ui.wrap(Data.upgradeText(f[0], 1).substring(12), 70, ty + 82, 580, 27, Ui.PALE, Ui.BLUE, Ui.BODY);
            lose = Lang.tr("Remplace tes deux sorts :") + " " + Lang.tr(Data.SPELL[f[1]]) + " + " + Lang.tr(Data.SPELL[f[2]]);
        }
        ui.text(Lang.RAW + lose, cx, ty + 226, ui.fit(Lang.RAW + lose, 24, 590, Ui.BODY), Ui.GREY, Ui.CENTER, Ui.BODY);
        if (ui.button("Fusionner", 60, ty + 274, 360, 88, Ui.BTN, 46)) {
            fuseFxT = time;
            fuseFxId = fid;
            g.fuse(fuseSel);
            fuseSel = -1;
            stateT = time;
            return;
        }
        if (ui.dark("Retour", 450, ty + 282, 210, 72, Ui.WHITE, 36)) {
            fuseSel = -1;
            stateT = time;
        }
    }

    /** Eclat a l'ecran juste apres une fusion : anneau qui s'ouvre, icone qui grandit, nom de la fusion. */
    private void fuseFx() {
        float u = (time - fuseFxT) / 1.6f;
        if (u < 0 || u >= 1) return;
        float in = Math.min(1f, u * 5f), out = u > 0.7f ? 1f - (u - 0.7f) / 0.3f : 1f, a = in * out;
        float cx = VW / 2, cy = VH * 0.42f;
        ui.fill(0, 0, VW, VH, Pal.alpha(Ui.INK, 0.55f * a));
        if (u < 0.12f) ui.fill(0, 0, VW, VH, Pal.alpha(0xFFFFF0C0, 0.7f * (1 - u / 0.12f)));
        labPaint.setStyle(Paint.Style.STROKE);
        for (int k = 0; k < 3; k++) {
            float r = 60 + (u * 900 + k * 120) % 900;
            labPaint.setStrokeWidth(14 * (1 - r / 960f) + 2);
            labPaint.setColor(Pal.alpha(Ui.GOLD, a * (1 - r / 960f)));
            ui.c.drawCircle(cx, cy, r, labPaint);
        }
        for (int k = 0; k < 14; k++) {
            ui.c.save();
            ui.c.rotate(k * 360f / 14 + time * 30, cx, cy);
            ui.stroke(cx + 90, cy - 12, 200 + 500 * u, 24, Pal.alpha(Ui.GOLD, 0.22f * a));
            ui.c.restore();
        }
        float s = 150 + 120 * (float) Math.sqrt(u);
        ui.blot(cx, cy, s * 1.9f, Pal.alpha(Ui.GOLD, 0.45f * a));
        ui.blot(cx, cy, s * 1.5f, Pal.alpha(Ui.INK, a));
        ui.icon(fuIco(fuseFxId, 0), cx, cy, s, Pal.alpha(Ui.GOLD, a));
        ui.textO("FUSION !", cx, cy - s - 120, 84, Pal.alpha(Ui.GOLD, a), Ui.CENTER, Ui.TITLE);
        ui.textO(fuName(fuseFxId), cx, cy + s + 60, ui.fit(fuName(fuseFxId), 64, 660, Ui.TITLE), Pal.alpha(Ui.WHITE, a), Ui.CENTER, Ui.TITLE);
    }

    /** Eveil des etoiles (niveau 7) : trois anneaux a la craie ; on en touche un pour le lire, puis on l'apprend. */
    private void evolve() {
        Canvas c = ui.c;
        ui.fill(0, 0, VW, VH, Pal.alpha(0xFF000000, 0.93f));
        float top = Math.max(90, VH * 0.11f), cy = top + 250, R = 150;
        int w = g.evoWhich;
        String head = w >= 10 ? Lang.RAW + Lang.tr("Éveil") + " · " + Lang.tr(Data.SPELL[w - 10]) : Data.EVO_TITLE[w];
        ui.text(head, VW / 2, top, ui.fit(head, 72, 640, Ui.TITLE), Ui.GOLD, Ui.CENTER, Ui.TITLE);
        for (int i = 0; i < 3; i++) {
            double a = Math.toRadians(-90 + i * 120);
            float x = VW / 2 + (float) Math.cos(a) * R * 1.15f, y = cy + 30 + (float) Math.sin(a) * R;
            boolean on = i == evoSel;
            int col = on ? Ui.WHITE : Data.EVO_COL[i];
            float size = 150 + (on ? 14 + 6 * (float) Math.sin(time * 6) : 0);
            ui.enter(i);
            c.save();
            c.rotate((on ? time * 40 : 0) + i * 70, x, y);
            ui.icon(as.ring[i & 1], x, y, size, col);
            ui.icon(as.ring[(i + 1) & 1], x, y, size * 0.86f, Pal.alpha(col, 0.55f));
            c.restore();
            ui.icon(Data.evoIco(w, i), x, y, 62, col);
            ui.leave();
            if (ui.hit(x - 92, y - 92, 184, 184)) evoSel = i;
        }
        float ty = cy + R + 150;
        if (evoSel < 0) {
            ui.text("Ce sort a atteint le niveau 7.", VW / 2, ty + 30, 30, Ui.WHITE, Ui.CENTER, Ui.BOLD);
            ui.text("Touche un anneau pour découvrir son pouvoir.", VW / 2, ty + 84, 26, Ui.PALE, Ui.CENTER, Ui.BODY);
        } else {
            String[] d = Data.evoDesc(w, evoSel);
            ui.text(Data.evoName(w, evoSel), VW / 2, ty, ui.fit(Data.evoName(w, evoSel), 52, 660, Ui.TITLE), Ui.WHITE, Ui.CENTER, Ui.TITLE);
            ui.text(d[0], VW / 2, ty + 64, ui.fit(d[0], 25, 680, Ui.BODY), Ui.PALE, Ui.CENTER, Ui.BODY);
            ui.text(d[1], VW / 2, ty + 104, ui.fit(d[1], 25, 680, Ui.BODY), Ui.PALE, Ui.CENTER, Ui.BODY);
            ui.text(d[2], VW / 2, ty + 152, 27, Ui.BLUE, Ui.CENTER, Ui.BOLD);
            ui.text(d[3], VW / 2, ty + 192, 27, Ui.RED, Ui.CENTER, Ui.BOLD);
            // fusions que cet eveil rend possibles : le pouvoir absorbe un sort de niveau 7
            float fy = ty + 238;
            if (w >= 10) {
                // un sort de base : ses fusions ne dependent pas de l'eveil ; on rappelle lesquelles existent
                int sp = w - 10, rows = 0;
                ui.text("Ce sort peut aussi fusionner", VW / 2, fy, 24, Ui.GOLD, Ui.CENTER, Ui.TITLE);
                fy += 12;
                for (int[] f : Data.FUSION) {
                    if (f[1] != sp && f[2] != sp) continue;
                    int other = f[1] == sp ? f[2] : f[1];
                    fuRow(fy, "sp" + f[0], Data.SPELL[f[0]], Lang.tr("avec") + " " + Lang.tr(Data.SPELL[other]) + " " + g.sp[other] + "/" + Data.SPELL_MAX, g.sp[other] >= Data.SPELL_MAX);
                    fy += 44;
                    rows++;
                }
                for (int k = 0; k < Data.XFUSION.length && rows < 4; k++) {
                    int[] x = Data.XFUSION[k];
                    if (x[2] != sp) continue;
                    fuRow(fy, Data.POWER_ICO[x[0]], Data.XFUSION_NAME[k], Lang.tr("avec") + " " + Lang.tr(Data.POWER[x[0]]) + " (" + Lang.tr(Data.EVO[x[0]][x[1] - 1]) + ")", g.evoOf(x[0]) == x[1]);
                    fy += 44;
                    rows++;
                }
                if (rows == 0) ui.text("Aucune fusion pour ce sort.", VW / 2, fy + 30, 21, Ui.GREY, Ui.CENTER, Ui.BODY);
            } else {
            ui.text("Fusions possibles avec cet éveil", VW / 2, fy, 24, Ui.GOLD, Ui.CENTER, Ui.TITLE);
            fy += 14;
            for (int k = 0; k < Data.XFUSION.length; k++) {
                int[] x = Data.XFUSION[k];
                if (x[0] != w || x[1] != evoSel + 1) continue;
                int lv = g.sp[x[2]];
                boolean full = lv >= Data.SPELL_MAX;
                if (full) ui.panel(40, fy, 640, 78, Ui.GOLD);
                else ui.panel(40, fy, 640, 78);
                ui.icon("sp" + x[2], 82, fy + 39, 52, Data.ELEM_COL[Data.SPELL_ELEM[x[2]]]);
                String sn = Data.SPELL[x[2]], fn = Data.XFUSION_NAME[k], fd = Data.XFUSION_DESC[k];
                float sz = ui.fit(sn, 23, 190, Ui.BODY);
                ui.text(sn, 116, fy + 32, sz, Ui.WHITE, Ui.LEFT, Ui.BODY);
                ui.text(lv + "/" + Data.SPELL_MAX, 122 + ui.width(sn, sz, Ui.BODY), fy + 32, 21, full ? Ui.GREEN : Ui.GREY, Ui.LEFT, Ui.TITLE);
                ui.text(fn, 664, fy + 34, ui.fit(fn, 28, 290, Ui.TITLE), Ui.GOLD, Ui.RIGHT, Ui.TITLE);
                ui.text(fd, 116, fy + 62, ui.fit(fd, 20, 548, Ui.BODY), Ui.GREY, Ui.LEFT, Ui.BODY);
                fy += 84;
            }
            }
        }
        float by = Math.min(VH - 108, ty + 430);
        ui.text("Apprendre", VW / 2, by + 52, 60, evoSel < 0 ? Ui.DIM : Ui.WHITE, Ui.CENTER, Ui.TITLE);
        if (evoSel >= 0) ui.rule(260, by + 70, 200, 5, Data.EVO_COL[evoSel]);
        if (ui.hit(180, by - 10, 360, 100) && evoSel >= 0) {
            g.chooseEvo(evoSel);
            evoSel = -1;
            stateT = time;
        }
    }

    /** Ligne fine de l'ecran d'eveil : une fusion qui reste possible pour ce sort, et avec quoi. */
    private void fuRow(float y, String ico, String name, String with, boolean ready) {
        if (ready) ui.panel(40, y, 640, 40, Ui.GOLD);
        else ui.panel(40, y, 640, 40);
        ui.icon(ico, 68, y + 20, 30, ready ? Ui.GOLD : Ui.PALE);
        ui.text(name, 92, y + 28, ui.fit(name, 23, 250, Ui.TITLE), Ui.GOLD, Ui.LEFT, Ui.TITLE);
        ui.text(Lang.RAW + with, 668, y + 28, ui.fit(Lang.RAW + with, 20, 310, Ui.BODY), ready ? Ui.GREEN : Ui.GREY, Ui.RIGHT, Ui.BODY);
    }

    /** Case noire au cadre de couleur (rarete) avec l'icone en couleur d'un artefact. */
    private void artTile(int a, float cx, float cy, float size, boolean owned) {
        Canvas c = ui.c;
        int col = Data.RARITY_COL[Data.ART_RARITY[a]];
        float h = size / 2, t = Math.max(3f, size * 0.045f);
        ui.fill(cx - h, cy - h, size, size, 0xFF050506);
        ui.rule(cx - h - 2, cy - h, size + 4, t, col);
        ui.rule(cx - h - 2, cy + h, size + 4, t, col);
        for (int k = -1; k <= 1; k += 2) {
            c.save();
            c.rotate(90, cx + k * h, cy);
            ui.rule(cx + k * h - h - 2, cy, size + 4, t, col);
            c.restore();
        }
        ui.image(as.get("art/a" + a), cx, cy, size * 0.84f, owned ? 1f : 0.28f);
    }

    /** Coffre ouvert : choix d'un artefact parmi trois. */
    private void chest() {
        Canvas c = ui.c;
        ui.fill(0, 0, VW, VH, Pal.alpha(Ui.INK, 0.72f));
        int n = g.nArt;
        float head = 210, gap = 26, ch = 196;
        if (head + n * (ch + gap) + 30 > VH - 24) {
            head = 168;
            gap = 14;
            ch = Math.max(128f, Math.min(196f, (VH - 54 - head - n * gap) / n));
        }
        float u = ch / 196f, ts = Math.max(0.82f, u), hs = head / 210f;
        float y = Math.max(8, (VH - (head + n * (ch + gap))) / 2);
        c.save();
        c.rotate(-time * 8, VW / 2, VH / 2);
        ui.icon(as.circle, VW / 2, VH / 2, 900, Pal.alpha(Ui.GOLD, 0.12f));
        c.restore();
        ui.textO("Coffre ouvert !", VW / 2, y + 56 * hs, 40 * hs, Ui.WHITE, Ui.CENTER, Ui.TITLE);
        ui.textO("Choisis un artefact", VW / 2, y + 150 * hs, ui.fit("Choisis un artefact", 84 * hs, 660, Ui.TITLE), Ui.GOLD, Ui.CENTER, Ui.TITLE);
        ui.rule(190, y + 172 * hs, 340, 6, Ui.GOLD);
        y += head;
        for (int i = 0; i < n; i++) {
            int a = g.artChoice[i], rar = Data.ART_RARITY[a], col = Data.RARITY_COL[rar];
            ui.enter(i);
            if (rar > 0) ui.panel(40, y, 640, ch, col);
            else ui.panel(40, y, 640, ch);
            artTile(a, 132, y + ch / 2, 136 * u, true);
            ui.text(Data.ART[a], 226, y + 66 * u, ui.fit(Data.ART[a], 44 * ts, 430, Ui.TITLE), Ui.WHITE, Ui.LEFT, Ui.TITLE);
            ui.text(Data.RARITY[rar], 228, y + 98 * u, 24 * ts, col, Ui.LEFT, Ui.BOLD);
            ui.wrap(Data.ART_DESC[a], 228, y + 136 * u, 430, 25 * ts, Ui.PALE, Ui.BLUE, Ui.BODY);
            ui.leave();
            if (ui.hit(40, y, 640, ch)) {
                g.chooseArtifact(i);
                stateT = time;
                return;
            }
            y += ch + gap;
        }
    }

    /** Une rangee d'icones centree, precedee de son titre. Renvoie le y de la rangee suivante. */
    private float pauseRow(String title, float y, float u, int count) {
        ui.text(title, 96, y + 22 * u, 24, Ui.TEAL, Ui.LEFT, Ui.TITLE);
        ui.rule(96 + ui.width(title, 24, Ui.TITLE) + 12, y + 14 * u, 516 - ui.width(title, 24, Ui.TITLE), 2.5f, Ui.DIM);
        if (count == 0) ui.text("Aucun pour l'instant", VW / 2, y + 70 * u, 22, Ui.DIM, Ui.CENTER, Ui.BODY);
        return y + 108 * u;
    }

    /** Pause : tout ce que le mage possede (sorts, passifs, artefacts) et ses statistiques du moment. */
    private void pause() {
        ui.fill(0, 0, VW, VH, Pal.alpha(Ui.INK, 0.72f));
        float u = Math.min(1f, (VH - 104) / 920f);
        float y = (VH - 80) / 2 - 460 * u;
        if (g.sandbox && ui.dark("Bac à sable", 24, VH - 78, 168, 60, Ui.GOLD, 26)) {
            sandboxOpen = true;
            stateT = time;
            return;
        }
        if (ui.dark("Voir les fusions", 200, VH - 78, 320, 60, Ui.GOLD, 30)) {
            fusionBook = true;
            stateT = time;
            return;
        }
        ui.panel(40, y, 640, 920 * u);
        ui.text("Pause", VW / 2, y + 86 * u, 80 * Math.max(0.8f, u), Ui.WHITE, Ui.CENTER, Ui.TITLE);
        ui.rule(250, y + 102 * u, 220, 6, Ui.TEAL);
        ui.text(Data.REALM[g.realm] + "  ·  niveau " + g.level + "  ·  " + g.kills + " vaincus", VW / 2, y + 142 * u, 24, Ui.PALE, Ui.CENTER, Ui.BODY);
        // sorts, avec leur niveau
        int ns = 0, np = 0;
        for (int i = 0; i < Data.N_SPELL; i++) if (g.sp[i] > 0) ns++;
        if (g.star > 0) ns++;
        if (g.ray > 0) ns++;
        if (g.field > 0) ns++;
        if (g.slash > 0) ns++;
        for (int i = 0; i < Data.N_PASSIVE; i++) if (g.pas[i] > 0) np++;
        float ry = y + 166 * u, next = pauseRow("Sorts", ry, u, ns);
        float step = Math.min(64f, 540f / Math.max(1, ns)), x = VW / 2 - step * ns / 2;
        for (int i = 0; i < Data.N_SPELL; i++) {
            if (g.sp[i] <= 0) continue;
            ui.icon(icSp[i], x + step / 2, ry + 58 * u, Math.min(step * 0.9f, 56 * u), i >= Data.N_BASE ? Ui.GOLD : Ui.WHITE);
            // niveau du sort : dore une fois le sort eveille
            boolean woke = i < Data.N_BASE && (i == Data.S_BOULDER ? g.rockEvo > 0 : g.spEvo[i] > 0);
            if (i < Data.N_BASE) ui.text(String.valueOf(g.sp[i]), x + step / 2 + 20, ry + 92 * u, 20, woke ? Ui.GOLD : Ui.TEAL, Ui.CENTER, Ui.TITLE);
            x += step;
        }
        if (g.star > 0) {
            ui.icon("ui_star", x + step / 2, ry + 58 * u, Math.min(step * 0.9f, 56 * u), g.xf[0] > 0 ? Ui.GOLD : Data.ELEM_COL[Data.LUMIERE]);
            ui.text(String.valueOf(g.star), x + step / 2 + 20, ry + 92 * u, 20, Ui.GOLD, Ui.CENTER, Ui.TITLE);
            x += step;
        }
        if (g.ray > 0) {
            ui.icon("ray", x + step / 2, ry + 58 * u, Math.min(step * 0.9f, 56 * u), g.xf[1] > 0 ? Ui.GOLD : 0xFFFF5A5A);
            ui.text(String.valueOf(g.ray), x + step / 2 + 20, ry + 92 * u, 20, Ui.GOLD, Ui.CENTER, Ui.TITLE);
            x += step;
        }
        if (g.field > 0) {
            ui.icon("zone", x + step / 2, ry + 58 * u, Math.min(step * 0.9f, 56 * u), g.xf[3] > 0 ? Ui.GOLD : Data.ELEM_COL[Data.FOUDRE]);
            ui.text(String.valueOf(g.field), x + step / 2 + 20, ry + 92 * u, 20, Ui.GOLD, Ui.CENTER, Ui.TITLE);
            x += step;
        }
        if (g.slash > 0) {
            ui.icon("flash", x + step / 2, ry + 58 * u, Math.min(step * 0.9f, 56 * u), g.xf[4] > 0 ? Ui.GOLD : Data.ELEM_COL[Data.LUMIERE]);
            ui.text(String.valueOf(g.slash), x + step / 2 + 20, ry + 92 * u, 20, Ui.GOLD, Ui.CENTER, Ui.TITLE);
        }
        ry = next;
        next = pauseRow("Passifs", ry, u, np);
        step = Math.min(64f, 540f / Math.max(1, np));
        x = VW / 2 - step * np / 2;
        for (int i = 0; i < Data.N_PASSIVE; i++) {
            if (g.pas[i] <= 0) continue;
            ui.icon(icPa[i], x + step / 2, ry + 58 * u, Math.min(step * 0.9f, 52 * u), Ui.PALE);
            ui.text(String.valueOf(g.pas[i]), x + step / 2 + 20, ry + 92 * u, 20, Ui.TEAL, Ui.CENTER, Ui.TITLE);
            x += step;
        }
        ry = next;
        next = pauseRow("Artefacts", ry, u, g.artCount);
        step = Math.min(60f, 540f / Math.max(1, g.artCount));
        x = VW / 2 - step * g.artCount / 2;
        for (int a = 0; a < Data.N_ART; a++) {
            if (!g.art[a]) continue;
            ui.image(as.get("art/a" + a), x + step / 2, ry + 62 * u, Math.min(step * 0.95f, 56 * u), 1f);
            x += step;
        }
        // statistiques du moment, sur deux colonnes
        ry = next;
        pauseRow("Statistiques", ry, u, 1);
        String[] k = {"Vie", "Régénération", "Dégâts", "Critique", "Zone d'effet", "Recharge", "Vitesse", "Armure", "Expérience", "Projectiles"};
        String[] v = {Math.round(g.hp) + " / " + Math.round(g.maxHp), Data.num(g.regen) + " /s", pct(g.dmgMul - 1), Math.round(g.crit * 100) + " %  ×" + Data.num(g.critMul),
                pct(g.areaMul - 1), pct(g.cdMul - 1), String.valueOf(Math.round(g.speed)), String.valueOf(Math.round(g.armor)), pct(g.xpMul - 1), "+" + g.projBonus};
        for (int i = 0; i < 10; i++) {
            float sx = 96 + (i % 2) * 284, sy = ry + (60 + (i / 2) * 36) * u;
            ui.text(k[i], sx, sy, 22, Ui.GREY, Ui.LEFT, Ui.BODY);
            ui.text(v[i], sx + 250, sy, 24, Ui.BLUE, Ui.RIGHT, Ui.TITLE);
        }
        if (ui.button("Reprendre", 120, y + 736 * u, 480, 74 * u, Ui.BTN, 42)) paused = false;
        if (ui.button("Abandonner la partie", 150, y + 834 * u, 420, 58 * u, Ui.RED_D, 30)) {
            paused = false;
            g.finish();
        }
    }

    /** Bonus en pourcentage avec son signe : +25 %, −12 %. */
    private static String pct(float f) {
        int p = Math.round(f * 100);
        return (p < 0 ? "−" + (-p) : "+" + p) + " %";
    }

    private void over() {
        ui.fill(0, 0, VW, VH, Pal.alpha(Ui.INK, 0.78f));
        float y = VH / 2 - 410;
        int col = g.won ? Ui.GOLD : Ui.RED;
        ui.panel(50, y, 620, 820, col);
        String title = g.won ? "Victoire !" : "Fin de partie";
        ui.text(title, VW / 2, y + 104, ui.fit(title, 84, 540, Ui.TITLE), col, Ui.CENTER, Ui.TITLE);
        ui.rule(200, y + 126, 320, 6, col);
        ui.text(Data.REALM[g.realm], VW / 2, y + 172, 32, Ui.PALE, Ui.CENTER, Ui.TITLE);
        String[] k = {"Temps survécu", "Niveau atteint", "Ennemis vaincus", "Pièces gagnées", "Gemmes gagnées"};
        String[] v = {Data.clock((int) g.time), String.valueOf(g.level), String.valueOf(g.kills), "+" + g.earned, "+" + g.runGems};
        int[] cv = {Ui.WHITE, Ui.WHITE, Ui.WHITE, Ui.GOLD, Ui.TEAL};
        for (int i = 0; i < 5; i++) {
            float yy = y + 250 + i * 60;
            ui.enter(i);
            ui.text(k[i], 100, yy, 30, Ui.GREY, Ui.LEFT, Ui.BODY);
            ui.text(v[i], 620, yy, 40, cv[i], Ui.RIGHT, Ui.TITLE);
            ui.rule(96, yy + 18, 528, 2.5f, Ui.DIM);
            ui.leave();
        }
        float yy = y + 566;
        if (g.newRecord) {
            ui.text("Nouveau record !", VW / 2, yy, 40, Ui.GOLD, Ui.CENTER, Ui.TITLE);
            yy += 52;
        }
        if (g.relicFound) {
            int r = Data.REALM_RELIC[g.realm];
            ui.icon("re" + r, 160, yy + 10, 70, Ui.GOLD);
            ui.text("Relique : " + Data.RELIC[r], 208, yy + 22, 32, Ui.GOLD, Ui.LEFT, Ui.TITLE);
        }
        if (g.mp != null) {
            if (ui.button("Accueil", 210, y + 682, 300, 84, Ui.BTN, 44)) go(HOME);
            return;
        }
        if (ui.button("Rejouer", 90, y + 682, 250, 84, Ui.BTN, 44)) {
            if (g.sandbox && !sandboxOk) {
                // le jeu a ete quitte entre-temps : il faut retaper le code avant une nouvelle partie d'essai
                go(OPTS);
                codeEntry = true;
                code = "";
                return;
            }
            if (g.sandbox) {
                // on repart dans une nouvelle partie d'essai, panneau ouvert
                g.startSandbox(g.realm);
                go(PLAY);
                paused = true;
                sandboxOpen = true;
                return;
            }
            g.start(g.realm);
            go(PLAY);
            return;
        }
        if (ui.dark("Accueil", 384, y + 682, 240, 84, Ui.WHITE, 42)) go(HOME);
    }
}
