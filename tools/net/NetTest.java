package com.magicminediscover.game;

/** Essai du serveur relais : trois vrais clients creent, listent et rejoignent une partie, puis echangent des donnees. */
public class NetTest {
    static String wait(Net n, String prefix) throws Exception {
        for (int i = 0; i < 400; i++) {
            Net.Msg m = n.poll();
            if (m != null && m.text != null && m.text.startsWith(prefix)) return m.text.replace('\t', '|').replace("\n", " // ");
            if (n.state == Net.CLOSED) return "FERME (" + n.error + ")";
            Thread.sleep(10);
        }
        return "RIEN RECU";
    }

    static byte[] waitBin(Net n) throws Exception {
        for (int i = 0; i < 400; i++) {
            Net.Msg m = n.poll();
            if (m != null && m.bin != null) return m.bin;
            Thread.sleep(10);
        }
        return null;
    }

    public static void main(String[] a) throws Exception {
        String url = a[0];
        Net h = new Net(url), c1 = new Net(url), c2 = new Net(url);
        for (int i = 0; i < 9000 && (h.state == Net.CONNECTING || c1.state == Net.CONNECTING || c2.state == Net.CONNECTING); i++) Thread.sleep(10);
        System.out.println("connexions : " + h.state + " " + c1.state + " " + c2.state + " (1 = ouvert) " + h.error);
        h.sendText("HELLO\t13\tMartin");
        c1.sendText("HELLO\t13\tLéa-2");
        c2.sendText("HELLO\t13\tputain<script>");
        System.out.println("pseudos : " + wait(h, "HELLO") + " ; " + wait(c1, "HELLO") + " ; " + wait(c2, "HELLO") + " (grossier -> Mage)");
        h.sendText("CREATE\tSalon test\t2\t1\t1");
        String room = wait(h, "ROOM");
        System.out.println("creation : " + room);
        String code = room.split("\\|")[1];
        c1.sendText("LIST");
        System.out.println("liste : " + wait(c1, "ROOMS"));
        c1.sendText("JOIN\t" + code.toLowerCase());
        System.out.println("joueur 2 : " + wait(c1, "ROOM"));
        c2.sendText("JOIN\t" + code);
        System.out.println("joueur 3 : " + wait(c2, "ROOM"));
        c2.sendText("JOIN\tZZZZ");
        System.out.println("code inconnu : " + wait(c2, "ERR"));
        // donnees de jeu : l'hote diffuse, un joueur repond a l'hote (prefixe par son numero)
        byte[] big = new byte[20000];
        for (int i = 0; i < big.length; i++) big[i] = (byte) (i * 7);
        h.sendBin(big, big.length);
        byte[] r1 = waitBin(c1), r2 = waitBin(c2);
        System.out.println("diffusion hote -> joueurs : " + (r1 != null && java.util.Arrays.equals(r1, big)) + " " + (r2 != null && java.util.Arrays.equals(r2, big)) + " (20 000 octets)");
        c2.sendBin(new byte[]{42, 43}, 2);
        byte[] rh = waitBin(h);
        System.out.println("joueur 3 -> hote : " + (rh == null ? "rien" : rh[0] + "," + rh[1] + "," + rh[2]) + " (attendu 2,42,43)");
        h.sendText("START");
        wait(c1, "ROOM");
        c1.sendText("LIST");
        Net late = new Net(url);
        Thread.sleep(300);
        late.sendText("HELLO\t13\tTard");
        late.sendText("LIST");
        System.out.println("liste apres le depart : " + wait(late, "ROOMS") + " (0 = partie masquee)");
        late.sendText("HELLO\t12\tVieux");
        late.sendText("JOIN\t" + code);
        System.out.println("rejoindre une partie commencee : " + wait(late, "ERR"));
        Thread.sleep(300);
        while (h.poll() != null) { }
        while (c2.poll() != null) { }
        c1.close();
        System.out.println("un joueur part : " + wait(h, "ROOM"));
        h.close();
        System.out.println("l'hote part : " + wait(c2, "ERR"));
        System.exit(0);
    }
}
