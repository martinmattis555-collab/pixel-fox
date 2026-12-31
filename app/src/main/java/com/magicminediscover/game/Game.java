package com.magicminediscover.game;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Random;

/** Une partie : joueur, sorts, ennemis, boss, evenements, meteo. Aucune dependance a l'affichage. */
final class Game {

    static final class Enemy {
        float x, y, hp, maxHp, r, spd, dmg, size, slow, freeze, stun, burn, burnDps, wet, curse, flash, hitCd, kx, ky, anim, cd, st, tx, ty, alpha;
        int type, beh, state, phase, pat, mark, zap;
        boolean elite, boss, flip, flying;
        // partie a plusieurs : numero chez l'hote, position annoncee, vie deja signalee, mort vu ici avant la confirmation de l'hote
        int id, seen;
        float nx, ny, last, deadT;
        boolean dead, hostFz;
    }

    static final class Shot {
        float x, y, vx, vy, dmg, r, life, explode, trail;
        int kind, elem, pierce, spell, look;
        float wait;
        boolean homing, star, frag;
        Enemy last;
    }

    static final class EShot {
        float x, y, vx, vy, dmg, r, life;
        int elem;
    }

    /** Eclat fulgurant en vol : il avance tout droit et fauche chaque ennemi une seule fois. */
    static final class Flash {
        float x, y, ux, uy, size, life, max, dmg;
        final ArrayList<Enemy> hit = new ArrayList<>();
    }

    static final class Zone {
        float x, y, r, life, max, dps, pull, implode, tick, t, reach;
        int kind, elem, look;
        boolean follow, quiet;
    }

    static final class Strike {
        float x, y, r, delay, max, dmg, stun;
        boolean quiet;
        int kind, elem, spell, look;
    }

    static final class Hazard {
        float x, y, r, delay, max, dmg, life, dps;
        int elem;
    }

    static final class Pick {
        float x, y, vx, vy, val, t;
        /** Pour l'experience : 0 cristal bleu ordinaire, 1 jaune (vaut le double), 2 blanc (vaut le triple). */
        int type, tier;
        boolean pulled;
    }

    static final class Fx {
        float x, y, x2, y2, r, life, max;
        int kind, col, seed;
    }

    static final class Decal {
        float x, y, r, life, max, rot;
        int kind, col, var;
    }

    static final class Txt {
        float x, y, life;
        int val, col;
        boolean big;
    }

    static final int RUN = 0, LEVELUP = 1, DEAD = 2, CHEST = 3, EVOLVE = 4;
    static final int C_STAR = 102, C_RAY = 103, C_FIELD = 104, C_SLASH = 105;
    static final int FF_WAVE = 6, FF_FLASH = 7, FF_ZAP = 8;
    /** Effets peints des sorts : explosion animee d'un element, nova, seisme, lame d'eau, eclair, colonne, pics, bouclier, implosion. */
    static final int FF_BOOM = 9, FF_NOVA = 10, FF_QUAKE = 11, FF_TIDE = 12, FF_BOLT = 13, FF_PILLAR = 14, FF_SPIKE = 15, FF_SHIELD = 16, FF_VOID = 17;
    /** Petit eclair du Champ d'orage qui tombe sur un ennemi (le dernier nombre : element de la teinte, -1 pour la foudre). */
    static final int FF_STRIKE = 18;
    /** Ennemis touches par la derniere decharge du champ : sert a repartir les eclairs sur toute la foule. */
    private int fieldHits;
    static final int FX_RING = 0, FX_BOLT = 1, FX_BEAM = 2, FX_SLASH = 3, FX_SHOCK = 4, FX_NOVA = 5;
    static final int D_SPLAT = 0, D_SCORCH = 1, D_FROST = 2, D_CRACK = 3, D_PUDDLE = 4, D_LAVA = 5;
    static final int Z_BURN = 0, Z_WHIRL = 1, Z_MIASMA = 2, Z_SING = 3, Z_LAVA = 4, Z_HOLE = 6, Z_PORTAL = 7, Z_FROST = 8, Z_SPARK = 9, Z_SUN = 10;
    static final int K_METEOR = 0, K_BOLT = 1, K_BEAM = 2, K_GEYSER = 3, K_SPIKE = 4;
    static final int PK_XP = 0, PK_COIN = 1, PK_GEM = 2, PK_HEART = 3, PK_MAGNET = 4, PK_CHEST = 5;
    static final int C_HEAL = 100, C_GOLD = 101, C_PASSIVE = 30;
    static final int CELL = 300;

    final Save sv;
    final Audio au;
    final Particles ps = new Particles();
    final Random rnd = new Random();

    int realm, cls, state;
    float viewW = 720, viewH = 1400;

    // joueur
    float px, py, hp, maxHp, inv, faceX = 1, faceY, anim, hurtFlash, chill, joyX, joyY, xp, time, buffT, orbitA, shieldCd;
    boolean flip, moving, shieldUp;
    int level, kills, runCoins, runGems, earned, pendingLv, revives, rerolls;
    /** Artefacts possedes pendant la partie, et les trois proposes par le coffre en cours d'ouverture. */
    final boolean[] art = new boolean[Data.N_ART];
    final int[] artChoice = new int[3];
    int nArt, artCount, chestQueue;
    private float chestTier;
    /** Etoiles gardiennes : niveau (0 a 7), eveil choisi (0 = aucun, 1 astre, 2 constellation, 3 supernova) et leur animation. */
    int star, starEvo;
    float starA, starT, novaT, beamX, beamY, beamLife;
    private int starTurn;
    /** Sort en cours d'eveil (0 etoiles, 1 rayon, 2 rochers), rayon arcanique (niveau, eveil), eveil des rochers. */
    int evoWhich, ray, rayEvo, rockEvo, field, fieldEvo, slash, slashEvo, slashStack;
    /** Eveil choisi pour chaque sort de base (0 = aucun, 1 a 3) ; les rochers gardent le leur dans rockEvo. evoWhich vaut alors 10 + sort. */
    final int[] spEvo = new int[Data.N_BASE];
    /** Effets a retardement des eveils : {delai, type (1 onde de givre, 2 ressac, 3 replique), angle, rayon, degats, duree}. */
    private final ArrayList<float[]> later = new ArrayList<>();
    /** Charges du bouclier divin (deux avec l'eveil Double rempart). */
    int shieldN;
    /** Bac a sable : partie d'essai ou tout se regle a la main ; rien n'y est gagne ni enregistre. */
    boolean sandbox, sbGod, sbNoSpawn, sbCall;
    /** Mode administrateur (ouvert par un code dans les Parametres, regle par l'ecran) : couronne, invincibilite, degats multiplies, et le Jugement. Vaut aussi a plusieurs. */
    boolean admin, admGod;
    float admMul = 1f, admCd;
    static final float ADMIN_CD = 8f;
    /** Pouvoir choisi avant de jouer (0 a 19) et son niveau de carte, pris au depart de la partie. */
    int pw, pwLv;
    float fieldT, slashT, fieldPulse;
    float sweepA;
    private float rayT, rockT;
    /** Lasers a dessiner : x1, y1, x2, y2, duree restante, largeur. */
    final ArrayList<float[]> lasers = new ArrayList<>();
    /** Grands effets des fusions a dessiner par-dessus tout : {type, x, y, rayon, vie, vie de depart, graine}. */
    final ArrayList<float[]> ffx = new ArrayList<>();
    static final int FF_ERUPT = 1, FF_JUDGE = 2, FF_HOLE = 3, FF_PLASMA = 4, FF_SNOW = 5;
    private final float[] starCd = new float[6];
    final int[] sp = new int[Data.N_SPELL];
    final int[] pas = new int[Data.N_PASSIVE];
    final float[] cd = new float[Data.N_SPELL];

    // statistiques derivees
    float dmgMul, cdMul, areaMul, durMul, speed, magnet, xpMul, goldMul, crit, critMul, armor, regen, execMul;
    int projBonus, choices;
    final float[] elemMul = new float[8];
    boolean relicTear, lifeSteal;

    final ArrayList<Enemy> enemies = new ArrayList<Enemy>();
    final ArrayList<Shot> shots = new ArrayList<Shot>();
    final ArrayList<EShot> eshots = new ArrayList<EShot>();
    final ArrayList<Zone> zones = new ArrayList<Zone>();
    final ArrayList<Strike> strikes = new ArrayList<Strike>();
    final ArrayList<Hazard> hazards = new ArrayList<Hazard>();
    final ArrayList<Pick> picks = new ArrayList<Pick>();
    final ArrayList<Fx> fxs = new ArrayList<Fx>();
    final ArrayList<Decal> decals = new ArrayList<Decal>();
    final ArrayList<Txt> txts = new ArrayList<Txt>();
    private final ArrayList<Enemy> freeE = new ArrayList<Enemy>();
    /** Partie a plusieurs (null en solo), difficulte 0 a 2, joueur a terre en attente de retour. */
    /** Fusions pretes (numero dans Data.FUSION) proposees a part pendant un choix de niveau. */
    final int[] fusion = new int[12];
    /** Fusion d'eveil de chaque pouvoir (numero dans Data.XFUSION + 1, 0 = aucune), ses jetons et les sorts a relacher. */
    final int[] xf = new int[5];
    final float[] xtok = new float[5];
    final ArrayList<float[]> xq = new ArrayList<>();
    int xprocs;
    final ArrayList<Flash> flashes = new ArrayList<>();
    int nFusion;
    /** Partie sans limite de temps (vrai) ou classique de 12 minutes (faux) ; victoire en classique. */
    boolean endless = true, won;
    private boolean cleared;
    /** Cases de la carte deja garnies de cristaux (un cristal pose par defaut dans une partie des cases). */
    private final java.util.HashSet<Long> seeded = new java.util.HashSet<Long>();
    private float seedT;
    /**
     * Combat de boss en arene (solo) : 0 rien, 1 l'arene se ferme, 2 combat, 3 vague de monstres apres le boss, 4 pilier a rejoindre.
     * Le chrono est arrete de 1 a 3. Hors du cercle, la zone noire blesse.
     */
    int arena;
    float arenaX, arenaY, arenaR, arenaT, waveLeft, waveMax = 30f, pillarX, pillarY;
    /** Totem de fin de vague : secondes avant sa chute, chute en cours (TOTEM_DROP -> 0), temps depuis qu'il est pose. */
    float pillarWait, pillarDrop, pillarAge;
    static final float TOTEM_WAIT = 3f, TOTEM_DROP = 0.8f;
    static final float ARENA_R = 900f;
    private float arenaHurt;
    Mp mp;
    int diff = 1;
    boolean down;
    float downT;
    private float aimX, aimY;
    private boolean muteEv, frozen;

    final int[] choice = new int[4];
    int nChoice;

    // monde
    float shake, flash, bannerT, dayT, night, weatherT, wAmount, wTarget, stormT, rainT, spawnT, eventT, bossNext, blizT, avaT;
    int flashCol, bannerCol, weather, bossCount, stamp;
    String banner = "";
    Enemy boss;
    boolean bossKilled, newRecord, relicFound, hinted;
    boolean shrineOn;
    float shrineX, shrineY, shrineT, shrineHold;
    final long[] broken = new long[64];
    int nBroken;

    Game(Save sv, Audio au) {
        this.sv = sv;
        this.au = au;
    }

    // ------------------------------------------------------------------ depart

    /** Lance une partie a plusieurs dans ce royaume. */
    void startMp(int realmIndex, Mp m) {
        endless = true;
        start(realmIndex);
        mp = m;
        diff = m.diff;
        hinted = true;
    }

    void start(int realmIndex) {
        mp = null;
        diff = 1;
        down = false;
        won = false;
        cleared = false;
        seeded.clear();
        seedT = 0;
        arena = 0;
        nFusion = 0;
        frozen = false;
        realm = realmIndex;
        cls = sv.cls;
        enemies.clear();
        shots.clear();
        eshots.clear();
        zones.clear();
        strikes.clear();
        hazards.clear();
        picks.clear();
        fxs.clear();
        decals.clear();
        txts.clear();
        ps.clear();
        Arrays.fill(sp, 0);
        Arrays.fill(pas, 0);
        Arrays.fill(art, false);
        nArt = artCount = chestQueue = 0;
        star = starEvo = starTurn = ray = rayEvo = rockEvo = 0;
        field = fieldEvo = slash = slashEvo = slashStack = 0;
        Arrays.fill(spEvo, 0);
        later.clear();
        shieldN = 0;
        admCd = 0;
        sandbox = sbGod = sbNoSpawn = sbCall = false;
        java.util.Arrays.fill(xf, 0);
        java.util.Arrays.fill(xtok, 0);
        xq.clear();
        flashes.clear();
        fieldT = slashT = fieldPulse = 0;
        rayT = rockT = sweepA = 0;
        lasers.clear();
        ffx.clear();
        starA = starT = novaT = beamLife = 0;
        chestTier = 0;
        Arrays.fill(cd, 0.4f);
        px = py = 0;
        level = 1;
        xp = 0;
        kills = runCoins = runGems = earned = pendingLv = 0;
        time = 0;
        inv = 1f;
        chill = buffT = hurtFlash = shake = flash = bannerT = 0;
        faceX = 1;
        faceY = 0;
        flip = false;
        boss = null;
        bossKilled = newRecord = relicFound = false;
        hinted = sv.runs >= 2;
        bossNext = Data.BOSS_TIME;
        bossCount = 0;
        spawnT = 0.5f;
        eventT = 38;
        shrineOn = false;
        dayT = rnd.nextFloat() * 40;
        weather = 0;
        wAmount = wTarget = 0;
        weatherT = 30 + rnd.nextFloat() * 30;
        nBroken = 0;
        shieldUp = false;
        shieldCd = 0;
        sp[Data.S_MISSILE] = 1;
        if (Data.CLASS_START[cls] < 0) star = Math.max(1, star);
        else sp[Data.CLASS_START[cls]] = cls == 0 ? 2 : 1;
        // le pouvoir choisi avant de jouer s'ajoute au depart : un niveau, et un de plus aux niveaux de carte 2 et 5
        pw = sv.power;
        pwLv = sv.pwLv[pw];
        int add = 1 + (pwLv >= 2 ? 1 : 0) + (pwLv >= 5 ? 1 : 0);
        if (pw < Data.N_BASE) sp[pw] = Math.min(Data.SPELL_MAX - 1, sp[pw] + add);
        else if (pw == 16) star = Math.min(Data.STAR_MAX - 1, star + add);
        else if (pw == 17) ray = add;
        else if (pw == 18) field = add;
        else slash = add;
        if (sv.equipped(11)) sp[Data.S_SHIELD] = Math.max(1, sp[Data.S_SHIELD]);
        revives = sv.talent[Data.T_REVIVE] + (sv.equipped(13) ? 1 : 0);
        rerolls = 1 + sv.talent[Data.T_REROLL];
        choices = 3 + sv.talent[Data.T_CHOICE];
        recalc();
        hp = maxHp;
        pendingLv = sv.talent[Data.T_SCHOLAR];
        level += pendingLv;
        state = RUN;
        say(Data.REALM[realm], Data.REALM_ACCENT[realm]);
        if (pendingLv > 0) rollChoices();
    }

    void recalc() {
        int[] t = sv.talent;
        int cl = Data.classLevel(sv.clsXp[cls]);
        dmgMul = 1 + 0.05f * t[Data.T_POWER] + 0.10f * pas[Data.P_POWER] + 0.02f * cl + (cls == 0 ? 0.10f : 0);
        crit = 0.05f + 0.03f * t[Data.T_CRIT] + 0.06f * pas[Data.P_CRIT];
        critMul = 2f + 0.15f * t[Data.T_BRUTAL];
        areaMul = 1 + 0.05f * t[Data.T_AREA] + 0.09f * pas[Data.P_AREA];
        projBonus = t[Data.T_MULTI];
        execMul = 1 + 0.10f * t[Data.T_EXEC];
        float hpBase = 100 + 10 * t[Data.T_VITA] + 2 * cl + (cls == 5 ? 30 : cls == 9 ? 25 : 0);
        regen = 0.3f * t[Data.T_REGEN] + 0.3f * pas[Data.P_VITA] + (cls == 5 ? 0.8f : 0);
        armor = t[Data.T_ARMOR];
        speed = 165f * (1 + 0.03f * t[Data.T_SPEED] + 0.07f * pas[Data.P_SPEED] + (cls == 3 ? 0.10f : 0));
        xpMul = 1 + 0.05f * t[Data.T_WISDOM] + 0.08f * pas[Data.P_WISDOM];
        goldMul = 1 + 0.08f * t[Data.T_FORTUNE];
        magnet = 75f * (1 + 0.12f * t[Data.T_MAGNET] + 0.25f * pas[Data.P_MAGNET]);
        cdMul = (1 - 0.03f * t[Data.T_HASTE]) * (1 - 0.06f * pas[Data.P_HASTE]);
        durMul = 1 + (cls == 2 || cls == 6 ? 0.10f : 0);
        if (cls == 6) cdMul *= 0.88f;
        if (cls == 7) {
            xpMul += 0.20f;
            goldMul += 0.25f;
        }
        if (cls == 8) areaMul += 0.15f;
        if (cls == 9) armor += 3;
        if (cls == 10) {
            crit += 0.10f;
            critMul += 0.3f;
        }
        for (int e = 0; e < 8; e++) elemMul[e] = 1;
        // un pouvoir au niveau de carte 5 donne +5 % a son element, dans toutes les parties
        for (int i = 0; i < Data.PW_N; i++) if (sv.pwLv[i] >= Data.PW_MAX) elemMul[Data.pwElem(i)] += 0.05f;
        for (int e : Data.CLASS_ELEM[cls]) elemMul[e] += cls == 5 || cls == 11 ? 0.20f : 0.25f;
        relicTear = false;
        lifeSteal = cls == 4;
        float hpMul = 1 + 0.15f * pas[Data.P_VITA];
        for (int r : sv.equip) {
            switch (r) {
                case 0: xpMul += 0.15f; break;
                case 1: speed *= 1.12f; break;
                case 2: cdMul *= 0.90f; break;
                case 3: hpBase += 30; regen += 0.5f; break;
                case 4: goldMul += 0.25f; break;
                case 5: areaMul += 0.15f; break;
                case 6: projBonus += 1; break;
                case 7: durMul += 0.25f; break;
                case 8: hpBase += 20; regen += 1.5f; break;
                case 9: crit += 0.10f; elemMul[Data.OMBRE] += 0.20f; elemMul[Data.GLACE] += 0.20f; break;
                case 10: dmgMul += 0.25f; hpMul *= 0.85f; break;
                case 11: armor += 3; break;
                case 12: relicTear = true; elemMul[Data.GLACE] += 0.20f; elemMul[Data.EAU] += 0.20f; break;
                default: break;
            }
        }
        for (int a = 0; a < Data.N_ART; a++) {
            if (!art[a]) continue;
            if (a >= 10 && a <= 17) {
                elemMul[a - 10] += 0.20f;
                continue;
            }
            switch (a) {
                case 0: dmgMul += 0.12f; break;
                case 1: speed *= 1.10f; break;
                case 2: crit += 0.08f; break;
                case 3: cdMul *= 0.92f; break;
                case 4: armor += 2; break;
                case 5: hpBase += 25; regen += 0.5f; break;
                case 6: magnet *= 1.40f; break;
                case 7: areaMul += 0.12f; break;
                case 8: durMul += 0.20f; break;
                case 9: xpMul += 0.12f; break;
                case 19: hpBase += 40; break;
                case 20: projBonus += 1; break;
                case 21: critMul += 0.5f; break;
                case 22: hpBase += 60; regen += 3f; break;
                case 23: cdMul *= 0.88f; break;
                case 24: lifeSteal = true; dmgMul += 0.10f; break;
                case 25: dmgMul += 0.25f; areaMul += 0.15f; break;
                case 27: projBonus += 2; cdMul *= 0.90f; break;
                default: break;
            }
        }
        // les bonus qui s'empilent rapportent de moins en moins, pour que rien ne devienne abuse
        dmgMul = 1 + soft(dmgMul - 1);
        areaMul = 1 + soft(areaMul - 1);
        durMul = 1 + soft(durMul - 1);
        for (int e = 0; e < 8; e++) elemMul[e] = 1 + soft(elemMul[e] - 1);
        float cut = 1 - cdMul;
        cdMul = 1 - Math.min(0.5f, cut <= 0.25f ? cut : 0.25f + (cut - 0.25f) * 0.5f);
        crit = Math.min(crit, 0.6f);
        projBonus = Math.min(projBonus, 4);
        float old = maxHp;
        maxHp = hpBase * hpMul;
        if (old > 0 && maxHp > old) hp += maxHp - old;
    }

    /** Bonus adouci : plein jusqu'a +50 %, moitie jusqu'a +150 %, un quart au-dela. */
    static float soft(float b) {
        return b <= 0.5f ? b : b <= 1.5f ? 0.5f + (b - 0.5f) * 0.5f : 1f + (b - 1.5f) * 0.25f;
    }

    float need() {
        return 4 + 3f * level + 0.35f * level * level;
    }

    void say(String s, int color) {
        banner = s;
        bannerT = 2.6f;
        bannerCol = color;
    }

