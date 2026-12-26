package android.graphics;
import java.awt.*; import java.awt.geom.*; import java.awt.image.*; import java.util.*;
public class Canvas {
    public static final java.awt.font.FontRenderContext FRC = new java.awt.font.FontRenderContext(null, true, true);
    Graphics2D g; Bitmap b; final ArrayDeque<Object[]> stack = new ArrayDeque<>();
    static final HashMap<String, BufferedImage> tinted = new HashMap<>();
    public Canvas(Bitmap b) { this.b = b; g = b.im.createGraphics(); g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR); g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON); }
    public int save() { int n = stack.size(); stack.push(new Object[]{g.getTransform(), g.getClip()}); return n; }
    public void restoreToCount(int n) { while (stack.size() > n) restore(); }
    public void drawColor(int c) { g.setComposite(AlphaComposite.SrcOver); g.setPaint(col(c)); g.fillRect(-10000, -10000, 30000, 30000); }
    public void restore() { Object[] s = stack.pop(); g.setTransform((AffineTransform) s[0]); g.setClip((Shape) s[1]); }
    public void translate(float x, float y) { g.translate(x, y); } public void scale(float x, float y) { g.scale(x, y); }
    public void scale(float sx, float sy, float px, float py) { g.translate(px, py); g.scale(sx, sy); g.translate(-px, -py); }
    public void rotate(float d, float px, float py) { g.rotate(Math.toRadians(d), px, py); }
    public boolean clipRect(float l, float t, float r, float bt) { g.clip(new Rectangle2D.Float(l, t, r - l, bt - t)); return true; }
    static Color col(int c) { return new Color((c >> 16) & 255, (c >> 8) & 255, c & 255, c >>> 24); }
    private void setup(Paint p) {
        float a = (p.color >>> 24) / 255f;
        boolean add = p.xfer instanceof PorterDuffXfermode && ((PorterDuffXfermode) p.xfer).mode == PorterDuff.Mode.ADD;
        if (p.shader instanceof BitmapShader) { BitmapShader s = (BitmapShader) p.shader; AffineTransform m = s.local == null ? new AffineTransform() : s.local.at;
            Rectangle2D anchor = new Rectangle2D.Double(m.getTranslateX(), m.getTranslateY(), s.bmp.getWidth() * m.getScaleX(), s.bmp.getHeight() * m.getScaleY());
            g.setPaint(new TexturePaint(s.bmp.im, anchor)); g.setComposite(AlphaComposite.SrcOver.derive(a));
        } else if (p.shader instanceof RadialGradient) { RadialGradient s = (RadialGradient) p.shader; Color[] cs = new Color[s.colors.length]; for (int i = 0; i < cs.length; i++) cs[i] = col(s.colors[i]);
            g.setPaint(new RadialGradientPaint(s.cx, s.cy, s.r, s.stops, cs)); g.setComposite(AlphaComposite.SrcOver.derive(a));
        } else { g.setPaint(col(p.color | 0xFF000000)); g.setComposite(add ? new Add(a) : AlphaComposite.SrcOver.derive(a)); }
        g.setStroke(new BasicStroke(p.width, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
    }
    private void shape(Shape s, Paint p) { setup(p); if (p.style == Paint.Style.STROKE) g.draw(s); else g.fill(s); g.setComposite(AlphaComposite.SrcOver); }
    public void drawRect(float l, float t, float r, float bt, Paint p) { shape(new Rectangle2D.Float(l, t, r - l, bt - t), p); }
    public void drawRoundRect(RectF r, float rx, float ry, Paint p) { shape(new RoundRectangle2D.Float(r.left, r.top, r.right - r.left, r.bottom - r.top, rx * 2, ry * 2), p); }
    public void drawCircle(float x, float y, float r, Paint p) { shape(new Ellipse2D.Float(x - r, y - r, 2 * r, 2 * r), p); }
    public void drawOval(RectF r, Paint p) { shape(new Ellipse2D.Float(r.left, r.top, r.right - r.left, r.bottom - r.top), p); }
    public void drawArc(RectF r, float st, float sw, boolean center, Paint p) { shape(new Arc2D.Float(r.left, r.top, r.right - r.left, r.bottom - r.top, -st, -sw, center ? Arc2D.PIE : Arc2D.OPEN), p); }
    public void drawLine(float x0, float y0, float x1, float y1, Paint p) { Paint.Style s = p.style; p.style = Paint.Style.STROKE; shape(new Line2D.Float(x0, y0, x1, y1), p); p.style = s; }
    public void drawPath(Path path, Paint p) { shape(path.p, p); }
    public void drawText(String s, float x, float y, Paint p) { if (s.isEmpty()) return; setup(p); Font f = p.font(); g.setFont(f); float w = (float) f.getStringBounds(s, FRC).getWidth();
        if (p.align == Paint.Align.CENTER) x -= w / 2; else if (p.align == Paint.Align.RIGHT) x -= w; g.drawString(s, x, y); g.setComposite(AlphaComposite.SrcOver); }
    public void drawText(String s, int a, int e, float x, float y, Paint p) { drawText(s.substring(a, e), x, y, p); }
    public void drawBitmap(Bitmap bm, Rect src, RectF d, Paint p) {
        BufferedImage im = bm.im; int sx = 0, sy = 0, sw = im.getWidth(), sh = im.getHeight();
        if (src != null) { sx = src.left; sy = src.top; sw = src.right - src.left; sh = src.bottom - src.top; }
        float a = p == null ? 1f : (p.color >>> 24) / 255f; if (a <= 0) return;
        if (p != null && p.filter != null) { String key = System.identityHashCode(bm) + ":" + p.filter.id; BufferedImage t = tinted.get(key);
            if (t == null) { t = new BufferedImage(im.getWidth(), im.getHeight(), BufferedImage.TYPE_INT_ARGB); for (int yy = 0; yy < im.getHeight(); yy++) for (int xx = 0; xx < im.getWidth(); xx++) t.setRGB(xx, yy, p.filter.apply(im.getRGB(xx, yy))); tinted.put(key, t); }
            im = t; }
        boolean add = p != null && p.xfer instanceof PorterDuffXfermode && ((PorterDuffXfermode) p.xfer).mode == PorterDuff.Mode.ADD;
        g.setComposite(add ? new Add(a) : AlphaComposite.SrcOver.derive(a));
        g.drawImage(im, Math.round(d.left), Math.round(d.top), Math.round(d.right), Math.round(d.bottom), sx, sy, sx + sw, sy + sh, null);
        g.setComposite(AlphaComposite.SrcOver);
    }
    static final class Add implements Composite, CompositeContext { final float a; Add(float a) { this.a = a; }
        public CompositeContext createContext(ColorModel s, ColorModel d, RenderingHints h) { return this; } public void dispose() {}
        public void compose(Raster src, Raster dstIn, WritableRaster dstOut) { int w = Math.min(src.getWidth(), dstIn.getWidth()), h = Math.min(src.getHeight(), dstIn.getHeight());
            int[] s = new int[4], d = new int[4];
            for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) { src.getPixel(x, y, s); dstIn.getPixel(x, y, d); float sa = (s.length > 3 ? s[3] / 255f : 1f) * a;
                for (int k = 0; k < 3; k++) d[k] = Math.min(255, d[k] + (int) (s[k] * sa)); dstOut.setPixel(x, y, d); } } }
}
