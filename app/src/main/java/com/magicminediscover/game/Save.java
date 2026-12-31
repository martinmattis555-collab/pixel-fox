package com.magicminediscover.game;

import android.content.SharedPreferences;

/** Sauvegarde : monnaies, talents, reliques, classes, records, reglages. */
final class Save {
    final SharedPreferences p;

    int coins, gems, adn, potions, cls, realm, realmsOpen, runs, totalKills, relics, classes, quality;
    final int[] talent = new int[Data.N_TALENT];
    final int[] equip = new int[Data.RELIC_SLOTS];
    final int[] clsXp = new int[Data.N_CLASS];
    /** Pouvoir choisi pour commencer la partie, niveau de carte de chaque pouvoir (0 = pas encore obtenu, 1 a 5) et cartes en reserve vers le niveau suivant. */
    int power;
    final int[] pwLv = new int[Data.PW_N], pwCards = new int[Data.PW_N];
    final int[] best = new int[Data.N_REALM];
    final int[] bossKills = new int[Data.N_REALM];
    final int[] seen = new int[Data.N_TYPE];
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
        boolean moved = false;
        if (p.getString("pwLv", "").length() == 0) {
            // version 2.39 : les cartes etaient rangees par personnage ; elles passent au pouvoir de ce personnage, rien n'est perdu
            int[] oldLv = new int[Data.N_CLASS], oldCards = new int[Data.N_CLASS];
            java.util.Arrays.fill(pwLv, 0);
            java.util.Arrays.fill(pwCards, 0);
            arr("clsLv", oldLv, 0);
            arr("clsCards", oldCards, 0);
            for (int c = 0; c < Data.N_CLASS; c++) {
                int pw = Data.CLASS_START[c] < 0 ? 16 : Data.CLASS_START[c];
                pwLv[pw] = Math.max(pwLv[pw], oldLv[c]);
                pwCards[pw] = Math.max(pwCards[pw], oldCards[c]);
            }
            moved = true;
        } else {
            arr("pwLv", pwLv, 0);
            arr("pwCards", pwCards, 0);
        }
        // le Projectile arcane est toujours disponible ; le pouvoir choisi doit etre possede
        for (int i = 0; i < Data.PW_N; i++) pwLv[i] = Math.max(i == Data.S_MISSILE ? 1 : 0, Math.min(Data.PW_MAX, pwLv[i]));
        power = p.getInt("power", Data.S_MISSILE);
        if (power < 0 || power >= Data.PW_N || pwLv[power] == 0) power = Data.S_MISSILE;
        // la branche « Pouvoirs » de l'ADN n'existe plus : ses talents sont retires et leurs points rendus
        for (int i = 0; i < Data.N_TALENT; i++) {
            if (!Data.talentGone(i) || talent[i] <= 0) continue;
            for (int r = 0; r < talent[i]; r++) adn += Data.talentCost(i, r);
            talent[i] = 0;
            moved = true;
        }
        arr("bestT", best, 0);
        // les Abysses englouties sont arrivees apres coup : qui avait deja tenu 12:00 dans les Monts geles les trouve ouvertes
        if (realmsOpen == Data.ABYSS && best[Data.ABYSS - 1] >= Data.CLASSIC) realmsOpen = Data.ABYSS + 1;
        realmsOpen = Math.min(Data.N_CHAIN, realmsOpen);
        if (!Data.realmOpen(realm, realmsOpen)) realm = Math.max(0, realmsOpen - 1);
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
                .putString("talent", str(talent)).putString("equip", str(equip)).putString("clsXp", str(clsXp)).putString("pwLv", str(pwLv)).putString("pwCards", str(pwCards)).putInt("power", power)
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
        return (classes & (1 << c)) != 0;
    }

    /** Une carte du pouvoir pw : elle le debloque, ou remplit sa jauge et le fait monter. Renvoie 0 nouveau pouvoir, 1 carte en plus, 2 niveau gagne. */
    int addCard(int pw) {
        if (pwLv[pw] == 0) {
            pwLv[pw] = 1;
            pwCards[pw] = 0;
            return 0;
        }
        if (pwLv[pw] >= Data.PW_MAX) return 1;
        pwCards[pw]++;
        if (pwCards[pw] >= Data.cardNeed(pwLv[pw])) {
            pwCards[pw] -= Data.cardNeed(pwLv[pw]);
            pwLv[pw]++;
            if (pwLv[pw] >= Data.PW_MAX) pwCards[pw] = 0;
            return 2;
        }
        return 1;
    }

    /** Vrai tant qu'il reste un pouvoir a obtenir ou a faire monter. */
    boolean cardsLeft() {
        for (int i = 0; i < Data.PW_N; i++) if (pwLv[i] < Data.PW_MAX) return true;
        return false;
    }
}
