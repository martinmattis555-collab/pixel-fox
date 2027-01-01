package com.magicminediscover.game;

import android.content.res.AssetManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Typeface;

import java.io.InputStream;
import java.util.HashMap;

/** Images et polices chargees depuis le dossier assets. */
final class Assets {
    // sprites de particules (index utilises par Particles)
    static final int DOT = 0, GLOW = 1, STAR = 2, STREAK = 3, SPLAT = 4, SHARD = 7, PUFF = 8, DROP = 9, CHIP = 10, FLAME = 11, RUNE = 13, LEAF = 21, RING = 22;

    private final AssetManager am;
    private final HashMap<String, Bitmap> cache = new HashMap<String, Bitmap>();
    private final Bitmap empty = Bitmap.createBitmap(2, 2, Bitmap.Config.ARGB_8888);

    final Bitmap[] enemy = new Bitmap[Data.N_TYPE];
    final Bitmap[] mage = new Bitmap[Data.N_CLASS];
    final Bitmap[][] decor = new Bitmap[Data.N_REALM][2];
    final Bitmap[] part = new Bitmap[24];
    final Bitmap glow, dot, star, streak, swirl, crack, blot, frost, circle, beam, arrow, shadow, vignette, slash, xp, coin, heart, gem, magnet, chest, shard, puff;
    final Bitmap[] ring = new Bitmap[2];
    final Bitmap[] flame = new Bitmap[2];
    final Bitmap[] splat = new Bitmap[3];
    // effets peints des sorts (deja en couleurs) : explosions animees par element, projectiles, zones
    static final int BOOM_N = 6;
    final Bitmap[][] boom = new Bitmap[8][BOOM_N];
    final Bitmap[] vBolt = new Bitmap[3], vSpark = new Bitmap[2], vSmoke = new Bitmap[2], vMiasma = new Bitmap[2];
    // Champ d'orage : anneaux d'eclairs et arcs en deux images blanches (coeur net, halo a teinter), brume d'air charge
    final Bitmap[] vRingC = new Bitmap[3], vRingG = new Bitmap[3], vWebC = new Bitmap[2], vWebG = new Bitmap[2];
    final Bitmap vHaze;
    // totem magique de fin de vague : cristal arcanique, sa lumiere interieure, eclat satellite, anneau de runes (blanc, a teinter)
    final Bitmap vRelic, vRelicGlow, vShard, vRuneRing, vCrown;
    final Bitmap vFireball, vMissile, vShadow, vLight, vLance, vCrystal, vSpike, vMeteor, vWave, vWhirl, vVortex, vVoid, vPillar, vHalo, vRays, vDome, vOrb, vShock,
            vLava, vFrost, vEmber;
    Typeface title, body, bold;

    /** Images lues depuis le debut du chargement, et combien on en attend a peu pres : sert a la barre de l'ecran de chargement. */
    static volatile int count;
    static final int EXPECT = 240;

