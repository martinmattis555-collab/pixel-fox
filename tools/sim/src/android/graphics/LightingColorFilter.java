package android.graphics; public class LightingColorFilter extends ColorFilter { int mul, add; public LightingColorFilter(int m, int a) { mul = m; add = a; }
    public int apply(int p) { int o = p & 0xFF000000; for (int s = 0; s <= 16; s += 8) { int v = ((p >> s) & 255) * ((mul >> s) & 255) / 255 + ((add >> s) & 255); o |= Math.min(255, v) << s; } return o; } }
