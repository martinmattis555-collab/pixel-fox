package com.magicminediscover.game;

import android.content.SharedPreferences;

/** Sauvegarde : monnaies, talents, reliques, classes, records, reglages. */
final class Save {
    private final SharedPreferences p;

    int coins, gems, adn, potions, cls, realm, realmsOpen, runs, totalKills, relics, classes, quality;
    final int[] talent = new int[Data.N_TALENT];
    final int[] equip = new int[Data.RELIC_SLOTS];
    final int[] clsXp = new int[Data.N_CLASS];
    /** Niveau de carte de chaque classe (0 = pas encore obtenue, 1 a 5) et cartes en reserve vers le niveau suivant. */
    final int[] clsLv = new int[Data.N_CLASS], clsCards = new int[Data.N_CLASS];
    final int[] best = new int[Data.N_REALM];
    final int[] bossKills = new int[Data.N_REALM];
    final int[] seen = new int[Data.N_ENEMY + Data.N_BOSS];
    boolean stick, numbers, shake;
    /** Volumes de 0 a 100 (0 = coupe), et nombre de points ADN deja achetes (leur prix monte a chaque achat). */
    int musicVol, soundVol, adnBought;
    /** Pseudo du multijoueur (vide tant qu'il n'a pas ete choisi) et derniere difficulte choisie. */
    String pseudo = "";
    int mpDiff = 1;
    /** Multijoueur : montrer les sorts des equipiers. */
    boolean mateFx = true, mateAura = true;
    /** Partie solo en cours (voir Game.snapshot), vide s'il n'y en a pas. */
    String run = "";
    /** Langue : 0 francais, 1 anglais. Au premier lancement, celle du telephone. */
    int lang;

    Save(SharedPreferences prefs) {
        p = prefs;
        load();
    }

    private void arr(String key, int[] out, int def) {
        String s = p.getString(key, "");
        String[] parts = s.length() == 0 ? new String[0] : s.split(",");
        for (int i = 0; i < out.length; i++) {
            int v = def;
            if (i < parts.length) {
                try {
                    v = Integer.parseInt(parts[i]);
                } catch (NumberFormatException e) {
                    v = def;
                }
            }
            out[i] = v;
        }
    }

