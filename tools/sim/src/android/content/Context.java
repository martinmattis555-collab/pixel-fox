package android.content;
import java.util.*;
public class Context {
    public static final int MODE_PRIVATE = 0;
    public static final Map<String, Object> M = new HashMap<>();
    public android.content.res.AssetManager getAssets() { return new android.content.res.AssetManager(); }
    public SharedPreferences getSharedPreferences(String n, int m) {
        return new SharedPreferences() {
            public int getInt(String k, int d) { Object v = M.get(k); return v == null ? d : (Integer) v; }
            public String getString(String k, String d) { Object v = M.get(k); return v == null ? d : (String) v; }
            public Editor edit() {
                return new Editor() {
                    public Editor putInt(String k, int v) { M.put(k, v); return this; }
                    public Editor putString(String k, String v) { M.put(k, v); return this; }
                    public Editor clear() { M.clear(); return this; }
                    public void apply() {}
                };
            }
        };
    }
    public android.content.pm.PackageManager getPackageManager() { return null; }
    public String getPackageName() { return ""; }
    public void startActivity(Intent i) {}
}
