package com.magicminediscover.game;

import android.content.Context;
import android.content.res.AssetManager;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.view.MotionEvent;

import javax.imageio.ImageIO;
import javax.swing.JFrame;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GraphicsEnvironment;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.MouseWheelEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.awt.geom.AffineTransform;
import java.io.BufferedReader;
import java.io.File;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URI;
import java.net.URL;

/**
 * Version PC de Magic MineDiscover : le meme jeu que sur Android, dans une fenetre.
 * Clavier : ZQSD, WASD ou fleches pour bouger, Echap pour la pause ou le retour, 1 a 4 pour choisir une carte,
 * F11 pour le plein ecran. La souris remplace le doigt (clic, glisser, molette).
 */
public final class Pc {
    private static final String LATEST = "https://github.com/martinmattis555-collab/pixel-fox/releases/latest/download/";
    /** Hauteur de dessin maximale : au-dela l'image est agrandie, pour rester fluide sur les grands ecrans. */
    private static final int MAX_H = 1280;

    static GameView view;
    static Bitmap screen;
    private static Canvas canvas;
    static JPanel panel;
    static JFrame frame;
    private static int offX, offY, drawW, drawH;
    private static double zoom = 1, dpi = 1;
    private static boolean up, down, left, right, full, switching;
    private static Rectangle windowed;
    private static int version;
    /** Nombre d'images affichees depuis le lancement (sert aux essais). */
    static volatile int frames;
    private static volatile boolean updateReady;

    /** Sert a GameView pour afficher la version et ouvrir le telechargement de la mise a jour. */
    static final class PcActivity extends MainActivity {
        @Override
        int versionCode() {
            return version;
        }

        @Override
        void openUpdate() {
            if (updateReady) {
                relaunch();
                return;
            }
            try {
                java.awt.Desktop.getDesktop().browse(URI.create(LATEST + "MagicMineDiscover-Setup.msi"));
            } catch (Throwable ignored) {
                // pas de navigateur : rien a faire
            }
        }
    }

    private Pc() {}

    public static void main(String[] args) throws Exception {
        if (AssetManager.class.getResource("/assets/fonts/Kalam-Regular.ttf") != null) AssetManager.ROOT = null;
        android.media.Mixer.enabled = !GraphicsEnvironment.isHeadless();
        Context.FILE = saveFile();
        version = readVersion();
        SwingUtilities.invokeAndWait(Pc::open);
        String test = System.getenv("MMD_SELFTEST");
        if (test != null && !test.isEmpty()) {
            selfTest(new File(test));
            return;
        }
        checkUpdate();
        long next = System.nanoTime();
        while (true) {
            SwingUtilities.invokeAndWait(Pc::step);
            next += 16_666_667L;
            long wait = next - System.nanoTime();
            if (wait > 0) Thread.sleep(wait / 1_000_000L, (int) (wait % 1_000_000L));
            else if (wait < -100_000_000L) next = System.nanoTime();
        }
    }

