package android.content;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.util.HashMap;
import java.util.Map;
import java.util.Properties;

public class Context {
    public static final int MODE_PRIVATE = 0;
    public static final Map<String, Object> M = new HashMap<>();
    /** Fichier de sauvegarde (version PC). Laisse a null, tout reste en memoire (banc d'essai). */
    public static File FILE;
    private static boolean loaded;

    public android.content.res.AssetManager getAssets() { return new android.content.res.AssetManager(); }

    private static void load() {
        if (loaded || FILE == null) return;
        loaded = true;
        if (!FILE.exists()) return;
        try (FileInputStream in = new FileInputStream(FILE)) {
            Properties p = new Properties();
            p.load(in);
            for (String k : p.stringPropertyNames()) {
                String v = p.getProperty(k);
                if (v.startsWith("i:")) M.put(k, Integer.parseInt(v.substring(2)));
                else if (v.startsWith("s:")) M.put(k, v.substring(2));
            }
        } catch (Exception e) {
            // sauvegarde illisible : on repart de zero plutot que de planter
        }
    }

    private static void store() {
        if (FILE == null) return;
        try {
            Properties p = new Properties();
            for (Map.Entry<String, Object> e : M.entrySet()) p.setProperty(e.getKey(), (e.getValue() instanceof Integer ? "i:" : "s:") + e.getValue());
            File dir = FILE.getParentFile();
            if (dir != null) dir.mkdirs();
            File tmp = new File(FILE.getPath() + ".tmp");
            try (FileOutputStream out = new FileOutputStream(tmp)) {
                p.store(out, "Magic MineDiscover");
            }
            // ecriture en deux temps : une coupure pendant l'enregistrement n'abime pas l'ancienne sauvegarde
            if (FILE.exists() && !FILE.delete()) return;
            tmp.renameTo(FILE);
        } catch (Exception e) {
            // disque plein ou dossier protege : le jeu continue sans enregistrer
        }
    }

    public SharedPreferences getSharedPreferences(String n, int m) {
        load();
        return new SharedPreferences() {
            public int getInt(String k, int d) { Object v = M.get(k); return v instanceof Integer ? (Integer) v : d; }
            public String getString(String k, String d) { Object v = M.get(k); return v instanceof String ? (String) v : d; }
            public Editor edit() {
                return new Editor() {
                    public Editor putInt(String k, int v) { M.put(k, v); return this; }
                    public Editor putString(String k, String v) { M.put(k, v); return this; }
                    public Editor clear() { M.clear(); return this; }
                    public void apply() { store(); }
                };
            }
        };
    }

    public android.content.pm.PackageManager getPackageManager() { return null; }

    public String getPackageName() { return ""; }

    public void startActivity(Intent i) {}
}
