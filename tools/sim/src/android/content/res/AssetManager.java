package android.content.res;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;

public class AssetManager {
    /** Dossier des ressources ; null = ressources rangees dans le jar sous /assets/ (version PC). */
    public static String ROOT = System.getProperty("assets", "../../app/src/main/assets/");

    public InputStream open(String p) throws IOException {
        if (ROOT != null) return new FileInputStream(ROOT + p);
        InputStream in = AssetManager.class.getResourceAsStream("/assets/" + p);
        if (in == null) throw new FileNotFoundException(p);
        return in;
    }

    /** Sur PC les sons sont des .wav (Java ne lit pas l'ogg) : on accepte l'un ou l'autre. */
    public AssetFileDescriptor openFd(String p) throws IOException {
        String wav = p.endsWith(".ogg") ? p.substring(0, p.length() - 4) + ".wav" : p;
        if (!exists(p) && !exists(wav)) throw new FileNotFoundException(p);
        AssetFileDescriptor fd = new AssetFileDescriptor();
        fd.path = wav;
        AssetFileDescriptor.last = wav;
        return fd;
    }

    private static boolean exists(String p) {
        return ROOT != null ? new File(ROOT + p).exists() : AssetManager.class.getResource("/assets/" + p) != null;
    }
}