    /**
     * Essai automatique (variable MMD_SELFTEST = fichier de compte rendu) : affiche l'accueil puis une partie
     * dans la vraie fenetre, mesure le temps de dessin et s'arrete. Sert a verifier le paquet Windows sur le serveur de construction.
     */
    private static void selfTest(File report) {
        StringBuilder sb = new StringBuilder();
        int code = 0;
        try {
            sb.append("systeme=").append(System.getProperty("os.name")).append(" java=").append(System.getProperty("java.version")).append('\n');
            long[] t = new long[1];
            // l'ecran de chargement d'abord : on dessine jusqu'a ce que le jeu soit pret
            long w0 = System.currentTimeMillis();
            int loadFrames = 0;
            while (!view.ready() && System.currentTimeMillis() - w0 < 60000) {
                SwingUtilities.invokeAndWait(Pc::step);
                loadFrames++;
                Thread.sleep(8);
            }
            sb.append("chargement ok : ").append(view.ready()).append(", ").append(loadFrames).append(" images d'ecran de chargement, ").append(System.currentTimeMillis() - w0).append(" ms, ").append(Assets.count).append(" images lues\n");
            for (int i = 0; i < 90; i++) SwingUtilities.invokeAndWait(Pc::step);
            sb.append("accueil ok : fenetre ").append(frame.getWidth()).append('x').append(frame.getHeight()).append(", zone de jeu ").append(screen.getWidth()).append('x').append(screen.getHeight())
                    .append(", echelle ecran ").append(dpi).append('\n');
            SwingUtilities.invokeAndWait(() -> {
                view.g.start(0);
                view.screen = GameView.PLAY;
                view.keyX = 1;
            });
            float x0 = view.g.px;
            for (int i = 0; i < 300; i++) {
                SwingUtilities.invokeAndWait(() -> {
                    long a = System.nanoTime();
                    step();
                    t[0] += System.nanoTime() - a;
                });
                Thread.sleep(8);
            }
            sb.append("partie ok : 300 images, ").append(t[0] / 300 / 100_000 / 10.0).append(" ms par image, temps de jeu ").append(view.g.time).append(" s, deplacement ")
                    .append(Math.round(view.g.px - x0)).append(", ennemis ").append(view.g.enemies.size()).append('\n');
            sb.append("son : ").append(android.media.Mixer.status()).append('\n');
            sb.append("sauvegarde : ").append(saveFile()).append('\n');
            sb.append("RESULTAT=OK version=").append(version).append(" charge depuis ").append(Pc.class.getProtectionDomain().getCodeSource().getLocation()).append('\n');
        } catch (Throwable e) {
            code = 1;
            java.io.StringWriter w = new java.io.StringWriter();
            e.printStackTrace(new java.io.PrintWriter(w));
            sb.append("RESULTAT=ECHEC\n").append(w);
        }
        try (java.io.FileWriter w = new java.io.FileWriter(report)) {
            w.write(sb.toString());
        } catch (Exception ignored) {
            // compte rendu impossible a ecrire
        }
        System.out.print(sb);
        System.exit(code);
    }

    /** Sauvegarde dans le dossier de l'utilisateur (AppData sous Windows). */
    static File saveFile() {
        return new File(Boot.dataDir(), "sauvegarde.properties");
    }

    private static int readVersion() {
        try (InputStream in = Pc.class.getResourceAsStream("/pcversion.txt")) {
            if (in == null) return 0;
            return Integer.parseInt(new BufferedReader(new InputStreamReader(in)).readLine().trim());
        } catch (Exception e) {
            return 0;
        }
    }

    /**
     * Mise a jour automatique : si une version plus recente est publiee, son fichier de jeu est telecharge
     * dans le dossier de l'utilisateur. Boot le chargera au prochain lancement ; le bouton de l'accueil relance tout de suite.
     */
    private static void checkUpdate() {
        if (version <= 0) return;
        Thread t = new Thread(() -> {
            try {
                int latest;
                try (BufferedReader r = new BufferedReader(new InputStreamReader(get("version.txt")))) {
                    latest = Integer.parseInt(r.readLine().trim());
                }
                if (latest <= version) return;
                File dir = Boot.updateDir();
                File jar = Boot.updateJar(latest), tmp = new File(dir, "game-" + latest + ".jar.tmp");
                if (Boot.versionOf(jar) < latest) {
                    dir.mkdirs();
                    try (InputStream in = get("MagicMineDiscover-PC.jar"); java.io.FileOutputStream out = new java.io.FileOutputStream(tmp)) {
                        byte[] buf = new byte[65536];
                        for (int n; (n = in.read(buf)) > 0; ) out.write(buf, 0, n);
                    }
                    // on ne garde le fichier que s'il est complet et bien plus recent
                    if (Boot.versionOf(tmp) <= version) {
                        tmp.delete();
                        return;
                    }
                    jar.delete();
                    if (!tmp.renameTo(jar)) return;
                }
                updateReady = true;
                view.updateLabel = "Mise à jour prête : relancer";
                view.updateAvailable = true;
            } catch (Exception ignored) {
                // pas de reseau : on reessaiera au prochain lancement
            }
        }, "maj");
        t.setDaemon(true);
        t.start();
    }

    private static InputStream get(String name) throws Exception {
        HttpURLConnection c = (HttpURLConnection) new URL(LATEST + name).openConnection();
        c.setConnectTimeout(8000);
        c.setReadTimeout(20000);
        return c.getInputStream();
    }