    /** Effet oriente : l'angle (radians) remplace la graine. */
    void ffxA(int kind, float x, float y, float r, float life, float ang) {
        if (ffx.size() < 60) ffx.add(new float[]{kind, x, y, r, life, life, ang});
    }

    void ffx(int kind, float x, float y, float r, float life) {
        if (ffx.size() < 64) ffx.add(new float[]{kind, x, y, r, life, life, rnd.nextFloat() * 100});
    }

    /** Effet peint d'un sort : le dernier nombre porte l'element ou la variante. Les petits effets cedent la place quand l'ecran est charge. */
    void vfx(int kind, float x, float y, float r, float life, int par) {
        if (ffx.size() < (r < 40 ? 18 : 52)) ffx.add(new float[]{kind, x, y, r, life, life, rnd.nextFloat() * 100, par});
    }

    void vfxA(int kind, float x, float y, float r, float life, float ang, int par) {
        if (ffx.size() < 52) ffx.add(new float[]{kind, x, y, r, life, life, ang, par});
    }

    private float fs() {
        return 1 + level * 0.03f;
    }

    // ------------------------------------------------------------------ outils

    private Enemy nearest(float x, float y, float range, int skipMark) {
        float best = range * range;
        Enemy out = null;
        for (int i = 0; i < enemies.size(); i++) {
            Enemy e = enemies.get(i);
            if (e.hp <= 0 || e.dead || (skipMark != 0 && e.mark == skipMark)) continue;
            float dx = e.x - x, dy = e.y - y, d = dx * dx + dy * dy;
            if (d < best) {
                best = d;
                out = e;
            }
        }
        return out;
    }

    private Enemy randomEnemy(float range) {
        int n = enemies.size();
        if (n == 0) return null;
        for (int k = 0; k < 12; k++) {
            Enemy e = enemies.get(rnd.nextInt(n));
            float dx = e.x - px, dy = e.y - py;
            if (e.hp > 0 && dx * dx + dy * dy < range * range) return e;
        }
        return nearest(px, py, range, 0);
    }

    private float rf(float a, float b) {
        return a + rnd.nextFloat() * (b - a);
    }

    void fx(int kind, float x, float y, float x2, float y2, float r, float life, int col) {
        if (fxs.size() > 90) return;
        Fx f = new Fx();
        f.kind = kind;
        f.x = x;
        f.y = y;
        f.x2 = x2;
        f.y2 = y2;
        f.r = r;
        f.life = f.max = life;
        f.col = col;
        f.seed = rnd.nextInt(10000);
        fxs.add(f);
    }

    void decal(int kind, float x, float y, float r, float life, int col) {
        if (decals.size() > 70) decals.remove(0);
        Decal d = new Decal();
        d.kind = kind;
        d.x = x;
        d.y = y;
        d.r = r;
        d.life = d.max = life;
        d.col = col;
        d.rot = rnd.nextFloat() * 360;
        d.var = rnd.nextInt(3);
        decals.add(d);
    }

    private void text(float x, float y, float val, int col, boolean big) {
        if (!sv.numbers || val < 1) return;
        if (txts.size() > 44) txts.remove(0);
        Txt t = new Txt();
        t.x = x + rf(-8, 8);
        t.y = y;
        t.val = (int) val;
        t.col = col;
        t.big = big;
        t.life = 0.7f;
        txts.add(t);
    }

    /** Gerbe de particules autour d'un point. */
    void burst(float x, float y, int n, float v0, float v1, float life, float s0, float s1, int spr, int pal, boolean add, float grav, float drag) {
        for (int i = 0; i < n; i++) {
            double a = rnd.nextDouble() * Math.PI * 2;
            float v = rf(v0, v1);
            int k = ps.spawn(x, y, (float) Math.cos(a) * v, (float) Math.sin(a) * v, life * rf(0.7f, 1.2f), s0 * rf(0.7f, 1.2f), s1, spr, pal, add);
            if (k < 0) return;
            ps.grav[k] = grav;
            ps.drag[k] = drag;
            ps.rot[k] = (float) Math.toDegrees(a);
            if (spr != Assets.STREAK && spr != Assets.SHARD) ps.spin[k] = rf(-200, 200);
        }
    }

    /** Effet visuel d'impact selon l'element. */
    void elemBurst(float x, float y, float r, int elem, boolean big) {
        int c = Pal.ELEM + elem, l = Pal.LIGHT + elem;
        int n = big ? 14 : 7;
        fx(FX_RING, x, y, 0, 0, r, 0.32f, c);
        switch (elem) {
            case Data.FEU:
                // l'explosion peinte porte deja le feu et la fumee : seulement des etincelles qui s'envolent
                burst(x, y, n, r, r * 3.2f, 0.5f, 13, 3, Assets.DOT, Pal.LIGHT + Data.FEU, true, -90, 2f);
                decal(D_SCORCH, x, y, r * 0.8f, 7, Pal.INK);
                break;
            case Data.GLACE:
                burst(x, y, n, r * 1.5f, r * 3.2f, 0.35f, 34, 10, Assets.SHARD, l, false, 0, 3f);
                burst(x, y, n / 2, 10, r, 0.5f, 20, 4, Assets.STAR, Pal.WHITE, true, 0, 2f);
                decal(D_FROST, x, y, r * 0.9f, 5, l);
                break;
            case Data.FOUDRE:
                burst(x, y, n, r * 2f, r * 4f, 0.2f, 40, 8, Assets.STREAK, c, true, 0, 2f);
                fx(FX_SHOCK, x, y, 0, 0, r * 0.7f, 0.12f, l);
                break;
            case Data.EAU:
                burst(x, y, n + 4, r * 1.2f, r * 2.6f, 0.45f, 16, 5, Assets.DROP, c, false, 260, 1.5f);
                decal(D_PUDDLE, x, y, r * 0.7f, 5, c);
                break;
            case Data.TERRE:
                burst(x, y, n, r * 1.2f, r * 2.8f, 0.5f, 18, 8, Assets.CHIP, c, false, 420, 1.2f);
                decal(D_CRACK, x, y, r * 0.9f, 8, Pal.INK);
                break;
            case Data.OMBRE:
                burst(x, y, n, 20, r * 1.3f, 0.6f, r * 0.5f, r * 0.9f, Assets.PUFF, Pal.INK, false, -20, 2.2f);
                burst(x, y, n / 2, r, r * 2.4f, 0.4f, 16, 3, Assets.DOT, c, true, 0, 2.5f);
                break;
            case Data.LUMIERE:
                burst(x, y, n, r * 1.5f, r * 3f, 0.35f, 46, 10, Assets.STREAK, Pal.WHITE, true, 0, 2.5f);
                burst(x, y, n / 2, 10, r, 0.5f, 26, 4, Assets.STAR, l, true, 0, 2f);
                fx(FX_SHOCK, x, y, 0, 0, r * 0.8f, 0.14f, l);
                break;
            default:
                burst(x, y, n, r, r * 2.2f, 0.5f, 22, 6, Assets.RUNE + rnd.nextInt(8), c, true, 0, 2.5f);
                burst(x, y, n / 2, 10, r, 0.4f, 24, 4, Assets.STAR, l, true, 0, 2f);
                break;
        }
    }

    // ------------------------------------------------------------------ degats

    void hurt(Enemy e, float dmg, int elem) {
        if (e.hp <= 0) return;
        float m = dmgMul * elemMul[elem] * (buffT > 0 ? 1.3f : 1f);
        if (e.curse > 0) m *= 1.25f;
        if (elem == Data.FOUDRE && e.wet > 0) m *= 1.5f;
        if (e.freeze > 0) {
            if (relicTear) m *= 1.5f;
            if (elem == Data.TERRE) {
                m *= 2f;
                e.freeze = 0;
                burst(e.x, e.y - e.r, 6, 80, 200, 0.3f, 26, 8, Assets.SHARD, Pal.LIGHT + Data.GLACE, false, 0, 3f);
            }
        }
        if (e.elite || e.boss) m *= execMul;
        if (admin) m *= admMul;
        boolean cr = rnd.nextFloat() < crit + (elem == Data.LUMIERE ? 0.15f : 0f);
        if (cr) m *= critMul;
        float d = dmg * m;
        e.hp -= d;
        e.flash = 0.1f;
        switch (elem) {
            case Data.FEU:
                e.burn = 3f;
                e.burnDps = Math.max(e.burnDps, d * 0.2f);
                break;
            case Data.GLACE: e.slow = Math.max(e.slow, 2f); break;
            case Data.EAU: e.wet = 5f; break;
            case Data.OMBRE: e.curse = 4f; break;
            default: break;
        }
        text(e.x, e.y - e.size * 0.7f, d, cr ? Pal.GOLD : Pal.WHITE, cr);
        au.play(Audio.HIT, 0.25f);
    }

    private void dot(Enemy e, float dmg, int elem) {
        if (e.hp <= 0) return;
        float m = dmgMul * elemMul[elem] * (buffT > 0 ? 1.3f : 1f);
        if (e.curse > 0) m *= 1.25f;
        if (e.elite || e.boss) m *= execMul;
        if (admin) m *= admMul;
        e.hp -= dmg * m;
    }

    /**
     * Jugement de l'administrateur : la foudre doree tombe sur tout ce qui est a l'ecran. Les monstres meurent, un boss perd un quart de sa vie,
     * le mage est soigne. A plusieurs, ces degats partent vers l'hote comme ceux de n'importe quel sort.
     */
    boolean adminStrike() {
        if (!admin || admCd > 0 || state != RUN || down) return false;
        admCd = ADMIN_CD;
        int shown = 0, n = 0;
        for (int i = enemies.size() - 1; i >= 0; i--) {
            Enemy e = enemies.get(i);
            float dx = e.x - px, dy = e.y - py;
            if (e.hp <= 0 || dx * dx + dy * dy > 1000 * 1000) continue;
            float d = e.boss ? e.maxHp * 0.25f : e.hp + 1;
            e.hp -= d;
            e.flash = 0.2f;
            n++;
            if (e.boss) text(e.x, e.y - e.size * 0.7f, d, Pal.GOLD, true);
            if (shown < 14 && (e.boss || e.elite || n % 3 == 0)) {
                shown++;
                vfx(FF_PILLAR, e.x, e.y, e.boss ? 120 : 56, 0.55f, 2);
            }
        }
        vfx(FF_PILLAR, px, py, 150, 0.7f, 2);
        vfx(FF_SHIELD, px, py - 24, 320, 0.6f, 1);
        ffx(FF_JUDGE, px, py, 420, 0.8f);
        burst(px, py - 30, 40, 200, 700, 0.9f, 26, 4, Assets.STAR, Pal.GOLD, true, -40, 1.4f);
        flash = 0.5f;
        flashCol = 0xFFFFE9A8;
        shake = Math.max(shake, 0.5f);
        hp = maxHp;
        say("Jugement de l'administrateur !", Pal.C[Pal.GOLD]);
        au.play(Audio.LEGEND, 0.9f);
        au.play(Audio.LIGHT, 0.9f);
        return true;
    }

    void explode(float x, float y, float r, float dmg, int elem, boolean big) {
        for (int i = 0; i < enemies.size(); i++) {
            Enemy e = enemies.get(i);
            float dx = e.x - x, dy = e.y - y, rr = r + e.r;
            if (dx * dx + dy * dy < rr * rr) {
                hurt(e, dmg, elem);
                if (!e.boss) {
                    float d = (float) Math.sqrt(dx * dx + dy * dy) + 0.01f;
                    e.kx += dx / d * 90;
                    e.ky += dy / d * 90;
                }
            }
        }
        elemBurst(x, y, r, elem, big);
        vfx(FF_BOOM, x, y, r, big ? 0.5f : 0.4f, elem);
        if (big) {
            shake = Math.max(shake, 0.25f);
            breakDecor(x, y, r);
            au.play(elem == Data.FEU || elem == Data.TERRE ? Audio.BOOM : Audio.ELEM_SFX[elem], 0.7f);
        }
    }

    private void chain(float x, float y, int jumps, float dmg, float firstRange) {
        stamp++;
        chainGo(x, y, jumps, dmg, firstRange, 170, 0, false);
    }

    /** Une chaine d'eclairs (sans changer de marque : plusieurs chaines d'un meme lancer ne frappent pas les memes ennemis). */
    private void chainGo(float x, float y, int jumps, float dmg, float firstRange, float hop, float stun, boolean boom) {
        float cx = x, cy = y;
        Enemy lastHit = null;
        for (int j = 0; j < jumps; j++) {
            Enemy e = nearest(cx, cy, j == 0 ? firstRange : hop, stamp);
            if (e == null) break;
            e.mark = stamp;
            hurt(e, dmg, Data.FOUDRE);
            if (stun > 0 && !e.boss) e.stun = Math.max(e.stun, stun);
            fx(FX_BOLT, cx, cy - (j == 0 ? 24 : 0), e.x, e.y - e.r, 0, 0.16f, Pal.ELEM + Data.FOUDRE);
            burst(e.x, e.y - e.r, 3, 80, 220, 0.18f, 26, 6, Assets.STREAK, Pal.LIGHT + Data.FOUDRE, true, 0, 2f);
            cx = e.x;
            cy = e.y - e.r;
            lastHit = e;
        }
        if (boom && lastHit != null) {
            // surcharge : la derniere cible eclate en decharge
            explode(lastHit.x, lastHit.y, 95 * areaMul, dmg * 1.5f, Data.FOUDRE, false);
            vfx(FF_BOLT, lastHit.x, lastHit.y, 60, 0.3f, 0);
        }
    }

    private void hitPlayer(float dmg, int elem) {
        if (inv > 0 || state != RUN || down || (sandbox && sbGod) || (admin && admGod)) return;
        if (mp != null) dmg *= Mp.DIFF_DMG[diff];
        if (shieldUp) {
            shieldN = Math.max(0, shieldN - 1);
            shieldUp = shieldN > 0;
            inv = 0.5f;
            int lv = sp[Data.S_SHIELD], sev = spEvo[Data.S_SHIELD];
            // riposte sacree : explosion triple, plus large, qui etourdit
            float sr = Data.area(Data.S_SHIELD, lv) * areaMul * (sev == 1 ? 1.5f : 1f);
            explode(px, py, sr, Data.dmg(Data.S_SHIELD, lv) * pwDmg(Data.S_SHIELD) * (sev == 1 ? 3f : 1f), Data.LUMIERE, true);
            if (sev == 1) stunAround(px, py, sr, 1f);
            vfx(FF_SHIELD, px, py - 24, sr, 0.5f, sev);
            au.play(Audio.SHIELD);
            return;
        }
        float d = Math.max(1f, dmg - armor);
        hp -= d;
        inv = 0.55f;
        hurtFlash = 0.35f;
        shake = Math.max(shake, 0.2f);
        au.play(Audio.HURT);
        burst(px, py - 30, 6, 60, 180, 0.35f, 14, 4, Assets.DOT, Pal.RED, false, 300, 1f);
        if (hp <= 0) {
            if (revives > 0 || (sv.potions > 0 && !sandbox)) {
                if (revives > 0) revives--;
                else {
                    sv.potions--;
                    sv.save();
                }
                hp = maxHp * 0.5f;
                inv = 2.5f;
                explode(px, py, 260, 150 + 20 * level, Data.LUMIERE, true);
                say("Résurrection !", Pal.C[Pal.GOLD]);
                au.play(Audio.LEGEND);
            } else if (mp != null && mp.anyAlive()) {
                // a plusieurs : on tombe, puis on revient pres d'un equipier
                down = true;
                downT = 12f;
                hp = 0;
                say("À terre !", Pal.C[Pal.RED]);
            } else {
                finish();
            }
        }
    }

    // ------------------------------------------------------------------ partie a plusieurs

    /** Avance une partie a plusieurs : le monde continue meme pendant un choix ou la pause. */
    void tick(float dt, boolean paused) {
        if (mp == null || state == DEAD) return;
        mp.receive(this);
        if (down) {
            downT -= dt;
            if (!mp.anyAlive()) {
                finish();
                return;
            }
            if (downT <= 0) {
                Mp.Mate t = mp.firstAlive();
                down = false;
                px = t.x + 40;
                py = t.y;
                hp = maxHp * 0.5f;
                inv = 3f;
                say("De retour !", Pal.C[Pal.GOLD]);
            }
        }
        frozen = paused || state != RUN || down;
        int keep = state;
        state = RUN;
        if (frozen) {
            inv = Math.max(inv, 0.3f);
            joyX = joyY = 0;
        }
        update(dt);
        frozen = false;
        if (state == RUN) state = keep;
        mp.send(this, dt);
    }

    /** Un monstre mort chez l'hote : butin et effets ici aussi. */
    void netKill(Enemy e) {
        e.hp = 0;
        onKill(e);
    }

    void removeEnemy(int i) {
        Enemy e = enemies.get(i);
        if (e == boss) boss = null;
        int l = enemies.size() - 1;
        enemies.set(i, enemies.get(l));
        enemies.remove(l);
        if (freeE.size() < 200) freeE.add(e);
    }

    void netShot(float x, float y, float vx, float vy, float dmg, int elem) {
        if (eshots.size() > 160) return;
        EShot s = new EShot();
        s.x = x;
        s.y = y;
        s.vx = vx;
        s.vy = vy;
        s.dmg = dmg;
        s.r = 9;
        s.life = 4.5f;
        s.elem = elem;
        eshots.add(s);
    }

    void netHazard(float x, float y, float r, float delay, float dmg, int elem) {
        boolean m = muteEv;
        muteEv = true;
        hazard(x, y, r, delay, dmg, elem);
        muteEv = m;
    }

    /** Invite : les monstres suivent les positions envoyees par l'hote ; seuls les contacts et les morts sont geres ici. */
    private void guestEnemies(float dt) {
        float rm = Data.REALM_MUL[realm] * (1 + time / 300f + (time / 900f) * (time / 900f));
        float k = Math.min(1f, dt * 10f);
        for (int i = 0; i < enemies.size(); i++) {
            Enemy e = enemies.get(i);
            e.x += (e.nx - e.x) * k;
            e.y += (e.ny - e.y) * k;
            e.kx = e.ky = 0;
            if (e.dead) continue;
            e.flash -= dt;
            e.hitCd -= dt;
            e.wet -= dt;
            e.curse -= dt;
            e.slow -= dt;
            e.freeze -= dt;
            e.stun -= dt;
            if (e.burn > 0) {
                e.burn -= dt;
                e.hp -= e.burnDps * dt;
                if (e.burn <= 0) e.burnDps = 0;
            }
            if (e.hp <= 0) {
                e.dead = true;
                e.deadT = 0;
                onKill(e);
                continue;
            }
            if (!e.hostFz) e.anim += dt;
            if (e.beh == Data.B_GHOST) e.alpha = 0.6f + 0.3f * (float) Math.sin(e.anim * 2.3f);
            float dx = px - e.x, dy = py - e.y, rr = e.r + 13;
            if (inv <= 0 && !down && dx * dx + dy * dy < rr * rr) {
                hitPlayer(e.dmg * rm, Data.EN_ELEM[e.type]);
                if (e.type == 8) chill = 2f;
            }
        }
    }

    // ------------------------------------------------------------------ decors

    static int hash(int x, int y) {
        int h = x * 73856093 ^ y * 19349663;
        h ^= h >>> 13;
        h *= 0x5bd1e995;
        h ^= h >>> 15;
        return h;
    }

    static long cellKey(int cx, int cy) {
        return ((long) cx << 32) ^ (cy & 0xFFFFFFFFL);
    }

    /** Decor de la cellule : renvoie -1 (rien) ou 0/1 (modele) et remplit out = {x, y}. */
    static int decorAt(int cx, int cy, float[] out) {
        int h = hash(cx * 7 + 3, cy * 13 + 5);
        if ((h & 255) > 80 || (cx == 0 && cy == 0)) return -1;
        out[0] = cx * CELL + 40 + ((h >>> 8) & 127) * (CELL - 80) / 127f;
        out[1] = cy * CELL + 40 + ((h >>> 15) & 127) * (CELL - 80) / 127f;
        return (h >>> 22) & 1;
    }

    boolean isBroken(long key) {
        for (int i = 0; i < nBroken; i++) if (broken[i] == key) return true;
        return false;
    }

    private final float[] tmp2 = new float[2];

    private void breakDecor(float x, float y, float r) {
        int c0 = (int) Math.floor((x - r) / CELL), c1 = (int) Math.floor((x + r) / CELL);
        int r0 = (int) Math.floor((y - r) / CELL), r1 = (int) Math.floor((y + r) / CELL);
        for (int cy = r0; cy <= r1; cy++) {
            for (int cx = c0; cx <= c1; cx++) {
                if (decorAt(cx, cy, tmp2) < 0) continue;
                float dx = tmp2[0] - x, dy = tmp2[1] - y;
                long key = cellKey(cx, cy);
                if (dx * dx + dy * dy < r * r && !isBroken(key)) {
                    broken[nBroken % broken.length] = key;
                    nBroken = Math.min(nBroken + 1, broken.length);
                    burst(tmp2[0], tmp2[1] - 40, 14, 80, 300, 0.6f, 22, 8, Assets.CHIP, Pal.INK, false, 500, 1f);
                    burst(tmp2[0], tmp2[1] - 30, 5, 20, 80, 0.7f, 50, 90, Assets.PUFF, Pal.GREY, false, -20, 2f);
                    decal(D_SPLAT, tmp2[0], tmp2[1], 46, 14, Pal.INK);
                }
            }
        }
    }

