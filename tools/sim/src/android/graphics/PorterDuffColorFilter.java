package android.graphics; public class PorterDuffColorFilter extends ColorFilter { int color; PorterDuff.Mode mode;
    public PorterDuffColorFilter(int c, PorterDuff.Mode m) { color = c; mode = m; }
    public int apply(int p) { int a = p >>> 24, ca = color >>> 24; return ((a * ca / 255) << 24) | (color & 0xFFFFFF); } }
