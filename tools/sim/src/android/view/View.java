package android.view; import android.content.Context; import android.graphics.Canvas;
public class View { Context c; public int w = 720, h = 1600; public View(Context c) { this.c = c; } public Context getContext() { return c; } public int getWidth() { return w; } public int getHeight() { return h; }
    protected void onSizeChanged(int w, int h, int ow, int oh) {} public void onWindowFocusChanged(boolean f) {} public boolean onTouchEvent(MotionEvent e) { return false; }
    protected void onDraw(Canvas c) {} public void postInvalidateOnAnimation() {} public void setSystemUiVisibility(int v) {} }