    // ------------------------------------------------------------------ apparition des ennemis

    Enemy spawn(int type, float x, float y, boolean elite) {
        Enemy e = freeE.isEmpty() ? new Enemy() : freeE.remove(freeE.size() - 1);
        float[] d = Data.EN[type];
        boolean bs = Data.isBoss(type);
        // la vie des monstres monte de plus en plus vite avec le temps : une partie sans fin finit toujours par devenir tres dure
        float late = time / 720f;
        float mul = Data.REALM_MUL[realm] * (1 + time / 110f + (time / 400f) * (time / 400f) + 5f * late * late * late);
        e.type = type;
        e.x = x;
        e.y = y;
        e.maxHp = d[0] * Data.HP_UP * (bs ? Data.REALM_MUL[realm] * (1 + bossCount * 0.9f) * (1 + time / 400f + late * late * late) : mul) * (elite ? 6f : 1f);
        if (mp != null && mp.host) e.maxHp *= Mp.DIFF_HP[diff] * (1 + (bs ? 0.9f : 0.5f) * (mp.count() - 1));
        e.hp = e.last = e.maxHp;
        e.id = mp != null && mp.host ? mp.newId(e) : 0;
        e.dead = e.hostFz = false;
        e.seen = 0;
        e.deadT = 0;
        e.nx = x;
        e.ny = y;
        e.spd = d[1] * rf(0.92f, 1.08f);
        e.dmg = d[2] * (elite ? 1.5f : 1f);
        e.r = d[3] * (elite ? 1.3f : 1f);
        e.beh = (int) d[5];
        e.size = d[6] * (elite ? 1.35f : 1f);
        e.flying = d[7] > 0;
        e.elite = elite;
        e.boss = bs;
        e.slow = e.freeze = e.stun = e.burn = e.burnDps = e.wet = e.curse = e.flash = e.hitCd = e.kx = e.ky = e.st = 0;
        e.zap = 0;
        e.anim = rnd.nextFloat() * 2;
        e.cd = rf(1f, 2.5f);
        e.state = e.phase = e.pat = e.mark = 0;
        e.alpha = 1;
        e.flip = false;
        enemies.add(e);
        return e;
    }

    private void spawnRing(int type, boolean elite) {
        double a = rnd.nextDouble() * Math.PI * 2;
        float d = (float) Math.hypot(viewW, viewH) / 2f + 50;
        spawn(type, px + (float) Math.cos(a) * d, py + (float) Math.sin(a) * d, elite);
    }

    private int unlocked() {
        int n = 0;
        for (int i = 0; i < Data.ROSTER_T.length; i++) if (time >= Data.ROSTER_T[i]) n = i + 1;
        return n;
    }

    private int pickType() {
        int n = unlocked();
        int k = n - 1 - (int) (Math.abs(rnd.nextGaussian()) * 1.6);
        if (rnd.nextInt(4) == 0) k = rnd.nextInt(n);
        return Data.ROSTER[realm][Math.max(0, Math.min(n - 1, k))];
    }

    private void spawning(float dt) {
        // arene : tant que le boss est la (entree et combat), aucun renfort n'arrive et aucun evenement ne se declenche
        boolean duel = arena == 1 || arena == 2;
        if (sandbox && sbNoSpawn) {
            // monstres coupes : seul un boss appele a la main peut encore venir
            if (!sbCall) return;
            spawnT = Math.max(spawnT, 0.5f);
        }
        if (duel) spawnT = Math.max(spawnT, 0.5f);
        spawnT -= dt;
        int cap = Math.min(320, 50 + (int) (time * 0.9f));
        if (spawnT <= 0) {
            float iv = Math.max(0.3f, 0.9f - time / 450f);
            if (boss != null) iv *= 1.8f;
            if (arena == 3) iv *= 0.4f;
            if (night > 0.5f) iv *= 0.85f;
            spawnT = iv;
            int n = 1 + (int) (time / 150f);
            if (mp != null) {
                // plus de joueurs : plus de monstres a la fois, et un plafond plus haut
                int c = mp.count();
                n = Math.max(1, Math.round(n * (1 + 0.6f * (c - 1)) * Mp.DIFF_N[diff]));
                cap = Math.min(260, (int) (cap * (1 + 0.35f * (c - 1))));
            }
            for (int i = 0; i < n && enemies.size() < cap; i++) spawnRing(pickType(), false);
        }
        if (time >= bossNext && boss == null && arena == 0) {
            bossNext += Data.BOSS_TIME;
            sbCall = false;
            double a = rnd.nextDouble() * Math.PI * 2;
            float bd = mp == null ? 420 : 520;
            boss = spawn(Data.REALM_BOSS[realm], px + (float) Math.cos(a) * bd, py + (float) Math.sin(a) * bd, false);
            boss.cd = 2.5f;
            if (mp == null) {
                // l'arene se referme autour du joueur ; le boss surgit, immobile le temps de son entree
                arena = 1;
                arenaX = px;
                arenaY = py;
                arenaT = 1.8f;
                arenaR = 1500;
                boss.stun = 1.8f;
                boss.cd = 3.6f;
                flash = 0.5f;
                flashCol = 0xFFFF4050;
                for (int k = 0; k < 3; k++) burst(boss.x, boss.y - 40, 26, 120, 520, 0.7f, 30, 6, Assets.DOT, Pal.INK, false, 0, 1.6f);
            }
            say(Data.ENEMY[boss.type] + " approche !", Pal.C[Pal.RED]);
            au.play(Audio.BOSS, 1f);
            shake = 0.5f;
        }
        if (!duel && arena != 3) eventT -= dt;
        if (eventT <= 0) {
            eventT = 42 + rnd.nextFloat() * 10;
            event();
        }
    }

    private void event() {
        int r = rnd.nextInt(100);
        if (r < 30) {
            int n = 22 + (int) (time / 9f);
            int type = Data.ROSTER[realm][Math.min(unlocked() - 1, rnd.nextInt(2))];
            float d = (float) Math.hypot(viewW, viewH) / 2f + 40;
            for (int i = 0; i < n && enemies.size() < 360; i++) {
                double a = i * Math.PI * 2 / n;
                spawn(type, px + (float) Math.cos(a) * d, py + (float) Math.sin(a) * d, false);
            }
            say("Une horde approche !", Pal.C[Pal.RED]);
            au.play(Audio.BOSS, 0.5f);
        } else if (r < 50) {
            spawnRing(Data.ROSTER[realm][unlocked() - 1], true);
            say("Un élite rôde...", Pal.C[Pal.GOLD]);
        } else if (r < 68 && !shrineOn) {
            double a = rnd.nextDouble() * Math.PI * 2;
            shrineOn = true;
            shrineX = px + (float) Math.cos(a) * 430;
            shrineY = py + (float) Math.sin(a) * 430;
            shrineT = 40;
            shrineHold = 0;
            say("Un sanctuaire est apparu", Data.REALM_ACCENT[realm]);
            au.play(Audio.LIGHT);
        } else if (r < 84) {
            double a = rnd.nextDouble() * Math.PI * 2;
            pick(PK_CHEST, px + (float) Math.cos(a) * 400, py + (float) Math.sin(a) * 400, 1);
            say("Un coffre est apparu !", Pal.C[Pal.GOLD]);
            au.play(Audio.COIN);
        } else {
            for (int i = 0; i < 10; i++) {
                double a = rnd.nextDouble() * Math.PI * 2;
                float d = rf(0, 300);
                hazard(px + (float) Math.cos(a) * d, py + (float) Math.sin(a) * d, 80, 0.9f + i * 0.45f, 18 * Data.REALM_MUL[realm], Data.FEU);
            }
            say("Pluie de météores !", Pal.C[Pal.ELEM + Data.FEU]);
        }
    }

    void hazard(float x, float y, float r, float delay, float dmg, int elem) {
        Hazard h = new Hazard();
        h.x = x;
        h.y = y;
        h.r = r;
        h.delay = h.max = delay;
        h.dmg = dmg;
        h.elem = elem;
        hazards.add(h);
        if (mp != null && mp.host && !muteEv) mp.evHazard(h);
    }

    void pick(int type, float x, float y, float val) {
        if (type == PK_XP && picks.size() > 380) {
            Pick p = picks.get(rnd.nextInt(picks.size()));
            if (p.type == PK_XP) {
                p.val += val;
                return;
            }
        }
        Pick p = new Pick();
        p.type = type;
        p.x = x;
        p.y = y;
        p.val = val;
        double a = rnd.nextDouble() * Math.PI * 2;
        p.vx = (float) Math.cos(a) * 60;
        p.vy = (float) Math.sin(a) * 60;
        picks.add(p);
    }

    // ------------------------------------------------------------------ sorts

    private Shot shot(int kind, int spell, double a, float spd, float dmg, float r, float life) {
        Shot s = new Shot();
        s.kind = kind;
        s.spell = spell;
        s.elem = Data.SPELL_ELEM[spell];
        s.x = px;
        s.y = py - 26;
        s.vx = (float) Math.cos(a) * spd;
        s.vy = (float) Math.sin(a) * spd;
        s.dmg = dmg;
        s.r = r;
        s.life = life;
        shots.add(s);
        return s;
    }

    private void zone(int kind, int elem, float x, float y, float r, float life, float dps) {
        Zone z = new Zone();
        z.kind = kind;
        z.elem = elem;
        z.x = x;
        z.y = y;
        z.r = r;
        z.life = z.max = life;
        z.dps = dps;
        zones.add(z);
    }

    private Strike strike(int kind, int spell, float x, float y, float r, float delay, float dmg) {
        Strike s = new Strike();
        s.kind = kind;
        s.spell = spell;
        s.elem = Data.SPELL_ELEM[spell];
        s.x = x;
        s.y = y;
        s.r = r;
        s.delay = s.max = delay;
        s.dmg = dmg;
        strikes.add(s);
        return s;
    }

    private void cast(float dt) {
        for (int s = 0; s < Data.N_SPELL; s++) {
            int lv = sp[s];
            if (lv <= 0 || s == Data.S_BOULDER || s == Data.S_SHIELD || s == Data.F_BLIZZARD || s == Data.F_AVALANCHE) continue;
            cd[s] -= dt;
            if (cd[s] > 0) continue;
            if (castSpell(s, lv)) cd[s] = Data.cd(s, lv) * cdMul * pwCd(s) * Data.evoCd(s, ev(s));
            else cd[s] = 0.25f;
        }
        int sl = sp[Data.S_SHIELD];
        if (sl > 0) {
            int sev = spEvo[Data.S_SHIELD];
            if (shieldN < (sev == 2 ? 2 : 1)) {
                shieldCd -= dt;
                if (shieldCd <= 0) {
                    shieldN++;
                    shieldUp = true;
                    shieldCd = Data.cd(Data.S_SHIELD, sl) * cdMul * pwCd(Data.S_SHIELD) * Data.evoCd(Data.S_SHIELD, sev);
                    au.play(Audio.SHIELD, 0.5f);
                }
            }
            if (sev == 3 && shieldUp) {
                // aura benie : tant que le bouclier tient, il brule ce qui approche et soigne le mage
                float ar = 115 * areaMul, tick = Data.dmg(Data.S_SHIELD, sl) * pwDmg(Data.S_SHIELD) * 0.6f * dt;
                for (int i = 0; i < enemies.size(); i++) {
                    Enemy e = enemies.get(i);
                    float dx = e.x - px, dy = e.y - py, rr = ar + e.r;
                    if (dx * dx + dy * dy < rr * rr) dot(e, tick, Data.LUMIERE);
                }
                hp = Math.min(maxHp, hp + 1.5f * dt);
            }
        } else {
            shieldUp = false;
            shieldN = 0;
        }
        if (admCd > 0) admCd -= dt;
        for (int i = later.size() - 1; i >= 0; i--) {
            float[] l = later.get(i);
            l[0] -= dt;
            if (l[0] > 0) continue;
            later.remove(i);
            if (l[1] == 1) {
                nova(px, py, l[3], l[4], l[5], false);
                au.play(Audio.ICE, 0.6f);
            } else if (l[1] == 2) {
                tide(l[2], l[3], l[4], -240, false);
                au.play(Audio.WATER, 0.5f);
            } else quake(px, py, l[3], l[4], l[5], false);
        }
    }

    /** Eveil d'un sort de base (0 = aucun). */
    int ev(int s) {
        return s < Data.N_BASE ? spEvo[s] : 0;
    }

    private void stunAround(float x, float y, float r, float t) {
        for (int i = 0; i < enemies.size(); i++) {
            Enemy e = enemies.get(i);
            float dx = e.x - x, dy = e.y - y, rr = r + e.r;
            if (dx * dx + dy * dy < rr * rr && !e.boss) e.stun = Math.max(e.stun, t);
        }
    }

    /** Onde de givre autour d'un point. Brise-glace : les ennemis deja geles encaissent le triple et se liberent. */
    private void nova(float x, float y, float r, float dmg, float dur, boolean shatter) {
        for (int i = 0; i < enemies.size(); i++) {
            Enemy e = enemies.get(i);
            float dx = e.x - x, dy = e.y - y, rr = r + e.r;
            if (dx * dx + dy * dy >= rr * rr) continue;
            if (shatter && e.freeze > 0) {
                e.freeze = 0;
                hurt(e, dmg * 3f, Data.GLACE);
                burst(e.x, e.y - e.r, 7, 90, 240, 0.35f, 28, 8, Assets.SHARD, Pal.LIGHT + Data.GLACE, false, 0, 3f);
                vfx(FF_BOOM, e.x, e.y - e.r, 44, 0.35f, Data.GLACE);
            } else {
                hurt(e, dmg, Data.GLACE);
                e.freeze = Math.max(e.freeze, e.boss ? dur * 0.3f : dur);
            }
        }
        vfx(FF_NOVA, x, y, r, 0.6f, 0);
        elemBurst(x, y, r * 0.6f, Data.GLACE, true);
    }

    /** Lame d'eau : en cone vers l'angle a, ou tout autour. Une poussee negative ramene les ennemis vers le mage (ressac). */
    private void tide(double a, float reach, float dmg, float knock, boolean full) {
        float ca = (float) Math.cos(a), sa = (float) Math.sin(a);
        for (int i = 0; i < enemies.size(); i++) {
            Enemy e = enemies.get(i);
            float dx = e.x - px, dy = e.y - py, d = (float) Math.sqrt(dx * dx + dy * dy) + 0.01f;
            if (d < reach + e.r && (full || (dx * ca + dy * sa) / d > 0.55f)) {
                hurt(e, dmg, Data.EAU);
                if (knock < 0) e.slow = Math.max(e.slow, 1.5f);
                if (!e.boss) {
                    e.kx += dx / d * knock;
                    e.ky += dy / d * knock;
                }
            }
        }
        vfxA(FF_TIDE, px, py - 20, reach, 0.5f, (float) a, full ? 1 : knock < 0 ? 2 : 0);
        int drops = full ? 20 : 10;
        for (int i = 0; i < drops; i++) {
            double b = full ? rnd.nextDouble() * Math.PI * 2 : a + rf(-0.9f, 0.9f);
            int k = ps.spawn(px, py - 20, (float) Math.cos(b) * rf(200, 520), (float) Math.sin(b) * rf(200, 520), 0.5f, 16, 4, Assets.DROP, Pal.LIGHT + Data.EAU, false);
            if (k >= 0) ps.drag[k] = 2f;
        }
    }

    /** Secousse autour d'un point : etourdit les ennemis au sol (et ceux qui volent avec la Faille beante). */
    private void quake(float x, float y, float r, float dmg, float stun, boolean air) {
        for (int i = 0; i < enemies.size(); i++) {
            Enemy e = enemies.get(i);
            float dx = e.x - x, dy = e.y - y, rr = r + e.r;
            if (dx * dx + dy * dy < rr * rr && (air || !e.flying)) {
                hurt(e, dmg, Data.TERRE);
                e.stun = Math.max(e.stun, e.boss ? stun * 0.3f : stun);
            }
        }
        vfx(FF_QUAKE, x, y, r, 0.7f, air ? 1 : 0);
        decal(D_CRACK, x, y, r * 0.9f, 8, Pal.INK);
        burst(x, y, 16, r * 1.2f, r * 2.6f, 0.5f, 20, 8, Assets.CHIP, Pal.ELEM + Data.TERRE, false, 300, 1.5f);
        breakDecor(x, y, r);
        shake = Math.max(shake, 0.35f);
        au.play(Audio.QUAKE, 0.8f);
    }

