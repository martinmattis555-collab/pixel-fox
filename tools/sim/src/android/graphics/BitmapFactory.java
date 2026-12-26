package android.graphics; import java.awt.image.BufferedImage; import java.awt.Graphics2D; import java.io.InputStream;
public class BitmapFactory { public static class Options { public int inSampleSize = 1; }
    public static Bitmap decodeStream(InputStream in, Rect pad, Options o) { try { BufferedImage s = javax.imageio.ImageIO.read(in); if (s == null) return null;
        int k = o == null ? 1 : Math.max(1, o.inSampleSize); Bitmap b = Bitmap.createBitmap(s.getWidth() / k, s.getHeight() / k, Bitmap.Config.ARGB_8888);
        Graphics2D g = b.im.createGraphics(); g.setRenderingHint(java.awt.RenderingHints.KEY_INTERPOLATION, java.awt.RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g.drawImage(s, 0, 0, b.im.getWidth(), b.im.getHeight(), null); g.dispose(); return b; } catch (Exception e) { return null; } } }
