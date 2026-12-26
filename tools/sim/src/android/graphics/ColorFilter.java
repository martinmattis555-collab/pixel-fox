package android.graphics; public class ColorFilter { static int seq; public final int id = ++seq; public int apply(int argb) { return argb; } }