    private boolean castSpell(int s, int lv) {
        float dmg = Data.dmg(s, lv) * pwDmg(s), area = Data.area(s, lv) * areaMul, dur = Data.dur(s, lv) * durMul;
        int n = Data.cnt(s, lv);
        int el = Data.SPELL_ELEM[s], ev = ev(s);
        switch (s) {
            case Data.S_MISSILE: {
                Enemy e = nearest(px, py, 430, 0);
                if (e == null) return false;
                n += projBonus;
                double a = Math.atan2(e.y - e.r - (py - 26), e.x - px);
                if (ev == 2) {
                    // orbe perforant : un gros orbe pour deux projectiles, tout droit a travers la foule
                    int orbs = Math.max(1, (n + 1) / 2);
                    for (int j = 0; j < orbs; j++) {
                        Shot sh = shot(0, s, a + (j - (orbs - 1) / 2f) * 0.32, 400, dmg * 1.4f, 16, 1.5f);
                        sh.pierce = 3;
                        sh.look = 2;
                    }
                } else {
                    if (ev == 1) n *= 2;
                    for (int j = 0; j < n; j++) {
                        Shot sh = shot(0, s, a + (j - (n - 1) / 2f) * (ev == 1 ? 0.2 : 0.3), 520, dmg * (ev == 1 ? 0.8f : 1f), 7, 1.1f);
                        sh.homing = true;
                        sh.look = ev;
                        if (ev == 3) sh.explode = 58 * areaMul;
                    }
                }
                au.play(Audio.ARCANE, 0.35f);
                return true;
            }
            case Data.S_FIREBALL: {
                Enemy e = nearest(px, py, 460, 0);
                if (e == null) return false;
                n += projBonus;
                double a = Math.atan2(e.y - e.r - (py - 26), e.x - px);
                if (ev == 2) {
                    // comete : une seule boule geante qui traverse la foule et explose trois fois
                    Shot sh = shot(1, s, a, 300, dmg * (1.6f + 0.4f * projBonus), 17, 2.2f);
                    sh.explode = area * 1.5f;
                    sh.pierce = 2;
                    sh.look = 2;
                } else {
                    if (ev == 3) n = n * 2 + 1;
                    for (int j = 0; j < n; j++) {
                        Shot sh = shot(1, s, a + (j - (n - 1) / 2f) * (ev == 3 ? 0.2 : 0.28), ev == 3 ? 380 : 330, dmg * (ev == 3 ? 0.8f : 1f), ev == 3 ? 7 : 9, 1.6f);
                        sh.explode = area * (ev == 3 ? 0.85f : 1f);
                        sh.look = ev;
                    }
                }
                au.play(Audio.FIRE, 0.6f);
                return true;
            }
            case Data.S_METEOR: {
                if (enemies.isEmpty()) return false;
                if (ev == 2) {
                    // asteroide : un seul rocher colossal, long a tomber
                    Enemy e = randomEnemy(520);
                    if (e == null) return false;
                    Strike k = strike(K_METEOR, s, e.x, e.y, area * 1.9f, 1.15f, dmg * 3.5f);
                    k.stun = 1.2f;
                    k.look = 2;
                    return true;
                }
                if (ev == 1) n *= 3;
                for (int j = 0; j < n; j++) {
                    Enemy e = randomEnemy(520);
                    if (e == null) return j > 0;
                    Strike k = strike(K_METEOR, s, e.x + rf(-20, 20), e.y + rf(-20, 20), area * (ev == 1 ? 0.7f : 1f), ev == 1 ? 0.5f + j * 0.09f : 0.8f + j * 0.15f,
                            dmg * (ev == 1 ? 0.7f : 1f));
                    k.look = ev;
                }
                return true;
            }
            case Data.S_SHARDS: {
                Enemy e = nearest(px, py, 420, 0);
                if (e == null) return false;
                n += projBonus;
                double a = Math.atan2(e.y - e.r - (py - 26), e.x - px);
                if (ev == 2) {
                    // javelot polaire : tous les pics en un seul, qui traverse tout et gele
                    Shot sh = shot(2, s, a, 640, dmg * n, 15, 1.2f);
                    sh.pierce = 99;
                    sh.look = 2;
                } else if (ev == 1) {
                    // rosace de givre : trois fois plus de pics, tout autour du mage
                    int m = n * 3;
                    for (int j = 0; j < m; j++) shot(2, s, a + j * Math.PI * 2 / m, 480, dmg, 6, 0.9f).pierce = 2;
                } else {
                    for (int j = 0; j < n; j++) {
                        Shot sh = shot(2, s, a + (j - (n - 1) / 2f) * 0.16f, 480, dmg, 6, 0.9f);
                        sh.pierce = ev == 3 ? 0 : 2;
                        sh.look = ev;
                    }
                }
                au.play(Audio.ICE, 0.4f);
                return true;
            }
            case Data.S_NOVA: {
                if (nearest(px, py, area + 40, 0) == null) return false;
                nova(px, py, area, dmg, dur * (ev == 1 ? 2f : ev == 3 ? 1.4f : 1f), ev == 3);
                // hiver eternel : le sol reste gele et ralentit ; double onde : une seconde onde, plus large
                if (ev == 1) zone(Z_FROST, el, px, py, area, 4f * durMul, dmg * 0.3f);
                if (ev == 2) later.add(new float[]{0.45f, 1, 0, area * 1.5f, dmg * 0.7f, dur});
                au.play(Audio.ICE, 0.8f);
                return true;
            }
            case Data.S_CHAIN: {
                if (nearest(px, py, 360, 0) == null) return false;
                stamp++;
                if (ev == 2) {
                    // trident : trois chaines partent vers trois cibles differentes
                    int each = Math.max(2, Math.round(n * 0.7f));
                    for (int q = 0; q < 3; q++) chainGo(px, py, each, dmg, 360, 170, 0, false);
                } else chainGo(px, py, ev == 1 ? n * 2 : n, dmg, 360, ev == 1 ? 260 : 170, ev == 3 ? 0.5f : 0, ev == 3);
                au.play(Audio.ZAP, 0.6f);
                return true;
            }
            case Data.S_STORM: {
                if (enemies.isEmpty()) return false;
                if (ev == 2) {
                    // foudre de titan : tous les eclairs en un seul, sur l'ennemi le plus coriace
                    Enemy best = null;
                    for (int i = 0; i < enemies.size(); i++) {
                        Enemy e = enemies.get(i);
                        float dx = e.x - px, dy = e.y - py;
                        if (e.hp > 0 && dx * dx + dy * dy < 440 * 440 && (best == null || e.hp > best.hp)) best = e;
                    }
                    if (best == null) return false;
                    Strike k = strike(K_BOLT, s, best.x, best.y, area * 2.2f, 0.12f, dmg * n * 0.9f);
                    k.stun = 1f;
                    k.look = 2;
                    return true;
                }
                if (ev == 1) n *= 2;
                boolean any = false;
                for (int j = 0; j < n; j++) {
                    Enemy e = randomEnemy(440);
                    if (e == null) break;
                    Strike k = strike(K_BOLT, s, e.x, e.y, area, 0.05f + j * (ev == 1 ? 0.05f : 0.08f), dmg * (ev == 1 ? 0.85f : 1f));
                    k.stun = 0.3f;
                    k.look = ev;
                    any = true;
                }
                return any;
            }
            case Data.S_WAVE: {
                float reach = area * (ev == 1 ? 0.85f : ev == 2 ? 1.5f : 1f);
                Enemy t = nearest(px, py, reach, 0);
                if (t == null) return false;
                double a = Math.atan2(t.y - py, t.x - px);
                tide(a, reach, dmg * (ev == 2 ? 1.6f : 1f), ev == 2 ? 600 : 300, ev == 1);
                // ressac : la vague revient et ramene les ennemis
                if (ev == 3) later.add(new float[]{0.5f, 2, (float) a, reach, dmg * 0.8f, 0});
                au.play(Audio.WATER, 0.7f);
                return true;
            }
            case Data.S_WHIRL: {
                boolean any = false;
                if (ev == 1) n = 1;
                else if (ev == 2) n += 2;
                for (int j = 0; j < n; j++) {
                    Enemy e = j == 0 ? nearest(px, py, 400, 0) : randomEnemy(400);
                    if (e == null) break;
                    zone(Z_WHIRL, el, e.x, e.y, area * (ev == 1 ? 1.9f : 1f), dur * (ev == 2 ? 0.8f : 1f), dmg * (ev == 1 ? 1.5f : 1f));
                    Zone z = zones.get(zones.size() - 1);
                    z.pull = ev == 1 ? 170 : 95;
                    z.look = ev;
                    // abysse : le tourbillon implose en se refermant
                    if (ev == 3) z.implode = dmg * 6f;
                    any = true;
                }
                if (any) au.play(Audio.WATER, 0.6f);
                return any;
            }
            case Data.S_QUAKE: {
                float qr = area * (ev == 2 ? 1.4f : 1f);
                if (nearest(px, py, qr + 30, 0) == null) return false;
                quake(px, py, qr, dmg, dur * (ev == 2 ? 2f : 1f), ev == 2);
                if (ev == 1) {
                    // repliques : deux secousses de plus, de plus en plus larges
                    later.add(new float[]{0.45f, 3, 0, qr * 1.3f, dmg * 0.4f, dur});
                    later.add(new float[]{0.9f, 3, 0, qr * 1.6f, dmg * 0.4f, dur});
                } else if (ev == 3) {
                    // pics de pierre : des pointes jaillissent sous les huit ennemis les plus proches, meme loin
                    stamp++;
                    for (int j = 0; j < 8; j++) {
                        Enemy e = nearest(px, py, 460, stamp);
                        if (e == null) break;
                        e.mark = stamp;
                        Strike k = strike(K_SPIKE, s, e.x, e.y, 46, 0.15f + j * 0.06f, dmg * 1.2f);
                        k.stun = 0.5f;
                        k.quiet = true;
                    }
                }
                return true;
            }
            case Data.S_PORTAL: {
                if (ev == 1) n = 1;
                else if (ev == 2) n += 2;
                for (int j = 0; j < n; j++) {
                    double a = rnd.nextDouble() * Math.PI * 2;
                    float d = rf(70, 150);
                    zone(Z_PORTAL, el, px + (float) Math.cos(a) * d, py + (float) Math.sin(a) * d * 0.7f, 34, dur * (ev == 3 ? 0.8f : 1f), dmg * (ev == 1 ? 1.3f : 1f));
                    Zone z = zones.get(zones.size() - 1);
                    z.look = ev;
                    if (ev == 3) {
                        // portail devorant : il aspire, puis explose en se refermant
                        z.reach = 130 * areaMul;
                        z.pull = 80;
                        z.implode = dmg * 4f;
                    }
                }
                au.play(Audio.SHADOW, 0.6f);
                return true;
            }
            case Data.S_MIASMA: {
                zone(Z_MIASMA, el, px, py, area * (ev == 2 ? 1.45f : ev == 3 ? 0.85f : 1f), dur, dmg * (ev == 3 ? 2.2f : 1f));
                zones.get(zones.size() - 1).look = ev;
                au.play(Audio.SHADOW, 0.35f);
                return true;
            }
            case Data.S_BEAM: {
                if (enemies.isEmpty()) return false;
                stamp++;
                boolean any = false;
                if (ev == 1) n *= 2;
                for (int j = 0; j < n; j++) {
                    Enemy best = null;
                    for (int i = 0; i < enemies.size(); i++) {
                        Enemy e = enemies.get(i);
                        float dx = e.x - px, dy = e.y - py;
                        if (e.mark != stamp && e.hp > 0 && dx * dx + dy * dy < 480 * 480 && (best == null || e.hp > best.hp)) best = e;
                    }
                    if (best == null) break;
                    best.mark = stamp;
                    strike(K_BEAM, s, best.x, best.y, area * (ev == 2 ? 1.8f : 1f), 0.25f + j * (ev == 1 ? 0.06f : 0.1f), dmg * (ev == 1 ? 0.8f : 1f)).look = ev;
                    any = true;
                }
                return any;
            }
            case Data.S_SINGULARITY: {
                Enemy e = nearest(px, py, 400, 0);
                if (e == null) return false;
                for (int j = 0; j < (ev == 3 ? 2 : 1); j++) {
                    Enemy t = j == 0 ? e : randomEnemy(400);
                    if (t == null) break;
                    zone(Z_SING, el, t.x + (j > 0 ? rf(-50, 50) : 0), t.y, area * (ev == 1 ? 1.6f : 1f), dur, 5);
                    Zone z = zones.get(zones.size() - 1);
                    z.pull = ev == 1 ? 240 : 150;
                    z.implode = dmg * (ev == 2 ? 2.4f : ev == 3 ? 0.75f : 1f);
                    z.look = ev;
                }
                au.play(Audio.ARCANE, 0.7f);
                return true;
            }
            case Data.F_PLASMA: {
                // deux lances de plasma (feu et foudre) : elles explosent au premier contact et l'eclair saute d'ennemi en ennemi
                Enemy e = nearest(px, py, 560, 0);
                if (e == null) return false;
                int lances = 2 + Math.min(2, projBonus);
                double a = Math.atan2(e.y - e.r - (py - 26), e.x - px);
                for (int j = 0; j < lances; j++) shot(4, s, a + (j - (lances - 1) / 2f) * 0.2, 640, dmg * fs(), 13, 1.3f).explode = area;
                au.play(Audio.FIRE, 0.8f);
                return true;
            }
            case Data.F_ERUPTION: {
                if (enemies.isEmpty()) return false;
                for (int j = 0; j < 6; j++) {
                    Enemy e = randomEnemy(460);
                    if (e == null) break;
                    strike(K_GEYSER, s, e.x + rf(-30, 30), e.y + rf(-30, 30), area, 0.5f + j * 0.12f, dmg * fs());
                }
                return true;
            }
            case Data.F_BLACKHOLE: {
                Enemy e = nearest(px, py, 420, 0);
                if (e == null) return false;
                zone(Z_HOLE, el, e.x, e.y, area, dur, 40 * fs());
                Zone z = zones.get(zones.size() - 1);
                z.pull = 220;
                z.implode = dmg * fs();
                au.play(Audio.SHADOW, 1f);
                return true;
            }
            case Data.F_JUDGMENT: {
                if (enemies.isEmpty()) return false;
                for (int j = 0; j < 8; j++) {
                    Enemy e = randomEnemy(480);
                    if (e == null) break;
                    strike(K_BEAM, s, e.x, e.y, area, 0.2f + j * 0.07f, dmg * fs());
                }
                au.play(Audio.LIGHT, 0.9f);
                return true;
            }
            default:
                return true;
        }
    }

    private void updateShots(float dt) {
        for (int i = shots.size() - 1; i >= 0; i--) {
            Shot s = shots.get(i);
            if (s.homing) {
                Enemy e = nearest(s.x, s.y, 220, 0);
                if (e != null) {
                    float dx = e.x - s.x, dy = e.y - e.r - s.y, d = (float) Math.sqrt(dx * dx + dy * dy) + 0.01f;
                    float v = (float) Math.sqrt(s.vx * s.vx + s.vy * s.vy);
                    s.vx += dx / d * 1700 * dt;
                    s.vy += dy / d * 1700 * dt;
                    float v2 = (float) Math.sqrt(s.vx * s.vx + s.vy * s.vy) + 0.01f;
                    s.vx *= v / v2;
                    s.vy *= v / v2;
                }
            }
            s.x += s.vx * dt;
            s.y += s.vy * dt;
            s.life -= dt;
            s.trail -= dt;
            if (s.trail <= 0) {
                s.trail = 0.035f;
                int k;
                if (s.kind == 1) k = ps.spawn(s.x, s.y, rf(-20, 20), rf(-20, 20), 0.3f, 22, 4, Assets.FLAME + rnd.nextInt(2), Pal.ELEM + Data.FEU, false);
                else if (s.kind == 5) k = ps.spawn(s.x, s.y, 0, 0, 0.3f, 16, 2, Assets.DOT, Pal.ELEM + Data.OMBRE, false);
                else if (s.kind == 3) k = ps.spawn(s.x, s.y, 0, 0, 0.25f, 12, 2, Assets.STAR, Pal.LIGHT + Data.LUMIERE, true);
                else if (s.kind == 2 && s.look == 2) k = ps.spawn(s.x + rf(-8, 8), s.y + rf(-8, 8), 0, 0, 0.4f, 22, 4, Assets.STAR, Pal.WHITE, true);
                else if (s.kind == 0) k = ps.spawn(s.x, s.y, 0, 0, 0.22f, 12, 2, Assets.DOT, Pal.LIGHT + Data.ARCANE, true);
                else k = -1;
                if (k >= 0) ps.rot[k] = rnd.nextFloat() * 360;
            }
            boolean dead = s.life <= 0;
            s.wait -= dt;
            for (int j = 0; j < enemies.size() && !dead && s.wait <= 0; j++) {
                Enemy e = enemies.get(j);
                if (e.hp <= 0 || e == s.last) continue;
                float dx = e.x - s.x, dy = e.y - e.r * 0.8f - s.y, rr = e.r + s.r;
                if (dx * dx + dy * dy < rr * rr) {
                    if (s.explode > 0) {
                        explode(s.x, s.y, s.explode, s.dmg, s.elem, s.spell != Data.S_MISSILE);
                        if (s.spell == Data.S_FIREBALL) {
                            // brasier : le sol brule plus large, deux fois plus longtemps et deux fois plus fort
                            boolean bra = s.look == 1;
                            if (sp[Data.S_FIREBALL] >= 3) zone(Z_BURN, Data.FEU, s.x, s.y, s.explode * (bra ? 1.1f : 0.75f), (bra ? 5f : 2.5f) * durMul, s.dmg * (bra ? 0.6f : 0.3f));
                        }
                        if (s.spell == Data.F_PLASMA) {
                            chain(s.x, s.y, 5, s.dmg * 0.6f, 230);
                            ffx(FF_PLASMA, s.x, s.y, s.explode, 0.45f);
                        }
                        // la comete continue sa route et explose encore
                        if (s.pierce-- > 0) {
                            s.last = e;
                            s.wait = 0.16f;
                        } else dead = true;
                    } else {
                        hurt(e, s.dmg, s.elem);
                        if (s.star) xhit(0, e);
                        burst(s.x, s.y, 3, 40, 160, 0.25f, 14, 3, s.kind == 2 ? Assets.SHARD : Assets.STAR, Pal.LIGHT + s.elem, s.kind != 2, 0, 3f);
                        vfx(FF_BOOM, s.x, s.y, 20 + s.r, 0.26f, s.elem);
                        s.last = e;
                        if (s.spell == Data.S_SHARDS && s.look == 2) e.freeze = Math.max(e.freeze, e.boss ? 0.3f : 1f);
                        if (s.spell == Data.S_SHARDS && s.look == 3 && !s.frag) {
                            // eclats ricochants : le pic se brise en trois fragments qui repartent
                            double base = Math.atan2(s.vy, s.vx);
                            for (int q = -1; q <= 1; q++) {
                                Shot f = shot(2, Data.S_SHARDS, base + q * 0.6 + rf(-0.1f, 0.1f), 460, s.dmg * 0.6f, 5, 0.6f);
                                f.x = s.x;
                                f.y = s.y;
                                f.pierce = 1;
                                f.frag = true;
                                f.look = 3;
                                f.last = e;
                            }
                        }
                        if (--s.pierce < 0) dead = true;
                    }
                }
            }
            if (dead) shots.remove(i);
        }
    }

    private void updateZones(float dt) {
        for (int i = zones.size() - 1; i >= 0; i--) {
            Zone z = zones.get(i);
            z.life -= dt;
            z.t += dt;
            if (z.kind == Z_PORTAL) {
                z.tick -= dt;
                if (z.tick <= 0) {
                    // portail beant : un seul portail, deux fois plus rapide, dont les tirs traversent
                    z.tick = z.look == 1 ? 0.2f : 0.45f;
                    Enemy e = nearest(z.x, z.y, 380, 0);
                    if (e != null) {
                        Shot s = shot(5, Data.S_PORTAL, Math.atan2(e.y - e.r - z.y + 20, e.x - z.x), 420, z.dps, 7, 1.2f);
                        s.x = z.x;
                        s.y = z.y - 20;
                        if (z.look == 1) s.pierce = 2;
                    }
                }
                if (z.reach > 0) {
                    for (int j = 0; j < enemies.size(); j++) {
                        Enemy e = enemies.get(j);
                        float dx = z.x - e.x, dy = z.y - e.y, rr = z.reach + e.r, d2 = dx * dx + dy * dy;
                        if (d2 > rr * rr) continue;
                        e.curse = 4f;
                        if (!e.boss) {
                            float d = (float) Math.sqrt(d2) + 0.01f, mv = Math.min(d, z.pull * dt * (e.elite ? 0.5f : 1f));
                            e.x += dx / d * mv;
                            e.y += dy / d * mv;
                        }
                    }
                }
            } else {
                float tick = z.dps * dt;
                for (int j = 0; j < enemies.size(); j++) {
                    Enemy e = enemies.get(j);
                    float dx = z.x - e.x, dy = z.y - e.y, rr = z.r + e.r;
                    float d2 = dx * dx + dy * dy;
                    if (d2 > rr * rr) continue;
                    dot(e, tick, z.elem);
                    if (z.elem == Data.EAU) e.wet = 5f;
                    else if (z.elem == Data.GLACE) e.slow = Math.max(e.slow, 0.6f);
                    else if (z.elem == Data.OMBRE) {
                        e.curse = 4f;
                        if (z.kind == Z_MIASMA && z.look == 2) e.slow = Math.max(e.slow, 0.4f);
                    }
                    else if (z.elem == Data.FEU && e.burn <= 0) {
                        e.burn = 2f;
                        e.burnDps = Math.max(e.burnDps, z.dps * 0.5f);
                    }
                    if (z.pull > 0 && !e.boss) {
                        float d = (float) Math.sqrt(d2) + 0.01f;
                        float mv = Math.min(d, z.pull * dt * (e.elite ? 0.5f : 1f));
                        e.x += dx / d * mv;
                        e.y += dy / d * mv;
                    }
                }
                if (rnd.nextFloat() < dt * 14) {
                    double a = rnd.nextDouble() * Math.PI * 2;
                    float d = rf(0.2f, 1f) * z.r;
                    float x = z.x + (float) Math.cos(a) * d, y = z.y + (float) Math.sin(a) * d * 0.8f;
                    int k;
                    switch (z.kind) {
                        case Z_BURN:
                        case Z_LAVA:
                            k = ps.spawn(x, y, 0, -50, 0.5f, 30, 6, Assets.FLAME + rnd.nextInt(2), Pal.ELEM + Data.FEU, false);
                            break;
                        case Z_WHIRL:
                            k = ps.spawn(x, y, (float) -Math.sin(a) * 90, (float) Math.cos(a) * 70, 0.5f, 14, 4, Assets.DROP, Pal.LIGHT + Data.EAU, false);
                            break;
                        case Z_MIASMA:
                            k = ps.spawn(x, y, rf(-12, 12), -14, 1.1f, 60, 100, Assets.PUFF, z.look == 3 ? Pal.GREEN : Pal.ELEM + Data.OMBRE, false);
                            if (k >= 0) ps.a0[k] = 0.3f;
                            break;
                        case Z_FROST:
                            k = ps.spawn(x, y, 0, -18, 0.7f, 16, 4, Assets.STAR, Pal.WHITE, true);
                            break;
                        case Z_SPARK:
                            k = ps.spawn(x, y, rf(-120, 120), rf(-160, -40), 0.2f, 22, 5, Assets.STREAK, Pal.LIGHT + Data.FOUDRE, true);
                            break;
                        case Z_SUN:
                            k = ps.spawn(x, y, 0, -90, 0.6f, 14, 3, Assets.STAR, Pal.LIGHT + Data.LUMIERE, true);
                            break;
                        default:
                            k = ps.spawn(x, y, (z.x - x) * 1.6f, (z.y - y) * 1.6f, 0.5f, 14, 2, Assets.DOT, Pal.LIGHT + z.elem, true);
                            break;
                    }
                }
            }
            if (z.life <= 0) {
                if (z.implode > 0) explode(z.x, z.y, z.kind == Z_PORTAL ? z.reach : z.r * 0.9f, z.implode, z.elem, !z.quiet);
                if (z.kind == Z_SING) {
                    vfx(FF_VOID, z.x, z.y, z.r, 0.5f, z.look);
                    // effondrement : ceux qui survivent restent sonnes
                    if (z.look == 2) stunAround(z.x, z.y, z.r, 1.2f);
                }
                if (z.kind == Z_HOLE) {
                    ffx(FF_HOLE, z.x, z.y, z.r, 0.7f);
                    shake = Math.max(shake, 0.35f);
                }
                zones.remove(i);
            }
        }
    }

