package android.graphics;
public class Paint { public static final int ANTI_ALIAS_FLAG = 1, FILTER_BITMAP_FLAG = 2; public enum Style { FILL, STROKE } public enum Cap { BUTT, ROUND, SQUARE } public enum Join { MITER, ROUND, BEVEL } public enum Align { LEFT, CENTER, RIGHT }
    public int color = 0xFF000000; public Style style = Style.FILL; public float width = 1, textSize = 12; public Shader shader; public Xfermode xfer; public ColorFilter filter; public Typeface tf = Typeface.DEFAULT_BOLD; public Align align = Align.LEFT;
    public Paint() {} public Paint(int flags) {}
    public void setColor(int c) { color = c; } public void setAlpha(int a) { color = (color & 0xFFFFFF) | (Math.max(0, Math.min(255, a)) << 24); }
    public void setStyle(Style s) { style = s; } public void setStrokeWidth(float w) { width = w; } public void setStrokeCap(Cap c) {} public void setStrokeJoin(Join j) {}
    public Shader setShader(Shader s) { shader = s; return s; } public Xfermode setXfermode(Xfermode x) { xfer = x; return x; } public ColorFilter setColorFilter(ColorFilter f) { filter = f; return f; }
    public Typeface setTypeface(Typeface t) { tf = t; return t; } public void setTextAlign(Align a) { align = a; } public void setTextSize(float s) { textSize = s; }
    java.awt.Font font() { return tf.font.deriveFont(textSize); }
    public float measureText(String s) { return (float) font().getStringBounds(s, Canvas.FRC).getWidth(); }
    public float measureText(String s, int a, int b) { return measureText(s.substring(a, b)); } }