    Assets(AssetManager am) {
        this.am = am;
        for (int i = 0; i < Data.N_TYPE; i++) enemy[i] = get(Data.sprite(i));
        for (int i = 0; i < Data.N_CLASS; i++) mage[i] = get("spr/m" + i);
        for (int r = 0; r < Data.N_REALM; r++) for (int k = 0; k < 2; k++) decor[r][k] = get("spr/d" + r + "_" + k);
        glow = get("fx/glow");
        dot = get("fx/dot");
        star = get("fx/star");
        streak = get("fx/streak");
        swirl = get("fx/swirl");
        crack = get("fx/crack");
        blot = get("fx/blot");
        frost = get("fx/frost");
        circle = get("fx/circle");
        beam = get("fx/beam");
        arrow = get("fx/arrow");
        shadow = get("fx/shadow");
        vignette = get("fx/vignette");
        slash = get("fx/slash");
        xp = get("fx/xp");
        coin = get("fx/coin");
        heart = get("fx/heart");
        gem = get("fx/gem");
        magnet = get("fx/magnet");
        chest = get("fx/chest");
        shard = get("fx/shard");
        puff = get("fx/puff");
        for (int i = 0; i < 2; i++) {
            ring[i] = get("fx/ring" + i);
            flame[i] = get("fx/flame" + i);
        }
        for (int i = 0; i < 3; i++) splat[i] = get("fx/splat" + i);
        for (int e = 0; e < 8; e++) for (int k = 0; k < BOOM_N; k++) boom[e][k] = get("vfx/boom" + e + "_" + k);
        for (int i = 0; i < 3; i++) {
            vBolt[i] = get("vfx/bolt" + i);
            vRingC[i] = get("vfx/stormring" + i + "_c");
            vRingG[i] = get("vfx/stormring" + i + "_g");
        }
        for (int i = 0; i < 2; i++) {
            vWebC[i] = get("vfx/stormweb" + i + "_c");
            vWebG[i] = get("vfx/stormweb" + i + "_g");
        }
        vHaze = get("vfx/stormhaze");
        vRelic = get("vfx/relic");
        vRelicGlow = get("vfx/relic_glow");
        vShard = get("vfx/relic_shard");
        vRuneRing = get("vfx/runering");
        vCrown = get("vfx/crown");
        for (int i = 0; i < 2; i++) {
            vSpark[i] = get("vfx/sparkweb" + i);
            vSmoke[i] = get("vfx/smoke" + i);
            vMiasma[i] = get("vfx/miasma" + i);
        }
        vFireball = get("vfx/fireball");
        vMissile = get("vfx/missile");
        vShadow = get("vfx/shadowbolt");
        vLight = get("vfx/lightbolt");
        vLance = get("vfx/lance");
        vCrystal = get("vfx/crystal");
        vSpike = get("vfx/rockspike");
        vMeteor = get("vfx/meteor");
        vWave = get("vfx/wave");
        vWhirl = get("vfx/whirl");
        vVortex = get("vfx/vortex");
        vVoid = get("vfx/void");
        vPillar = get("vfx/pillar");
        vHalo = get("vfx/halo");
        vRays = get("vfx/rays");
        vDome = get("vfx/dome");
        vOrb = get("vfx/orb");
        vShock = get("vfx/shock");
        vLava = get("vfx/lava");
        vFrost = get("vfx/frostpatch");
        vEmber = get("vfx/ember");
        part[DOT] = dot;
        part[GLOW] = glow;
        part[STAR] = star;
        part[STREAK] = streak;
        for (int i = 0; i < 3; i++) part[SPLAT + i] = splat[i];
        part[SHARD] = shard;
        part[PUFF] = puff;
        part[DROP] = get("fx/drop");
        part[CHIP] = get("fx/chip");
        part[FLAME] = flame[0];
        part[FLAME + 1] = flame[1];
        for (int i = 0; i < 8; i++) part[RUNE + i] = get("fx/rune" + i);
        part[LEAF] = get("fx/leaf");
        part[RING] = ring[0];
        part[RING + 1] = ring[1];
        title = font("fonts/ProtestRevolution-Regular.ttf");
        body = font("fonts/Kalam-Regular.ttf");
        bold = font("fonts/Kalam-Bold.ttf");
    }

    private Typeface font(String path) {
        try {
            return Typeface.createFromAsset(am, path);
        } catch (Exception e) {
            return Typeface.DEFAULT_BOLD;
        }
    }

    /** Image par nom sans extension (ex. "ico/sp0") ; mise en cache. */
    Bitmap get(String name) {
        return load(name, name.startsWith("floor/") ? ".jpg" : ".png", 1);
    }

    /** Version reduite (vignettes). */
    Bitmap small(String name, int sample) {
        return load(name, name.startsWith("floor/") ? ".jpg" : ".png", sample);
    }

    private Bitmap load(String name, String ext, int sample) {
        String key = sample == 1 ? name : name + "@" + sample;
        Bitmap b = cache.get(key);
        if (b != null) return b;
        try {
            InputStream in = am.open(name + ext);
            BitmapFactory.Options o = new BitmapFactory.Options();
            o.inSampleSize = sample;
            b = BitmapFactory.decodeStream(in, null, o);
            in.close();
        } catch (Exception e) {
            b = null;
        }
        if (b == null) b = empty;
        cache.put(key, b);
        count++;
        return b;
    }

    /** Libere une image lourde (sol d'un royaume qui n'est plus affiche). */
    void drop(String name) {
        cache.remove(name);
    }
}