    private void updateStrikes(float dt) {
        for (int i = strikes.size() - 1; i >= 0; i--) {
            Strike s = strikes.get(i);
            s.delay -= dt;
            if (s.delay > 0) continue;
            strikes.remove(i);
            if (s.kind == K_BOLT) {
                vfx(FF_BOLT, s.x, s.y, Math.max(42, s.r), 0.32f, s.look);
                if (!s.quiet) {
                    flash = Math.max(flash, s.look == 2 ? 0.22f : 0.12f);
                    flashCol = 0xFFFFFFFF;
                }
                if (s.look == 2) shake = Math.max(shake, 0.35f);
                // sol charge : l'eclair laisse un champ qui crepite
                if (s.look == 3 && s.spell == Data.S_STORM) zone(Z_SPARK, Data.FOUDRE, s.x, s.y, s.r * 1.4f, 3f * durMul, s.dmg * 0.4f);
            } else if (s.kind == K_BEAM) {
                if (s.spell == Data.S_BEAM) vfx(FF_PILLAR, s.x, s.y, Math.max(40, s.r), 0.5f, s.look);
                else fx(FX_BEAM, s.x, s.y, 0, 0, s.r, 0.35f, Pal.LIGHT + Data.LUMIERE);
            } else if (s.kind == K_SPIKE) {
                vfx(FF_SPIKE, s.x, s.y, s.r, 0.6f, 0);
            }
            explode(s.x, s.y, s.r, s.dmg, s.elem, !s.quiet);
            if (s.kind == K_METEOR && s.spell == Data.S_METEOR) {
                // cratere de lave : l'impact laisse une flaque brulante ; asteroide : la terre tremble
                if (s.look == 3) zone(Z_LAVA, Data.FEU, s.x, s.y, s.r * 0.8f, 4f * durMul, s.dmg * 0.5f);
                if (s.look == 2) {
                    shake = Math.max(shake, 0.35f);
                    vfx(FF_QUAKE, s.x, s.y, s.r, 0.7f, 0);
                }
            }
            if (s.kind == K_BEAM && s.spell == Data.S_BEAM) {
                // colonne solaire : la lumiere reste et brule ; sentence : les ennemis affaiblis sont acheves
                if (s.look == 2) zone(Z_SUN, Data.LUMIERE, s.x, s.y, s.r, 2.5f * durMul, s.dmg * 0.5f);
                if (s.look == 3) {
                    for (int j = 0; j < enemies.size(); j++) {
                        Enemy e = enemies.get(j);
                        float dx = e.x - s.x, dy = e.y - s.y, rr = s.r + e.r;
                        if (e.hp <= 0 || dx * dx + dy * dy >= rr * rr) continue;
                        if (e.boss || e.elite) hurt(e, s.dmg * 0.5f, Data.LUMIERE);
                        else if (e.hp < e.maxHp * 0.3f) {
                            e.hp = 0;
                            vfx(FF_BOOM, e.x, e.y - e.r, 40, 0.35f, Data.LUMIERE);
                        }
                    }
                }
            }
            if (s.stun > 0) {
                for (int j = 0; j < enemies.size(); j++) {
                    Enemy e = enemies.get(j);
                    float dx = e.x - s.x, dy = e.y - s.y, rr = s.r + e.r;
                    if (dx * dx + dy * dy < rr * rr && !e.boss) e.stun = Math.max(e.stun, s.stun);
                }
            }
            if (s.kind == K_GEYSER) {
                zone(Z_LAVA, Data.FEU, s.x, s.y, s.r * 0.75f, 4f * durMul, 30 * fs());
                ffx(FF_ERUPT, s.x, s.y, s.r, 0.9f);
                shake = Math.max(shake, 0.25f);
                // le sol tremble : les monstres touches sont etourdis un instant
                for (int j = 0; j < enemies.size(); j++) {
                    Enemy e = enemies.get(j);
                    float dx = e.x - s.x, dy = e.y - s.y, rr = s.r + e.r;
                    if (dx * dx + dy * dy < rr * rr && !e.boss) e.stun = Math.max(e.stun, 0.6f);
                }
            }
            if (s.spell == Data.F_JUDGMENT) ffx(FF_JUDGE, s.x, s.y, s.r, 0.6f);
            if (s.spell == Data.F_JUDGMENT) chain(s.x, s.y, 3, s.dmg * 0.4f, 190);
        }
    }

    /** Niveau des rochers en orbite : celui des Rochers gardiens, ou le maximum quand c'est l'Avalanche qui les porte. */
    int rockLv() {
        return Math.max(sp[Data.S_BOULDER], sp[Data.F_AVALANCHE] > 0 ? Data.SPELL_MAX : 0);
    }

    private void updateOrbit(float dt) {
        int lv = rockLv();
        if (lv <= 0) return;
        boolean ava = sp[Data.F_AVALANCHE] > 0;
        orbitA += dt * 2.4f * (rockEvo == 1 ? 1.5f : 1f) * (ava ? 1.25f : 1f);
        int n = rockN();
        float rad = rockRad();
        float dmg = Data.dmg(Data.S_BOULDER, lv) * pwDmg(Data.S_BOULDER) * (rockEvo == 2 ? 3f : 1f) * (ava ? 1.6f * fs() : xm(2));
        float reach = 15 * rockSize(), push = rockEvo == 2 ? 320 : 140;
        rockT -= dt;
        boolean hurl = rockEvo == 3 && rockT <= 0 && !ava;
        if (hurl) rockT = 2.5f * cdMul;
        avaT -= dt;
        boolean fire = ava && avaT <= 0 && !enemies.isEmpty();
        if (fire) {
            avaT = Data.ST[Data.F_AVALANCHE][2] * cdMul;
            ffx(FF_SNOW, px, py - 20, rad, 0.6f);
            au.play(Audio.ICE, 0.7f);
        }
        for (int k = 0; k < n; k++) {
            double a = orbitA + k * Math.PI * 2 / n;
            float ox = px + (float) Math.cos(a) * rad, oy = py - 20 + (float) Math.sin(a) * rad * 0.8f;
            for (int j = 0; j < enemies.size(); j++) {
                Enemy e = enemies.get(j);
                float dx = e.x - ox, dy = e.y - e.r * 0.6f - oy, rr = e.r + reach;
                if (e.hitCd <= 0 && dx * dx + dy * dy < rr * rr) {
                    hurt(e, dmg, ava ? Data.GLACE : Data.TERRE);
                    if (!ava) xhit(2, e);
                    if (ava) e.slow = Math.max(e.slow, 1.5f);
                    e.hitCd = 0.5f;
                    if (!e.boss) {
                        float d = (float) Math.sqrt(dx * dx + dy * dy) + 0.01f;
                        e.kx += dx / d * push;
                        e.ky += dy / d * push;
                    }
                    burst(ox, oy, 2, 60, 160, 0.3f, 12, 5, Assets.CHIP, Pal.ELEM + Data.TERRE, false, 300, 1f);
                }
            }
            if (hurl) {
                // eboulement : chaque rocher lance un eclat perforant vers l'exterieur
                Shot s = shot(2, Data.S_BOULDER, a, 440, dmg * 0.6f, 8, 0.9f);
                s.x = ox;
                s.y = oy;
                s.pierce = 3;
            }
            if (fire) {
                for (int q = -1; q <= 1; q++) {
                    Shot s = shot(2, Data.S_SHARDS, a + q * 0.28, 520, Data.ST[Data.F_AVALANCHE][0] * fs(), 7, 0.9f);
                    s.x = ox;
                    s.y = oy;
                    s.pierce = 3;
                }
            }
        }
    }

    private void updateBlizzard(float dt) {
        if (sp[Data.F_BLIZZARD] <= 0) return;
        float r = Data.ST[Data.F_BLIZZARD][4] * areaMul;
        blizT -= dt;
        boolean pulse = blizT <= 0;
        if (pulse) {
            blizT = Data.ST[Data.F_BLIZZARD][2];
            fx(FX_RING, px, py, 0, 0, r, 0.5f, Pal.LIGHT + Data.GLACE);
        }
        float tick = Data.ST[Data.F_BLIZZARD][0] * fs() * dt;
        for (int j = 0; j < enemies.size(); j++) {
            Enemy e = enemies.get(j);
            float dx = e.x - px, dy = e.y - py, rr = r + e.r;
            if (dx * dx + dy * dy > rr * rr) continue;
            dot(e, tick, Data.GLACE);
            e.slow = Math.max(e.slow, 0.5f);
            if (pulse && !e.boss) e.freeze = Math.max(e.freeze, Data.ST[Data.F_BLIZZARD][6] * durMul);
        }
        for (int q = 0; q < 2; q++) {
            double a = rnd.nextDouble() * Math.PI * 2;
            float d = rf(0.3f, 1f) * r;
            int k = ps.spawn(px + (float) Math.cos(a) * d, py + (float) Math.sin(a) * d * 0.8f, (float) -Math.sin(a) * 160, (float) Math.cos(a) * 130, 0.6f, 10, 2, Assets.DOT, Pal.WHITE, false);
            if (k >= 0) ps.a0[k] = 0.8f;
        }
    }

    // ------------------------------------------------------------------ ennemis

    private void bossAI(Enemy e, float dt, float d, float ux, float uy) {
        float frac = e.hp / e.maxHp;
        int phase = frac > 0.66f ? 0 : frac > 0.33f ? 1 : 2;
        if (phase != e.phase) {
            e.phase = phase;
            say(phase == 1 ? Data.ENEMY[e.type] + " s'enrage !" : Data.ENEMY[e.type] + " est furieux !", Pal.C[Pal.RED]);
            au.play(Audio.BOSS, 1f);
            shake = 0.5f;
            // la rage : une grande onde autour du boss, annoncee par un cercle au sol
            hazard(e.x, e.y, 230, 1.0f, e.dmg * 0.8f * Data.REALM_MUL[realm], Data.EN_ELEM[e.type]);
            fx(FX_RING, e.x, e.y, 0, 0, 220, 0.5f, Pal.RED);
        }
        float sp2 = e.spd * (phase == 2 ? 1.4f : 1f) * (e.slow > 0 ? 0.8f : 1f);
        if (e.state == 0) {
            if (d > e.r) {
                e.x += ux * sp2 * dt;
                e.y += uy * sp2 * dt;
            }
        } else if (e.state == 1) {
            e.st -= dt;
            if (e.st <= 0) {
                e.state = 2;
                e.st = 0.6f;
                au.play(Audio.QUAKE, 0.7f);
            }
        } else {
            e.x += e.tx * sp2 * 6f * dt;
            e.y += e.ty * sp2 * 6f * dt;
            e.st -= dt;
            if (rnd.nextFloat() < dt * 30) burst(e.x, e.y, 1, 10, 40, 0.5f, 60, 100, Assets.PUFF, Pal.GREY, false, -10, 2f);
            if (e.st <= 0) e.state = 0;
        }
        e.cd -= dt;
        if (e.cd <= 0 && e.state == 0) {
            int pat = e.pat++ % (phase == 0 ? 2 : phase == 1 ? 4 : 5);
            float mul = Data.REALM_MUL[realm];
            switch (pat) {
                case 0:
                    // frappe au sol : une onde autour du boss, annoncee par un cercle
                    hazard(e.x, e.y, 150 + 25 * phase, 0.9f, e.dmg * 0.8f * mul, Data.EN_ELEM[e.type]);
                    break;
                case 1: {
                    // fissure : une file de zones qui avance vers le mage
                    int n = 4 + phase;
                    for (int k = 0; k < n; k++) {
                        float far = e.r + 70 + k * 105;
                        hazard(e.x + ux * far, e.y + uy * far, 62, 0.6f + k * 0.16f, e.dmg * 0.7f * mul, Data.EN_ELEM[e.type]);
                    }
                    break;
                }
                case 2:
                    for (int k = 0; k < 3 + phase; k++) hazard(aimX + rf(-110, 110), aimY + rf(-110, 110), 78, 0.9f + k * 0.3f, e.dmg * 0.8f * mul, Data.EN_ELEM[e.type]);
                    break;
                case 3:
                    for (int k = 0; k < 4 + 2 * phase && enemies.size() < 360; k++) {
                        double a = rnd.nextDouble() * Math.PI * 2;
                        spawn(pickType(), e.x + (float) Math.cos(a) * 90, e.y + (float) Math.sin(a) * 90, false);
                    }
                    fx(FX_RING, e.x, e.y, 0, 0, 120, 0.4f, Pal.ELEM + Data.OMBRE);
                    break;
                default:
                    e.state = 1;
                    e.st = 0.75f;
                    e.tx = ux;
                    e.ty = uy;
                    break;
            }
            e.cd = phase == 0 ? 3.2f : phase == 1 ? 2.6f : 2.0f;
        }
    }

    private void onKill(Enemy e) {
        muteEv = true;
        try {
            onKill2(e);
        } finally {
            muteEv = false;
        }
    }

    private void onKill2(Enemy e) {
        kills++;
        if (spEvo[Data.S_MIASMA] == 1 && sp[Data.S_MIASMA] > 0) {
            int clouds = 0;
            boolean in = false;
            for (int i = 0; i < zones.size(); i++) {
                Zone z = zones.get(i);
                if (z.kind != Z_MIASMA) continue;
                clouds++;
                float dx = z.x - e.x, dy = z.y - e.y, rr = z.r + e.r;
                if (dx * dx + dy * dy < rr * rr) in = true;
            }
            if (in && clouds < 14) {
                zone(Z_MIASMA, Data.OMBRE, e.x, e.y, 58 * areaMul, 3f * durMul, Data.dmg(Data.S_MIASMA, sp[Data.S_MIASMA]) * pwDmg(Data.S_MIASMA));
                zones.get(zones.size() - 1).look = 1;
                vfx(FF_BOOM, e.x, e.y, 50, 0.4f, Data.OMBRE);
            }
        }
        if (arena == 3) waveLeft -= 0.25f;
        if (!sandbox) {
            sv.totalKills++;
            sv.seen[e.type]++;
        }
        float[] d = Data.EN[e.type];
        float xpv = d[4] * (e.elite ? 5 : 1) * (night > 0.5f ? 1.2f : 1f);
        // chaque monstre tue donne tout de suite la moitie d'un cristal bleu, cristal ou pas
        gainXp(xpv * 0.5f);
        // cristaux rares : un jaune vaut le double d'un bleu, un blanc le triple
        int roll = rnd.nextInt(1000), tier = roll < 25 ? 2 : roll < 95 ? 1 : 0;
        // un monstre ordinaire ne laisse un cristal qu'environ une fois sur trois ; elites et boss toujours
        if (e.boss || e.elite || rnd.nextInt(100) < 35) {
            int before = picks.size();
            pick(PK_XP, e.x, e.y, xpv * (tier + 1));
            if (picks.size() > before) picks.get(picks.size() - 1).tier = tier;
        }
        burst(e.x, e.y - e.r, e.boss ? 40 : 6, 60, e.boss ? 480 : 220, 0.45f, e.boss ? 34 : 16, 4, Assets.DOT, Pal.INK, false, 380, 1.2f);
        if (rnd.nextInt(3) == 0 || e.boss || e.elite) decal(D_SPLAT, e.x, e.y, e.r * 2.2f, 6, Pal.INK);
        au.play(Audio.DIE, 0.4f);
        if (lifeSteal && rnd.nextInt(25) == 0) hp = Math.min(maxHp, hp + 2);
        if (e.beh == Data.B_EXPLODER) hazard(e.x, e.y, 70, 0.45f, e.dmg * Data.REALM_MUL[realm], Data.FEU);
        if (e.beh == Data.B_SPORE) {
            Hazard h = new Hazard();
            h.x = e.x;
            h.y = e.y;
            h.r = 62;
            h.delay = h.max = 0;
            h.life = 3.5f;
            h.dps = 7 * Data.REALM_MUL[realm];
            h.elem = Data.EAU;
            hazards.add(h);
        }
        if (e.boss) {
            boss = null;
            bossCount++;
            if (arena == 0) pick(PK_CHEST, e.x, e.y, 3);
            for (int i = 0; i < 12; i++) pick(PK_COIN, e.x + rf(-60, 60), e.y + rf(-60, 60), 5);
            pick(PK_GEM, e.x + 30, e.y, 3);
            pick(PK_GEM, e.x - 30, e.y, 2);
            flash = 0.5f;
            flashCol = 0xFFFFFFFF;
            shake = 0.7f;
            au.play(Audio.LEGEND, 1f);
            if (!sandbox) sv.bossKills[realm]++;
            if (!bossKilled) {
                bossKilled = true;
                int rel = Data.REALM_RELIC[realm];
                if (!sandbox && rel >= 0 && !sv.hasRelic(rel)) {
                    sv.relics |= 1 << rel;
                    relicFound = true;
                    say("Relique : " + Data.RELIC[rel] + " !", Pal.C[Pal.GOLD]);
                } else {
                    say("Boss vaincu !", Pal.C[Pal.GOLD]);
                }
            } else {
                say("Boss vaincu !", Pal.C[Pal.GOLD]);
            }
            if (!sandbox) sv.save();
            return;
        }
        if (e.elite) {
            pick(PK_CHEST, e.x, e.y, 1);
            return;
        }
        int r = rnd.nextInt(1000);
        if (r < 110) pick(PK_COIN, e.x + 10, e.y + 4, d[4] >= 9 ? 4 : 1);
        else if (r < 116) pick(PK_HEART, e.x + 10, e.y + 4, 20);
        else if (r < 118) pick(PK_MAGNET, e.x + 10, e.y + 4, 1);
    }

    private void updateEnemies(float dt) {
        float rm = Data.REALM_MUL[realm] * (1 + time / 300f + (time / 900f) * (time / 900f));
        float far = (float) Math.hypot(viewW, viewH) / 2f + 60;
        for (int i = enemies.size() - 1; i >= 0; i--) {
            Enemy e = enemies.get(i);
            if (e.hp <= 0) {
                onKill(e);
                if (mp != null && mp.byId[e.id] == e) mp.byId[e.id] = null;
                int l = enemies.size() - 1;
                enemies.set(i, enemies.get(l));
                enemies.remove(l);
                if (freeE.size() < 200) freeE.add(e);
                continue;
            }
            e.flash -= dt;
            e.hitCd -= dt;
            e.wet -= dt;
            e.curse -= dt;
            e.slow -= dt;
            if (e.burn > 0) {
                e.burn -= dt;
                e.hp -= e.burnDps * dt;
                if (rnd.nextFloat() < dt * 5) ps.spawn(e.x + rf(-8, 8), e.y - e.r, 0, -60, 0.35f, 18, 4, Assets.FLAME, Pal.ELEM + Data.FEU, false);
                if (e.burn <= 0) e.burnDps = 0;
            }
            if (e.kx != 0 || e.ky != 0) {
                e.x += e.kx * dt;
                e.y += e.ky * dt;
                float k = Math.max(0f, 1f - 6f * dt);
                e.kx *= k;
                e.ky *= k;
                if (Math.abs(e.kx) + Math.abs(e.ky) < 4) e.kx = e.ky = 0;
            }
            float tpx = px, tpy = py;
            if (mp != null) {
                Mp.Mate tg = mp.target(e.x, e.y, px, py, down);
                if (tg != null) {
                    tpx = tg.x;
                    tpy = tg.y;
                }
            }
            aimX = tpx;
            aimY = tpy;
            float dx = tpx - e.x, dy = tpy - e.y, d = (float) Math.sqrt(dx * dx + dy * dy) + 0.001f;
            if (d > far + 500 && !e.boss) {
                double a = rnd.nextDouble() * Math.PI * 2;
                e.x = tpx + (float) Math.cos(a) * far;
                e.y = tpy + (float) Math.sin(a) * far;
                continue;
            }
            if (e.freeze > 0 || e.stun > 0) {
                e.freeze -= dt;
                e.stun -= dt;
                continue;
            }
            e.anim += dt;
            float v = e.spd * (e.slow > 0 ? 0.6f : 1f) * (1 + 0.1f * night);
            float ux = dx / d, uy = dy / d;
            e.flip = dx < 0;
            switch (e.beh) {
                case Data.B_CHARGER:
                    if (e.state == 0) {
                        e.x += ux * v * dt;
                        e.y += uy * v * dt;
                        e.cd -= dt;
                        if (d < 250 && e.cd <= 0) {
                            e.state = 1;
                            e.st = 0.5f;
                            e.tx = ux;
                            e.ty = uy;
                        }
                    } else if (e.state == 1) {
                        e.st -= dt;
                        if (e.st <= 0) {
                            e.state = 2;
                            e.st = 0.42f;
                        }
                    } else {
                        e.x += e.tx * v * 4.4f * dt;
                        e.y += e.ty * v * 4.4f * dt;
                        e.st -= dt;
                        if (e.st <= 0) {
                            e.state = 0;
                            e.cd = 2.2f + rnd.nextFloat();
                        }
                    }
                    break;
                case Data.B_GHOST: {
                    float w = (float) Math.sin(e.anim * 3.2f + e.spd) * 0.9f;
                    e.x += (ux - uy * w) * v * dt;
                    e.y += (uy + ux * w) * v * dt;
                    e.alpha = 0.6f + 0.3f * (float) Math.sin(e.anim * 2.3f);
                    break;
                }
                case Data.B_BRUTE:
                    // le demon ne tire plus : il encaisse et vient au contact
                    e.x += ux * v * dt;
                    e.y += uy * v * dt;
                    break;
                case Data.B_BOSS:
                    bossAI(e, dt, d, ux, uy);
                    break;
                default:
                    e.x += ux * v * dt;
                    e.y += uy * v * dt;
                    break;
            }
            if (mp != null) d = (float) Math.sqrt((px - e.x) * (px - e.x) + (py - e.y) * (py - e.y));
            if (d < e.r + 13 && inv <= 0 && !down) {
                hitPlayer(e.dmg * rm, Data.EN_ELEM[e.type]);
                if (e.type == 8) chill = 2f;
                if (state != RUN) return;
            }
        }
        // les ennemis se repoussent pour ne pas s'empiler
        int n = enemies.size();
        for (int i = 0; i < n; i++) {
            Enemy a = enemies.get(i);
            if (a.boss) continue;
            for (int j = i + 1; j < n; j++) {
                Enemy b = enemies.get(j);
                float dx = b.x - a.x;
                float rr = (a.r + b.r) * 0.8f;
                if (dx > rr || dx < -rr) continue;
                float dy = b.y - a.y;
                if (dy > rr || dy < -rr || b.boss) continue;
                float d2 = dx * dx + dy * dy;
                if (d2 >= rr * rr || d2 < 0.0001f) continue;
                float d = (float) Math.sqrt(d2), push = (rr - d) * 0.5f * 0.5f;
                dx /= d;
                dy /= d;
                a.x -= dx * push;
                a.y -= dy * push;
                b.x += dx * push;
                b.y += dy * push;
            }
        }
    }

