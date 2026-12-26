package android.graphics; import java.awt.geom.AffineTransform;
public class Matrix { public AffineTransform at = new AffineTransform();
    public void setScale(float sx, float sy) { at = AffineTransform.getScaleInstance(sx, sy); }
    public boolean postTranslate(float dx, float dy) { AffineTransform t = AffineTransform.getTranslateInstance(dx, dy); t.concatenate(at); at = t; return true; } }
