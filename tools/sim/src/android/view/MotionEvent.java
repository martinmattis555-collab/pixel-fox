package android.view;
public class MotionEvent { public static final int ACTION_DOWN = 0, ACTION_UP = 1, ACTION_MOVE = 2, ACTION_CANCEL = 3; public int a; public float x, y;
    public MotionEvent(int a, float x, float y) { this.a = a; this.x = x; this.y = y; } public int getActionMasked() { return a; } public float getX() { return x; } public float getY() { return y; }
    public int getPointerCount() { return 1; } public float getX(int i) { return x; } public float getY(int i) { return y; } }