    private void updateHazards(float dt) {
        for (int i = hazards.size() - 1; i >= 0; i--) {
            Hazard h = hazards.get(i);
            if (h.dps > 0) {
                h.life -= dt;
                float dx = px - h.x, dy = py - h.y;
                if (dx * dx + dy * dy < h.r * h.r && inv <= 0) hitPlayer(h.dps, h.elem);
                if (rnd.nextFloat() < dt * 8) {
                    int k = ps.spawn(h.x + rf(-h.r, h.r) * 0.7f, h.y + rf(-h.r, h.r) * 0.5f, 0, -12, 1f, 50, 90, Assets.PUFF, Pal.GREEN, false);
                    if (k >= 0) ps.a0[k] = 0.4f;
                }
                if (h.life <= 0) hazards.remove(i);
                continue;
            }
            h.delay -= dt;
            if (h.delay <= 0) {
                float dx = px - h.x, dy = py - h.y;
                if (dx * dx + dy * dy < (h.r + 8) * (h.r + 8)) hitPlayer(h.dmg, h.elem);
                elemBurst(h.x, h.y, h.r, h.elem, true);
                shake = Math.max(shake, 0.15f);
                au.play(Audio.BOOM, 0.5f);
                hazards.remove(i);
            }
            if (state != RUN) return;
        }
        for (int i = eshots.size() - 1; i >= 0; i--) {
            EShot s = eshots.get(i);
            s.x += s.vx * dt;
            s.y += s.vy * dt;
            s.life -= dt;
            float dx = px - s.x, dy = py - 24 - s.y;
            boolean dead = s.life <= 0;
            if (dx * dx + dy * dy < (s.r + 13) * (s.r + 13)) {
                if (inv <= 0) hitPlayer(s.dmg, s.elem);
                dead = true;
            }
            if (dead) eshots.remove(i);
            if (state != RUN) return;
        }
    }

    // ------------------------------------------------------------------ butin

    private void gainXp(float v) {
        xp += v * xpMul;
        while (xp >= need()) {
            xp -= need();
            level++;
            pendingLv++;
            if (level % 10 == 0) runGems++;
        }
    }

    /** Coffre ramasse : il s'ouvrira des que possible sur un choix entre trois artefacts. */
    private void openChest(float tier) {
        au.play(Audio.CHEST, 1f);
        chestQueue++;
        chestTier = Math.max(chestTier, tier);
        burst(px, py - 30, 18, 80, 320, 0.6f, 26, 4, Assets.STAR, Pal.GOLD, true, 0, 2f);
    }

    /** Tire trois artefacts differents que le joueur n'a pas encore ; les coffres de boss sont plus genereux. */
    void rollArtifacts() {
        chestQueue--;
        float[] w = chestTier >= 2 ? new float[]{15, 40, 32, 13} : new float[]{60, 28, 10, 2};
        if (chestQueue <= 0) chestTier = 0;
        nArt = 0;
        for (int n = 0; n < 3; n++) {
            float total = 0;
            for (int a = 0; a < Data.N_ART; a++) if (free(a)) total += w[Data.ART_RARITY[a]];
            if (total <= 0) break;
            float roll = rnd.nextFloat() * total;
            for (int a = 0; a < Data.N_ART; a++) {
                if (!free(a)) continue;
                roll -= w[Data.ART_RARITY[a]];
                if (roll <= 0) {
                    artChoice[nArt++] = a;
                    break;
                }
            }
        }
        if (nArt == 0) {
            // tous les artefacts sont deja possedes : le coffre donne quelques pieces
            int gold = (int) ((30 + rnd.nextInt(40)) * Data.REALM_GOLD[realm]);
            runCoins += gold;
            say("Coffre : +" + gold + " pièces", Pal.C[Pal.GOLD]);
            return;
        }
        state = CHEST;
    }

    private boolean free(int a) {
        if (art[a]) return false;
        for (int k = 0; k < nArt; k++) if (artChoice[k] == a) return false;
        return true;
    }

    void chooseArtifact(int idx) {
        if (state != CHEST || idx < 0 || idx >= nArt) return;
        int a = artChoice[idx];
        art[a] = true;
        artCount++;
        recalc();
        if (a == 18) rerolls += 2;
        else if (a == 19) hp = maxHp;
        else if (a == 26) revives++;
        say(Data.ART[a] + " !", Data.RARITY_COL[Data.ART_RARITY[a]]);
        au.play(Data.ART_RARITY[a] >= 2 ? Audio.LEGEND : Audio.BUY, 1f);
        state = RUN;
        inv = Math.max(inv, 0.6f);
    }

    private void updatePicks(float dt) {
        for (int i = picks.size() - 1; i >= 0; i--) {
            Pick p = picks.get(i);
            p.t += dt;
            if (p.t < 0.25f) {
                p.x += p.vx * dt;
                p.y += p.vy * dt;
            }
            float dx = px - p.x, dy = py - 14 - p.y, d = (float) Math.sqrt(dx * dx + dy * dy) + 0.01f;
            if (d < 22) {
                switch (p.type) {
                    case PK_XP:
                        gainXp(p.val);
                        au.play(Audio.XP, 0.25f);
                        break;
                    case PK_COIN:
                        runCoins += (int) p.val;
                        au.play(Audio.COIN, 0.5f);
                        break;
                    case PK_GEM:
                        runGems += (int) p.val;
                        au.play(Audio.COIN, 0.8f);
                        break;
                    case PK_HEART:
                        hp = Math.min(maxHp, hp + p.val);
                        au.play(Audio.HEAL, 0.7f);
                        burst(px, py - 30, 6, 30, 120, 0.5f, 18, 4, Assets.STAR, Pal.GREEN, true, -100, 2f);
                        break;
                    case PK_MAGNET:
                        for (int j = 0; j < picks.size(); j++) if (picks.get(j).type <= PK_GEM) picks.get(j).pulled = true;
                        au.play(Audio.LIGHT, 0.6f);
                        break;
                    default:
                        openChest(p.val);
                        break;
                }
                picks.remove(i);
                continue;
            }
            if (p.pulled || (d < magnet && p.type != PK_CHEST)) {
                p.pulled = p.type != PK_CHEST;
                float v = 380 + p.t * 200;
                p.x += dx / d * v * dt;
                p.y += dy / d * v * dt;
            } else if (d > 2200 && p.type == PK_XP) {
                picks.remove(i);
            }
        }
    }

    // ------------------------------------------------------------------ niveaux

    private int spellCount() {
        int n = 0;
        for (int s = 0; s < Data.N_BASE; s++) if (sp[s] > 0) n++;
        return n + (star > 0 ? 1 : 0) + (ray > 0 ? 1 : 0) + (field > 0 ? 1 : 0) + (slash > 0 ? 1 : 0);
    }

    private int passiveCount() {
        int n = 0;
        for (int p : pas) if (p > 0) n++;
        return n;
    }

    /** Vrai si ce sort a ete consomme par une fusion deja obtenue : il ne doit plus jamais etre propose. */
    boolean fused(int s) {
        for (int[] f : Data.FUSION) if (sp[f[0]] > 0 && (f[1] == s || f[2] == s)) return true;
        for (int p = 0; p < 5; p++) if (xf[p] > 0 && Data.XFUSION[xf[p] - 1][2] == s) return true;
        return false;
    }

    void rollChoices() {
        int[] ids = new int[40];
        int[] w = new int[40];
        int n = 0;
        nChoice = 0;
        // fusions : les deux sorts au niveau maximal ; elles sont proposees a part, pas parmi les cartes
        nFusion = 0;
        for (int k = 0; k < Data.FUSION.length; k++) {
            int[] f = Data.FUSION[k];
            if (sp[f[0]] == 0 && sp[f[1]] >= Data.SPELL_MAX && sp[f[2]] >= Data.SPELL_MAX) fusion[nFusion++] = k;
        }
        // fusions d'eveil : le pouvoir porte le bon eveil et le sort a absorber est au niveau 7
        for (int k = 0; k < Data.XFUSION.length && nFusion < fusion.length; k++) {
            int[] x = Data.XFUSION[k];
            if (xf[x[0]] == 0 && evoOf(x[0]) == x[1] && sp[x[2]] >= Data.SPELL_MAX && (x[0] != 2 || sp[Data.S_BOULDER] > 0)) fusion[nFusion++] = 100 + k;
        }
        boolean room = true, proom = true;
        for (int s = 0; s < Data.N_BASE; s++) {
            if (sp[s] > 0 && sp[s] < Data.SPELL_MAX) {
                ids[n] = s;
                w[n++] = 3;
            } else if (sp[s] == 0 && room && !fused(s)) {
                boolean aff = false;
                for (int e : Data.CLASS_ELEM[cls]) if (e == Data.SPELL_ELEM[s]) aff = true;
                ids[n] = s;
                w[n++] = aff ? 3 : 1;
            }
        }
        if ((star > 0 && star < Data.STAR_MAX) || (star == 0 && room)) {
            ids[n] = C_STAR;
            w[n++] = star > 0 ? 3 : 2;
        }
        if ((ray > 0 && ray < Data.STAR_MAX) || (ray == 0 && room)) {
            ids[n] = C_RAY;
            w[n++] = ray > 0 ? 3 : 2;
        }
        if ((field > 0 && field < Data.STAR_MAX) || (field == 0 && room)) {
            ids[n] = C_FIELD;
            w[n++] = field > 0 ? 3 : 2;
        }
        if ((slash > 0 && slash < Data.STAR_MAX) || (slash == 0 && room)) {
            ids[n] = C_SLASH;
            w[n++] = slash > 0 ? 3 : 2;
        }
        for (int p = 0; p < Data.N_PASSIVE; p++) {
            if ((pas[p] > 0 && pas[p] < Data.MAX_LV) || (pas[p] == 0 && proom)) {
                ids[n] = C_PASSIVE + p;
                w[n++] = 2;
            }
        }
        while (nChoice < choices && n > 0) {
            int tot = 0;
            for (int i = 0; i < n; i++) tot += w[i];
            int r = rnd.nextInt(tot), k = 0;
            while (r >= w[k]) r -= w[k++];
            choice[nChoice++] = ids[k];
            ids[k] = ids[n - 1];
            w[k] = w[n - 1];
            n--;
        }
        if (nChoice == 0) {
            choice[nChoice++] = C_HEAL;
            choice[nChoice++] = C_GOLD;
        }
        joyX = joyY = 0;
        state = LEVELUP;
        au.play(Audio.LEVELUP, 0.9f);
    }

    /** Arene du boss : fermeture, combat, vague de monstres, puis pilier de recompense. */
    private void updateArena(float dt) {
        if (arena == 1) {
            arenaT -= dt;
            arenaR += (ARENA_R - arenaR) * Math.min(1f, dt * 5f);
            if (arenaT <= 0) {
                arena = 2;
                arenaR = ARENA_R;
            }
        } else if (arena == 2 && boss == null) {
            // le boss est tombe : il faut encore tenir la vague ; chaque monstre vaincu la raccourcit
            arena = 3;
            waveLeft = waveMax;
            say("Vague de monstres !", Pal.C[Pal.RED]);
            au.play(Audio.BOSS, 0.8f);
        } else if (arena == 3) {
            waveLeft -= dt;
            if (waveLeft <= 0) {
                // la vague est repoussee : le totem arrive dans trois secondes
                arena = 4;
                pillarWait = TOTEM_WAIT;
                pillarDrop = pillarAge = 0;
                say("Vague repoussée !", Pal.C[Pal.GOLD]);
                au.play(Audio.LEGEND, 0.9f);
            }
        } else if (arena == 4) {
            if (pillarWait > 0) {
                pillarWait -= dt;
                if (pillarWait <= 0) {
                    // il choisit sa place au dernier moment : tout pres du mage, ou qu'il soit alle entre-temps
                    double a = rnd.nextDouble() * Math.PI * 2;
                    pillarX = px + (float) Math.cos(a) * 120;
                    pillarY = py + (float) Math.sin(a) * 100;
                    pillarDrop = TOTEM_DROP;
                    au.play(Audio.ARCANE, 0.8f);
                }
                return;
            }
            if (pillarDrop > 0) {
                pillarDrop -= dt;
                if (pillarDrop <= 0) {
                    // il touche le sol : onde magique qui souffle et sonne les monstres autour
                    pillarDrop = 0;
                    pillarAge = 0;
                    explode(pillarX, pillarY, 150, 60 + 12 * level, Data.ARCANE, true);
                    stunAround(pillarX, pillarY, 170, 1.5f);
                    fx(FX_RING, pillarX, pillarY, 0, 0, 200, 0.5f, Pal.GOLD);
                    burst(pillarX, pillarY - 40, 34, 120, 460, 0.9f, 26, 4, Assets.STAR, Pal.GOLD, true, -60, 1.4f);
                    flash = 0.4f;
                    flashCol = 0xFFBFEFFF;
                    shake = 0.45f;
                    say("Le totem est tombé !", Pal.C[Pal.GOLD]);
                    au.play(Audio.LIGHT, 0.9f);
                }
                return;
            }
            pillarAge += dt;
            float dx = px - pillarX, dy = py - pillarY;
            if (dx * dx + dy * dy < 56 * 56) {
                // le totem : tout le butin au sol vient au joueur, et un artefact au choix
                arena = 0;
                for (int j = 0; j < picks.size(); j++) if (picks.get(j).type <= PK_GEM) picks.get(j).pulled = true;
                burst(pillarX, pillarY - 60, 40, 100, 460, 0.8f, 28, 4, Assets.STAR, Pal.GOLD, true, -40, 1.4f);
                vfx(FF_BOOM, pillarX, pillarY - 60, 90, 0.5f, Data.ARCANE);
                au.play(Audio.LIGHT, 0.8f);
                openChest(3);
            }
            return;
        }
        // hors du cercle : la zone noire blesse
        float dx = px - arenaX, dy = py - arenaY;
        arenaHurt -= dt;
        if (dx * dx + dy * dy > arenaR * arenaR && arenaHurt <= 0 && !down) {
            arenaHurt = 0.45f;
            float keep = inv;
            inv = 0;
            hitPlayer(Math.max(4f, maxHp * 0.06f) / (mp != null ? Mp.DIFF_DMG[diff] : 1f), Data.OMBRE);
            if (state == RUN) inv = Math.max(keep, 0f);
        }
    }

    /** Pose des cristaux d'experience sur les cases de la carte qui approchent du joueur pour la premiere fois. */
    private void seedGround() {
        final int cell = 260, reach = 4;
        int cx = (int) Math.floor(px / cell), cy = (int) Math.floor(py / cell);
        for (int gy = cy - reach - 1; gy <= cy + reach + 1; gy++) {
            for (int gx = cx - reach; gx <= cx + reach; gx++) {
                long key = ((long) gx << 32) ^ (gy & 0xFFFFFFFFL);
                if (seeded.size() > 30000 || !seeded.add(key)) continue;
                if (picks.size() > 300 || rnd.nextInt(100) >= 40) continue;
                int roll = rnd.nextInt(1000), tier = roll < 15 ? 2 : roll < 65 ? 1 : 0;
                Pick p = new Pick();
                p.type = PK_XP;
                p.x = gx * cell + rf(30, cell - 30);
                p.y = gy * cell + rf(30, cell - 30);
                p.val = (1 + time / 90f) * (tier + 1);
                p.tier = tier;
                picks.add(p);
            }
        }
    }

    /** Partie en cours, a garder pour la reprendre plus tard : le mage et sa progression, pas les monstres. */
    String snapshot() {
        StringBuilder b = new StringBuilder("1");
        float[] f = {realm, endless ? 1 : 0, cls, time, level, xp, hp, kills, runCoins, runGems, earned, revives, rerolls, bossCount,
                bossKilled ? 1 : 0, cleared ? 1 : 0, star, starEvo, ray, rayEvo, rockEvo, artCount,
                // prochain boss : si on quitte en plein combat de boss, ce boss-la reviendra a la reprise
                boss != null ? bossNext - Data.BOSS_TIME : bossNext, field, fieldEvo, slash, slashEvo,
                xf[0], xf[1], xf[2], xf[3], xf[4]};
        for (float v : f) b.append(';').append(v);
        b.append('|');
        for (int v : sp) b.append(v).append(',');
        b.append('|');
        for (int v : pas) b.append(v).append(',');
        b.append('|');
        for (boolean v : art) b.append(v ? '1' : '0');
        b.append('|');
        for (int v : spEvo) b.append(v);
        return b.toString();
    }

    /** Resume d'une partie gardee : royaume, temps (s), niveau ; null si elle est illisible. */
    static int[] peek(String s) {
        try {
            String[] f = s.split("\\|")[0].split(";");
            if (!f[0].equals("1")) return null;
            int r = (int) Float.parseFloat(f[1]);
            if (r < 0 || r >= Data.N_REALM) return null;
            return new int[]{r, (int) Float.parseFloat(f[4]), (int) Float.parseFloat(f[5])};
        } catch (Exception e) {
            return null;
        }
    }

