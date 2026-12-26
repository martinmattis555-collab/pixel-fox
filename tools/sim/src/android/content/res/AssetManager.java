package android.content.res;
import java.io.*;
public class AssetManager {
    public static String ROOT = System.getProperty("assets", "../../app/src/main/assets/");
    public InputStream open(String p) throws IOException { return new FileInputStream(ROOT + p); }
    public AssetFileDescriptor openFd(String p) throws IOException { if (!new File(ROOT + p).exists()) throw new FileNotFoundException(p); return new AssetFileDescriptor(); }
}