    /** Ferme le jeu et le relance (la nouvelle version est alors chargee). */
    private static void relaunch() {
        try {
            view.onAppDestroy();
            ProcessHandle.Info info = ProcessHandle.current().info();
            String cmd = info.command().orElse(null);
            if (cmd != null) {
                java.util.List<String> line = new java.util.ArrayList<>();
                line.add(cmd);
                String exe = new File(cmd).getName().toLowerCase();
                if (exe.startsWith("java")) info.arguments().ifPresent(a -> line.addAll(java.util.Arrays.asList(a)));
                new ProcessBuilder(line).start();
            }
        } catch (Throwable ignored) {
            // relance impossible : la mise a jour sera prise au prochain lancement manuel
        }
        System.exit(0);
    }

    private static void open() {
        view = new GameView(new PcActivity());
        panel = new JPanel() {
            @Override
            protected void paintComponent(Graphics g0) {
                Graphics2D g = (Graphics2D) g0;
                AffineTransform t = g.getTransform();
                dpi = t.getScaleX();
                g.setColor(Color.BLACK);
                g.fillRect(0, 0, getWidth(), getHeight());
                if (screen == null) return;
                // dessin en vrais points de l'ecran, meme quand Windows agrandit l'affichage (125 %, 150 %...)
                g.setTransform(new AffineTransform(1, 0, 0, 1, t.getTranslateX(), t.getTranslateY()));
                if (zoom == 1) {
                    g.drawImage(screen.im, offX, offY, null);
                } else {
                    g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
                    g.drawImage(screen.im, offX, offY, drawW, drawH, null);
                }
                g.setTransform(t);
            }
        };
        panel.setBackground(Color.BLACK);
        panel.setFocusable(true);
        panel.setFocusTraversalKeysEnabled(false);
        Rectangle area = GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
        int h = Math.max(480, Math.min(1000, area.height - 70));
        panel.setPreferredSize(new Dimension(h * 9 / 16, h));

        MouseAdapter mouse = new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                panel.requestFocusInWindow();
                if (e.getButton() == MouseEvent.BUTTON1) touch(MotionEvent.ACTION_DOWN, e);
            }

            @Override
            public void mouseReleased(MouseEvent e) {
                if (e.getButton() == MouseEvent.BUTTON1) touch(MotionEvent.ACTION_UP, e);
            }

            @Override
            public void mouseDragged(MouseEvent e) {
                if ((e.getModifiersEx() & MouseEvent.BUTTON1_DOWN_MASK) != 0) touch(MotionEvent.ACTION_MOVE, e);
            }