    /** Reprend une partie gardee. Les monstres repartent de zero, le mage retrouve tout le reste. */
    boolean restore(String s) {
        try {
            String[] part = s.split("\\|", -1), f = part[0].split(";");
            if (!f[0].equals("1") || part.length < 4) return false;
            float[] v = new float[f.length - 1];
            for (int i = 0; i < v.length; i++) v[i] = Float.parseFloat(f[i + 1]);
            int r = (int) v[0];
            if (r < 0 || r >= Data.N_REALM || v.length < 22) return false;
            endless = v[1] > 0;
            start(r);
            cls = Math.max(0, Math.min(Data.N_CLASS - 1, (int) v[2]));
            time = Math.max(0, v[3]);
            level = Math.max(1, (int) v[4]);
            xp = Math.max(0, v[5]);
            kills = (int) v[7];
            runCoins = (int) v[8];
            runGems = (int) v[9];
            earned = (int) v[10];
            revives = (int) v[11];
            rerolls = (int) v[12];
            bossCount = (int) v[13];
            bossKilled = v[14] > 0;
            cleared = v[15] > 0;
            star = Math.max(0, Math.min(Data.STAR_MAX, (int) v[16]));
            starEvo = Math.max(0, Math.min(3, (int) v[17]));
            ray = Math.max(0, Math.min(Data.STAR_MAX, (int) v[18]));
            rayEvo = Math.max(0, Math.min(3, (int) v[19]));
            rockEvo = Math.max(0, Math.min(3, (int) v[20]));
            artCount = (int) v[21];
            if (v.length > 26) {
                field = Math.max(0, Math.min(Data.STAR_MAX, (int) v[23]));
                fieldEvo = Math.max(0, Math.min(3, (int) v[24]));
                slash = Math.max(0, Math.min(Data.STAR_MAX, (int) v[25]));
                slashEvo = Math.max(0, Math.min(3, (int) v[26]));
            }
            if (v.length > 31) {
                for (int q = 0; q < 5; q++) {
                    int id = (int) v[27 + q];
                    xf[q] = id > 0 && id <= Data.XFUSION.length && Data.XFUSION[id - 1][0] == q ? id : 0;
                }
            }
            // le prochain boss reste a son heure (3, 6, 9 min...) : jamais de boss en trop a la reprise
            float nextB = ((int) (time / Data.BOSS_TIME) + 1) * Data.BOSS_TIME;
            bossNext = v.length > 22 && v[22] >= Data.BOSS_TIME ? Math.min(v[22], nextB) : nextB;
            String[] a = part[1].split(","), p = part[2].split(",");
            for (int i = 0; i < sp.length; i++) sp[i] = i < a.length && a[i].length() > 0 ? Math.max(0, Math.min(Data.SPELL_MAX, Integer.parseInt(a[i]))) : 0;
            for (int i = 0; i < pas.length; i++) pas[i] = i < p.length && p[i].length() > 0 ? Math.max(0, Math.min(Data.MAX_LV, Integer.parseInt(p[i]))) : 0;
            for (int i = 0; i < art.length; i++) art[i] = i < part[3].length() && part[3].charAt(i) == '1';
            for (int i = 0; i < Data.N_BASE; i++) {
                int q = part.length > 4 && i < part[4].length() ? part[4].charAt(i) - '0' : 0;
                spEvo[i] = sp[i] >= Data.SPELL_MAX && i != Data.S_BOULDER && q >= 1 && q <= 3 ? q : 0;
            }
            pendingLv = 0;
            chestQueue = 0;
            nChoice = 0;
            nFusion = 0;
            state = RUN;
            recalc();
            hp = Math.max(1, Math.min(maxHp, v[6]));
            inv = 3f;
            say("Partie reprise", Pal.C[Pal.GOLD]);
            // une partie gardee avant les eveils de sorts : ses sorts deja au niveau 7 choisissent leur eveil a la reprise
            nextEvo();
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    /** Nombre de pouvoirs differents possedes (sorts, fusions, etoiles, rayon). */
    int powers() {
        int n = (star > 0 ? 1 : 0) + (ray > 0 ? 1 : 0) + (field > 0 ? 1 : 0) + (slash > 0 ? 1 : 0);
        for (int i = 0; i < Data.N_SPELL; i++) if (sp[i] > 0) n++;
        return n;
    }

    /** Prend la fusion prete numero k : les deux sorts d'origine disparaissent, la fusion les remplace. */
    void fuse(int k) {
        if (state != LEVELUP || k < 0 || k >= nFusion) return;
        if (fusion[k] >= 100) {
            // fusion d'eveil : le pouvoir reste, il absorbe le sort
            int[] x = Data.XFUSION[fusion[k] - 100];
            sp[x[2]] = 0;
            cd[x[2]] = 0;
            spEvo[x[2]] = 0;
            xf[x[0]] = fusion[k] - 100 + 1;
            xtok[x[0]] = 4f;
        } else {
            int[] f = Data.FUSION[fusion[k]];
            for (int j = 1; j <= 2; j++) {
                sp[f[j]] = 0;
                cd[f[j]] = 0;
                spEvo[f[j]] = 0;
                if (f[j] == Data.S_BOULDER) {
                    rockEvo = 0;
                    xf[2] = 0;
                }
            }
            sp[f[0]] = 1;
            cd[f[0]] = 0.3f;
        }
        // le nom s'affiche dans l'eclat de fusion de l'ecran de jeu
        au.play(Audio.LEGEND, 1f);
        flash = 0.4f;
        flashCol = 0xFFFFE9A8;
        pendingLv--;
        if (pendingLv > 0) rollChoices();
        else {
            nFusion = 0;
            state = RUN;
            inv = Math.max(inv, 1.6f);
        }
    }

    void reroll() {
        if (rerolls <= 0) return;
        rerolls--;
        rollChoices();
    }

    /** Renonce au pouvoir propose et se repose : rend 20 % de la vie. */
    /** Niveau 7 d'un sort a eveil : on choisit d'abord son pouvoir, les niveaux en attente viennent apres. */
    private void awaken(int which) {
        pendingLv--;
        evoWhich = which;
        state = EVOLVE;
        au.play(Audio.LEGEND, 1f);
    }

    /** Choix de l'eveil (0 a 2) du sort designe par evoWhich. */
    void chooseEvo(int i) {
        if (state != EVOLVE || i < 0 || i > 2) return;
        if (evoWhich >= 10) {
            spEvo[evoWhich - 10] = i + 1;
            cd[evoWhich - 10] = 0.3f;
        } else if (evoWhich == 0) starEvo = i + 1;
        else if (evoWhich == 1) rayEvo = i + 1;
        else if (evoWhich == 3) fieldEvo = i + 1;
        else if (evoWhich == 4) slashEvo = i + 1;
        else rockEvo = i + 1;
        starT = novaT = rayT = rockT = 0;
        say(Lang.RAW + Lang.tr(Data.evoName(evoWhich, i)) + " !", Pal.C[Pal.GOLD]);
        flash = 0.4f;
        flashCol = 0xFFFFE9A8;
        if (nextEvo()) return;
        if (pendingLv > 0) rollChoices();
        else {
            state = RUN;
            inv = Math.max(inv, 0.6f);
        }
    }

    /** Un sort de base deja au niveau 7 mais pas encore eveille (partie gardee avant les eveils de sorts) : on ouvre son eveil. */
    private boolean nextEvo() {
        for (int q = 0; q < Data.N_BASE; q++) {
            if (q == Data.S_BOULDER || sp[q] < Data.SPELL_MAX || spEvo[q] != 0) continue;
            evoWhich = 10 + q;
            state = EVOLVE;
            return true;
        }
        return false;
    }

    // ---- rochers gardiens : nombre, rayon du cercle et taille dependent de l'eveil
    int rockN() {
        if (sp[Data.F_AVALANCHE] > 0 && sp[Data.S_BOULDER] <= 0) return 5 + (projBonus > 0 ? 1 : 0);
        int n = Data.cnt(Data.S_BOULDER, sp[Data.S_BOULDER]) + (projBonus > 0 ? 1 : 0) + (pw == Data.S_BOULDER && pwLv >= 4 ? 1 : 0);
        return rockEvo == 1 ? n * 2 : rockEvo == 2 ? 3 : n;
    }

    float rockRad() {
        return Data.area(Data.S_BOULDER, rockLv()) * areaMul * (rockEvo == 1 ? 1.35f : 1f) * (sp[Data.F_AVALANCHE] > 0 ? 1.2f : 1f);
    }

    float rockSize() {
        return (rockEvo == 2 ? 2f : 1f) * (sp[Data.F_AVALANCHE] > 0 ? 1.45f : 1f);
    }

    // ---- rayon arcanique
    /** Laser instantane : blesse tous les ennemis proches du segment et laisse un trait a dessiner. */
    private void laser(float x1, float y1, double ang, float len, float width, float dmg, float life) {
        float ux = (float) Math.cos(ang), uy = (float) Math.sin(ang);
        if (dmg > 0) {
            for (int j = 0; j < enemies.size(); j++) {
                Enemy e = enemies.get(j);
                float dx = e.x - x1, dy = e.y - e.r * 0.6f - y1, along = dx * ux + dy * uy;
                if (along < 0 || along > len) continue;
                float side = Math.abs(dx * uy - dy * ux);
                if (side < width + e.r) {
                    hurt(e, dmg, Data.ARCANE);
                    xhit(1, e);
                }
            }
        }
        // le trait part du pourtour du mage, pas de son centre, et il est dessine bien plus fin que sa zone de degats
        float r0 = 46;
        if (lasers.size() < 40) lasers.add(new float[]{x1 + ux * r0, y1 + uy * r0 * 0.85f, x1 + ux * len, y1 + uy * len, life, width * 0.42f, life, 0});
    }

    private void updateRay(float dt) {
        for (int i = lasers.size() - 1; i >= 0; i--) if ((lasers.get(i)[4] -= dt) <= 0) lasers.remove(i);
        if (ray <= 0) return;
        float base = (10 + 3f * ray) * xm(1) * pwDmg(17), ox = px, oy = py - 30;
        if (rayEvo == 3) {
            // phare : un laser permanent qui tourne
            sweepA += dt * 2.3f;
            rayT -= dt;
            boolean tick = rayT <= 0;
            if (tick) rayT = 0.1f;
            laser(ox, oy, sweepA, 380 * areaMul, 14, tick ? base * 0.75f : 0, 0.03f);
            return;
        }
        rayT -= dt;
        if (rayT > 0) return;
        Enemy first = nearest(px, py, 520, 0);
        if (first == null) {
            rayT = 0.15f;
            return;
        }
        float cool = Math.max(0.5f, 1.8f - 0.1f * ray) * cdMul * pwCd(17);
        if (rayEvo == 2) {
            laser(ox, oy, Math.atan2(first.y - first.r - oy, first.x - ox), 760, 40, base * 3.5f, 0.75f);
            shake = Math.max(shake, 0.25f);
            rayT = cool * 1.3f;
        } else {
            int n = rayEvo == 1 ? 6 : 1 + (ray >= 3 ? 1 : 0) + (ray >= 5 ? 1 : 0) + projBonus;
            stamp++;
            for (int k = 0; k < n; k++) {
                Enemy best = null;
                float bd = 520 * 520;
                for (int j = 0; j < enemies.size(); j++) {
                    Enemy e = enemies.get(j);
                    float dx = e.x - px, dy = e.y - py, d2 = dx * dx + dy * dy;
                    if (e.mark != stamp && e.hp > 0 && d2 < bd) {
                        bd = d2;
                        best = e;
                    }
                }
                if (best == null) break;
                best.mark = stamp;
                laser(ox, oy, Math.atan2(best.y - best.r - oy, best.x - ox), 620, 11, base * (rayEvo == 1 ? 0.9f : 1f), 0.5f);
            }
            rayT = cool;
        }
        au.play(Audio.ARCANE, 0.5f);
    }

    // ---- champ d'orage : cercle d'eclairs autour du mage
    float fieldR() {
        return (112 + 12 * field) * areaMul * (fieldEvo == 1 ? 1.3f : 1f);
    }

    private void updateField(float dt) {
        if (field <= 0) return;
        fieldPulse = Math.max(0, fieldPulse - dt);
        fieldT -= dt;
        if (fieldT > 0) return;
        float r = fieldR(), dmg = (5 + 2f * field) * (fieldEvo == 1 ? 1.8f : fieldEvo == 3 ? 5f : 1f) * xm(3) * pwDmg(18);
        fieldT = 0.6f * Math.max(0.6f, cdMul) * (fieldEvo == 2 ? 0.9f : fieldEvo == 3 ? 3f : 1f) * pwCd(18);
        if (fieldEvo == 3) r *= 1.5f;
        // la decharge fait tomber la foudre sur quelques ennemis du champ, repartis dans la foule
        int fe = xelem(3), tintEl = fe >= 0 ? fe : fieldEvo == 2 ? Data.GLACE : -1;
        int bolts = 0, maxBolts = fieldEvo == 1 ? 8 : 6, stride = Math.max(1, fieldHits / maxBolts);
        int hit = 0;
        for (int j = enemies.size() - 1; j >= 0; j--) {
            if (j >= enemies.size()) continue;
            Enemy e = enemies.get(j);
            float dx = e.x - px, dy = (e.y - py) / 0.8f;
            if (dx * dx + dy * dy > (r + e.r) * (r + e.r)) continue;
            hit++;
            if (fieldEvo != 3 && hit % stride == 0 && bolts < maxBolts) {
                bolts++;
                vfx(FF_STRIKE, e.x, e.y, 44, 0.24f, tintEl);
            }
            if (fieldEvo == 2 && ++e.zap >= 4) {
                e.zap = 0;
                e.stun = Math.max(e.stun, e.boss ? 0.3f : 0.9f);
                if (ffx.size() < 30) ffx(FF_ZAP, e.x, e.y - e.r, 40, 0.3f);
            }
            hurt(e, dmg, fieldEvo == 3 ? Data.FEU : Data.FOUDRE);
            xhit(3, e);
        }
        fieldHits = hit;
        if (fieldEvo == 3) {
            ffx(FF_WAVE, px, py, r, 0.55f);
            au.play(Audio.FIRE, 0.5f);
        } else if (hit > 0) {
            fieldPulse = 0.18f;
            au.play(Audio.ZAP, 0.18f);
        }
    }

    // ---- eclat fulgurant : un eclat de lumiere qui file dans la direction ou marche le mage
    private void flashNew(float x, float y, double ang, float size, float dmg) {
        if (flashes.size() >= 40) return;
        Flash f = new Flash();
        f.x = x;
        f.y = y;
        f.ux = (float) Math.cos(ang);
        f.uy = (float) Math.sin(ang);
        f.size = size;
        f.life = f.max = 0.75f;
        f.dmg = dmg;
        flashes.add(f);
        ffxA(FF_FLASH, x, y, 120 * size, 0.22f, (float) ang);
    }

    private void updateSlash(float dt) {
        for (int i = flashes.size() - 1; i >= 0; i--) {
            Flash f = flashes.get(i);
            // il traverse l'ecran d'un trait
            f.x += f.ux * 1250 * dt;
            f.y += f.uy * 1250 * dt;
            f.life -= dt;
            float len = 150 * f.size, wid = 90 * f.size;
            for (int j = 0; j < enemies.size(); j++) {
                Enemy e = enemies.get(j);
                if (e.hp <= 0) continue;
                float dx = e.x - f.x, dy = e.y - e.r * 0.6f - f.y;
                float along = dx * f.ux + dy * f.uy, side = Math.abs(dx * f.uy - dy * f.ux);
                if (Math.abs(along) > len + e.r || side > wid + e.r || f.hit.contains(e)) continue;
                f.hit.add(e);
                boolean core = slashEvo == 1 && side < wid * 0.3f + e.r * 0.5f;
                hurt(e, f.dmg * (core ? 3f : 1f), Data.LUMIERE);
                xhit(4, e);
            }
            if (f.life <= 0) flashes.remove(i);
        }
        if (slash <= 0) return;
        slashT -= dt;
        if (slashT > 0) return;
        if (enemies.isEmpty()) {
            slashT = 0.3f;
            return;
        }
        float size = areaMul * (1 + 0.05f * slash) * (slashEvo == 1 ? 1.3f : slashEvo == 3 ? 0.5f : 1f);
        float dmg = (16 + 6f * slash) * (slashEvo == 3 ? 1.33f : 1f) * xm(4) * pwDmg(19);
        // la direction est celle de la marche (la derniere quand le mage est a l'arret)
        double aim = Math.atan2(faceY, faceX);
        float ca = (float) Math.cos(aim), sa = (float) Math.sin(aim), ox = px, oy = py - 30;
        int n = 1 + (slash >= 4 ? 1 : 0) + (slash >= 6 ? 1 : 0) + Math.min(1, projBonus);
        slashT = Math.max(2f, 4.2f - 0.3f * slash) * cdMul * (slashEvo == 2 ? 2f : 1f) * pwCd(19);
        if (slashEvo == 2) {
            // deluge : cinq eclats de plus, sur un large front
            n += 5;
            float gap = 135 * size;
            for (int k = 0; k < n; k++) {
                float off = (k - (n - 1) / 2f) * gap, back = Math.abs(off) * 0.3f;
                flashNew(ox - sa * off - ca * back, oy + ca * off - sa * back, aim, size, dmg);
            }
        } else if (slashEvo == 3) {
            // griffes : des eclats par trois, au hasard autour du mage ; chaque lancer en ajoute un, puis on repart de un
            slashStack = slashStack % 4 + 1;
            for (int k = 0; k < slashStack; k++) {
                double a = k == 0 ? aim : rnd.nextFloat() * Math.PI * 2, pa = rnd.nextFloat() * Math.PI * 2;
                float rr = k == 0 ? 0 : 60 + rnd.nextFloat() * 240, fx0 = px + (float) Math.cos(pa) * rr, fy0 = py - 30 + (float) Math.sin(pa) * rr * 0.8f;
                float qx = (float) -Math.sin(a) * 230 * size, qy = (float) Math.cos(a) * 230 * size;
                flashNew(fx0, fy0, a, size, dmg);
                flashNew(fx0 + qx, fy0 + qy, a, size, dmg);
                flashNew(fx0 - qx, fy0 - qy, a, size, dmg);
            }
        } else {
            float gap = 190 * size;
            for (int k = 0; k < n; k++) {
                float off = (k - (n - 1) / 2f) * gap;
                flashNew(ox - sa * off, oy + ca * off, aim, size, dmg);
            }
        }
        au.play(Audio.LIGHT, 0.45f);
    }

    /** Niveau de carte 3 : +20 % de degats pour le pouvoir choisi (p : 0 a 15 un sort, 16 etoiles, 17 rayon, 18 champ, 19 eclat). */
    private float pwDmg(int p) {
        return p == pw && pwLv >= 3 ? 1.2f : 1f;
    }

    /** Niveau de carte 4 : recharge 15 % plus courte pour le pouvoir choisi. */
    private float pwCd(int p) {
        return p == pw && pwLv >= 4 ? 0.85f : 1f;
    }

    // ---- bac a sable : tout se regle a la main
    void startSandbox(int r) {
        endless = true;
        start(r);
        sandbox = true;
        sbGod = true;
    }

    /** Niveau d'un sort (0 a 7) ou d'une fusion de sorts (0 ou 1). */
    void sbSpell(int i, int lv) {
        sp[i] = Math.max(0, Math.min(i >= Data.N_BASE ? 1 : Data.SPELL_MAX, lv));
        if (sp[i] == 0) cd[i] = 0;
        if (i < Data.N_BASE && sp[i] < Data.SPELL_MAX) spEvo[i] = 0;
        if (i == Data.S_BOULDER && sp[i] < Data.SPELL_MAX) {
            rockEvo = 0;
            xf[2] = 0;
        }
        recalc();
    }

    /** Niveau d'un pouvoir a eveil (0 etoiles, 1 rayon, 2 rochers, 3 champ, 4 eclat). Sous le niveau 7, l'eveil et sa fusion tombent. */
    void sbPower(int p, int lv) {
        lv = Math.max(0, Math.min(Data.STAR_MAX, lv));
        if (p == 0) star = lv;
        else if (p == 1) ray = lv;
        else if (p == 2) sp[Data.S_BOULDER] = lv;
        else if (p == 3) field = lv;
        else slash = lv;
        if (lv < Data.STAR_MAX) {
            sbEvoRaw(p, 0);
            xf[p] = 0;
        }
        recalc();
    }

    /** Eveil d'un sort de base (0 = aucun, 1 a 3) : le sort passe au niveau 7. */
    void sbSpEvo(int i, int e) {
        if (i < 0 || i >= Data.N_BASE || i == Data.S_BOULDER) return;
        e = Math.max(0, Math.min(3, e));
        if (e > 0 && sp[i] < Data.SPELL_MAX) sbSpell(i, Data.SPELL_MAX);
        spEvo[i] = e;
        cd[i] = 0;
        if (i == Data.S_SHIELD) shieldN = Math.min(shieldN, 1);
    }

    private void sbEvoRaw(int p, int e) {
        if (p == 0) starEvo = e;
        else if (p == 1) rayEvo = e;
        else if (p == 2) rockEvo = e;
        else if (p == 3) fieldEvo = e;
        else slashEvo = e;
    }

    /** Eveil d'un pouvoir (0 = aucun, 1 a 3) : le pouvoir passe au niveau 7 ; changer d'eveil retire la fusion. */
    void sbEvo(int p, int e) {
        e = Math.max(0, Math.min(3, e));
        if (e > 0 && powerLv(p) < Data.STAR_MAX) sbPower(p, Data.STAR_MAX);
        if (e != evoOf(p)) xf[p] = 0;
        sbEvoRaw(p, e);
        slashStack = 0;
        starTurn = 0;
    }

    /** Fusion d'eveil numero k, posee ou retiree d'un appui, avec son eveil. */
    void sbXf(int k) {
        int[] x = Data.XFUSION[k];
        if (xf[x[0]] == k + 1) {
            xf[x[0]] = 0;
            return;
        }
        sbEvo(x[0], x[1]);
        xf[x[0]] = k + 1;
        xtok[x[0]] = 4f;
    }

    void sbPassive(int i, int lv) {
        pas[i] = Math.max(0, Math.min(Data.MAX_LV, lv));
        recalc();
    }

    /** Tout au maximum (sans eveil ni fusion), ou tout a zero. */
    void sbAll(boolean max) {
        for (int i = 0; i < Data.N_SPELL; i++) {
            sp[i] = max && i < Data.N_BASE ? Data.SPELL_MAX : 0;
            cd[i] = 0;
        }
        Arrays.fill(spEvo, 0);
        later.clear();
        for (int p = 0; p < 5; p++) {
            sbPower(p, max ? Data.STAR_MAX : 0);
            sbEvoRaw(p, 0);
            xf[p] = 0;
        }
        for (int i = 0; i < Data.N_PASSIVE; i++) pas[i] = max ? Data.MAX_LV : 0;
        zones.clear();
        shots.clear();
        strikes.clear();
        flashes.clear();
        lasers.clear();
        recalc();
    }

    /** Retire tous les monstres (sauf le boss), sans butin. */
    void sbClear() {
        for (int i = enemies.size() - 1; i >= 0; i--) {
            Enemy e = enemies.get(i);
            if (e.boss) continue;
            burst(e.x, e.y - e.r, 4, 60, 200, 0.3f, 16, 4, Assets.DOT, Pal.INK, false, 200, 1f);
            removeEnemy(i);
        }
        eshots.clear();
    }

    /** Douze cibles immobiles et tres solides autour du mage, pour mesurer un sort a l'oeil. */
    void sbDummies() {
        for (int i = 0; i < 12; i++) {
            double a = i * Math.PI / 6;
            float d = 170 + (i % 3) * 70;
            Enemy e = spawn(Data.ROSTER[realm][0], px + (float) Math.cos(a) * d, py + (float) Math.sin(a) * d, false);
            e.hp = e.maxHp = 500000;
            e.spd = 0;
            e.dmg = 0;
        }
    }

    void sbBoss() {
        if (boss == null && arena == 0) {
            bossNext = time;
            sbCall = true;
        }
    }

    void sbLevel() {
        pendingLv++;
        level++;
    }

    void sbChest() {
        openChest(2);
    }

    // ---- fusions d'eveil
    int evoOf(int p) {
        return p == 0 ? starEvo : p == 1 ? rayEvo : p == 2 ? rockEvo : p == 3 ? fieldEvo : slashEvo;
    }

    int powerLv(int p) {
        return p == 0 ? star : p == 1 ? ray : p == 2 ? sp[Data.S_BOULDER] : p == 3 ? field : slash;
    }

    /** Un pouvoir fusionne frappe 40 % plus fort. */
    private float xm(int p) {
        return xf[p] > 0 ? 1.4f : 1f;
    }

    /** Element du sort absorbe par le pouvoir p, ou -1 sans fusion. */
    int xelem(int p) {
        return xf[p] > 0 ? Data.SPELL_ELEM[Data.XFUSION[xf[p] - 1][2]] : -1;
    }

    /** Un pouvoir fusionne vient de toucher e : il relachera le sort absorbe a cet endroit (un jeton par relache). */
    private void xhit(int p, Enemy e) {
        if (xf[p] == 0 || xtok[p] < 1f || xq.size() >= 12) return;
        xtok[p] -= 1f;
        xq.add(new float[]{Data.XFUSION[xf[p] - 1][2], e.x, e.y});
    }

    /** Jetons : 1,4 par seconde et par pouvoir, 4 en reserve ; puis les sorts en attente partent, hors des boucles de degats. */
    private void updateXfusion(float dt) {
        for (int p = 0; p < 5; p++) if (xf[p] > 0) xtok[p] = Math.min(4f, xtok[p] + dt * 1.4f);
        for (int i = 0; i < xq.size(); i++) {
            float[] q = xq.get(i);
            xproc((int) q[0], q[1], q[2], 30f * fs());
        }
        xq.clear();
    }

    /** Le sort absorbe, relache au point (x, y) : les memes effets que le sort, sans secousse d'ecran. */
    private void xproc(int s, float x, float y, float d) {
        xprocs++;
        switch (s) {
            case Data.S_FIREBALL:
                explode(x, y, 95 * areaMul, d * 1.3f, Data.FEU, false);
                zone(Z_BURN, Data.FEU, x, y, 70 * areaMul, 2f * durMul, d * 0.4f);
                break;
            case Data.S_METEOR:
                strike(K_METEOR, s, x + rf(-30, 30), y + rf(-30, 30), 105 * areaMul, 0.45f, d * 2.6f).quiet = true;
                break;
            case Data.S_SHARDS:
                for (int k = 0; k < 6; k++) {
                    Shot sh = shot(2, s, k * Math.PI / 3 + x * 0.01, 480, d * 0.7f, 7, 0.55f);
                    sh.x = x;
                    sh.y = y - 14;
                    sh.pierce = 2;
                }
                break;
            case Data.S_NOVA: {
                float r = 115 * areaMul;
                for (int i = 0; i < enemies.size(); i++) {
                    Enemy e = enemies.get(i);
                    float dx = e.x - x, dy = e.y - y, rr = r + e.r;
                    if (dx * dx + dy * dy < rr * rr) {
                        hurt(e, d * 0.8f, Data.GLACE);
                        e.freeze = Math.max(e.freeze, e.boss ? 0.25f : 1f);
                    }
                }
                fx(FX_NOVA, x, y, 0, 0, r, 0.4f, Pal.LIGHT + Data.GLACE);
                break;
            }
            case Data.S_CHAIN:
                chain(x, y - 10, 5, d * 0.8f, 230);
                break;
            case Data.S_STORM: {
                Strike k = strike(K_BOLT, s, x, y, 85 * areaMul, 0.12f, d * 2.2f);
                k.stun = 0.3f;
                k.quiet = true;
                break;
            }
            case Data.S_WAVE: {
                float r = 125 * areaMul;
                for (int i = 0; i < enemies.size(); i++) {
                    Enemy e = enemies.get(i);
                    float dx = e.x - x, dy = e.y - y, dd = (float) Math.sqrt(dx * dx + dy * dy) + 0.01f;
                    if (dd < r + e.r) {
                        hurt(e, d * 0.9f, Data.EAU);
                        if (!e.boss) {
                            e.kx += dx / dd * 260;
                            e.ky += dy / dd * 260;
                        }
                    }
                }
                fx(FX_RING, x, y, 0, 0, r, 0.4f, Pal.ELEM + Data.EAU);
                elemBurst(x, y, r * 0.6f, Data.EAU, false);
                break;
            }
            case Data.S_WHIRL:
                zone(Z_WHIRL, Data.EAU, x, y, 95 * areaMul, 2.5f * durMul, d * 0.8f);
                zones.get(zones.size() - 1).pull = 95;
                break;
            case Data.S_QUAKE: {
                float r = 125 * areaMul;
                for (int i = 0; i < enemies.size(); i++) {
                    Enemy e = enemies.get(i);
                    float dx = e.x - x, dy = e.y - y, rr = r + e.r;
                    if (dx * dx + dy * dy < rr * rr && !e.flying) {
                        hurt(e, d * 1.2f, Data.TERRE);
                        e.stun = Math.max(e.stun, e.boss ? 0.2f : 0.6f);
                    }
                }
                fx(FX_RING, x, y, 0, 0, r, 0.4f, Pal.ELEM + Data.TERRE);
                decal(D_CRACK, x, y, r * 0.8f, 6, Pal.INK);
                burst(x, y, 8, r, r * 2.2f, 0.45f, 18, 7, Assets.CHIP, Pal.ELEM + Data.TERRE, false, 300, 1.5f);
                break;
            }
            case Data.S_MIASMA:
                zone(Z_MIASMA, Data.OMBRE, x, y, 95 * areaMul, 3f * durMul, d * 0.9f);
                break;
            case Data.S_BEAM:
                strike(K_BEAM, s, x, y, 62 * areaMul, 0.25f, d * 2.4f).quiet = true;
                break;
            case Data.S_MISSILE:
                for (int k = 0; k < 3; k++) {
                    Shot sh = shot(0, s, k * 2.094 + y * 0.01, 520, d * 0.9f, 7, 1.2f);
                    sh.x = x;
                    sh.y = y - 14;
                    sh.homing = true;
                }
                break;
            case Data.S_SINGULARITY: {
                zone(Z_SING, Data.ARCANE, x, y, 105 * areaMul, 1.8f * durMul, 5);
                Zone z = zones.get(zones.size() - 1);
                z.pull = 150;
                z.implode = d * 1.6f;
                z.quiet = true;
                break;
            }
            default:
                break;
        }
    }

    int starCount() {
        return star <= 0 ? 0 : starEvo == 1 ? 1 : Math.min(6, star);
    }

    /** Part du cycle de la supernova pendant laquelle les etoiles s'ecartent (0 = au repos, 1 = explosion). */
    float novaOut() {
        return starEvo == 3 && novaT > 3.9f ? Math.min(1f, (novaT - 3.9f) / 0.6f) : 0f;
    }

    /** Les etoiles ne tournent plus : chacune tient sa place autour du mage (haut gauche, haut droite, gauche, droite, bas gauche, bas droite). */
    private static final float[] STAR_SLOT = {-135, -45, 180, 0, 135, 45};

    float starX(int k) {
        if (starEvo == 1) return px;
        return px + (float) Math.cos(Math.toRadians(STAR_SLOT[k % 6])) * 66 * (1 + novaOut() * 2.4f);
    }

    float starY(int k) {
        if (starEvo == 1) return py - 118 + (float) Math.sin(starA * 2) * 5;
        return py - 36 + (float) Math.sin(Math.toRadians(STAR_SLOT[k % 6])) * 50 * (1 + novaOut() * 2.4f);
    }

    private void starShot(int k, Enemy e, float dmg, float spd, int pierce) {
        float sx = starX(k), sy = starY(k);
        Shot sh = shot(3, Data.S_BEAM, Math.atan2(e.y - e.r - sy, e.x - sx), spd, dmg, 8, 1.1f);
        sh.x = sx;
        sh.y = sy;
        sh.pierce = pierce;
        sh.homing = pierce == 0;
        sh.star = true;
    }

    private void updateStars(float dt) {
        if (star <= 0) return;
        starA += dt * 1.5f;
        int n = starCount();
        float base = (6 + 2.2f * star) * xm(0) * pwDmg(16);
        if (starEvo == 1) {
            // astre veilleur : rayon continu sur l'ennemi le plus proche
            starT -= dt;
            beamLife -= dt;
            Enemy e = nearest(px, py - 60, 430, 0);
            if (e != null) {
                beamX = e.x;
                beamY = e.y - e.r;
                beamLife = 0.1f;
                if (starT <= 0) {
                    starT = 0.12f;
                    hurt(e, base * 0.8f, Data.LUMIERE);
                    xhit(0, e);
                    burst(beamX, beamY, 1, 40, 140, 0.25f, 12, 4, Assets.STAR, Pal.LIGHT + Data.LUMIERE, true, 0, 2f);
                }
            }
            return;
        }
        if (starEvo == 2) {
            // constellation : une etoile apres l'autre, tirs lourds et perforants
            starT -= dt;
            if (starT <= 0) {
                Enemy e = nearest(px, py, 470, 0);
                if (e != null) {
                    starTurn = (starTurn + 1) % n;
                    starShot(starTurn, e, base * 2.5f, 640, 3);
                    starT = 0.4f * cdMul;
                    au.play(Audio.LIGHT, 0.3f);
                } else {
                    starT = 0.15f;
                }
            }
            return;
        }
        if (starEvo == 3) {
            novaT += dt;
            if (novaT >= 4.5f) {
                novaT = 0;
                float r = 290 * areaMul;
                for (int j = 0; j < enemies.size(); j++) {
                    Enemy e = enemies.get(j);
                    float dx = e.x - px, dy = e.y - py;
                    if (dx * dx + dy * dy < r * r) {
                        hurt(e, base * 8f, Data.LUMIERE);
                        xhit(0, e);
                    }
                }
                for (int k = 0; k < n; k++) burst(starX(k), starY(k), 10, 120, 420, 0.5f, 26, 5, Assets.STAR, Pal.LIGHT + Data.LUMIERE, true, 0, 2.5f);
                shake = Math.max(shake, 0.35f);
                flash = 0.25f;
                flashCol = 0xFFFFF3C4;
                au.play(Audio.BOOM, 0.8f);
            }
            if (novaT > 3.9f) return;
        }
        for (int k = 0; k < n; k++) {
            starCd[k] -= dt;
            if (starCd[k] > 0) continue;
            float sx = starX(k), sy = starY(k);
            Enemy e = nearest(sx, sy, 400, 0);
            if (e == null) {
                starCd[k] = 0.2f;
                continue;
            }
            starShot(k, e, base, 480, 0);
            starCd[k] = (2.2f + k * 0.13f) * cdMul * pwCd(16);
            au.play(Audio.LIGHT, 0.22f);
        }
    }

    void rest() {
        if (state != LEVELUP) return;
        hp = Math.min(maxHp, hp + maxHp * 0.2f);
        au.play(Audio.HEAL, 0.8f);
        pendingLv--;
        if (pendingLv > 0) rollChoices();
        else {
            state = RUN;
            inv = Math.max(inv, 0.6f);
        }
    }

    void choose(int idx) {
        if (state != LEVELUP || idx < 0 || idx >= nChoice) return;
        int id = choice[idx];
        if (id == C_STAR) {
            star++;
            if (star <= 6) starCd[star - 1] = 0.5f;
            if (star >= Data.STAR_MAX) {
                // niveau 7 : on choisit d'abord l'eveil, la suite des niveaux en attente vient apres
                awaken(0);
                return;
            }
        } else if (id == C_RAY) {
            ray++;
            if (ray >= Data.STAR_MAX) {
                awaken(1);
                return;
            }
        } else if (id == C_FIELD) {
            field++;
            if (field >= Data.STAR_MAX) {
                awaken(3);
                return;
            }
        } else if (id == C_SLASH) {
            slash++;
            if (slash >= Data.STAR_MAX) {
                awaken(4);
                return;
            }
        } else if (id < Data.N_SPELL) {
            if (sp[id] == 0) cd[id] = 0.3f;
            sp[id]++;
            if (id == Data.S_BOULDER && sp[id] >= Data.SPELL_MAX && rockEvo == 0) {
                awaken(2);
                return;
            }
            if (id < Data.N_BASE && id != Data.S_BOULDER && sp[id] >= Data.SPELL_MAX && spEvo[id] == 0) {
                awaken(10 + id);
                return;
            }
            if (id >= Data.N_BASE) {
                say(Data.SPELL[id] + " !", Pal.C[Pal.GOLD]);
                au.play(Audio.LEGEND, 1f);
                flash = 0.4f;
                flashCol = 0xFFFFE9A8;
            }
        } else if (id < C_HEAL) {
            pas[id - C_PASSIVE]++;
            recalc();
        } else if (id == C_HEAL) {
            hp = Math.min(maxHp, hp + maxHp * 0.3f);
        } else {
            runCoins += 25;
        }
        pendingLv--;
        if (pendingLv > 0) rollChoices();
        else {
            state = RUN;
            inv = Math.max(inv, 0.6f);
        }
    }

    // ------------------------------------------------------------------ boucle

    private void world(float dt) {
        dayT += dt;
        float ph = (dayT % 150f) / 150f;
        float up = Math.max(0f, Math.min(1f, (ph - 0.55f) / 0.1f)), down = Math.max(0f, Math.min(1f, (ph - 0.92f) / 0.08f));
        night = up * (1 - down);
        weatherT -= dt;
        if (weatherT <= 0) {
            weatherT = 45 + rnd.nextFloat() * 30;
            int r = rnd.nextInt(100);
            weather = r < 50 ? 0 : r < 82 ? 1 : 2;
            wTarget = weather == 0 ? 0 : weather == 1 ? 0.6f : 1f;
            if (weather == 2) say(realm == 3 ? "Tempête de sable" : realm == 4 ? "Blizzard" : "Un orage éclate", Pal.C[Pal.PALE]);
        }
        wAmount += (wTarget - wAmount) * Math.min(1f, dt * 0.6f);
        if (weather == 2 && realm <= 2) {
            stormT -= dt;
            if (stormT <= 0) {
                stormT = 2.2f + rnd.nextFloat() * 1.6f;
                Enemy e = randomEnemy(460);
                if (e != null) {
                    Strike k = strike(K_BOLT, Data.S_STORM, e.x, e.y, 50, 0.05f, (25 + time / 5f) / Math.max(1f, dmgMul));
                    k.stun = 0.3f;
                }
                au.play(Audio.THUNDER, 0.8f);
            }
        }
        if (weather > 0 && realm <= 1) {
            rainT -= dt;
            if (rainT <= 0) {
                rainT = 1f;
                for (int i = 0; i < enemies.size(); i++) enemies.get(i).wet = Math.max(enemies.get(i).wet, 1.5f);
            }
        }
        if (shrineOn) {
            shrineT -= dt;
            float dx = px - shrineX, dy = py - shrineY;
            if (dx * dx + dy * dy < 70 * 70) {
                shrineHold += dt;
                if (shrineHold >= 2.2f) bless();
            } else {
                shrineHold = Math.max(0, shrineHold - dt * 2);
            }
            if (shrineT <= 0) shrineOn = false;
        }
    }

    private void bless() {
        shrineOn = false;
        int r = rnd.nextInt(5);
        au.play(Audio.LEGEND, 0.9f);
        flash = 0.3f;
        flashCol = 0xFFFFFFFF;
        burst(shrineX, shrineY, 24, 100, 420, 0.7f, 30, 4, Assets.STAR, Pal.WHITE, true, 0, 2f);
        switch (r) {
            case 0:
                hp = maxHp;
                say("Bénédiction : vie restaurée", Pal.C[Pal.GREEN]);
                break;
            case 1:
                buffT = 40;
                say("Bénédiction : +30 % de dégâts", Pal.C[Pal.GOLD]);
                break;
            case 2:
                for (int j = 0; j < picks.size(); j++) if (picks.get(j).type <= PK_GEM) picks.get(j).pulled = true;
                say("Bénédiction : aimant", Pal.C[Pal.XP]);
                break;
            case 3:
                for (int j = 0; j < enemies.size(); j++) {
                    Enemy e = enemies.get(j);
                    float dx = e.x - px, dy = e.y - py;
                    if (dx * dx + dy * dy < 700 * 700 && !e.boss) hurt(e, 60 + 10 * level, Data.LUMIERE);
                }
                fx(FX_RING, px, py, 0, 0, 700, 0.6f, Pal.WHITE);
                say("Bénédiction : châtiment", Pal.C[Pal.PALE]);
                break;
            default:
                pendingLv++;
                level++;
                say("Bénédiction : niveau gagné", Pal.C[Pal.GOLD]);
                break;
        }
    }

    void update(float dt) {
        if (state != RUN) return;
        if (sandbox) {
            // partie d'essai : on ne gagne rien, les compteurs de pieces et de gemmes restent a zero
            runCoins = 0;
            runGems = 0;
        }
        if (arena == 0 || arena == 4) time += dt;
        if (arena != 0) updateArena(dt);
        if (mp == null && !sandbox && time >= Data.CLASSIC && !cleared) {
            // 12 minutes tenues : le royaume suivant s'ouvre ; en classique, c'est la victoire
            cleared = true;
            if (sv.realmsOpen < Data.N_CHAIN && realm == sv.realmsOpen - 1) {
                sv.realmsOpen++;
                say("Royaume suivant ouvert !", Pal.C[Pal.GOLD]);
            }
            sv.save();
            if (!endless) {
                won = true;
                finish();
                return;
            }
        }
        world(dt);
        if ((seedT -= dt) <= 0) {
            seedT = 0.4f;
            seedGround();
        }
        if (!hinted && time > 3f) {
            hinted = true;
            say("Glisse ton doigt pour te déplacer", Pal.C[Pal.PALE]);
        }
        if (chill > 0) chill -= dt;
        if (buffT > 0) buffT -= dt;
        if (inv > 0) inv -= dt;
        if (hurtFlash > 0) hurtFlash -= dt;
        if (shake > 0) shake -= dt;
        if (flash > 0) flash -= dt * 1.6f;
        if (bannerT > 0) bannerT -= dt;
        float mv = (float) Math.sqrt(joyX * joyX + joyY * joyY);
        moving = mv > 0.05f && !frozen;
        if (moving) {
            float v = speed * (chill > 0 ? 0.6f : 1f) * Math.min(1f, mv);
            px += joyX / mv * v * dt;
            py += joyY / mv * v * dt;
            faceX = joyX / mv;
            faceY = joyY / mv;
            if (Math.abs(joyX) > 0.15f) flip = joyX < 0;
            anim += dt;
        }
        hp = Math.min(maxHp, hp + regen * dt);
        if (mp == null) {
            spawning(dt);
        } else if (mp.host) {
            // les monstres arrivent autour d'un joueur vivant pris au hasard
            Mp.Mate t = mp.randomAlive(rnd, down);
            float ox = px, oy = py;
            if (t != null) {
                px = t.x;
                py = t.y;
            }
            spawning(dt);
            px = ox;
            py = oy;
        }
        if (!frozen) cast(dt);
        updateShots(dt);
        updateZones(dt);
        updateStrikes(dt);
        updateOrbit(dt);
        updateStars(dt);
        updateRay(dt);
        updateField(dt);
        updateSlash(dt);
        updateXfusion(dt);
        updateBlizzard(dt);
        updateFfx(dt);
        if (mp != null && !mp.host) guestEnemies(dt);
        else updateEnemies(dt);
        if (state != RUN) return;
        updateHazards(dt);
        if (state != RUN) return;
        updatePicks(dt);
        for (int i = fxs.size() - 1; i >= 0; i--) if ((fxs.get(i).life -= dt) <= 0) fxs.remove(i);
        for (int i = decals.size() - 1; i >= 0; i--) if ((decals.get(i).life -= dt) <= 0) decals.remove(i);
        for (int i = txts.size() - 1; i >= 0; i--) {
            Txt t = txts.get(i);
            t.y -= 46 * dt;
            if ((t.life -= dt) <= 0) txts.remove(i);
        }
        ps.update(dt);
        if (frozen) return;
        if (pendingLv > 0) rollChoices();
        else if (chestQueue > 0 && state == RUN) rollArtifacts();
    }

    private void updateFfx(float dt) {
        for (int i = ffx.size() - 1; i >= 0; i--) {
            float[] f = ffx.get(i);
            f[4] -= dt;
            if (f[4] <= 0) ffx.remove(i);
        }
    }

    /** Fin de partie : calcule et enregistre les gains. */
    void finish() {
        if (state == DEAD) return;
        if (sandbox) {
            // partie d'essai : aucun gain, aucun record, la sauvegarde ne change pas
            state = DEAD;
            earned = 0;
            runGems = 0;
            newRecord = false;
            au.play(Audio.GAMEOVER, 0.9f);
            return;
        }
        state = DEAD;
        earned = (int) ((runCoins + time / 4f + kills / 8f) * goldMul * Data.REALM_GOLD[realm]);
        sv.coins += earned;
        sv.gems += runGems;
        sv.clsXp[cls] += (int) (time + kills / 4f);
        newRecord = (int) time > sv.best[realm];
        if (newRecord) sv.best[realm] = (int) time;
        sv.runs++;
        if (mp == null) {
            sv.realm = realm;
            sv.run = "";
        }
        sv.save();
        au.play(won ? Audio.LEGEND : Audio.GAMEOVER, 0.9f);
    }
}