    private static String str(int[] a) {
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < a.length; i++) {
            if (i > 0) b.append(',');
            b.append(a[i]);
        }
        return b.toString();
    }

    void load() {
        coins = p.getInt("coins", 150);
        gems = p.getInt("gems", 10);
        adn = p.getInt("adn", 0);
        potions = p.getInt("potions2", 0);
        cls = Math.max(0, Math.min(Data.N_CLASS - 1, p.getInt("cls", 0)));
        realm = Math.max(0, Math.min(Data.N_REALM - 1, p.getInt("realm", 0)));
        realmsOpen = Math.max(1, p.getInt("realmsOpen", 1));
        runs = p.getInt("runs", 0);
        totalKills = p.getInt("totalKills", 0);
        relics = p.getInt("relics", 0);
        classes = p.getInt("classes", 1) | 1;
        quality = p.getInt("quality", 0);
        // anciennes sauvegardes : "music"/"sound" valaient 1 (oui) ou 0 (non)
        musicVol = p.getInt("musicVol", p.getInt("music", 1) == 1 ? 100 : 0);
        soundVol = p.getInt("soundVol", p.getInt("sound", 1) == 1 ? 100 : 0);
        adnBought = p.getInt("adnBought", 0);
        lang = p.getInt("lang", -1);
        if (lang < 0) lang = "fr".equals(java.util.Locale.getDefault().getLanguage()) ? 0 : 1;
        mateFx = p.getInt("mateFx", 1) != 0;
        mateAura = p.getInt("mateAura", 1) != 0;
        run = p.getString("run", "");
        pseudo = p.getString("pseudo", "");
        mpDiff = Math.max(0, Math.min(2, p.getInt("mpDiff", 1)));
        stick = p.getInt("stick2", 1) == 1;
        numbers = p.getInt("numbers", 1) == 1;
        shake = p.getInt("shake2", 1) == 1;
        arr("talent", talent, 0);
        arr("equip", equip, -1);
        arr("clsXp", clsXp, 0);
        arr("clsLv", clsLv, 0);
        arr("clsCards", clsCards, 0);
        // anciennes sauvegardes : un mage deja possede devient une classe de niveau 1 ; l'Archimage est toujours la
        boolean moved = false;
        for (int c = 0; c < Data.N_CLASS; c++) {
            if (clsLv[c] == 0 && (c == 0 || (classes & (1 << c)) != 0)) clsLv[c] = 1;
            clsLv[c] = Math.max(0, Math.min(Data.CLASS_MAX, clsLv[c]));
            if (clsLv[c] > 0) classes |= 1 << c;
        }
        // la branche « Pouvoirs » de l'ADN n'existe plus : ses talents sont retires et leurs points rendus
        for (int i = 0; i < Data.N_TALENT; i++) {
            if (!Data.talentGone(i) || talent[i] <= 0) continue;
            for (int r = 0; r < talent[i]; r++) adn += Data.talentCost(i, r);
            talent[i] = 0;
            moved = true;
        }
        arr("bestT", best, 0);
        arr("bossKills", bossKills, 0);
        arr("seen", seen, 0);
        if ((classes & (1 << cls)) == 0) cls = 0;
        if (moved) save();
    }

    void save() {
        p.edit().putInt("coins", coins).putInt("gems", gems).putInt("adn", adn).putInt("potions2", potions).putInt("cls", cls)
                .putInt("realm", realm).putInt("realmsOpen", realmsOpen).putInt("runs", runs).putInt("totalKills", totalKills)
                .putInt("relics", relics).putInt("classes", classes).putInt("quality", quality)
                .putInt("musicVol", musicVol).putInt("soundVol", soundVol).putInt("adnBought", adnBought).putInt("stick2", stick ? 1 : 0)
                .putInt("numbers", numbers ? 1 : 0).putInt("shake2", shake ? 1 : 0)
                .putString("talent", str(talent)).putString("equip", str(equip)).putString("clsXp", str(clsXp)).putString("clsLv", str(clsLv)).putString("clsCards", str(clsCards))
                .putInt("lang", lang).putInt("mateFx", mateFx ? 1 : 0).putInt("mateAura", mateAura ? 1 : 0).putInt("sandbox", 0).putString("run", run).putString("pseudo", pseudo).putInt("mpDiff", mpDiff)
                .putString("bestT", str(best)).putString("bossKills", str(bossKills)).putString("seen", str(seen))
                .apply();
    }

    void reset() {
        p.edit().clear().apply();
        load();
    }

    boolean hasRelic(int r) {
        return (relics & (1 << r)) != 0;
    }

    boolean equipped(int r) {
        for (int e : equip) if (e == r) return true;
        return false;
    }

    boolean hasClass(int c) {
        return clsLv[c] > 0;
    }

    /** Une carte de la classe c : elle la debloque, ou remplit sa jauge et la fait monter. Renvoie 0 nouvelle classe, 1 carte en plus, 2 niveau gagne. */
    int addCard(int c) {
        if (clsLv[c] == 0) {
            clsLv[c] = 1;
            clsCards[c] = 0;
            classes |= 1 << c;
            return 0;
        }
        if (clsLv[c] >= Data.CLASS_MAX) return 1;
        clsCards[c]++;
        if (clsCards[c] >= Data.cardNeed(clsLv[c])) {
            clsCards[c] -= Data.cardNeed(clsLv[c]);
            clsLv[c]++;
            if (clsLv[c] >= Data.CLASS_MAX) clsCards[c] = 0;
            return 2;
        }
        return 1;
    }

    /** Vrai tant qu'il reste une classe a obtenir ou a faire monter. */
    boolean cardsLeft() {
        for (int c = 0; c < Data.N_CLASS; c++) if (clsLv[c] < Data.CLASS_MAX) return true;
        return false;
    }
}
