package android.graphics; import java.awt.geom.GeneralPath;
public class Path { public GeneralPath p = new GeneralPath(); public void reset() { p.reset(); } public void moveTo(float x, float y) { p.moveTo(x, y); } public void lineTo(float x, float y) { p.lineTo(x, y); }
    public void quadTo(float a, float b, float x, float y) { p.quadTo(a, b, x, y); } public void close() { p.closePath(); } }
