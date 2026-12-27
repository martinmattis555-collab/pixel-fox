package com.magicminediscover.game;

import java.io.BufferedReader;
import java.io.File;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.URL;
import java.net.URLClassLoader;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/**
 * Point d'entree de la version PC. Lance le jeu fourni avec l'application, ou une mise a jour plus recente
 * telechargee dans le dossier de l'utilisateur. Une mise a jour qui ne demarre pas est abandonnee au lancement suivant.
 * N'utilise que les classes de Java : elle reste valable quelle que soit la version du jeu chargee.
 */
public final class Boot {
    private Boot() {}

    /** Dossier des donnees du joueur (AppData sous Windows). */
    static File dataDir() {
        String base = System.getenv("APPDATA");
        return base != null && !base.isEmpty() ? new File(base, "MagicMineDiscover") : new File(System.getProperty("user.home"), ".magicminediscover");
    }

    static File updateDir() {
        return new File(dataDir(), "update");
    }

    /** Numero de version d'un fichier de jeu, ou 0 s'il est absent, incomplet ou illisible. */
    static int versionOf(File jar) {
        if (!jar.isFile()) return 0;
        try (ZipFile z = new ZipFile(jar)) {
            ZipEntry v = z.getEntry("pcversion.txt");
            if (v == null || z.getEntry("com/magicminediscover/game/Pc.class") == null || z.getEntry("assets/fonts/Kalam-Regular.ttf") == null) return 0;
            try (BufferedReader r = new BufferedReader(new InputStreamReader(z.getInputStream(v)))) {
                return Integer.parseInt(r.readLine().trim());
            }
        } catch (Exception e) {
            return 0;
        }
    }

    private static int builtIn() {
        try (InputStream in = Boot.class.getResourceAsStream("/pcversion.txt")) {
            return Integer.parseInt(new BufferedReader(new InputStreamReader(in)).readLine().trim());
        } catch (Exception e) {
            return 0;
        }
    }

    /** Appele par le jeu une fois qu'il tourne depuis quelques secondes : la mise a jour est bonne. */
    static void started() {
        new File(updateDir(), "essai").delete();
    }

    /** Fichier d'une mise a jour telechargee. Un nom par version : on n'ecrase jamais le fichier du jeu en cours (Windows le verrouille). */
    static File updateJar(int version) {
        return new File(updateDir(), "game-" + version + ".jar");
    }

    /** La mise a jour valide la plus recente du dossier, ou null. Les fichiers perimes ou incomplets sont supprimes. */
    private static File newest(int floor) {
        File[] all = updateDir().listFiles();
        File best = null;
        int bestV = floor;
        if (all == null) return null;
        for (File f : all) {
            String n = f.getName();
            if (!n.startsWith("game") || n.equals("essai")) continue;
            int v = n.endsWith(".jar") ? versionOf(f) : 0;
            if (v > bestV) {
                if (best != null) best.delete();
                best = f;
                bestV = v;
            } else {
                f.delete();
            }
        }
        return best;
    }

    public static void main(String[] args) throws Exception {
        File mark = new File(updateDir(), "essai");
        int mine = builtIn();
        if (mark.exists()) {
            // le dernier lancement d'une mise a jour ne s'est pas termine correctement : on revient au jeu d'origine
            File bad = newest(mine);
            if (bad != null) bad.delete();
            mark.delete();
        }
        File jar = newest(mine);
        if (jar != null) {
            try {
                mark.createNewFile();
                URLClassLoader cl = new URLClassLoader(new URL[]{jar.toURI().toURL()}, ClassLoader.getPlatformClassLoader());
                Thread.currentThread().setContextClassLoader(cl);
                cl.loadClass("com.magicminediscover.game.Pc").getMethod("main", String[].class).invoke(null, (Object) args);
                return;
            } catch (Throwable e) {
                jar.delete();
                mark.delete();
                Thread.currentThread().setContextClassLoader(Boot.class.getClassLoader());
            }
        }
        Pc.main(args);
    }
}
