package com.magicminediscover.game;

import java.util.ArrayList;

/** Salon multijoueur : connexion au serveur, liste des parties ouvertes, partie rejointe et ses joueurs. */
final class Lobby {
    /** Adresse du serveur relais (offre gratuite : il s'endort sans joueur et met environ une minute a repartir). */
    static final String URL = "wss://magic-minediscover-relay.onrender.com/";
    /** Version du protocole : seuls les joueurs de meme version se voient. A augmenter quand le jeu a plusieurs change. */
    static final String VER = "2";
    static final int MAX = 4;
    static final String[] DIFF = {"Facile", "Normal", "Difficile"};
    static final int[] DIFF_COL = {Ui.GREEN, Ui.GOLD, Ui.RED};

    /** Partie visible dans la liste. */
    static final class Room {
        String code, name;
        int players, diff, realm;
    }

    final String url;
    Net net;
    String pseudo;
    boolean hello;
    /** Message d'erreur a montrer, ou vide. */
    String error = "";
    final ArrayList<Room> rooms = new ArrayList<Room>();
    /** Messages de jeu recus (donnees), lus par la partie a plusieurs. */
    final ArrayList<byte[]> bins = new ArrayList<byte[]>();
    boolean listed;
    // partie rejointe (code vide = aucune)
    String code = "", name = "";
    int slot, host, diff = 1, realm;
    boolean started;
    final String[] names = {"", "", "", ""};
    private float listT, pingT;

    Lobby(String url, String pseudo) {
        this.url = url;
        this.pseudo = pseudo;
        connect();
    }

    void connect() {
        if (net != null) net.close();
        net = new Net(url);
        hello = false;
        listed = false;
        error = "";
        code = "";
        rooms.clear();
        listT = 0;
    }

    boolean connecting() {
        return net.state == Net.CONNECTING || (net.state == Net.OPEN && !hello);
    }

    boolean online() {
        return net.state == Net.OPEN && hello;
    }

    boolean inRoom() {
        return code.length() > 0;
    }

    boolean isHost() {
        return inRoom() && slot == host;
    }

    int count() {
        int n = 0;
        for (String s : names) if (s.length() > 0) n++;
        return n;
    }

    void close() {
        net.close();
    }

    void setPseudo(String p) {
        pseudo = p;
        if (net.state == Net.OPEN) net.sendText("HELLO\t" + VER + "\t" + p);
    }

    void create(int difficulty, int realmId) {
        net.sendText("CREATE\tPartie de " + pseudo + "\t" + difficulty + "\t" + realmId + "\t1");
    }

    void join(String roomCode) {
        net.sendText("JOIN\t" + roomCode);
    }

    void set(int difficulty, int realmId) {
        net.sendText("SET\t" + difficulty + "\t" + realmId);
    }

    void start() {
        net.sendText("START");
    }

    void leave() {
        net.sendText("LEAVE");
        code = "";
        listT = 0;
    }

    void refresh() {
        listT = 0;
    }

    private static int num(String s) {
        try {
            return Integer.parseInt(s.trim());
        } catch (Exception e) {
            return 0;
        }
    }

    /** A appeler a chaque image : envoie les demandes periodiques et lit les reponses du serveur. */
    void update(float dt) {
        if (net.state == Net.CLOSED) {
            if (error.length() == 0) error = "delai".equals(net.error) ? "Le serveur ne répond pas." : "Connexion au serveur perdue.";
            code = "";
            return;
        }
        if (net.state != Net.OPEN) return;
        if (!hello && listT == 0) {
            net.sendText("HELLO\t" + VER + "\t" + pseudo);
            listT = 0.01f;
        }
        if (hello) {
            listT -= dt;
            if (!inRoom() && listT <= 0) {
                net.sendText("LIST");
                listT = 3f;
            }
            pingT -= dt;
            if (pingT <= 0) {
                net.sendText("PING");
                pingT = 20f;
            }
        }
        Net.Msg m;
        while ((m = net.poll()) != null) {
            if (m.text != null) text(m.text);
            else if (m.bin != null && bins.size() < 400) bins.add(m.bin);
        }
    }

    private void text(String s) {
        String[] lines = s.split("\n");
        String[] p = lines[0].split("\t", -1);
        if (p[0].equals("HELLO")) {
            if (p.length > 1) pseudo = p[1];
            hello = true;
            listT = 0;
        } else if (p[0].equals("ROOMS")) {
            rooms.clear();
            for (int i = 1; i < lines.length; i++) {
                String[] q = lines[i].split("\t", -1);
                if (q.length < 5) continue;
                Room r = new Room();
                r.code = q[0];
                r.name = q[1];
                r.players = num(q[2]);
                r.diff = Math.max(0, Math.min(2, num(q[3])));
                r.realm = Math.max(0, Math.min(Data.N_REALM - 1, num(q[4])));
                rooms.add(r);
            }
            listed = true;
        } else if (p[0].equals("ROOM") && p.length >= 12) {
            code = p[1];
            slot = num(p[2]);
            host = num(p[3]);
            diff = Math.max(0, Math.min(2, num(p[4])));
            realm = Math.max(0, Math.min(Data.N_REALM - 1, num(p[5])));
            started = num(p[6]) == 1;
            name = p[7];
            for (int i = 0; i < MAX; i++) names[i] = p[8 + i];
            error = "";
        } else if (p[0].equals("ERR")) {
            String why = p.length > 1 ? p[1] : "";
            if (why.equals("closed")) error = "L'hôte a quitté : la partie est fermée.";
            else if (why.equals("noroom")) error = "Cette partie n'existe plus.";
            else if (why.equals("roomfull")) error = "Cette partie est complète.";
            else if (why.equals("started")) error = "Cette partie a déjà commencé.";
            else if (why.equals("version")) error = "Mets le jeu à jour pour rejoindre cette partie.";
            else if (why.equals("full")) error = "Le serveur est plein, réessaie plus tard.";
            else error = "Le serveur a refusé la demande.";
            if (why.equals("closed")) code = "";
            listT = 0;
        } else if (p[0].equals("LEFT")) {
            code = "";
        }
    }
}
