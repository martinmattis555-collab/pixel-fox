package com.magicminediscover.game;

import android.graphics.Bitmap;
import android.graphics.BitmapShader;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.LightingColorFilter;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffXfermode;
import android.graphics.RadialGradient;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;

import java.util.Arrays;

/** Dessin du monde : sol, decors, creatures, sorts, particules, nuit, meteo. Style a plat, a l'encre. */
final class Render {
    static final float TILE = 768f;
    private static final boolean[][] DECOR_BIG = {{true, false}, {true, true}, {true, false}, {true, false}, {true, true}, {true, false}};

    private final Assets as;
    private final Paint pb = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final Paint pa = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final Paint pf = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint pl = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint pg = new Paint(Paint.FILTER_BITMAP_FLAG);
    private final Paint pn = new Paint();
    private final Paint pt = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Rect src = new Rect();
    private final RectF dst = new RectF();
    private final Matrix mat = new Matrix();
    private BitmapShader floorShader;
    private int floorRealm = -1;
    private RadialGradient nightShader;
    private float nightW, nightH;
    private final ColorFilter fHit = new LightingColorFilter(0xFFFFFFFF, 0x00A0A0A0);
    private final ColorFilter fHurt = new LightingColorFilter(0xFFFF8080, 0x00700000);
    private final ColorFilter fFrozen = new LightingColorFilter(0xFF9CCBE8, 0x00405E78);
    private final ColorFilter fElite = new LightingColorFilter(0xFFFFE0A0, 0x00503000);
    private final ColorFilter fCurse = new LightingColorFilter(0xFFD0A0FF, 0x00200838);
    /** Cristaux d'experience : trois bleus selon la valeur, puis le jaune rare (double) et le blanc rare (triple). */
    private final ColorFilter[] fXp = {new LightingColorFilter(0xFF3CC8F0, 0), new LightingColorFilter(0xFF58A8FF, 0), new LightingColorFilter(0xFF4A78FF, 0),
            new LightingColorFilter(0xFFFFD23C, 0), new LightingColorFilter(0xFFFFFFFF, 0)};
    private final long[] keys = new long[640];
    private final float[] decX = new float[80], decY = new float[80];
    private final int[] decM = new int[80];
    private final float[] tmp = new float[2];
    private final float[] line = new float[4];
    float camX, camY;
    int quality;

