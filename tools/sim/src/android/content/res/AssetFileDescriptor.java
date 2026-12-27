package android.content.res;

public class AssetFileDescriptor {
    /** Chemin du son demande (sert au faux SoundPool et au faux MediaPlayer). */
    public String path;
    public static String last;

    public java.io.FileDescriptor getFileDescriptor() { return null; }

    public long getStartOffset() { return 0; }

    public long getLength() { return 0; }

    public void close() {}
}
