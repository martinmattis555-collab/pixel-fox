package android.graphics; public class Shader { public enum TileMode { CLAMP, REPEAT, MIRROR } public Matrix local; public void setLocalMatrix(Matrix m) { local = m; } }
