package com.magicminediscover.game;

/** Reservoir de particules (tableaux paralleles, aucune allocation en jeu). */
final class Particles {
    static final int MAX = 900;
    final float[] x = new float[MAX], y = new float[MAX], vx = new float[MAX], vy = new float[MAX], life = new float[MAX], max = new float[MAX],
            s0 = new float[MAX], s1 = new float[MAX], rot = new float[MAX], spin = new float[MAX], drag = new float[MAX], grav = new float[MAX],
            a0 = new float[MAX];
    final int[] spr = new int[MAX], pal = new int[MAX];
    final boolean[] add = new boolean[MAX];
    int n;
    /** Limite reglable (qualite graphique). */
    int cap = MAX;

    int spawn(float px, float py, float pvx, float pvy, float plife, float size0, float size1, int sprite, int palette, boolean additive) {
        if (n >= cap) return -1;
        int i = n++;
        x[i] = px;
        y[i] = py;
        vx[i] = pvx;
        vy[i] = pvy;
        life[i] = max[i] = plife;
        s0[i] = size0;
        s1[i] = size1;
        spr[i] = sprite;
        pal[i] = palette;
        add[i] = additive;
        rot[i] = 0;
        spin[i] = 0;
        drag[i] = 0;
        grav[i] = 0;
        a0[i] = 1;
        return i;
    }

    void update(float dt) {
        for (int i = n - 1; i >= 0; i--) {
            life[i] -= dt;
            if (life[i] <= 0) {
                int l = --n;
                if (i != l) {
                    x[i] = x[l]; y[i] = y[l]; vx[i] = vx[l]; vy[i] = vy[l]; life[i] = life[l]; max[i] = max[l];
                    s0[i] = s0[l]; s1[i] = s1[l]; rot[i] = rot[l]; spin[i] = spin[l]; drag[i] = drag[l]; grav[i] = grav[l];
                    a0[i] = a0[l]; spr[i] = spr[l]; pal[i] = pal[l]; add[i] = add[l];
                }
                continue;
            }
            float d = 1f - drag[i] * dt;
            if (d < 0) d = 0;
            vx[i] *= d;
            vy[i] = vy[i] * d + grav[i] * dt;
            x[i] += vx[i] * dt;
            y[i] += vy[i] * dt;
            rot[i] += spin[i] * dt;
        }
    }

    void clear() {
        n = 0;
    }
}
