package android.graphics;

import java.awt.Font;
import java.io.InputStream;

public class Typeface {
    public Font font;
    public static final Typeface DEFAULT_BOLD = new Typeface(new Font("SansSerif", Font.BOLD, 12));

    Typeface(Font f) { font = f; }

    public static Typeface createFromAsset(android.content.res.AssetManager am, String path) {
        try (InputStream in = am.open(path)) {
            return new Typeface(Font.createFont(Font.TRUETYPE_FONT, in));
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }
}