            @Override
            public void mouseWheelMoved(MouseWheelEvent e) {
                view.wheel((float) e.getPreciseWheelRotation() * 110f);
            }
        };
        panel.addMouseListener(mouse);
        panel.addMouseMotionListener(mouse);
        panel.addMouseWheelListener(mouse);
        panel.addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                // saisie du pseudo : les touches ecrivent au lieu de deplacer le mage
                int code = e.getKeyCode();
                char ch = code == KeyEvent.VK_BACK_SPACE ? '\b' : code == KeyEvent.VK_ENTER ? '\n' : e.getKeyChar();
                if (code != KeyEvent.VK_ESCAPE && code != KeyEvent.VK_F11 && ch != KeyEvent.CHAR_UNDEFINED && view.typeKey(ch)) return;
                key(code, true);
            }

            @Override
            public void keyReleased(KeyEvent e) {
                key(e.getKeyCode(), false);
            }
        });
        panel.addFocusListener(new FocusAdapter() {
            @Override
            public void focusLost(FocusEvent e) {
                up = down = left = right = false;
                keys();
            }
        });

        frame = new JFrame("Magic MineDiscover");
        frame.setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
        frame.addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                view.saveRun();
                view.onAppDestroy();
                System.exit(0);
            }

            @Override
            public void windowIconified(WindowEvent e) {
                view.onAppPause();
            }

            @Override
            public void windowDeiconified(WindowEvent e) {
                view.onAppResume();
            }

            @Override
            public void windowDeactivated(WindowEvent e) {
                // on met la partie en pause quand on change de fenetre, sans couper la musique
                if (!switching && view.ready() && view.screen == GameView.PLAY && view.g.state == Game.RUN) view.paused = true;
            }
        });
        try (InputStream in = new AssetManager().open("spr/p0.png")) {
            frame.setIconImage(ImageIO.read(in));
        } catch (Exception ignored) {
            // icone facultative
        }
        frame.getContentPane().setBackground(Color.BLACK);
        frame.setContentPane(panel);
        frame.pack();
        frame.setLocationRelativeTo(null);
        frame.setVisible(true);
        panel.requestFocusInWindow();
    }

    private static void touch(int action, MouseEvent e) {
        float x = (float) ((e.getX() * dpi - offX) / zoom), y = (float) ((e.getY() * dpi - offY) / zoom);
        view.onTouchEvent(new MotionEvent(action, x, y));
    }

    private static void key(int code, boolean on) {
        switch (code) {
            case KeyEvent.VK_UP: case KeyEvent.VK_Z: case KeyEvent.VK_W: up = on; break;
            case KeyEvent.VK_DOWN: case KeyEvent.VK_S: down = on; break;
            case KeyEvent.VK_LEFT: case KeyEvent.VK_Q: case KeyEvent.VK_A: left = on; break;
            case KeyEvent.VK_RIGHT: case KeyEvent.VK_D: right = on; break;
            default:
                if (!on) return;
                if (code == KeyEvent.VK_ESCAPE || code == KeyEvent.VK_P || code == KeyEvent.VK_SPACE) {
                    if (code == KeyEvent.VK_ESCAPE || view.screen == GameView.PLAY) view.onBack();
                } else if (code == KeyEvent.VK_F11) {
                    fullscreen();
                } else if (code >= KeyEvent.VK_1 && code <= KeyEvent.VK_4) {
                    view.pickCard(code - KeyEvent.VK_1);
                } else if (code >= KeyEvent.VK_NUMPAD1 && code <= KeyEvent.VK_NUMPAD4) {
                    view.pickCard(code - KeyEvent.VK_NUMPAD1);
                }
                return;
        }
        keys();
    }

    private static void keys() {
        float x = (right ? 1 : 0) - (left ? 1 : 0), y = (down ? 1 : 0) - (up ? 1 : 0);
        if (x != 0 && y != 0) {
            x *= 0.7071f;
            y *= 0.7071f;
        }
        view.keyX = x;
        view.keyY = y;
    }

    /** F11 : fenetre sans bordure qui couvre tout l'ecran ou se trouve le jeu, puis retour a la fenetre d'origine. */
    private static void fullscreen() {
        full = !full;
        switching = true;
        Rectangle screenArea = frame.getGraphicsConfiguration().getBounds();
        if (full) windowed = frame.getBounds();
        frame.dispose();
        frame.setUndecorated(full);
        frame.setBounds(full || windowed == null ? screenArea : windowed);
        frame.setVisible(true);
        panel.requestFocusInWindow();
        SwingUtilities.invokeLater(() -> switching = false);
    }

    /** Une image : adapte la taille de dessin a la fenetre, fait avancer le jeu, affiche. */
    private static void step() {
        int pw = (int) Math.round(panel.getWidth() * dpi), ph = (int) Math.round(panel.getHeight() * dpi);
        if (pw < 60 || ph < 100) return;
        // zone de jeu en portrait, centree : entre 9:16 et 9:22 selon la forme de la fenetre
        int ah = ph, aw = Math.min(pw, ph * 9 / 16);
        if (aw * 22 < ah * 9) ah = aw * 22 / 9;
        double z = ah > MAX_H ? (double) ah / MAX_H : 1;
        int gw = Math.max(40, (int) Math.round(aw / z)), gh = Math.max(70, (int) Math.round(ah / z));
        if (screen == null || screen.getWidth() != gw || screen.getHeight() != gh) {
            screen = Bitmap.createBitmap(gw, gh, Bitmap.Config.ARGB_8888);
            canvas = new Canvas(screen);
            canvas.setFast(true);
            view.w = gw;
            view.h = gh;
            view.onSizeChanged(gw, gh, 0, 0);
        }
        zoom = z;
        drawW = aw;
        drawH = ah;
        offX = (pw - aw) / 2;
        offY = (ph - ah) / 2;
        view.onDraw(canvas);
        panel.paintImmediately(0, 0, panel.getWidth(), panel.getHeight());
        if (++frames == 180) Boot.started();
    }
}
