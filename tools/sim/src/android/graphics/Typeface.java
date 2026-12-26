package android.graphics; import java.awt.Font; import java.io.File;
public class Typeface { public Font font; public static final Typeface DEFAULT_BOLD = new Typeface(new Font("SansSerif", Font.BOLD, 12)); Typeface(Font f) { font = f; }
    public static Typeface createFromAsset(android.content.res.AssetManager am, String path) { try { return new Typeface(Font.createFont(Font.TRUETYPE_FONT, new File(android.content.res.AssetManager.ROOT + path))); } catch (Exception e) { throw new RuntimeException(e); } } }
