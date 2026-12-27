package android.graphics;

public class BitmapShader extends Shader {
    public Bitmap bmp;
    Tex tile;
    int tileW, tileH;

    public BitmapShader(Bitmap b, TileMode x, TileMode y) { bmp = b; }
}
