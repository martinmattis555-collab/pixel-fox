package com.magicminediscover.game;

import javax.imageio.ImageIO;
import java.awt.Point;
import java.awt.Robot;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;
import java.io.File;

/** Essai de la version PC dans un ecran virtuel : vraie fenetre, vrais clics et vraies touches (via java.awt.Robot). */
public class PcTest {
    static Robot bot;

    static void click(float vx, float vy) throws Exception {
        Point p = Pc.panel.getLocationOnScreen();
        float sc = Pc.view.sc;
        int x = p.x + (Pc.panel.getWidth() - Pc.screen.getWidth()) / 2 + Math.round(vx * sc), y = p.y + (Pc.panel.getHeight() - Pc.screen.getHeight()) / 2 + Math.round(vy * sc);
        bot.mouseMove(x, y);
        bot.delay(60);
        bot.mousePress(InputEvent.BUTTON1_DOWN_MASK);
        bot.delay(80);
        bot.mouseRelease(InputEvent.BUTTON1_DOWN_MASK);
        bot.delay(500);
    }

    static void shot(String n) throws Exception {
        final java.awt.image.BufferedImage[] c = new java.awt.image.BufferedImage[1];
        javax.swing.SwingUtilities.invokeAndWait(() -> {
            java.awt.image.BufferedImage s = Pc.screen.im, o = new java.awt.image.BufferedImage(s.getWidth(), s.getHeight(), java.awt.image.BufferedImage.TYPE_INT_RGB);
            o.getGraphics().drawImage(s, 0, 0, null);
            c[0] = o;
        });
        ImageIO.write(c[0], "png", new File("pc/build/test_" + n + ".png"));
    }

    public static void main(String[] a) throws Exception {
        Thread t = new Thread(() -> {
            try {
                Pc.main(new String[0]);
            } catch (Exception e) {
                e.printStackTrace();
            }
        });
        t.setDaemon(true);
        t.start();
        bot = new Robot();
        Thread.sleep(3500);
        GameView v = Pc.view;
        System.out.println("fenetre " + Pc.frame.getWidth() + "x" + Pc.frame.getHeight() + ", zone de jeu " + Pc.screen.getWidth() + "x" + Pc.screen.getHeight() + ", VH=" + v.VH);
        int f0 = Pc.frames;
        Thread.sleep(3000);
        System.out.println("accueil : " + (Pc.frames - f0) / 3f + " images/s");
        shot("accueil");
        // capture de l'ecran virtuel lui-meme : prouve que l'image arrive bien dans la fenetre
        ImageIO.write(bot.createScreenCapture(Pc.frame.getBounds()), "png", new File("pc/build/test_fenetre.png"));
        click(360, v.VH - 370);
        System.out.println("clic JOUER -> ecran=" + v.screen + " (1 = royaumes)");
        click(520, v.VH - 105);
        System.out.println("clic royaume 1 -> ecran=" + v.screen + " (7 = partie) etat=" + v.g.state);
        Thread.sleep(600);
        float x0 = v.g.px, y0 = v.g.py;
        bot.keyPress(KeyEvent.VK_D);
        Thread.sleep(1000);
        bot.keyRelease(KeyEvent.VK_D);
        Thread.sleep(100);
        System.out.println("touche D 1 s -> dx=" + Math.round(v.g.px - x0) + " dy=" + Math.round(v.g.py - y0));
        x0 = v.g.px;
        y0 = v.g.py;
        bot.keyPress(KeyEvent.VK_UP);
        bot.keyPress(KeyEvent.VK_Q);
        Thread.sleep(1000);
        bot.keyRelease(KeyEvent.VK_UP);
        bot.keyRelease(KeyEvent.VK_Q);
        Thread.sleep(100);
        System.out.println("fleche haut + Q 1 s -> dx=" + Math.round(v.g.px - x0) + " dy=" + Math.round(v.g.py - y0));
        x0 = v.g.px;
        Thread.sleep(500);
        System.out.println("touches relachees -> dx=" + Math.round(v.g.px - x0));
        f0 = Pc.frames;
        float t0 = v.g.time;
        Thread.sleep(3000);
        System.out.println("partie : " + (Pc.frames - f0) / 3f + " images/s, temps de jeu ecoule " + (v.g.time - t0) + " s en 3 s");
        shot("partie");
        bot.keyPress(KeyEvent.VK_ESCAPE);
        bot.keyRelease(KeyEvent.VK_ESCAPE);
        Thread.sleep(700);
        System.out.println("Echap -> pause=" + v.paused);
        shot("pause");
        bot.keyPress(KeyEvent.VK_ESCAPE);
        bot.keyRelease(KeyEvent.VK_ESCAPE);
        Thread.sleep(300);
        System.out.println("Echap -> pause=" + v.paused);
        // ecran de niveau : on donne l'experience qu'il faut, puis touche 2
        javax.swing.SwingUtilities.invokeAndWait(() -> { v.g.level++; v.g.pendingLv++; });
        Thread.sleep(1200);
        int sum = 0;
        for (int q : v.g.sp) sum += q;
        for (int q : v.g.pas) sum += q;
        System.out.println("niveau : etat=" + v.g.state + " (1 = choix) cartes=" + v.g.nChoice);
        shot("niveau");
        bot.keyPress(KeyEvent.VK_2);
        bot.keyRelease(KeyEvent.VK_2);
        Thread.sleep(400);
        int sum2 = 0;
        for (int q : v.g.sp) sum2 += q;
        for (int q : v.g.pas) sum2 += q;
        System.out.println("touche 2 -> etat=" + v.g.state + " sorts+passifs " + sum + " -> " + sum2);
        bot.keyPress(KeyEvent.VK_F11);
        bot.keyRelease(KeyEvent.VK_F11);
        Thread.sleep(1500);
        System.out.println("F11 -> fenetre " + Pc.frame.getWidth() + "x" + Pc.frame.getHeight() + ", zone de jeu " + Pc.screen.getWidth() + "x" + Pc.screen.getHeight());
        f0 = Pc.frames;
        Thread.sleep(2000);
        System.out.println("plein ecran : " + (Pc.frames - f0) / 2f + " images/s");
        ImageIO.write(bot.createScreenCapture(Pc.frame.getBounds()), "png", new File("pc/build/test_plein.png"));
        bot.keyPress(KeyEvent.VK_F11);
        bot.keyRelease(KeyEvent.VK_F11);
        Thread.sleep(1200);
        System.out.println("F11 -> fenetre " + Pc.frame.getWidth() + "x" + Pc.frame.getHeight());
        // abandon : la partie est enregistree
        bot.keyPress(KeyEvent.VK_ESCAPE);
        bot.keyRelease(KeyEvent.VK_ESCAPE);
        Thread.sleep(800);
        click(360, v.VH / 2 + 403);
        Thread.sleep(600);
        Thread.sleep(2500);
        System.out.println("mise a jour proposee : " + v.updateAvailable);
        System.out.println("abandon -> etat=" + v.g.state + " ; sauvegarde : " + Pc.saveFile() + " existe=" + Pc.saveFile().exists() + " taille=" + Pc.saveFile().length());
        System.exit(0);
    }
}
