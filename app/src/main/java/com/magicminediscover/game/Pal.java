package com.magicminediscover.game;

import android.graphics.ColorFilter;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffColorFilter;

/** Palette : couleurs et filtres de teinte prepares une fois (pas d'allocation pendant le jeu). */
final class Pal {
    private Pal() {}

    static final int WHITE = 0, INK = 1, ELEM = 2, LIGHT = 10, TEAL = 18, GOLD = 19, RED = 20, GREEN = 21, GREY = 22, DARK = 23, PALE = 24, XP = 25, N = 26;
    static final int[] C = new int[N];
    static final ColorFilter[] F = new ColorFilter[N];

    static {
        C[WHITE] = 0xFFFFFFFF;
        C[INK] = 0xFF101014;
        for (int i = 0; i < 8; i++) {
            C[ELEM + i] = Data.ELEM_COL[i];
            C[LIGHT + i] = mix(Data.ELEM_COL[i], 0xFFFFFFFF, 0.6f);
        }
        C[TEAL] = 0xFF30BE9A;
        C[GOLD] = 0xFFE8B84A;
        C[RED] = 0xFFE05454;
        C[GREEN] = 0xFF78C86E;
        C[GREY] = 0xFF8A8F8A;
        C[DARK] = 0xFF3A3E40;
        C[PALE] = 0xFFE2E2DC;
        C[XP] = 0xFF3CC8F0;
        for (int i = 0; i < N; i++) F[i] = new PorterDuffColorFilter(C[i], PorterDuff.Mode.SRC_IN);
    }

    static int mix(int a, int b, float t) {
        int ar = (a >> 16) & 255, ag = (a >> 8) & 255, ab = a & 255;
        int br = (b >> 16) & 255, bg = (b >> 8) & 255, bb = b & 255;
        return 0xFF000000 | ((int) (ar + (br - ar) * t) << 16) | ((int) (ag + (bg - ag) * t) << 8) | (int) (ab + (bb - ab) * t);
    }

    static int alpha(int color, float a) {
        int v = Math.max(0, Math.min(255, (int) (a * 255)));
        return (color & 0x00FFFFFF) | (v << 24);
    }
}