    Render(Assets as) {
        this.as = as;
        pa.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.ADD));
        pl.setStyle(Paint.Style.STROKE);
        pl.setStrokeCap(Paint.Cap.ROUND);
        pl.setStrokeJoin(Paint.Join.ROUND);
        pt.setTypeface(as.bold);
        pt.setTextAlign(Paint.Align.CENTER);
    }

    // ------------------------------------------------------------------ outils

    private void spr(Canvas c, Bitmap b, float cx, float cy, float w, float h, float rot, Paint p) {
        if (rot != 0) {
            c.save();
            c.rotate(rot, cx, cy);
        }
        dst.set(cx - w / 2, cy - h / 2, cx + w / 2, cy + h / 2);
        c.drawBitmap(b, null, dst, p);
        if (rot != 0) c.restore();
    }

    private void tint(Paint p, int pal, float alpha) {
        p.setColorFilter(Pal.F[pal]);
        p.setAlpha(alpha >= 1f ? 255 : alpha <= 0f ? 0 : (int) (alpha * 255));
    }

    private void plain(Paint p, float alpha) {
        p.setColorFilter(null);
        p.setAlpha(alpha >= 1f ? 255 : alpha <= 0f ? 0 : (int) (alpha * 255));
    }

    /** Image peinte (deja en couleurs) : dessin normal, ou en lumiere qui s'ajoute. */
    private void pic(Canvas c, Bitmap b, float cx, float cy, float w, float h, float rot, float alpha, boolean add) {
        // en qualite basse (telephone lent), les couches de lumiere ajoutee sont laissees de cote
        if (alpha <= 0.01f || w <= 0 || h <= 0 || (add && quality >= 2)) return;
        Paint p = add ? pa : pb;
        plain(p, alpha);
        spr(c, b, cx, cy, w, h, rot, p);
    }

    /** Les explosions en volutes (feu, terre, ombre) occupent moins leur image : on les agrandit d'autant. */
    private static final float[] BOOM_FIT = {1.3f, 1.05f, 1.08f, 1.18f, 1.34f, 1.32f, 1.03f, 1.14f};

    /** Explosion animee d'un element : six images qui se fondent l'une dans l'autre, lueur et onde de choc. */
    private void boom(Canvas c, int el, float x, float y, float r, float u, int seed) {
        float fade = 1 - u, size = r * 2.6f * BOOM_FIT[el];
        float ff = u * (Assets.BOOM_N - 0.8f), rise = el == Data.FEU ? r * 0.3f * u : 0;
        int k = Math.min(Assets.BOOM_N - 1, (int) ff);
        // les petits impacts (un tir qui touche) restent legers : une seule image, sans lueur ni fondu
        if (r < 40) {
            pic(c, as.boom[el][k], x, y, size, size, 0, 1f, false);
            return;
        }
        if (quality < 2) {
            tint(pa, Pal.LIGHT + el, fade * fade * 0.6f);
            spr(c, as.glow, x, y, size * 0.9f, size * 0.9f, 0, pa);
        }
        pic(c, as.boom[el][k], x, y - rise, size, size, seed * 37 % 360, 1f, false);
        if (quality < 2 && r >= 60 && k < Assets.BOOM_N - 1) pic(c, as.boom[el][k + 1], x, y - rise, size, size, seed * 37 % 360, ff - k, false);
    }

    private void circle(Canvas c, float x, float y, float r, int color, float alpha) {
        pf.setStyle(Paint.Style.FILL);
        pf.setColor(Pal.alpha(color, alpha));
        c.drawCircle(x, y, r, pf);
    }

    /** Sol du royaume, defilant avec la camera. */
    void floor(Canvas c, int realm, float cx, float cy, float vw, float vh) {
        if (floorRealm != realm) {
            if (floorRealm >= 0) as.drop("floor/f" + floorRealm);
            floorShader = new BitmapShader(as.get("floor/f" + realm), Shader.TileMode.REPEAT, Shader.TileMode.REPEAT);
            floorRealm = realm;
        }
        float s = TILE / 1024f;
        float ox = cx - (float) Math.floor(cx / TILE) * TILE, oy = cy - (float) Math.floor(cy / TILE) * TILE;
        mat.setScale(s, s);
        mat.postTranslate(-ox, -oy);
        floorShader.setLocalMatrix(mat);
        pg.setShader(floorShader);
        c.drawRect(0, 0, vw, vh, pg);
    }

    // ------------------------------------------------------------------ monde

    void world(Canvas c, Game g, float vw, float vh, float t) {
        float shx = 0, shy = 0;
        if (g.shake > 0 && g.sv.shake) {
            float a = Math.min(1f, g.shake * 3f) * 7f;
            shx = (float) Math.sin(t * 91) * a;
            shy = (float) Math.cos(t * 77) * a;
        }
        camX = g.px - vw / 2 + shx;
        camY = g.py - vh * 0.52f + shy;
        floor(c, g.realm, camX, camY, vw, vh);
        c.save();
        c.translate(-camX, -camY);
        float x0 = camX - 140, x1 = camX + vw + 140, y0 = camY - 140, y1 = camY + vh + 220;

        // marques au sol
        for (int i = 0; i < g.decals.size(); i++) {
            Game.Decal d = g.decals.get(i);
            if (d.x < x0 || d.x > x1 || d.y < y0 || d.y > y1) continue;
            float a = Math.min(1f, d.life / 1.5f);
            switch (d.kind) {
                case Game.D_SPLAT:
                    tint(pb, Pal.INK, a * 0.85f);
                    spr(c, as.splat[d.var], d.x, d.y, d.r * 2, d.r * 1.5f, d.rot, pb);
                    break;
                case Game.D_SCORCH:
                    tint(pb, Pal.INK, a * 0.5f);
                    spr(c, as.blot, d.x, d.y, d.r * 2, d.r * 1.6f, d.rot, pb);
                    break;
                case Game.D_FROST:
                    tint(pb, d.col, a * 0.75f);
                    spr(c, as.frost, d.x, d.y, d.r * 2, d.r * 1.6f, d.rot, pb);
                    break;
                case Game.D_CRACK:
                    plain(pb, a * 0.9f);
                    spr(c, as.crack, d.x, d.y, d.r * 2, d.r * 1.6f, d.rot, pb);
                    break;
                default:
                    tint(pb, d.col, a * 0.5f);
                    spr(c, as.blot, d.x, d.y, d.r * 2, d.r * 1.6f, d.rot, pb);
                    break;
            }
        }

        zones(c, g, t);

        // objets a ramasser
        for (int i = 0; i < g.picks.size(); i++) {
            Game.Pick p = g.picks.get(i);
            if (p.x < x0 || p.x > x1 || p.y < y0 || p.y > y1) continue;
            float bob = (float) Math.sin(t * 4 + p.x * 0.05f) * 2;
            switch (p.type) {
                case Game.PK_XP:
                    float s = p.val >= 20 ? 26 : p.val >= 5 ? 22 : 18;
                    if (p.tier > 0) {
                        // cristal rare : plus gros, avec un halo qui scintille
                        s += 8;
                        tint(pa, p.tier == 2 ? Pal.WHITE : Pal.GOLD, 0.5f + 0.25f * (float) Math.sin(t * 9 + p.x));
                        spr(c, as.glow, p.x, p.y - 8 + bob, s * 2.8f, s * 2.8f, 0, pa);
                        spr(c, as.star, p.x, p.y - 8 + bob, s * 1.5f, s * 1.5f, t * 120, pa);
                    }
                    pb.setColorFilter(fXp[p.tier > 0 ? 2 + p.tier : p.val >= 20 ? 2 : p.val >= 5 ? 1 : 0]);
                    pb.setAlpha(255);
                    spr(c, as.xp, p.x, p.y - 8 + bob, s, s, 0, pb);
                    break;
                case Game.PK_COIN:
                    plain(pb, 1);
                    spr(c, as.coin, p.x, p.y - 10 + bob, 24, 24, 0, pb);
                    break;
                case Game.PK_GEM:
                    plain(pb, 1);
                    spr(c, as.gem, p.x, p.y - 12 + bob, 28, 28, 0, pb);
                    break;
                case Game.PK_HEART:
                    plain(pb, 1);
                    spr(c, as.heart, p.x, p.y - 12 + bob, 28, 28, 0, pb);
                    break;
                case Game.PK_MAGNET:
                    plain(pb, 1);
                    spr(c, as.magnet, p.x, p.y - 12 + bob, 28, 28, 0, pb);
                    break;
                default:
                    tint(pa, Pal.GOLD, 0.35f + 0.15f * (float) Math.sin(t * 5));
                    spr(c, as.glow, p.x, p.y - 20, 150, 150, 0, pa);
                    plain(pb, 1);
                    spr(c, as.chest, p.x, p.y - 26 + bob, 64, 64, 0, pb);
                    break;
            }
        }

        sprites(c, g, t, x0, x1, y0, y1);
        if (g.mp != null) {
            if (g.mp.showAura) mateAuras(c, g, t);
            mates(c, g);
        }
        if (g.arena > 0) arena(c, g, t);

        rocksFx(c, g, t);
        fieldFx(c, g, t);
        flashFx(c, g, t);
        fusionFx(c, g, t);

        // lasers rouges du rayon arcanique : un trait bien droit, coeur blanc, bord rouge net, halo doux.
        // Il reste a l'ecran puis s'affine jusqu'a disparaitre ; un eclat court le long du trait.
        pl.setStyle(Paint.Style.STROKE);
        pl.setStrokeCap(Paint.Cap.ROUND);
        for (int i = 0; i < g.lasers.size(); i++) {
            float[] l = g.lasers.get(i);
            boolean steady = l[6] < 0.05f;
            float f = steady ? 1f : Math.max(0f, Math.min(1f, l[4] / l[6]));
            // plein pendant la premiere moitie, puis le trait s'affine
            float k = steady ? 1f : f > 0.5f ? 1f : f * 2f;
            float pop = steady ? 1f : 1f + 0.5f * Math.max(0f, (f - 0.85f) / 0.15f);
            float w = l[5] * (0.25f + 0.75f * k) * pop, a = Math.min(1f, k * 1.4f);
            float ax = l[0], ay = l[1], bx = l[2], by = l[3];
            // un rayon fusionne prend la couleur du sort absorbe (les lasers des coequipiers restent rouges)
            int le = l[7] == 0 ? g.xelem(1) : -1;
            int cMain = le >= 0 ? Data.ELEM_COL[le] : 0xFFFF2B3C, cGlow = le >= 0 ? cMain : 0xFFFF2030;
            int cDark = le >= 0 ? (0xFF000000 | ((cMain >> 2) & 0x3F3F3F)) : 0xFF3A0508, lasPal = le >= 0 ? Pal.ELEM + le : Pal.RED;
            pl.setStrokeWidth(w * 3.4f);
            pl.setColor(Pal.alpha(cGlow, 0.13f * a));
            c.drawLine(ax, ay, bx, by, pl);
            pl.setStrokeWidth(w * 2.1f);
            pl.setColor(Pal.alpha(cGlow, 0.28f * a));
            c.drawLine(ax, ay, bx, by, pl);
            pl.setStrokeWidth(w * 1.25f + 3);
            pl.setColor(Pal.alpha(cDark, 0.85f * a));
            c.drawLine(ax, ay, bx, by, pl);
            pl.setStrokeWidth(w);
            pl.setColor(Pal.alpha(cMain, a));
            c.drawLine(ax, ay, bx, by, pl);
            pl.setStrokeWidth(Math.max(1.5f, w * 0.36f));
            pl.setColor(Pal.alpha(0xFFFFE8E0, a));
            c.drawLine(ax, ay, bx, by, pl);
            // depart, eclat qui file, et bout du trait
            float gs = l[5] * 4.2f * (0.5f + 0.5f * k);
            tint(pa, lasPal, 0.9f * a);
            spr(c, as.glow, ax, ay, gs * 1.3f, gs * 1.3f, 0, pa);
            if (!steady) {
                float u = Math.min(1f, (1f - f) * 2.2f);
                tint(pa, Pal.WHITE, 0.9f * a * (1f - u * 0.6f));
                spr(c, as.glow, ax + (bx - ax) * u, ay + (by - ay) * u, gs, gs, 0, pa);
            } else {
                tint(pa, lasPal, 0.7f);
                spr(c, as.glow, bx, by, gs, gs, 0, pa);
            }
        }

        starsFx(c, g, t);

        // projectiles du joueur
        for (int i = 0; i < g.shots.size(); i++) {
            Game.Shot s = g.shots.get(i);
            float ang = (float) Math.toDegrees(Math.atan2(s.vy, s.vx));
            float sv = (float) Math.sqrt(s.vx * s.vx + s.vy * s.vy) + 0.01f, ux = s.vx / sv, uy = s.vy / sv;
            switch (s.kind) {
                case 0:
                    if (s.look == 2) {
                        // orbe perforant : une sphere d'arcane cerclee de blanc
                        tint(pa, Pal.ELEM + Data.ARCANE, 0.55f);
                        spr(c, as.glow, s.x, s.y, 120, 120, 0, pa);
                        float os = 64 + 6 * (float) Math.sin(t * 14 + i);
                        pic(c, as.vOrb, s.x, s.y, os, os, t * 300, 1f, false);
                        tint(pb, Pal.WHITE, 0.9f);
                        spr(c, as.ring[i & 1], s.x, s.y, 56, 56, -t * 260, pb);
                    } else {
                        float w = s.look == 1 ? 64 : 82;
                        tint(pa, Pal.ELEM + Data.ARCANE, 0.5f);
                        spr(c, as.glow, s.x, s.y, 58, 58, 0, pa);
                        pic(c, as.vMissile, s.x - ux * w * 0.33f, s.y - uy * w * 0.33f, w, w * 0.375f, ang, 1f, false);
                        tint(s.look == 3 ? pa : pb, Pal.WHITE, 1);
                        spr(c, as.star, s.x, s.y, s.look == 3 ? 34 : 16, s.look == 3 ? 34 : 16, t * 400, s.look == 3 ? pa : pb);
                    }
                    break;
                case 1: {
                    // boule de feu peinte : tete blanche, corps orange, queue qui flambe ; la comete porte un rocher
                    float w = s.look == 2 ? 260 : s.look == 3 ? 84 : 122, fl = 0.9f + 0.12f * (float) Math.sin(t * 30 + i);
                    tint(pa, Pal.ELEM + Data.FEU, s.look == 2 ? 0.7f : 0.45f);
                    spr(c, as.glow, s.x, s.y, w * 0.9f, w * 0.9f, 0, pa);
                    pic(c, as.vFireball, s.x - ux * w * 0.29f, s.y - uy * w * 0.29f, w, w * 0.5f * fl, ang, 1f, false);
                    if (s.look == 2) pic(c, as.vMeteor, s.x, s.y, 58, 58, t * 240, 1f, false);
                    tint(pa, Pal.WHITE, 0.55f);
                    spr(c, as.glow, s.x, s.y, w * 0.3f, w * 0.3f, 0, pa);
                    break;
                }
                case 4: {
                    // lance plasma : trainee de feu, coeur d'eclair, tete blanche, arcs qui crepitent
                    tint(pa, Pal.ELEM + Data.FEU, 0.85f);
                    spr(c, as.streak, s.x - ux * 46, s.y - uy * 46, 150, 30, ang, pa);
                    tint(pa, Pal.LIGHT + Data.FOUDRE, 0.95f);
                    spr(c, as.streak, s.x - ux * 30, s.y - uy * 30, 110, 12, ang, pa);
                    tint(pa, Pal.WHITE, 1f);
                    spr(c, as.glow, s.x, s.y, 54, 54, 0, pa);
                    spr(c, as.star, s.x, s.y, 26, 26, t * 500, pa);
                    zig(c, s.x, s.y, s.x - ux * 90 - uy * 18, s.y - uy * 90 + ux * 18, 5, 12, 0xFFBFEFFF, 3, i * 7 + 1, t);
                    zig(c, s.x, s.y, s.x - ux * 90 + uy * 18, s.y - uy * 90 - ux * 18, 5, 12, 0xFFFFE9A0, 3, i * 7 + 2, t);
                    break;
                }
                case 2:
                    if (s.spell == Data.S_BOULDER) {
                        // eclat de roche de l'Eboulement
                        tint(pb, Pal.INK, 1);
                        spr(c, as.shard, s.x, s.y, 44, 16, ang, pb);
                        tint(pb, Pal.ELEM + Data.TERRE, 1);
                        spr(c, as.shard, s.x, s.y, 36, 11, ang, pb);
                    } else {
                        // pic de glace a facettes ; le javelot polaire est immense et nimbe de givre
                        float w = s.look == 2 ? 200 : s.frag ? 42 : 66;
                        if (s.look == 2) {
                            tint(pa, Pal.LIGHT + Data.GLACE, 0.6f);
                            spr(c, as.glow, s.x, s.y, 170, 170, 0, pa);
                        }
                        pic(c, as.vLance, s.x, s.y, w, w / 3f, ang, 1f, false);
                    }
                    break;
                case 3: {
                    float w = s.pierce > 0 ? 100 : 72;
                    tint(pa, Pal.ELEM + Data.LUMIERE, 0.4f);
                    spr(c, as.glow, s.x, s.y, w * 0.7f, w * 0.7f, 0, pa);
                    pic(c, as.vLight, s.x - ux * w * 0.33f, s.y - uy * w * 0.33f, w, w * 0.375f, ang, 1f, false);
                    tint(pb, Pal.WHITE, 1);
                    spr(c, as.star, s.x, s.y, s.pierce > 0 ? 26 : 18, s.pierce > 0 ? 26 : 18, t * 500, pb);
                    break;
                }
                default: {
                    // trait d'ombre des portails
                    float w = 76;
                    tint(pa, Pal.ELEM + Data.OMBRE, 0.4f);
                    spr(c, as.glow, s.x, s.y, 52, 52, 0, pa);
                    pic(c, as.vShadow, s.x - ux * w * 0.32f, s.y - uy * w * 0.32f, w, w * 0.375f, ang, 1f, false);
                    break;
                }
            }
        }
        // projectiles ennemis
        for (int i = 0; i < g.eshots.size(); i++) {
            Game.EShot s = g.eshots.get(i);
            tint(pb, Pal.INK, 1);
            spr(c, as.dot, s.x, s.y, 28, 28, 0, pb);
            tint(pb, Pal.ELEM + s.elem, 1);
            spr(c, as.dot, s.x, s.y, 21, 21, 0, pb);
            tint(pb, Pal.WHITE, 1);
            spr(c, as.dot, s.x, s.y, 8, 8, 0, pb);
        }

        particles(c, g.ps);
        effects(c, g, t);

        // chiffres de degats
        if (!g.txts.isEmpty()) {
            for (int i = 0; i < g.txts.size(); i++) {
                Game.Txt x = g.txts.get(i);
                pt.setTextSize(x.big ? 32 : 23);
                String s = num(x.val);
                pt.setColor(Pal.alpha(0xFF101014, Math.min(1f, x.life * 3)));
                c.drawText(s, x.x + 1.5f, x.y + 1.5f, pt);
                pt.setColor(Pal.alpha(Pal.C[x.col], Math.min(1f, x.life * 3)));
                c.drawText(s, x.x, x.y, pt);
            }
        }
        c.restore();

        overlay(c, g, vw, vh, t);
    }

    private static final String[] NUM = new String[1000];

    private static String num(int v) {
        if (v < 0 || v >= 1000) return String.valueOf(v);
        String s = NUM[v];
        if (s == null) NUM[v] = s = String.valueOf(v);
        return s;
    }

    private void zones(Canvas c, Game g, float t) {
        for (int i = 0; i < g.zones.size(); i++) {
            Game.Zone z = g.zones.get(i);
            float a = Math.min(1f, Math.min(z.life * 2.5f, z.t * 4f));
            switch (z.kind) {
                case Game.Z_WHIRL: {
                    // tourbillon : deux nappes d'eau qui tournent a des vitesses differentes, ecume au bord
                    float rr = z.r;
                    c.save();
                    c.scale(1f, 0.8f, z.x, z.y);
                    if (z.look == 1) pic(c, as.vWhirl, z.x, z.y, rr * 3.0f, rr * 3.0f, -t * 130 + 40, a * 0.6f, false);
                    pic(c, as.vWhirl, z.x, z.y, rr * 2.5f, rr * 2.5f, -t * 220 + i * 60, a, false);
                    pic(c, as.vWhirl, z.x, z.y, rr * 1.6f, rr * 1.6f, -t * 400 + 90, a * 0.85f, false);
                    c.restore();
                    tint(pb, Pal.LIGHT + Data.EAU, a * 0.7f);
                    spr(c, as.ring[0], z.x, z.y, rr * 2, rr * 1.6f, t * 40, pb);
                    if (z.look == 3) {
                        // abysse : un gouffre noir au centre, qui bat avant d'imploser
                        tint(pb, Pal.INK, a * 0.8f);
                        spr(c, as.dot, z.x, z.y, rr * 0.7f, rr * 0.56f, 0, pb);
                        tint(pa, Pal.ELEM + Data.EAU, a * (0.35f + 0.25f * (float) Math.sin(t * 9 + i)));
                        spr(c, as.glow, z.x, z.y, rr * 2.4f, rr * 1.9f, 0, pa);
                    }
                    break;
                }
                case Game.Z_MIASMA:
                    // miasme : deux brumes peintes qui glissent l'une sur l'autre ; le venin vire au vert
                    pic(c, as.vMiasma[0], z.x, z.y, z.r * 2.6f, z.r * 2.1f, z.t * 14 + i * 40, a * 0.62f, false);
                    pic(c, as.vMiasma[1], z.x, z.y, z.r * 2.2f, z.r * 1.8f, -z.t * 20 + i * 70, a * 0.45f, false);
                    if (z.look == 3) {
                        tint(pb, Pal.GREEN, a * 0.4f);
                        spr(c, as.vMiasma[1], z.x, z.y, z.r * 1.7f, z.r * 1.4f, z.t * 30, pb);
                    }
                    break;
                case Game.Z_BURN:
                case Game.Z_LAVA: {
                    boolean lava = z.kind == Game.Z_LAVA;
                    if (!lava) {
                        tint(pb, Pal.INK, a * 0.4f);
                        spr(c, as.blot, z.x, z.y, z.r * 2.2f, z.r * 1.8f, i * 70, pb);
                    }
                    c.save();
                    c.scale(1f, 0.8f, z.x, z.y);
                    pic(c, as.vLava, z.x, z.y, z.r * (lava ? 2.4f : 2.0f), z.r * (lava ? 2.4f : 2.0f), i * 53, a * (lava ? 1f : 0.6f), false);
                    c.restore();
                    tint(pa, Pal.ELEM + Data.FEU, a * (0.38f + 0.12f * (float) Math.sin(t * 6 + i)));
                    spr(c, as.glow, z.x, z.y, z.r * 2.8f, z.r * 2.2f, 0, pa);
                    // langues de feu qui dansent
                    int nf = lava ? 3 : 5;
                    for (int k = 0; k < nf; k++) {
                        double an = i * 1.3 + k * 6.283 / nf;
                        float dist = z.r * 0.5f * (0.4f + ((k * 37 + i * 11) % 10) * 0.08f);
                        float fx = z.x + (float) Math.cos(an) * dist, fy = z.y + (float) Math.sin(an) * dist * 0.8f;
                        float hgt = z.r * (0.55f + 0.22f * (float) Math.sin(t * 9 + k * 2 + i)) * (lava ? 0.7f : 1f);
                        tint(pb, Pal.ELEM + Data.FEU, a * 0.9f);
                        spr(c, as.flame[k & 1], fx, fy - hgt * 0.45f, hgt * 0.7f, hgt, (float) Math.sin(t * 7 + k) * 8, pb);
                        tint(pb, Pal.LIGHT + Data.FEU, a * 0.9f);
                        spr(c, as.flame[(k + 1) & 1], fx, fy - hgt * 0.3f, hgt * 0.4f, hgt * 0.6f, (float) Math.sin(t * 8 + k) * 8, pb);
                    }
                    break;
                }
                case Game.Z_FROST: {
                    // sol gele : plaque de glace, cristaux sur le pourtour
                    c.save();
                    c.scale(1f, 0.8f, z.x, z.y);
                    pic(c, as.vFrost, z.x, z.y, z.r * 2.3f, z.r * 2.3f, i * 31, a * 0.85f, false);
                    c.restore();
                    float grow = Math.min(1f, z.t * 5f);
                    for (int k = 0; k < 6; k++) {
                        double an = k * 1.047 + i;
                        float size = (38 + (k & 1) * 12) * grow;
                        pic(c, as.vCrystal, z.x + (float) Math.cos(an) * z.r * 0.82f, z.y + (float) Math.sin(an) * z.r * 0.66f - size * 0.4f, size, size, 0, a, false);
                    }
                    tint(pa, Pal.LIGHT + Data.GLACE, a * 0.22f);
                    spr(c, as.glow, z.x, z.y, z.r * 2.6f, z.r * 2.1f, 0, pa);
                    break;
                }
                case Game.Z_SPARK: {
                    // sol charge : des arcs qui changent a chaque instant
                    int fr = ((int) (t * 16) + i) & 1;
                    c.save();
                    c.scale(1f, 0.8f, z.x, z.y);
                    pic(c, as.vSpark[fr], z.x, z.y, z.r * 2.4f, z.r * 2.4f, ((int) (t * 16) * 77 + i * 40) % 360, a, false);
                    pic(c, as.vSpark[1 - fr], z.x, z.y, z.r * 2.0f, z.r * 2.0f, ((int) (t * 11) * 131 + i * 90) % 360, a * 0.5f, true);
                    c.restore();
                    tint(pa, Pal.ELEM + Data.FOUDRE, a * 0.22f);
                    spr(c, as.glow, z.x, z.y, z.r * 2.6f, z.r * 2.1f, 0, pa);
                    break;
                }
                case Game.Z_SUN: {
                    // colonne solaire : halo dore au sol, rayons qui tournent, lumiere qui monte
                    c.save();
                    c.scale(1f, 0.8f, z.x, z.y);
                    pic(c, as.vHalo, z.x, z.y, z.r * 2.5f, z.r * 2.5f, t * 60, a, false);
                    pic(c, as.vRays, z.x, z.y, z.r * 3.0f, z.r * 3.0f, -t * 40 + i * 30, a * 0.6f, true);
                    c.restore();
                    pic(c, as.vPillar, z.x, z.y - 230, z.r * 1.2f, 500, 0, a * 0.6f, true);
                    break;
                }
                case Game.Z_HOLE: {
                    // trou noir : brume violette, trois spirales en sens inverse, matiere qui tombe en spirale, coeur noir cercle de blanc
                    float rr = z.r, core = rr * (0.36f + 0.05f * (float) Math.sin(t * 9));
                    tint(pb, Pal.ELEM + Data.OMBRE, a * 0.32f);
                    spr(c, as.blot, z.x, z.y, rr * 3.2f, rr * 2.6f, i * 50 + t * 20, pb);
                    c.save();
                    c.scale(1f, 0.8f, z.x, z.y);
                    tint(pb, Pal.ELEM + Data.OMBRE, a * 0.7f);
                    spr(c, as.swirl, z.x, z.y, rr * 3.0f, rr * 3.0f, t * 300, pb);
                    tint(pb, Pal.ELEM + Data.ARCANE, a * 0.75f);
                    spr(c, as.swirl, z.x, z.y, rr * 2.2f, rr * 2.2f, -t * 460, pb);
                    tint(pb, Pal.LIGHT + Data.ARCANE, a * 0.5f);
                    spr(c, as.swirl, z.x, z.y, rr * 1.5f, rr * 1.5f, t * 720, pb);
                    c.restore();
                    for (int k = 0; k < 14; k++) {
                        float u = (t * 0.55f + k / 14f) % 1f, rad = rr * 1.35f * (1 - u);
                        double an = k * 2.4 + t * 3.2 + u * 5;
                        tint(pb, (k & 1) == 0 ? Pal.LIGHT + Data.OMBRE : Pal.WHITE, a * (0.3f + 0.7f * u));
                        spr(c, as.dot, z.x + (float) Math.cos(an) * rad, z.y - 6 + (float) Math.sin(an) * rad * 0.8f, 12 - 6 * u, 12 - 6 * u, 0, pb);
                    }
                    tint(pa, Pal.ELEM + Data.OMBRE, a * 0.8f);
                    spr(c, as.glow, z.x, z.y - 6, core * 4.6f, core * 4.6f, 0, pa);
                    tint(pb, Pal.WHITE, a * 0.9f);
                    spr(c, as.ring[0], z.x, z.y - 6, core * 2.9f, core * 2.9f, -t * 200, pb);
                    tint(pb, Pal.INK, a);
                    spr(c, as.dot, z.x, z.y - 6, core * 2.3f, core * 2.3f, 0, pb);
                    break;
                }
                case Game.Z_SING: {
                    // singularite : disque de matiere qui tourne autour d'un coeur noir cercle de lumiere
                    float rr = z.r * (1f + 0.04f * (float) Math.sin(t * 9 + i));
                    tint(pa, Pal.ELEM + Data.ARCANE, a * 0.35f);
                    spr(c, as.glow, z.x, z.y - 6, rr * 3.2f, rr * 2.7f, 0, pa);
                    c.save();
                    c.scale(1f, 0.85f, z.x, z.y - 6);
                    pic(c, as.vVoid, z.x, z.y - 6, rr * 2.8f, rr * 2.8f, t * 320 + i * 50, a, false);
                    c.restore();
                    for (int k = 0; k < 8; k++) {
                        float u = (t * 0.7f + k / 8f) % 1f, rad = rr * 1.25f * (1 - u);
                        double an = k * 2.4 + t * 3.6 + u * 5;
                        tint(pb, (k & 1) == 0 ? Pal.LIGHT + Data.ARCANE : Pal.WHITE, a * (0.3f + 0.7f * u));
                        spr(c, as.dot, z.x + (float) Math.cos(an) * rad, z.y - 6 + (float) Math.sin(an) * rad * 0.85f, 11 - 6 * u, 11 - 6 * u, 0, pb);
                    }
                    if (z.look == 1) {
                        tint(pb, Pal.LIGHT + Data.ARCANE, a * 0.6f);
                        spr(c, as.ring[1], z.x, z.y - 6, rr * 2.3f, rr * 1.9f, -t * 90, pb);
                    } else if (z.look == 2) {
                        tint(pa, Pal.WHITE, a * (0.3f + 0.3f * (float) Math.sin(t * 14)));
                        spr(c, as.glow, z.x, z.y - 6, rr * 1.4f, rr * 1.4f, 0, pa);
                    }
                    break;
                }
                default: {
                    // portail d'ombre : un ovale dresse ou tourne un vortex ; le portail beant est plus grand, le devorant aspire au sol
                    float ps = (z.look == 1 ? 1.7f : 1f) * Math.min(1f, z.t * 4f), w = 84 * ps, h = 116 * ps, cy = z.y - 30 * ps;
                    if (z.reach > 0) {
                        c.save();
                        c.scale(1f, 0.8f, z.x, z.y);
                        tint(pb, Pal.ELEM + Data.OMBRE, a * 0.5f);
                        spr(c, as.swirl, z.x, z.y, z.reach * 2.2f, z.reach * 2.2f, t * 240, pb);
                        c.restore();
                    }
                    tint(pa, Pal.ELEM + Data.OMBRE, a * 0.4f);
                    spr(c, as.glow, z.x, cy, w * 2.0f, h * 1.6f, 0, pa);
                    c.save();
                    c.scale(w / h, 1f, z.x, cy);
                    pic(c, as.vVortex, z.x, cy, h, h, t * 220 + i * 40, a, false);
                    c.restore();
                    tint(pb, Pal.LIGHT + Data.OMBRE, a);
                    spr(c, as.star, z.x + 5 * ps, cy - 4 * ps, 14 * ps, 14 * ps, t * 200, pb);
                    break;
                }
            }
        }
        spellGround(c, g, t);
        fieldGround(c, g, t);
        blizFx(c, g, t);
        // sanctuaire
        if (g.shrineOn) {
            int ac = Data.REALM_ACCENT[g.realm];
            pb.setColorFilter(null);
            tint(pb, Pal.WHITE, 0.9f);
            c.save();
            c.scale(1f, 0.8f, g.shrineX, g.shrineY);
            spr(c, as.circle, g.shrineX, g.shrineY, 170, 170, t * 25, pb);
            c.restore();
            tint(pa, Pal.WHITE, 0.25f + 0.1f * (float) Math.sin(t * 3));
            spr(c, as.beam, g.shrineX, g.shrineY - 130, 90, 280, 0, pa);
            if (g.shrineHold > 0) {
                pl.setColor(ac);
                pl.setStrokeWidth(7);
                dst.set(g.shrineX - 70, g.shrineY - 56, g.shrineX + 70, g.shrineY + 56);
                c.drawArc(dst, -90, 360 * Math.min(1f, g.shrineHold / 2.2f), false, pl);
            }
        }
        // dangers annonces
        for (int i = 0; i < g.hazards.size(); i++) {
            Game.Hazard h = g.hazards.get(i);
            if (h.dps > 0) {
                tint(pb, Pal.GREEN, 0.3f * Math.min(1f, h.life));
                spr(c, as.blot, h.x, h.y, h.r * 2.2f, h.r * 1.8f, i * 50, pb);
                continue;
            }
            float f = 1f - h.delay / Math.max(0.01f, h.max);
            dst.set(h.x - h.r, h.y - h.r * 0.8f, h.x + h.r, h.y + h.r * 0.8f);
            pf.setStyle(Paint.Style.FILL);
            pf.setColor(Pal.alpha(Pal.C[Pal.RED], 0.16f));
            c.drawOval(dst, pf);
            dst.set(h.x - h.r * f, h.y - h.r * 0.8f * f, h.x + h.r * f, h.y + h.r * 0.8f * f);
            pf.setColor(Pal.alpha(Pal.C[Pal.RED], 0.3f));
            c.drawOval(dst, pf);
            tint(pb, Pal.RED, 0.9f);
            spr(c, as.ring[i & 1], h.x, h.y, h.r * 2, h.r * 1.6f, 0, pb);
        }
        // frappes du joueur en preparation
        for (int i = 0; i < g.strikes.size(); i++) {
            Game.Strike s = g.strikes.get(i);
            float f = s.delay / Math.max(0.01f, s.max);
            if (s.kind == Game.K_METEOR) {
                // meteore : la cible rougeoie, le rocher en fusion tombe en biais avec sa trainee de feu
                float sc = s.spell != Data.S_METEOR ? 1f : s.look == 2 ? 2.6f : s.look == 1 ? 0.62f : 1f;
                plain(pb, 0.2f + 0.5f * (1 - f));
                spr(c, as.shadow, s.x, s.y, s.r * 1.7f * (1.4f - 0.6f * (1 - f)), s.r * 0.75f * (1.4f - 0.6f * (1 - f)), 0, pb);
                tint(pa, Pal.ELEM + Data.FEU, 0.55f * (1 - f));
                spr(c, as.glow, s.x, s.y, s.r * 2.4f, s.r * 1.9f, 0, pa);
                tint(pb, Pal.ELEM + Data.FEU, 0.5f * (1 - f) + 0.15f);
                spr(c, as.ring[i & 1], s.x, s.y, s.r * 2, s.r * 1.6f, 0, pb);
                float mx = s.x + f * 260, my = s.y - f * 1100, w = 300 * sc;
                pic(c, as.vFireball, mx + 0.0667f * w, my - 0.282f * w, w, 130 * sc, 103.3f, 1f, false);
                pic(c, as.vMeteor, mx, my, 66 * sc, 66 * sc, t * 200 + i * 50, 1f, false);
                tint(pa, Pal.LIGHT + Data.FEU, 0.5f);
                spr(c, as.glow, mx, my, 120 * sc, 120 * sc, 0, pa);
            } else if (s.kind == Game.K_GEYSER) {
                // le sol se fend et rougeoie avant l'eruption
                tint(pb, Pal.ELEM + Data.FEU, 0.7f - 0.5f * f);
                spr(c, as.blot, s.x, s.y, s.r * 1.6f * (1.2f - f), s.r * 1.3f * (1.2f - f), i * 40, pb);
                tint(pb, Pal.INK, 0.9f);
                spr(c, as.crack, s.x, s.y, s.r * 2.2f, s.r * 1.8f, i * 70, pb);
                tint(pa, Pal.LIGHT + Data.FEU, 0.8f * (1 - f));
                spr(c, as.crack, s.x, s.y, s.r * 2.0f, s.r * 1.6f, i * 70, pa);
                spr(c, as.glow, s.x, s.y, s.r * 2.2f * (1 - f), s.r * 1.6f * (1 - f), 0, pa);
            } else if (s.kind == Game.K_BEAM && s.spell == Data.F_JUDGMENT) {
                // jugement : un sceau dore se trace au sol, puis la colonne tombe
                c.save();
                c.scale(1f, 0.8f, s.x, s.y);
                tint(pb, Pal.GOLD, 0.9f * (1 - f * 0.6f));
                spr(c, as.circle, s.x, s.y, s.r * 2.8f, s.r * 2.8f, t * 140 + i * 30, pb);
                c.restore();
                tint(pa, Pal.LIGHT + Data.LUMIERE, 0.6f * (1 - f));
                spr(c, as.beam, s.x, s.y - 400, 10 + 20 * (1 - f), 800, 0, pa);
            } else if (s.kind == Game.K_BEAM) {
                tint(pa, Pal.LIGHT + Data.LUMIERE, 0.5f * (1 - f));
                spr(c, as.beam, s.x, s.y - 400, 14, 800, 0, pa);
                c.save();
                c.scale(1f, 0.8f, s.x, s.y);
                pic(c, as.vHalo, s.x, s.y, s.r * 2.2f * (1f + 0.5f * f), s.r * 2.2f * (1f + 0.5f * f), t * 90 + i * 40, 0.85f * (1 - f), false);
                c.restore();
            } else if (s.kind == Game.K_SPIKE) {
                tint(pb, Pal.INK, 0.8f * (1 - f));
                spr(c, as.crack, s.x, s.y, s.r * 2f, s.r * 1.6f, i * 70, pb);
            }
        }
        // charge d'un boss
        if (g.boss != null && g.boss.state == 1) {
            Game.Enemy b = g.boss;
            c.save();
            c.rotate((float) Math.toDegrees(Math.atan2(b.ty, b.tx)), b.x, b.y);
            pf.setStyle(Paint.Style.FILL);
            pf.setColor(Pal.alpha(Pal.C[Pal.RED], 0.22f));
            c.drawRect(b.x, b.y - b.r, b.x + 520, b.y + b.r, pf);
            c.restore();
        }
    }

    private void sprites(Canvas c, Game g, float t, float x0, float x1, float y0, float y1) {
        int n = 0, nd = 0;
        int c0 = (int) Math.floor(x0 / Game.CELL), c1 = (int) Math.floor(x1 / Game.CELL);
        int r0 = (int) Math.floor(y0 / Game.CELL), r1 = (int) Math.floor((y1 + 120) / Game.CELL);
        for (int cy = r0; cy <= r1 && nd < 80; cy++) {
            for (int cx = c0; cx <= c1 && nd < 80; cx++) {
                int m = Game.decorAt(cx, cy, tmp);
                if (m < 0 || g.isBroken(Game.cellKey(cx, cy))) continue;
                decX[nd] = tmp[0];
                decY[nd] = tmp[1];
                decM[nd] = m | ((Game.hash(cx, cy) & 1) << 1);
                keys[n++] = ((long) ((tmp[1] - camY + 4000) * 8) << 24) | nd;
                nd++;
            }
        }
        int ne = g.enemies.size();
        for (int i = 0; i < ne && n < keys.length - 2; i++) {
            Game.Enemy e = g.enemies.get(i);
            if (e.dead || e.x < x0 || e.x > x1 || e.y < y0 || e.y > y1) continue;
            keys[n++] = ((long) ((e.y - camY + 4000) * 8) << 24) | (1L << 20) | i;
        }
        keys[n++] = ((long) ((g.py - camY + 4000) * 8) << 24) | (2L << 20);
        Arrays.sort(keys, 0, n);

        // ombres
        plain(pb, 1);
        for (int k = 0; k < n; k++) {
            int kind = (int) ((keys[k] >> 20) & 15), idx = (int) (keys[k] & 0xFFFFF);
            if (kind == 1) {
                Game.Enemy e = g.enemies.get(idx);
                spr(c, as.shadow, e.x, e.y, e.size * 0.62f, e.size * 0.24f, 0, pb);
            } else if (kind == 2) {
                spr(c, as.shadow, g.px, g.py, 50, 20, 0, pb);
            } else {
                float w = DECOR_BIG[g.realm][decM[idx] & 1] ? 110 : 80;
                spr(c, as.shadow, decX[idx], decY[idx], w, w * 0.36f, 0, pb);
            }
        }

        for (int k = 0; k < n; k++) {
            int kind = (int) ((keys[k] >> 20) & 15), idx = (int) (keys[k] & 0xFFFFF);
            if (kind == 0) {
                int m = decM[idx] & 1;
                boolean big = DECOR_BIG[g.realm][m];
                float size = big ? 176 : 108, anc = big ? Data.ANCHOR_BOSS : Data.ANCHOR;
                float x = decX[idx], y = decY[idx];
                plain(pb, 1);
                boolean fl = (decM[idx] & 2) != 0;
                if (fl) {
                    c.save();
                    c.scale(-1, 1, x, y);
                }
                dst.set(x - size / 2, y - size * anc, x + size / 2, y + size * (1 - anc));
                c.drawBitmap(as.decor[g.realm][m], null, dst, pb);
                if (fl) c.restore();
            } else if (kind == 1) {
                enemy(c, g, g.enemies.get(idx), t);
            } else {
                player(c, g, t);
                if (g.admin && !g.down) crown(c, g.px, g.py, t);
            }
        }
    }

    private void enemy(Canvas c, Game g, Game.Enemy e, float t) {
        Bitmap b = as.enemy[e.type];
        int fw = b.getWidth() / 4, fh = b.getHeight();
        int fr = ((int) (e.anim * (e.boss ? 5 : 7))) & 3;
        float anc = e.boss ? Data.ANCHOR_BOSS : Data.ANCHOR;
        float x = e.x, y = e.y, s = e.size;
        if (e.state == 1) x += (float) Math.sin(t * 60) * 2.5f;
        if (e.elite) {
            tint(pb, Pal.GOLD, 0.9f);
            spr(c, as.ring[0], x, y, s * 0.95f, s * 0.5f, t * 60, pb);
        }
        ColorFilter f = e.flash > 0 ? fHit : e.freeze > 0 || e.hostFz ? fFrozen : e.elite ? fElite : e.curse > 0 ? fCurse : null;
        pb.setColorFilter(f);
        pb.setAlpha((int) (255 * e.alpha));
        if (e.flip) {
            c.save();
            c.scale(-1, 1, x, y);
        }
        src.set(fr * fw, 0, fr * fw + fw, fh);
        dst.set(x - s / 2, y - s * anc, x + s / 2, y + s * (1 - anc));
        c.drawBitmap(b, src, dst, pb);
        if (e.flip) c.restore();
        if (e.state == 1 && !e.boss) {
            tint(pb, Pal.RED, 1);
            spr(c, as.star, x, y - s * 0.86f, 22, 22, 0, pb);
        }
        if (e.elite || e.boss) {
            float w = e.boss ? 120 : 46, top = y - s * 0.9f;
            pf.setStyle(Paint.Style.FILL);
            pf.setColor(0xFF101014);
            c.drawRect(x - w / 2 - 2, top - 2, x + w / 2 + 2, top + 7, pf);
            pf.setColor(Pal.C[e.boss ? Pal.RED : Pal.GOLD]);
            c.drawRect(x - w / 2, top, x - w / 2 + w * Math.max(0f, e.hp / e.maxHp), top + 5, pf);
        }
    }

    /** Arene du boss : tout ce qui est hors du cercle est noir, bord anime ; puis le pilier de recompense. */
    private void arena(Canvas c, Game g, float t) {
        if (g.arena < 4) {
            float r = g.arenaR, big = 3200;
            pl.setStyle(Paint.Style.STROKE);
            pl.setStrokeCap(Paint.Cap.BUTT);
            pl.setStrokeWidth(big);
            pl.setColor(0xF8080A0C);
            c.drawCircle(g.arenaX, g.arenaY, r + big / 2, pl);
            // bord net : fondu d'encre court, lueur, double trait, graduations qui tournent, runes gravees et eclats qui courent sur l'anneau
            int col = g.arena == 3 ? 0xFFB06CFF : 0xFFFF3848, lightCol = g.arena == 3 ? 0xFFE2CCFF : 0xFFFFB0B6;
            float ax = g.arenaX, ay = g.arenaY, pulse = 0.5f + 0.5f * (float) Math.sin(t * 3f);
            for (int i = 0; i < 5; i++) {
                pl.setStrokeWidth(22);
                pl.setColor(Pal.alpha(0xFF080A0C, 0.5f * (1f - i / 5f)));
                c.drawCircle(ax, ay, r - 10 - i * 20, pl);
            }
            for (int i = 0; i < 4; i++) {
                pl.setStrokeWidth(16);
                pl.setColor(Pal.alpha(col, (0.20f + 0.08f * pulse) * (1f - i / 4f)));
                c.drawCircle(ax, ay, r - 8 - i * 14, pl);
            }
            pl.setStrokeWidth(7);
            pl.setColor(col);
            c.drawCircle(ax, ay, r, pl);
            pl.setStrokeWidth(2.5f);
            pl.setColor(lightCol);
            c.drawCircle(ax, ay, r, pl);
            pl.setStrokeWidth(2.5f);
            pl.setColor(Pal.alpha(col, 0.75f));
            c.drawCircle(ax, ay, r + 26, pl);
            pl.setColor(Pal.alpha(col, 0.4f));
            c.drawCircle(ax, ay, r - 46, pl);
            // graduations entre les deux traits, qui tournent lentement
            pl.setStrokeCap(Paint.Cap.ROUND);
            int ticks = 144;
            for (int i = 0; i < ticks; i++) {
                double a = i * Math.PI * 2 / ticks + t * 0.05;
                float ca = (float) Math.cos(a), sa = (float) Math.sin(a);
                float x0 = ax + ca * (r + 7), y0 = ay + sa * (r + 7);
                if (Math.abs(x0 - g.px) > 900 || Math.abs(y0 - g.py) > 1300) continue;
                boolean major = i % 6 == 0;
                pl.setStrokeWidth(major ? 4 : 2);
                pl.setColor(Pal.alpha(major ? lightCol : col, major ? 0.95f : 0.6f));
                c.drawLine(x0, y0, ax + ca * (r + (major ? 22 : 16)), ay + sa * (r + (major ? 22 : 16)), pl);
            }
            pl.setStrokeCap(Paint.Cap.BUTT);
            // runes gravees dans le mur, a l'exterieur
            for (int i = 0; i < 24; i++) {
                double a = i * Math.PI * 2 / 24 - t * 0.05;
                float bx = ax + (float) Math.cos(a) * (r + 62), by = ay + (float) Math.sin(a) * (r + 62);
                if (Math.abs(bx - g.px) > 900 || Math.abs(by - g.py) > 1300) continue;
                float tw = 0.45f + 0.55f * (0.5f + 0.5f * (float) Math.sin(t * 2f + i * 1.7f));
                tint(pb, g.arena == 3 ? Pal.ELEM + Data.ARCANE : Pal.RED, tw);
                spr(c, as.part[Assets.RUNE + (i % 8)], bx, by, 40, 40, (float) Math.toDegrees(a) + 90, pb);
            }
            // eclats de lumiere qui courent le long de l'anneau
            for (int i = 0; i < 6; i++) {
                double a = i * Math.PI * 2 / 6 + t * 0.35 * ((i & 1) == 0 ? 1 : -1);
                float bx = ax + (float) Math.cos(a) * r, by = ay + (float) Math.sin(a) * r;
                if (Math.abs(bx - g.px) > 900 || Math.abs(by - g.py) > 1300) continue;
                tint(pa, g.arena == 3 ? Pal.LIGHT + Data.ARCANE : Pal.WHITE, 0.9f);
                spr(c, as.streak, bx, by, 150, 14, (float) Math.toDegrees(a) + 90, pa);
                spr(c, as.glow, bx, by, 60, 60, 0, pa);
            }
            return;
        }
        totem(c, g, t);
    }

    /** Anneau de runes vu de biais : la moitie arriere (avant le cristal) ou la moitie avant (apres), pour qu'il semble l'entourer. */
    private void runeRing(Canvas c, float x, float y, float size, float rot, int pal, float alpha, boolean front) {
        c.save();
        if (front) c.clipRect(x - size, y, x + size, y + size);
        else c.clipRect(x - size, y - size, x + size, y);
        c.scale(1f, 0.32f, x, y);
        tint(pb, pal, alpha);
        spr(c, as.vRuneRing, x, y, size, size, rot, pb);
        c.restore();
    }

    /**
     * Totem magique de fin de vague : un grand cristal arcanique qui tombe du ciel pres du mage, puis flotte au-dessus d'un cercle de runes,
     * ceint de deux anneaux, entoure d'eclats en orbite, sous une colonne de lumiere.
     */
    private void totem(Canvas c, Game g, float t) {
        if (g.pillarWait > 0) return;
        float x = g.pillarX, y = g.pillarY, W = 104, H = 218;
        if (g.pillarDrop > 0) {
            // chute : le cercle se dessine au sol, le cristal arrive de plus en plus vite dans une trainee de lumiere
            float u = 1 - g.pillarDrop / Game.TOTEM_DROP, drop = (1 - u * u) * 1250;
            c.save();
            c.scale(1f, 0.8f, x, y);
            tint(pb, Pal.GOLD, 0.35f + 0.6f * u);
            spr(c, as.circle, x, y, 230 * (1.5f - 0.5f * u), 230 * (1.5f - 0.5f * u), t * 160, pb);
            pic(c, as.vHalo, x, y, 210 * (1.6f - 0.6f * u), 210 * (1.6f - 0.6f * u), -t * 120, 0.4f + 0.5f * u, false);
            c.restore();
            plain(pb, 0.2f + 0.4f * u);
            spr(c, as.shadow, x, y + 2, 100 * (0.4f + 0.6f * u), 34 * (0.4f + 0.6f * u), 0, pb);
            float cy = y - 30 - H / 2 - drop;
            tint(pa, Pal.LIGHT + Data.GLACE, 0.7f);
            spr(c, as.streak, x, cy - 250, 560, 46, 90, pa);
            tint(pa, Pal.WHITE, 0.6f);
            spr(c, as.streak, x, cy - 190, 400, 18, 90, pa);
            spr(c, as.glow, x, cy, 220, 260, 0, pa);
            pic(c, as.vRelic, x, cy, W, H, 0, 1f, false);
            pic(c, as.vRelicGlow, x, cy, W, H, 0, 1f, true);
            return;
        }
        // pose : il rebondit un instant en touchant le sol, puis flotte
        float age = g.pillarAge, settle = (float) (Math.exp(-age * 5.0) * Math.cos(age * 13.0));
        float hover = 34 + 8 * (float) Math.sin(t * 2.2f) - 26 * settle, cy = y - hover - H / 2, pulse = 0.7f + 0.3f * (float) Math.sin(t * 4f);
        float open = Math.min(1f, age * 2.5f);
        // cercle magique au sol : runes dorees et bleutees qui tournent en sens inverse, halo, rayons
        c.save();
        c.scale(1f, 0.8f, x, y);
        tint(pa, Pal.LIGHT + Data.GLACE, 0.16f * open);
        spr(c, as.glow, x, y, 380, 380, 0, pa);
        tint(pb, Pal.GOLD, 0.95f * open);
        spr(c, as.circle, x, y, 250 * open, 250 * open, t * 26, pb);
        tint(pb, Pal.LIGHT + Data.GLACE, 0.8f * open);
        spr(c, as.circle, x, y, 170 * open, 170 * open, -t * 44, pb);
        pic(c, as.vHalo, x, y, 290 * open, 290 * open, -t * 30, 0.6f * open, false);
        pic(c, as.vRays, x, y, 330, 330, t * 18, 0.2f * open, true);
        c.restore();
        plain(pb, 0.45f);
        spr(c, as.shadow, x, y + 2, 84, 28, 0, pb);
        // colonne de lumiere qui monte du cristal
        pic(c, as.vPillar, x, cy - 330, 96, 760, 0, 0.5f * open * pulse, true);
        tint(pa, Pal.LIGHT + Data.GLACE, 0.45f * pulse);
        spr(c, as.glow, x, cy, 250, 300, 0, pa);
        // eclats en orbite et anneaux de runes : ce qui passe derriere, le cristal, puis ce qui passe devant
        for (int pass = 0; pass < 2; pass++) {
            boolean front = pass == 1;
            runeRing(c, x, cy - 46, 176, t * 70, Pal.GOLD, 0.95f * open, front);
            runeRing(c, x, cy + 50, 150, -t * 95, Pal.LIGHT + Data.GLACE, 0.9f * open, front);
            for (int k = 0; k < 4; k++) {
                double an = t * 1.5 + k * 1.5708;
                float sn = (float) Math.sin(an);
                if ((sn > 0) != front) continue;
                float sx = x + (float) Math.cos(an) * 78, sy = cy + sn * 22 + 6 * (float) Math.sin(t * 3 + k);
                pic(c, as.vShard, sx, sy, 20 + 5 * sn, 44 + 11 * sn, 8 * (float) Math.sin(t * 2 + k), 1f, false);
            }
            if (!front) {
                pic(c, as.vRelic, x, cy, W, H, 0, 1f, false);
                pic(c, as.vRelicGlow, x, cy, W, H, 0, pulse, true);
                pic(c, as.vRelicGlow, x, cy, W, H, 0, 0.45f, false);
            }
        }
        // etincelles qui montent dans la lumiere
        for (int k = 0; k < 8; k++) {
            float u = (t * 0.45f + k / 8f) % 1f;
            tint(pa, (k & 1) == 0 ? Pal.GOLD : Pal.WHITE, (1 - u) * open);
            spr(c, as.star, x + (float) Math.sin(k * 2.1f + t * 1.3f) * (30 + 14 * u), cy + H * 0.3f - u * 330, 20 - 10 * u, 20 - 10 * u, t * 120 + k * 40, pa);
        }
    }

    private void rocksFx(Canvas c, Game g, float t) {
        // rochers gardiens, ou blocs de glace de l'avalanche (plus gros, lumineux, avec une trainee de givre)
        int lv = g.rockLv();
        if (lv <= 0) return;
        boolean ice = g.sp[Data.F_AVALANCHE] > 0;
        int n = g.rockN();
        float rad = g.rockRad(), rs = g.rockSize();
        if (ice) {
            tint(pb, Pal.LIGHT + Data.GLACE, 0.22f);
            spr(c, as.ring[0], g.px, g.py - 20, rad * 2, rad * 1.6f, t * 60, pb);
        }
        for (int k = 0; k < n; k++) {
            double a = g.orbitA + k * Math.PI * 2 / n;
            float ox = g.px + (float) Math.cos(a) * rad, oy = g.py - 20 + (float) Math.sin(a) * rad * 0.8f;
            if (ice) {
                for (int j = 3; j >= 1; j--) {
                    double b = a - j * 0.13;
                    tint(pb, Pal.LIGHT + Data.GLACE, 0.5f - j * 0.13f);
                    spr(c, as.dot, g.px + (float) Math.cos(b) * rad, g.py - 20 + (float) Math.sin(b) * rad * 0.8f, (30 - j * 5) * rs, (30 - j * 5) * rs, 0, pb);
                }
                tint(pa, Pal.LIGHT + Data.GLACE, 0.6f);
                spr(c, as.glow, ox, oy, 80 * rs, 80 * rs, 0, pa);
            }
            if (!ice && g.xelem(2) >= 0) {
                tint(pa, Pal.LIGHT + g.xelem(2), 0.75f);
                spr(c, as.glow, ox, oy, 84 * rs, 84 * rs, 0, pa);
            }
            tint(pb, Pal.INK, 1);
            spr(c, as.part[Assets.CHIP], ox, oy, 38 * rs, 38 * rs, k * 50 + t * 120, pb);
            tint(pb, ice ? Pal.LIGHT + Data.GLACE : Pal.ELEM + Data.TERRE, 1);
            spr(c, as.part[Assets.CHIP], ox, oy, 29 * rs, 29 * rs, k * 50 + t * 120, pb);
            if (ice) {
                tint(pb, Pal.WHITE, 1);
                spr(c, as.part[Assets.CHIP], ox - 2 * rs, oy - 2 * rs, 14 * rs, 14 * rs, k * 50 + t * 120, pb);
            }
        }
    }

    private void starsFx(Canvas c, Game g, float t) {
        // etoiles gardiennes (et le rayon de l'astre veilleur)
        int ns = g.starCount();
        if (ns > 0) {
            float big = g.starEvo == 1 ? 2f : 1f;
            if (g.starEvo == 1 && g.beamLife > 0) {
                float sx = g.starX(0), sy = g.starY(0), dx = g.beamX - sx, dy = g.beamY - sy;
                float len = (float) Math.sqrt(dx * dx + dy * dy), ang = (float) Math.toDegrees(Math.atan2(dy, dx));
                tint(pa, Pal.ELEM + (g.xelem(0) >= 0 ? g.xelem(0) : Data.LUMIERE), 0.8f);
                spr(c, as.streak, sx + dx / 2, sy + dy / 2, len, 26 + 6 * (float) Math.sin(t * 40), ang, pa);
                tint(pa, Pal.WHITE, 0.9f);
                spr(c, as.streak, sx + dx / 2, sy + dy / 2, len, 9, ang, pa);
                spr(c, as.glow, g.beamX, g.beamY, 70, 70, 0, pa);
            }
            int halo = g.xelem(0) >= 0 ? Pal.LIGHT + g.xelem(0) : Pal.LIGHT + Data.GLACE;
            for (int k = 0; k < ns; k++) {
                // petit eclat blanc immobile : halo doux, croix fine, coeur vif ; seule la lumiere respire
                float sx = g.starX(k), sy = g.starY(k), br = 0.82f + 0.18f * (float) Math.sin(t * 4 + k * 1.7f), s = (g.starEvo == 1 ? 34 : 19) * br;
                tint(pa, halo, 0.55f);
                spr(c, as.glow, sx, sy, s * 2.8f, s * 2.8f, 0, pa);
                tint(pa, Pal.WHITE, 0.9f);
                spr(c, as.glow, sx, sy, s * 1.2f, s * 1.2f, 0, pa);
                spr(c, as.streak, sx, sy, s * 2.6f, s * 0.2f, 0, pa);
                spr(c, as.streak, sx, sy, s * 2.6f, s * 0.2f, 90, pa);
                spr(c, as.streak, sx, sy, s * 1.4f, s * 0.14f, 45, pa);
                spr(c, as.streak, sx, sy, s * 1.4f, s * 0.14f, 135, pa);
                tint(pb, Pal.WHITE, 1);
                spr(c, as.star, sx, sy, s * 0.8f, s * 0.8f, 0, pb);
            }
        }
    }

    /** Eclats fulgurants en vol : une tete brillante, et une gerbe de rayons fins qui s'ouvre vers l'arriere. */
    private void flashFx(Canvas c, Game g, float t) {
        if (g.flashes.isEmpty()) return;
        int fe = g.xelem(4), col = fe >= 0 ? Data.ELEM_COL[fe] : 0xFFBFE0FF, pal = fe >= 0 ? Pal.LIGHT + fe : Pal.LIGHT + Data.GLACE;
        pl.setStyle(Paint.Style.STROKE);
        pl.setStrokeCap(Paint.Cap.ROUND);
        for (int i = 0; i < g.flashes.size(); i++) {
            Game.Flash f = g.flashes.get(i);
            float u = 1 - f.life / f.max, a = Math.min(1f, u * 7f) * Math.min(1f, f.life / 0.22f);
            float len = 300 * f.size, hx = f.x + f.ux * len * 0.5f, hy = f.y + f.uy * len * 0.5f;
            double ang = Math.atan2(f.uy, f.ux);
            tint(pa, pal, 0.4f * a);
            spr(c, as.glow, f.x, f.y, len * 1.5f, 270 * f.size, (float) Math.toDegrees(ang), pa);
            for (int k = -6; k <= 6; k++) {
                double h = Math.sin((k + 9) * 91.7 + i * 13.1) * 43758.5453;
                float jit = (float) (h - Math.floor(h));
                double b = ang + Math.PI + k * 0.055;
                float ln = len * (k == 0 ? 1.2f : 0.5f + 0.55f * jit);
                float ex = hx + (float) Math.cos(b) * ln, ey = hy + (float) Math.sin(b) * ln;
                if (k == 0) {
                    pl.setStrokeWidth(22 * f.size + 3);
                    pl.setColor(Pal.alpha(col, 0.5f * a));
                    c.drawLine(hx, hy, ex, ey, pl);
                    pl.setStrokeWidth(9 * f.size + 1.5f);
                    pl.setColor(Pal.alpha(0xFFFFFFFF, a));
                } else {
                    pl.setStrokeWidth(3f * f.size + 0.8f);
                    pl.setColor(Pal.alpha((k & 1) == 0 ? 0xFFFFFFFF : col, a * (0.6f + 0.4f * jit)));
                }
                c.drawLine(hx, hy, ex, ey, pl);
            }
            tint(pa, Pal.WHITE, a);
            spr(c, as.glow, hx, hy, 130 * f.size + 14, 130 * f.size + 14, 0, pa);
            tint(pb, Pal.WHITE, a);
            spr(c, as.star, hx, hy, 56 * f.size + 8, 56 * f.size + 8, 0, pb);
        }
        pl.setStrokeCap(Paint.Cap.BUTT);
    }

    /** Champ d'orage : anneau d'eclairs qui crepite autour du mage. */
    /** Nombre au hasard stable (0 a 1) pour un instant donne : les eclairs changent sans rien memoriser. */
    private static float hash(int n) {
        double h = Math.sin(n * 12.9898 + 4.1414) * 43758.5453;
        return (float) (h - Math.floor(h));
    }

    /** Couleur du Champ d'orage : la foudre, la glace pour la Paralysie, ou l'element du sort qu'il a absorbe. */
    private static int fieldElem(Game g) {
        int fe = g.xelem(3);
        return fe >= 0 ? fe : g.fieldEvo == 2 ? Data.GLACE : Data.FOUDRE;
    }

    /** Champ d'orage, partie au sol (sous les personnages) : air charge, brume d'orage au bord, arcs qui traversent, anneau d'eclairs. */
    private void fieldGround(Canvas c, Game g, float t) {
        if (g.field <= 0 || g.fieldEvo == 3) return;
        float r = g.fieldR(), x = g.px, y = g.py, hot = Math.min(1f, g.fieldPulse / 0.18f);
        int el = fieldElem(g), glow = Pal.ELEM + el, light = Pal.LIGHT + el;
        c.save();
        c.scale(1f, 0.8f, x, y);
        // air charge : deux nappes de brume lumineuse qui tournent en sens inverse
        float hs = r * 2.33f;
        tint(pb, glow, 0.20f + 0.2f * hot);
        spr(c, as.vHaze, x, y, hs, hs, t * 14, pb);
        tint(pb, light, 0.14f + 0.14f * hot);
        spr(c, as.vHaze, x, y, hs * 0.82f, hs * 0.82f, -t * 22 + 70, pb);
        // brume d'orage sombre accrochee au bord
        for (int k = 0; k < 8; k++) {
            double an = k * 0.785 + t * 0.12;
            pic(c, as.vSmoke[k & 1], x + (float) Math.cos(an) * r * 0.98f, y + (float) Math.sin(an) * r * 0.98f, r * 0.62f, r * 0.62f, k * 47 + t * 8, 0.3f, false);
        }
        // arcs qui traversent le champ : discrets au repos, eclatants a chaque decharge
        float wp = t / 0.3f, wf = wp - (float) Math.floor(wp), wa = (0.14f + 0.86f * hot) * (float) Math.sin(Math.PI * wf), ws = r * 2 / 0.78f;
        int wi = (int) Math.floor(wp);
        tint(pb, glow, wa * 0.85f);
        spr(c, as.vWebG[wi & 1], x, y, ws, ws, hash(wi) * 360, pb);
        tint(pb, Pal.WHITE, wa);
        spr(c, as.vWebC[wi & 1], x, y, ws, ws, hash(wi) * 360, pb);
        // anneau d'eclairs : deux boucles qui naissent et meurent en se relayant, jamais deux fois la meme
        int rings = g.fieldEvo == 1 ? 3 : 2;
        for (int k = 0; k < rings; k++) {
            float ph = t / 0.24f + k / (float) rings, f = ph - (float) Math.floor(ph), al = (float) Math.sin(Math.PI * f);
            int id = (int) Math.floor(ph) * rings + k;
            float rs = r * 2 / 0.8f * (k == 2 ? 0.9f : 1f), rot = hash(id + 77) * 360;
            if (el == Data.FOUDRE && quality < 2) {
                // un lisere violet sous le halo, comme les vrais eclairs
                tint(pb, Pal.ELEM + Data.OMBRE, al * 0.45f);
                spr(c, as.vRingG[id % 3], x, y, rs * 1.035f, rs * 1.035f, rot, pb);
            }
            tint(pb, glow, al * 0.9f);
            spr(c, as.vRingG[id % 3], x, y, rs, rs, rot, pb);
            tint(pb, Pal.WHITE, al);
            spr(c, as.vRingC[id % 3], x, y, rs, rs, rot, pb);
        }
        c.restore();
    }

    /** Champ d'orage, par-dessus les personnages : la lueur de l'anneau et les etincelles qui sautent du bord. */
    private void fieldFx(Canvas c, Game g, float t) {
        if (g.field <= 0 || g.fieldEvo == 3) return;
        float r = g.fieldR(), x = g.px, y = g.py, hot = Math.min(1f, g.fieldPulse / 0.18f);
        int el = fieldElem(g);
        tint(pa, Pal.LIGHT + el, 0.08f + 0.16f * hot);
        spr(c, as.glow, x, y, r * 2.6f, r * 2.1f, 0, pa);
        if (quality < 2) {
            float ph = t / 0.24f, f = ph - (float) Math.floor(ph);
            int rings = g.fieldEvo == 1 ? 3 : 2, id = (int) Math.floor(ph) * rings;
            c.save();
            c.scale(1f, 0.8f, x, y);
            tint(pa, Pal.ELEM + el, (0.22f + 0.3f * hot) * (float) Math.sin(Math.PI * f));
            spr(c, as.vRingG[id % 3], x, y, r * 2 / 0.8f, r * 2 / 0.8f, hash(id + 77) * 360, pa);
            c.restore();
        }
        // petites branches qui sautent hors de l'anneau
        int col = el == Data.FOUDRE ? 0xFFFFF3A0 : el == Data.GLACE ? 0xFFBFEFFF : Data.ELEM_COL[el];
        for (int k = 0; k < 7; k++) {
            int tick = (int) (t * 9) + k * 13;
            double a = hash(tick) * Math.PI * 2;
            float bx = x + (float) Math.cos(a) * r, by = y + (float) Math.sin(a) * r * 0.8f;
            zig(c, bx, by, bx + (float) Math.cos(a) * 34, by + (float) Math.sin(a) * 27 - 10, 3, 9, col, 2.5f, k, t);
        }
    }

    /** Tempete glaciale : anneaux de givre en sens inverse, eclats de glace en orbite, neige en spirale, souffle qui s'etend. */
    private void blizFx(Canvas c, Game g, float t) {
        if (g.sp[Data.F_BLIZZARD] <= 0) return;
        float r = Data.ST[Data.F_BLIZZARD][4] * g.areaMul, x = g.px, y = g.py;
        tint(pb, Pal.LIGHT + Data.GLACE, 0.16f);
        spr(c, as.frost, x, y, r * 2.2f, r * 1.8f, t * 12, pb);
        tint(pb, Pal.LIGHT + Data.GLACE, 0.65f);
        spr(c, as.ring[0], x, y, r * 2, r * 1.6f, t * 30, pb);
        tint(pa, Pal.LIGHT + Data.GLACE, 0.22f);
        spr(c, as.glow, x, y, r * 2.6f, r * 2.1f, 0, pa);
        tint(pb, Pal.WHITE, 0.5f);
        spr(c, as.ring[1], x, y, r * 1.45f, r * 1.16f, -t * 55, pb);
        tint(pb, Pal.ELEM + Data.GLACE, 0.5f);
        spr(c, as.swirl, x, y, r * 1.9f, r * 1.5f, t * 90, pb);
        float pulse = (t * 0.5f) % 1f;
        tint(pb, Pal.WHITE, 0.5f * (1 - pulse));
        spr(c, as.ring[0], x, y, r * 2 * pulse, r * 1.6f * pulse, t * 40, pb);
        for (int k = 0; k < 16; k++) {
            float u = (t * 0.45f + k / 16f) % 1f, rad = r * u;
            double an = k * 0.8 + u * 5 + t * 0.6;
            tint(pb, Pal.WHITE, 0.9f * (1 - u));
            spr(c, as.dot, x + (float) Math.cos(an) * rad, y + (float) Math.sin(an) * rad * 0.8f, 9, 9, 0, pb);
        }
        for (int k = 0; k < 12; k++) {
            float rad = r * (0.5f + 0.045f * ((k * 7) % 10));
            double an = t * 1.7 * ((k & 1) == 0 ? 1 : -0.7) + k * 0.524;
            float sx = x + (float) Math.cos(an) * rad, sy = y - 14 + (float) Math.sin(an) * rad * 0.8f;
            float rot = (float) Math.toDegrees(an) + 90;
            tint(pb, Pal.INK, 1);
            spr(c, as.shard, sx, sy, 58, 22, rot, pb);
            tint(pb, Pal.LIGHT + Data.GLACE, 1);
            spr(c, as.shard, sx, sy, 48, 15, rot, pb);
            tint(pb, Pal.WHITE, 1);
            spr(c, as.shard, sx, sy, 26, 6, rot, pb);
        }
    }

    /** Eclair en zigzag entre deux points, qui change plusieurs fois par seconde. */
    private void zig(Canvas c, float x0, float y0, float x1, float y1, int segs, float amp, int col, float w, int seed, float t) {
        float dx = x1 - x0, dy = y1 - y0, len = (float) Math.sqrt(dx * dx + dy * dy) + 0.01f, nx = -dy / len, ny = dx / len;
        int tick = (int) (t * 22);
        pl.setStyle(Paint.Style.STROKE);
        pl.setStrokeCap(Paint.Cap.ROUND);
        pl.setStrokeWidth(w);
        pl.setColor(col);
        float px = x0, py = y0;
        for (int k = 1; k <= segs; k++) {
            float u = k / (float) segs;
            double h = Math.sin((seed * 12.9898 + k * 78.233 + tick * 37.719)) * 43758.5453;
            float off = k == segs ? 0 : (float) (h - Math.floor(h) - 0.5) * 2 * amp;
            float qx = x0 + dx * u + nx * off, qy = y0 + dy * u + ny * off;
            c.drawLine(px, py, qx, qy, pl);
            px = qx;
            py = qy;
        }
    }

    /** Grands effets des fusions, par-dessus tout le reste. */
    private void fusionFx(Canvas c, Game g, float t) {
        for (int i = 0; i < g.ffx.size(); i++) {
            float[] f = g.ffx.get(i);
            int kind = (int) f[0], seed = (int) f[6];
            float x = f[1], y = f[2], r = f[3], u = 1 - f[4] / f[5], fade = 1 - u;
            if (kind >= Game.FF_BOOM) {
                spellFx(c, kind, x, y, r, u, f[6], f.length > 7 ? (int) f[7] : 0, t);
            } else if (kind == Game.FF_ERUPT) {
                // colonne de lave qui jaillit puis retombe, onde de choc, bombes de lave
                float h = 560 * Math.min(1f, u * 5f) * (u > 0.55f ? 1 - (u - 0.55f) / 0.45f : 1f);
                tint(pa, Pal.ELEM + Data.FEU, 0.9f * fade);
                spr(c, as.glow, x, y, r * 3f, r * 2.2f, 0, pa);
                tint(pb, Pal.ELEM + Data.FEU, fade);
                spr(c, as.ring[0], x, y, r * 2 * (0.6f + 1.8f * u), r * 1.6f * (0.6f + 1.8f * u), seed * 30, pb);
                tint(pb, Pal.INK, 0.9f * fade);
                spr(c, as.streak, x, y - h / 2, h * 1.1f, r * 1.25f, 90, pb);
                tint(pa, Pal.ELEM + Data.FEU, 0.95f);
                spr(c, as.streak, x, y - h / 2, h * 1.1f, r * 1.05f, 90, pa);
                tint(pa, Pal.LIGHT + Data.FEU, 0.95f);
                spr(c, as.streak, x, y - h / 2, h, r * 0.6f, 90, pa);
                tint(pa, Pal.WHITE, 0.9f);
                spr(c, as.streak, x, y - h / 2, h * 0.9f, r * 0.24f, 90, pa);
                tint(pb, Pal.LIGHT + Data.FEU, fade);
                spr(c, as.flame[seed & 1], x, y - h, r * 1.3f, r * 1.6f, 0, pb);
                for (int k = 0; k < 8; k++) {
                    double an = seed + k * 0.785;
                    float bx = x + (float) Math.cos(an) * r * 1.9f * u, by = y - 20 + (float) Math.sin(an) * r * 0.6f * u - (520 * u - 560 * u * u);
                    tint(pb, Pal.INK, fade);
                    spr(c, as.dot, bx, by, 28, 28, 0, pb);
                    tint(pb, (k & 1) == 0 ? Pal.LIGHT + Data.FEU : Pal.ELEM + Data.FEU, fade);
                    spr(c, as.dot, bx, by, 20, 20, 0, pb);
                    tint(pa, Pal.LIGHT + Data.FEU, 0.6f * fade);
                    spr(c, as.glow, bx, by, 46, 46, 0, pa);
                }
            } else if (kind == Game.FF_JUDGE) {
                // colonne de lumiere doree, sceau au sol, eclairs qui tombent le long de la colonne
                c.save();
                c.scale(1f, 0.8f, x, y);
                tint(pb, Pal.GOLD, fade);
                spr(c, as.circle, x, y, r * 3.0f * (1 + 0.3f * u), r * 3.0f * (1 + 0.3f * u), t * 160, pb);
                c.restore();
                tint(pa, Pal.GOLD, 0.8f * fade);
                spr(c, as.glow, x, y, r * 3f, r * 2f, 0, pa);
                float w = r * 1.5f * (1 - u * 0.75f);
                tint(pa, Pal.ELEM + Data.LUMIERE, 0.8f * fade);
                spr(c, as.beam, x, y - 460, w, 920, 0, pa);
                tint(pa, Pal.LIGHT + Data.LUMIERE, 0.95f * fade);
                spr(c, as.beam, x, y - 460, w * 0.55f, 920, 0, pa);
                tint(pa, Pal.WHITE, fade);
                spr(c, as.beam, x, y - 460, w * 0.22f, 920, 0, pa);
                if (u < 0.7f) {
                    int a8 = (int) (255 * (1 - u / 0.7f));
                    for (int k = 0; k < 3; k++) zig(c, x + (k - 1) * r * 0.9f, y - 620, x + (k - 1) * r * 0.25f, y, 8, 26, (a8 << 24) | (k == 1 ? 0xFFFFFF : 0xFFE680), k == 1 ? 5 : 3, seed + k, t);
                }
            } else if (kind == Game.FF_HOLE) {
                // le trou noir se referme puis eclate : onde violette, rayons, eclair blanc
                tint(pb, Pal.ELEM + Data.OMBRE, fade);
                spr(c, as.ring[1], x, y, r * 2 * (0.3f + 2.4f * u), r * 1.6f * (0.3f + 2.4f * u), seed * 20, pb);
                tint(pb, Pal.LIGHT + Data.ARCANE, 0.7f * fade);
                spr(c, as.ring[0], x, y, r * 2 * (0.2f + 1.7f * u), r * 1.6f * (0.2f + 1.7f * u), -seed * 20, pb);
                for (int k = 0; k < 12; k++) {
                    float len = r * (0.7f + 1.6f * u), an = k * 30 + seed * 9;
                    double ar = Math.toRadians(an);
                    tint(pa, (k & 1) == 0 ? Pal.LIGHT + Data.OMBRE : Pal.WHITE, 0.8f * fade);
                    spr(c, as.streak, x + (float) Math.cos(ar) * len * 0.6f, y + (float) Math.sin(ar) * len * 0.6f, len, 12, an, pa);
                }
                tint(pa, Pal.WHITE, fade * fade);
                spr(c, as.glow, x, y, r * 3.4f, r * 3.4f, 0, pa);
                if (u < 0.3f) {
                    tint(pb, Pal.INK, 1);
                    spr(c, as.dot, x, y, r * 1.2f * (1 - u / 0.3f), r * 1.2f * (1 - u / 0.3f), 0, pb);
                }
            } else if (kind == Game.FF_PLASMA) {
                // eclat de plasma : etoile blanche, anneau de feu, arcs electriques
                tint(pb, Pal.ELEM + Data.FEU, fade);
                spr(c, as.ring[0], x, y, r * 2 * (0.5f + 1.2f * u), r * 1.6f * (0.5f + 1.2f * u), seed * 40, pb);
                for (int k = 0; k < 8; k++) {
                    float len = r * (0.6f + 1.1f * u), an = k * 45 + seed * 11;
                    double ar = Math.toRadians(an);
                    tint(pa, (k & 1) == 0 ? Pal.LIGHT + Data.FOUDRE : Pal.LIGHT + Data.FEU, 0.9f * fade);
                    spr(c, as.streak, x + (float) Math.cos(ar) * len * 0.55f, y + (float) Math.sin(ar) * len * 0.55f, len, 11, an, pa);
                }
                tint(pa, Pal.WHITE, fade);
                spr(c, as.glow, x, y, r * 2.4f, r * 2.4f, 0, pa);
                int a8 = (int) (255 * fade);
                for (int k = 0; k < 4; k++) {
                    double ar = seed + k * 1.57 + u;
                    zig(c, x, y, x + (float) Math.cos(ar) * r * 1.5f, y + (float) Math.sin(ar) * r * 1.2f, 6, 18, (a8 << 24) | 0xBFEFFF, 3, seed + k, t);
                }
            } else if (kind == Game.FF_WAVE) {
                // onde de braise : anneau de feu qui part du mage et s'etend
                float rr = r * (0.15f + 0.85f * u);
                tint(pa, Pal.ELEM + Data.FEU, 0.35f * fade);
                spr(c, as.glow, x, y, rr * 2.4f, rr * 1.9f, 0, pa);
                pl.setStyle(Paint.Style.STROKE);
                c.save();
                c.scale(1f, 0.8f, x, y);
                pl.setStrokeWidth(26 * fade + 4);
                pl.setColor(Pal.alpha(0xFFFF7A1E, 0.75f * fade));
                c.drawCircle(x, y, rr, pl);
                pl.setStrokeWidth(8 * fade + 2);
                pl.setColor(Pal.alpha(0xFFFFF0B0, fade));
                c.drawCircle(x, y, rr, pl);
                c.restore();
                for (int k = 0; k < 14; k++) {
                    double ar = seed + k * 0.449;
                    tint(pb, (k & 1) == 0 ? Pal.LIGHT + Data.FEU : Pal.ELEM + Data.FEU, fade);
                    spr(c, as.flame[k & 1], x + (float) Math.cos(ar) * rr, y + (float) Math.sin(ar) * rr * 0.8f - 10, 34, 44, 0, pb);
                }
            } else if (kind == Game.FF_FLASH) {
                // eclat fulgurant : gerbe de rayons fins qui s'ouvre puis s'eteint, un rayon epais au centre
                float ang = f[6], grow = Math.min(1f, u * 4f);
                pl.setStyle(Paint.Style.STROKE);
                pl.setStrokeCap(Paint.Cap.ROUND);
                for (int k = -5; k <= 5; k++) {
                    double h = Math.sin((k + 7) * 91.7 + r) * 43758.5453;
                    float jit = (float) (h - Math.floor(h));
                    double a = ang + k * 0.075 + (jit - 0.5) * 0.03;
                    float len = r * grow * (k == 0 ? 1f : 0.55f + 0.4f * jit);
                    float ex = x + (float) Math.cos(a) * len, ey = y + (float) Math.sin(a) * len;
                    if (k == 0) {
                        pl.setStrokeWidth(16 * fade + 2);
                        pl.setColor(Pal.alpha(0xFFBFE0FF, 0.5f * fade));
                        c.drawLine(x, y, ex, ey, pl);
                        pl.setStrokeWidth(7 * fade + 1);
                    } else {
                        pl.setStrokeWidth(2.5f * fade + 0.8f);
                    }
                    pl.setColor(Pal.alpha(0xFFFFFFFF, fade));
                    c.drawLine(x, y, ex, ey, pl);
                }
                pl.setStrokeCap(Paint.Cap.BUTT);
                tint(pa, Pal.WHITE, 0.8f * fade);
                spr(c, as.glow, x, y, 90, 90, 0, pa);
            } else if (kind == Game.FF_ZAP) {
                tint(pa, Pal.LIGHT + Data.GLACE, fade);
                spr(c, as.glow, x, y, 80, 80, 0, pa);
                tint(pb, Pal.ELEM + Data.GLACE, fade);
                spr(c, as.vRingG[seed % 3], x, y, 84, 84, seed * 40, pb);
                tint(pb, Pal.WHITE, fade);
                spr(c, as.vRingC[seed % 3], x, y, 84, 84, seed * 40, pb);
                tint(pb, Pal.WHITE, fade);
                spr(c, as.star, x, y - 14, 34, 34, seed * 30, pb);
            } else if (kind == Game.FF_SNOW) {
                // salve de l'avalanche : souffle de neige et eclats qui partent en cercle
                tint(pb, Pal.WHITE, 0.8f * fade);
                spr(c, as.ring[0], x, y, r * 2 * (0.9f + 0.7f * u), r * 1.6f * (0.9f + 0.7f * u), seed * 30, pb);
                tint(pa, Pal.LIGHT + Data.GLACE, 0.5f * fade);
                spr(c, as.glow, x, y, r * 3f, r * 2.4f, 0, pa);
                for (int k = 0; k < 16; k++) {
                    double ar = seed + k * 0.3927;
                    float rad = r * (1f + 0.5f * u);
                    tint(pb, Pal.WHITE, fade);
                    spr(c, as.part[Assets.PUFF], x + (float) Math.cos(ar) * rad, y + (float) Math.sin(ar) * rad * 0.8f, 34 + 20 * u, 34 + 20 * u, k * 40, pb);
                }
            }
        }
    }

    /** Ce qui tourne autour des equipiers (rochers, etoiles, bouclier, tempete) : dessine comme pour soi, a leur place. */
    /** Partie au sol des effets peints (ondes de choc, plaques, halos) : sous les personnages, aplatie comme le sol. */
    private void spellGround(Canvas c, Game g, float t) {
        for (int i = 0; i < g.ffx.size(); i++) {
            float[] f = g.ffx.get(i);
            int kind = (int) f[0];
            if (kind < Game.FF_BOOM || f.length < 8) continue;
            float x = f[1], y = f[2], r = f[3], u = 1 - f[4] / f[5], fade = 1 - u;
            int seed = (int) f[6], par = (int) f[7];
            if (kind == Game.FF_TIDE && par != 1) continue;
            if (kind == Game.FF_SHIELD) y += 24;
            c.save();
            c.scale(1f, 0.8f, x, y);
            switch (kind) {
                case Game.FF_BOOM:
                    if (r >= 40) {
                        tint(pb, Pal.LIGHT + Math.max(0, Math.min(7, par)), fade * 0.6f);
                        spr(c, as.vShock, x, y, r * 2.3f * (0.45f + 0.75f * u), r * 2.3f * (0.45f + 0.75f * u), seed * 40, pb);
                    }
                    break;
                case Game.FF_NOVA: {
                    float grow = Math.min(1f, u * 1.6f);
                    pic(c, as.vFrost, x, y, r * 2.2f * Math.min(1f, u * 3 + 0.3f), r * 2.2f * Math.min(1f, u * 3 + 0.3f), seed * 30, fade * 0.8f, false);
                    tint(pb, Pal.LIGHT + Data.GLACE, fade);
                    spr(c, as.vShock, x, y, r * 2.4f * (0.2f + 0.8f * grow), r * 2.4f * (0.2f + 0.8f * grow), seed * 20, pb);
                    tint(pb, Pal.WHITE, fade * 0.7f);
                    spr(c, as.vShock, x, y, r * 2.4f * (0.1f + 0.72f * grow), r * 2.4f * (0.1f + 0.72f * grow), -seed * 20, pb);
                    break;
                }
                case Game.FF_QUAKE:
                    tint(pb, Pal.LIGHT + Data.TERRE, fade * 0.85f);
                    spr(c, as.vShock, x, y, r * 2.4f * (0.3f + 0.8f * u), r * 2.4f * (0.3f + 0.8f * u), seed * 20, pb);
                    tint(pb, Pal.INK, fade * 0.5f);
                    spr(c, as.vShock, x, y, r * 2.4f * (0.2f + 0.7f * u), r * 2.4f * (0.2f + 0.7f * u), -seed * 20, pb);
                    break;
                case Game.FF_TIDE:
                    tint(pb, Pal.LIGHT + Data.EAU, fade * 0.8f);
                    spr(c, as.vShock, x, y, r * 2.3f * (0.25f + 0.75f * u), r * 2.3f * (0.25f + 0.75f * u), seed * 20, pb);
                    break;
                case Game.FF_BOLT:
                    pic(c, as.vSpark[seed & 1], x, y, r * 2.8f, r * 2.8f, seed * 50, fade, false);
                    break;
                case Game.FF_PILLAR:
                    pic(c, as.vHalo, x, y, r * 2.7f * (0.7f + 0.5f * u), r * 2.7f * (0.7f + 0.5f * u), t * 120 + seed, fade, false);
                    pic(c, as.vRays, x, y, r * 3.6f, r * 3.6f, -t * 60 + seed, fade * 0.7f, true);
                    break;
                case Game.FF_SHIELD:
                    pic(c, as.vHalo, x, y, r * 2.4f * (0.3f + 0.8f * u), r * 2.4f * (0.3f + 0.8f * u), t * 90, fade, false);
                    break;
                case Game.FF_VOID:
                    tint(pb, Pal.LIGHT + Data.ARCANE, fade);
                    spr(c, as.vShock, x, y, r * 2.7f * (0.2f + 0.9f * u), r * 2.7f * (0.2f + 0.9f * u), seed * 20, pb);
                    break;
                case Game.FF_STRIKE:
                    // le sol s'electrise sous l'ennemi frappe
                    tint(pb, Pal.ELEM + (par < 0 ? Data.FOUDRE : Math.min(7, par)), fade * 0.85f);
                    spr(c, as.vWebG[seed & 1], x, y, 96, 96, seed * 50, pb);
                    tint(pb, Pal.WHITE, fade);
                    spr(c, as.vWebC[seed & 1], x, y, 96, 96, seed * 50, pb);
                    break;
                default:
                    break;
            }
            c.restore();
        }
    }

    /** Effets peints des sorts de base : explosion d'un element, nova, seisme, lame d'eau, eclair, colonne, pics, bouclier, implosion. */
    private void spellFx(Canvas c, int kind, float x, float y, float r, float u, float ang, int par, float t) {
        float fade = 1 - u;
        int seed = (int) ang;
        switch (kind) {
            case Game.FF_BOOM:
                boom(c, Math.max(0, Math.min(7, par)), x, y, r, u, seed);
                break;
            case Game.FF_NOVA: {
                // onde de givre : plaque de glace, deux anneaux, couronne de cristaux qui poussent
                float al = Math.min(1f, fade * 2.5f);
                tint(pa, Pal.LIGHT + Data.GLACE, fade * fade * 0.5f);
                spr(c, as.glow, x, y, r * 2.8f, r * 2.3f, 0, pa);
                float size = (36 + r * 0.16f) * Math.min(1f, u * 4);
                for (int k = 0; k < 10; k++) {
                    double an = seed + k * 0.628;
                    float rad = r * 0.86f * Math.min(1f, u * 2.2f + 0.25f), sz = size * (0.8f + (k % 3) * 0.2f);
                    pic(c, as.vCrystal, x + (float) Math.cos(an) * rad, y + (float) Math.sin(an) * rad * 0.8f - sz * 0.4f, sz, sz, 0, al, false);
                }
                break;
            }
            case Game.FF_QUAKE: {
                // seisme : le sol se fend, l'onde court, des pointes de roche se dressent puis retombent, la poussiere monte
                float g = u < 0.2f ? u / 0.2f : 1f - (u - 0.2f) / 0.8f * 0.7f, sz = 44 + r * 0.2f;
                for (int k = 0; k < 8; k++) {
                    double an = seed + k * 0.785;
                    float cx = x + (float) Math.cos(an) * r * 0.72f, cy = y + (float) Math.sin(an) * r * 0.58f, s2 = sz * (0.8f + (k % 3) * 0.2f);
                    pic(c, as.vSpike, cx, cy - s2 * 0.42f * g, s2, s2 * g, 0, Math.min(1f, fade * 3f), false);
                }
                // poussiere : six bouffees sur le pourtour, le mage reste visible au centre
                float ff = u * (Assets.BOOM_N - 0.8f);
                int k = Math.min(Assets.BOOM_N - 1, (int) ff);
                for (int q = 0; q < 6; q++) {
                    double an = seed * 0.7 + q * 1.047;
                    pic(c, as.boom[Data.TERRE][k], x + (float) Math.cos(an) * r * 0.62f, y + (float) Math.sin(an) * r * 0.5f - 10, r * 1.15f, r * 0.95f, q * 60 + seed, 0.7f, false);
                }
                break;
            }
            case Game.FF_TIDE: {
                // lame d'eau : un croissant d'ecume qui file (ou revient pour le ressac) ; la maree haute en lance six
                float uu = par == 2 ? 1 - u : u, al = Math.min(1f, fade * 2.2f);
                int n = par == 1 ? 6 : 1;
                for (int k = 0; k < n; k++) {
                    double a = ang + k * 6.283 / n;
                    float d = r * (0.25f + 0.75f * uu), size = r * (0.7f + 0.75f * uu) * (par == 1 ? 0.72f : 1f);
                    float cx = x + (float) Math.cos(a) * (d - 0.435f * size), cy = y + (float) Math.sin(a) * (d - 0.435f * size);
                    pic(c, as.vWave, cx, cy, size, size, (float) Math.toDegrees(a), al, false);
                    pic(c, as.vWave, cx, cy, size, size, (float) Math.toDegrees(a), al * 0.3f, true);
                }
                break;
            }
            case Game.FF_BOLT: {
                // eclair peint qui tombe du ciel, sol electrise ; la foudre de titan est bien plus large
                float sc = par == 2 ? 2.3f : 1f, h = par == 2 ? 880 : 760, w = h * 0.25f * sc, al = u < 0.45f ? 1f : fade / 0.55f;
                int v = seed % 3;
                tint(pa, Pal.WHITE, fade * 0.9f);
                spr(c, as.glow, x, y, r * 3.4f, r * 2.6f, 0, pa);
                pic(c, as.vBolt[v], x, y - h / 2 + 6, w, h, 0, al, false);
                if ((((int) (t * 40)) & 1) == 0) pic(c, as.vBolt[(v + 1) % 3], x, y - h / 2 + 6, w * 0.9f, h, 0, al * 0.7f, true);
                break;
            }
            case Game.FF_PILLAR: {
                // rayon celeste : halo et rayons au sol, colonne de lumiere qui s'affine
                float h = 920, w = r * 2.1f * (1 - u * 0.5f), al = Math.min(1f, fade * 1.8f);
                pic(c, as.vPillar, x, y - h / 2 + 24, w, h, 0, al, false);
                pic(c, as.vPillar, x, y - h / 2 + 24, w * 0.6f, h, 0, al * 0.7f, true);
                tint(pa, Pal.WHITE, fade * 0.8f);
                spr(c, as.glow, x, y, r * 2.6f, r * 2f, 0, pa);
                break;
            }
            case Game.FF_SPIKE: {
                float g = u < 0.2f ? u / 0.2f : 1f - (u - 0.2f) / 0.8f * 0.6f, sz = r * 2.4f;
                pic(c, as.vSpike, x, y - sz * 0.42f * g, sz, sz * g, 0, Math.min(1f, fade * 3f), false);
                break;
            }
            case Game.FF_SHIELD: {
                // le bouclier eclate : la bulle s'ouvre, les rayons jaillissent
                pic(c, as.vRays, x, y, r * 2.8f, r * 2.8f, t * 90 + seed, fade * 0.8f, true);
                pic(c, as.vDome, x, y, r * 2f * (0.4f + 0.7f * u), r * 2f * (0.4f + 0.7f * u), 0, fade, false);
                break;
            }
            case Game.FF_STRIKE: {
                // petit eclair du Champ d'orage : il tombe sur l'ennemi, net pendant un instant, puis s'efface
                float h = 220 + (seed % 5) * 24, w = h * 0.25f, al = u < 0.4f ? 1f : fade / 0.6f;
                int v = seed % 3;
                if (par < 0) {
                    pic(c, as.vBolt[v], x, y - h / 2 + 4, w, h, 0, al, false);
                    pic(c, as.vBolt[v], x, y - h / 2 + 4, w * 0.7f, h, 0, al * 0.5f, true);
                } else {
                    tint(pb, Pal.ELEM + Math.min(7, par), al);
                    spr(c, as.vBolt[v], x, y - h / 2 + 4, w, h, 0, pb);
                    tint(pa, Pal.WHITE, al * 0.8f);
                    spr(c, as.vBolt[v], x, y - h / 2 + 4, w * 0.6f, h, 0, pa);
                }
                tint(pa, Pal.WHITE, fade * 0.8f);
                spr(c, as.glow, x, y - 8, 96, 64, 0, pa);
                break;
            }
            default: {
                // implosion d'une singularite : le disque se referme, puis l'onde et l'eclair blanc
                float sh = Math.max(0f, 1 - u * 3f);
                if (sh > 0) pic(c, as.vVoid, x, y - 6, r * 2.8f * sh, r * 2.4f * sh, t * 600, 1f, false);
                for (int k = 0; k < 10; k++) {
                    float len = r * (0.5f + 1.3f * u), an = k * 36 + seed * 9;
                    double ar = Math.toRadians(an);
                    tint(pa, (k & 1) == 0 ? Pal.LIGHT + Data.ARCANE : Pal.WHITE, 0.8f * fade);
                    spr(c, as.streak, x + (float) Math.cos(ar) * len * 0.6f, y + (float) Math.sin(ar) * len * 0.5f, len, 10, an, pa);
                }
                tint(pa, Pal.WHITE, fade * fade);
                spr(c, as.glow, x, y, r * 3f, r * 3f, 0, pa);
                break;
            }
        }
    }

    private void mateAuras(Canvas c, Game g, float t) {
        float px = g.px, py = g.py, area = g.areaMul, beam = g.beamLife, nova = g.novaT;
        int rock = g.sp[Data.S_BOULDER], rockEvo = g.rockEvo, star = g.star, starEvo = g.starEvo, bliz = g.sp[Data.F_BLIZZARD], proj = g.projBonus, ava = g.sp[Data.F_AVALANCHE];
        for (Mp.Mate m : g.mp.mates) {
            if (!m.on || !m.alive) continue;
            g.px = m.x;
            g.py = m.y;
            g.areaMul = m.area;
            g.sp[Data.S_BOULDER] = m.ice ? 0 : m.rockLv;
            g.sp[Data.F_AVALANCHE] = m.ice ? 1 : 0;
            g.rockEvo = m.rockEvo;
            g.projBonus = m.extraRock ? 1 : 0;
            g.star = m.star;
            g.starEvo = m.starEvo;
            g.beamLife = 0;
            g.novaT = 0;
            g.sp[Data.F_BLIZZARD] = m.blizzard ? 1 : 0;
            blizFx(c, g, t);
            rocksFx(c, g, t);
            starsFx(c, g, t);
            if (m.shield) {
                tint(pa, Pal.LIGHT + Data.LUMIERE, 0.2f);
                spr(c, as.glow, m.x, m.y - 28, 130, 130, 0, pa);
                tint(pb, Pal.LIGHT + Data.LUMIERE, 0.85f);
                spr(c, as.ring[1], m.x, m.y - 28, 92, 100, t * 50, pb);
            }
        }
        g.px = px;
        g.py = py;
        g.areaMul = area;
        g.beamLife = beam;
        g.novaT = nova;
        g.sp[Data.S_BOULDER] = rock;
        g.sp[Data.F_AVALANCHE] = ava;
        g.rockEvo = rockEvo;
        g.star = star;
        g.starEvo = starEvo;
        g.sp[Data.F_BLIZZARD] = bliz;
        g.projBonus = proj;
    }

    /** Les autres joueurs : mage, pseudo et petite barre de vie. */
    /** Marque de l'administrateur, visible de tous : halo dore au sol, couronne qui flotte au-dessus de la tete. */
    private void crown(Canvas c, float x, float y, float t) {
        c.save();
        c.scale(1f, 0.8f, x, y);
        pic(c, as.vHalo, x, y, 96, 96, t * 70, 0.7f, false);
        c.restore();
        float cy = y - 96 + 3 * (float) Math.sin(t * 3);
        tint(pa, Pal.GOLD, 0.35f);
        spr(c, as.glow, x, cy, 70, 56, 0, pa);
        pic(c, as.vCrown, x, cy, 36, 27, 0, 1f, false);
        tint(pa, Pal.WHITE, 0.5f + 0.5f * (float) Math.sin(t * 6));
        spr(c, as.star, x + 14, cy - 10, 12, 12, t * 200, pa);
    }

    private void mates(Canvas c, Game g) {
        for (Mp.Mate m : g.mp.mates) {
            if (!m.on || !m.alive) continue;
            float x = m.x, y = m.y, s = 78;
            plain(pb, 0.5f);
            spr(c, as.shadow, x, y, 50, 20, 0, pb);
            Bitmap b = as.mage[m.cls];
            int fw = b.getWidth() / 4, fh = b.getHeight();
            int fr = m.moving ? ((int) (m.anim * 8)) & 3 : 0;
            pb.setColorFilter(null);
            pb.setAlpha(255);
            if (m.flip) {
                c.save();
                c.scale(-1, 1, x, y);
            }
            src.set(fr * fw, 0, fr * fw + fw, fh);
            dst.set(x - s / 2, y - s * Data.ANCHOR, x + s / 2, y + s * (1 - Data.ANCHOR));
            c.drawBitmap(b, src, dst, pb);
            if (m.flip) c.restore();
            float w = 52, f = Math.max(0f, Math.min(1f, m.hp));
            pf.setStyle(Paint.Style.FILL);
            pf.setColor(0xFF101014);
            c.drawRect(x - w / 2 - 2, y + 14, x + w / 2 + 2, y + 23, pf);
            pf.setColor(0xFF53E6CF);
            c.drawRect(x - w / 2, y + 16, x - w / 2 + w * f, y + 21, pf);
            if (m.admin) crown(c, x, y, g.time);
            pt.setTextSize(22);
            pt.setColor(0xFF101014);
            c.drawText(m.name, x + 1.5f, y - 74 + 1.5f, pt);
            pt.setColor(0xFF53E6CF);
            c.drawText(m.name, x, y - 74, pt);
        }
    }

    private void player(Canvas c, Game g, float t) {
        if (g.down) return;
        float x = g.px, y = g.py, s = 78;
        if (g.sp[Data.S_SHIELD] > 0 && g.shieldUp) {
            // bulle doree a alveoles ; une seconde bulle pour le Double rempart, un halo au sol pour l'Aura benie
            float pul = 1f + 0.05f * (float) Math.sin(t * 4);
            if (g.spEvo[Data.S_SHIELD] == 3) {
                float ar = 115 * g.areaMul;
                c.save();
                c.scale(1f, 0.8f, x, y);
                pic(c, as.vHalo, x, y, ar * 2.3f, ar * 2.3f, t * 50, 0.75f, false);
                pic(c, as.vRays, x, y, ar * 2.7f, ar * 2.7f, -t * 30, 0.3f, true);
                c.restore();
            }
            tint(pa, Pal.LIGHT + Data.LUMIERE, 0.2f);
            spr(c, as.glow, x, y - 28, 140, 140, 0, pa);
            if (g.shieldN > 1) pic(c, as.vDome, x, y - 28, 136 * pul, 144 * pul, 0, 0.5f, false);
            pic(c, as.vDome, x, y - 28, 106 * pul, 114 * pul, 0, 0.8f, false);
            pic(c, as.vDome, x, y - 28, 106 * pul, 114 * pul, 0, 0.25f, true);
        }
        if (g.buffT > 0) {
            tint(pb, Pal.GOLD, 0.7f);
            spr(c, as.ring[0], x, y, 70, 34, -t * 90, pb);
        }
        tint(pa, Pal.WHITE, 0.2f);
        spr(c, as.glow, x, y - 24, 170, 170, 0, pa);
        Bitmap b = as.mage[g.cls];
        int fw = b.getWidth() / 4, fh = b.getHeight();
        int fr = g.moving ? ((int) (g.anim * 8)) & 3 : 0;
        boolean blink = g.inv > 0 && g.state == Game.RUN && (((int) (t * 16)) & 1) == 0;
        pb.setColorFilter(g.hurtFlash > 0 ? fHurt : g.chill > 0 ? fFrozen : null);
        pb.setAlpha(blink ? 120 : 255);
        if (g.flip) {
            c.save();
            c.scale(-1, 1, x, y);
        }
        src.set(fr * fw, 0, fr * fw + fw, fh);
        dst.set(x - s / 2, y - s * Data.ANCHOR, x + s / 2, y + s * (1 - Data.ANCHOR));
        c.drawBitmap(b, src, dst, pb);
        if (g.flip) c.restore();
        // barre de vie sous le mage
        float w = 52, f = Math.max(0f, Math.min(1f, g.hp / g.maxHp));
        pf.setStyle(Paint.Style.FILL);
        pf.setColor(0xFF101014);
        c.drawRect(x - w / 2 - 2, y + 14, x + w / 2 + 2, y + 23, pf);
        pf.setColor(f > 0.3f ? 0xFF4CD964 : 0xFFE05454);
        c.drawRect(x - w / 2, y + 16, x - w / 2 + w * f, y + 21, pf);
    }

    private void particles(Canvas c, Particles ps) {
        for (int pass = 0; pass < 2; pass++) {
            Paint p = pass == 0 ? pb : pa;
            for (int i = 0; i < ps.n; i++) {
                if (ps.add[i] != (pass == 1)) continue;
                float f = ps.life[i] / ps.max[i];
                float s = ps.s1[i] + (ps.s0[i] - ps.s1[i]) * f;
                if (s < 0.5f) continue;
                tint(p, ps.pal[i], ps.a0[i] * Math.min(1f, f * 2.5f));
                Bitmap b = as.part[ps.spr[i]];
                int sp = ps.spr[i];
                if (sp == Assets.STREAK) spr(c, b, ps.x[i], ps.y[i], s, s * 0.25f, ps.rot[i], p);
                else if (sp == Assets.SHARD) spr(c, b, ps.x[i], ps.y[i], s, s * 0.34f, ps.rot[i], p);
                else if (sp == Assets.FLAME || sp == Assets.FLAME + 1) spr(c, b, ps.x[i], ps.y[i], s * 0.75f, s, 0, p);
                else if (sp == Assets.DOT || sp == Assets.GLOW) spr(c, b, ps.x[i], ps.y[i], s, s, 0, p);
                else spr(c, b, ps.x[i], ps.y[i], s, s, ps.rot[i], p);
            }
        }
    }

    private void effects(Canvas c, Game g, float t) {
        for (int i = 0; i < g.fxs.size(); i++) {
            Game.Fx f = g.fxs.get(i);
            float k = f.life / f.max;
            switch (f.kind) {
                case Game.FX_RING: {
                    float r = f.r * (0.25f + 0.75f * (1 - k));
                    tint(pb, f.col, Math.min(1f, k * 2.2f));
                    spr(c, as.ring[f.seed & 1], f.x, f.y, r * 2, r * 1.6f, f.seed, pb);
                    break;
                }
                case Game.FX_BOLT: {
                    float dx = f.x2 - f.x, dy = f.y2 - f.y, len = (float) Math.sqrt(dx * dx + dy * dy) + 0.01f;
                    int seg = Math.max(2, Math.min(16, (int) (len / 46)));
                    float nx = -dy / len, ny = dx / len;
                    int seed = f.seed + (int) (t * 30);
                    for (int pass = 0; pass < 3; pass++) {
                        pl.setStrokeWidth(pass == 0 ? 22 : pass == 1 ? 9 : 3.5f);
                        pl.setColor(pass == 0 ? Pal.alpha(Pal.C[f.col], 0.22f * k + 0.06f) : pass == 1 ? Pal.alpha(Pal.C[f.col], 0.75f * k + 0.2f) : Pal.alpha(0xFFFFFFFF, Math.min(1f, k * 2)));
                        float px = f.x, py = f.y;
                        for (int s = 1; s <= seg; s++) {
                            float u = s / (float) seg;
                            float j = s == seg ? 0 : ((Game.hash(seed, s) & 255) / 255f - 0.5f) * 34;
                            float qx = f.x + dx * u + nx * j, qy = f.y + dy * u + ny * j;
                            c.drawLine(px, py, qx, qy, pl);
                            px = qx;
                            py = qy;
                        }
                    }
                    break;
                }
                case Game.FX_BEAM: {
                    float w = f.r * 1.7f * (0.5f + 0.5f * k);
                    tint(pa, f.col, Math.min(1f, k * 2f));
                    spr(c, as.beam, f.x, f.y - 500, w, 1000, 0, pa);
                    tint(pa, Pal.WHITE, Math.min(1f, k * 2f));
                    spr(c, as.beam, f.x, f.y - 500, w * 0.45f, 1000, 0, pa);
                    break;
                }
                case Game.FX_SLASH: {
                    float d = f.r * (0.25f + 0.75f * (1 - k));
                    float ca = (float) Math.cos(f.x2), sa = (float) Math.sin(f.x2);
                    tint(pb, f.col, Math.min(1f, k * 2.5f));
                    spr(c, as.slash, f.x + ca * d, f.y + sa * d, f.r * 1.1f * (0.5f + 0.5f * (1 - k)), f.r * 0.5f, (float) Math.toDegrees(f.x2) + 90, pb);
                    tint(pb, Pal.WHITE, Math.min(1f, k * 2.5f) * 0.9f);
                    spr(c, as.slash, f.x + ca * (d - 12), f.y + sa * (d - 12), f.r * 0.8f * (0.5f + 0.5f * (1 - k)), f.r * 0.3f, (float) Math.toDegrees(f.x2) + 90, pb);
                    break;
                }
                case Game.FX_SHOCK:
                    tint(pa, f.col, k * 0.8f);
                    spr(c, as.glow, f.x, f.y, f.r * 3, f.r * 3, 0, pa);
                    break;
                default: {
                    float r = f.r * (0.4f + 0.6f * (1 - k));
                    tint(pb, f.col, Math.min(1f, k * 2f) * 0.9f);
                    spr(c, as.frost, f.x, f.y, r * 2.3f, r * 1.85f, f.seed, pb);
                    break;
                }
            }
        }
    }

    // ------------------------------------------------------------------ ambiance

    private void overlay(Canvas c, Game g, float vw, float vh, float t) {
        if (g.night > 0.02f) {
            if (nightShader == null || nightW != vw || nightH != vh) {
                nightW = vw;
                nightH = vh;
                nightShader = new RadialGradient(vw / 2, vh * 0.5f, Math.max(vw, vh) * 0.62f,
                        new int[]{0x000A1030, 0x300A1030, 0xD00A1030}, new float[]{0.1f, 0.4f, 1f}, Shader.TileMode.CLAMP);
            }
            pn.setShader(nightShader);
            pn.setAlpha((int) (255 * g.night));
            c.drawRect(0, 0, vw, vh, pn);
        }
        float w = g.wAmount;
        if (w > 0.03f && quality < 2) {
            int kind = Data.REALM_WEATHER[g.realm];
            if (g.weather == 2 || w > 0.7f) {
                pf.setStyle(Paint.Style.FILL);
                pf.setColor(Pal.alpha(0xFF101014, 0.14f * w));
                c.drawRect(0, 0, vw, vh, pf);
            }
            int n = (int) (90 * w);
            if (kind <= 1) {
                pl.setStrokeWidth(2.2f);
                pl.setColor(Pal.alpha(0xFFFFFFFF, 0.42f));
                for (int i = 0; i < n; i++) {
                    int h = Game.hash(i, 17);
                    float x = ((h & 1023) / 1023f * (vw + 300) + t * -160 * 1f) % (vw + 300);
                    if (x < 0) x += vw + 300;
                    float y = (((h >>> 10) & 1023) / 1023f * (vh + 100) + t * 1500) % (vh + 100);
                    line[0] = x - 100;
                    line[1] = y - 60;
                    c.drawLine(line[0], line[1], line[0] - 5, line[1] + 44, pl);
                }
            } else {
                int pal = kind == 2 ? Pal.INK : kind == 3 ? Pal.ELEM + Data.TERRE : Pal.WHITE;
                float vx = kind == 3 ? 900 : kind == 4 ? 60 : kind == 5 ? 0 : -30, vy = kind == 3 ? 60 : kind == 4 ? 190 : kind == 5 ? -170 : -110;
                tint(pb, pal, kind == 3 ? 0.4f : 0.75f);
                for (int i = 0; i < n; i++) {
                    int h = Game.hash(i, 29);
                    float x = ((h & 1023) / 1023f * (vw + 200) + t * vx * (0.7f + (h >>> 28) * 0.04f)) % (vw + 200);
                    float y = (((h >>> 10) & 1023) / 1023f * (vh + 200) + t * vy * (0.7f + ((h >>> 24) & 15) * 0.04f)) % (vh + 200);
                    if (x < 0) x += vw + 200;
                    if (y < 0) y += vh + 200;
                    x += (float) Math.sin(t * 2 + i) * 14 - 100;
                    y -= 100;
                    if (kind == 3) spr(c, as.streak, x, y, 70, 8, 4, pb);
                    else if (kind == 5) spr(c, as.ring[i & 1], x, y, 9 + (h >>> 29) * 2, 9 + (h >>> 29) * 2, 0, pb);   // bulles
                    else spr(c, as.dot, x, y, 5 + (h >>> 29), 5 + (h >>> 29), 0, pb);
                }
            }
        }
        if (g.flash > 0) {
            pf.setStyle(Paint.Style.FILL);
            pf.setColor(Pal.alpha(g.flashCol, Math.min(0.6f, g.flash)));
            c.drawRect(0, 0, vw, vh, pf);
        }
        float low = g.hp / g.maxHp < 0.3f ? 0.5f + 0.2f * (float) Math.sin(t * 6) : 0;
        float red = Math.max(low, g.hurtFlash * 2.2f);
        dst.set(0, 0, vw, vh);
        plain(pb, 0.7f);
        c.drawBitmap(as.vignette, null, dst, pb);
        if (red > 0.02f) {
            tint(pb, Pal.RED, Math.min(1f, red));
            c.drawBitmap(as.vignette, null, dst, pb);
        }
        // fleches vers ce qui est hors de l'ecran
        if (g.boss != null) arrow(c, g.boss.x, g.boss.y, vw, vh, Pal.RED);
        if (g.shrineOn) arrow(c, g.shrineX, g.shrineY, vw, vh, Pal.WHITE);
        for (int i = 0; i < g.picks.size(); i++) {
            Game.Pick p = g.picks.get(i);
            if (p.type == Game.PK_CHEST) arrow(c, p.x, p.y, vw, vh, Pal.GOLD);
        }
    }

    private void arrow(Canvas c, float wx, float wy, float vw, float vh, int pal) {
        float sx = wx - camX, sy = wy - camY;
        if (sx > 30 && sx < vw - 30 && sy > 110 && sy < vh - 60) return;
        float cx = vw / 2, cy = vh / 2, dx = sx - cx, dy = sy - cy;
        float k = Math.min((vw / 2 - 44) / Math.max(1f, Math.abs(dx)), (vh / 2 - 130) / Math.max(1f, Math.abs(dy)));
        float ax = cx + dx * k, ay = cy + dy * k;
        float rot = (float) Math.toDegrees(Math.atan2(dy, dx));
        tint(pb, Pal.INK, 1);
        spr(c, as.arrow, ax, ay, 52, 52, rot, pb);
        tint(pb, pal, 1);
        spr(c, as.arrow, ax, ay, 40, 40, rot, pb);
    }
}
