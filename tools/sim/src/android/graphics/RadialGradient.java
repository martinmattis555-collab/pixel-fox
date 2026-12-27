package android.graphics;

public class RadialGradient extends Shader {
    public float cx, cy, r;
    public int[] colors;
    public float[] stops;
    Tex cache;
    long cacheKey;

    public RadialGradient(float cx, float cy, float r, int[] colors, float[] stops, TileMode t) {
        this.cx = cx; this.cy = cy; this.r = r; this.colors = colors; this.stops = stops;
    }
}
