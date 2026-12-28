package com.magicminediscover.game;

import android.content.Context;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;

/**
 * Langue du jeu. Les textes sont ecrits en francais dans le code ; en anglais, chaque texte affiche passe par tr(),
 * qui cherche la phrase entiere dans assets/lang/en.txt, sinon remplace les morceaux connus (textes avec des chiffres).
 */
final class Lang {
    static final int FR = 0, EN = 1;
    static final String[] NAME = {"Français", "English"};
    /** A mettre devant un texte qui ne doit jamais etre traduit (pseudo d'un joueur). */
    static final char RAW = '\u200B';
    static int lang = FR;
    private static final HashMap<String, String> dict = new HashMap<String, String>();
    private static final ArrayList<String> keys = new ArrayList<String>();
    private static final HashMap<String, String> cache = new HashMap<String, String>();
    private static final HashSet<String> done = new HashSet<String>();

    private Lang() {
    }

    static void load(Context ctx) {
        if (!dict.isEmpty()) return;
        try {
            BufferedReader r = new BufferedReader(new InputStreamReader(ctx.getAssets().open("lang/en.txt"), "UTF-8"));
            String line;
            while ((line = r.readLine()) != null) {
                int i = line.indexOf(" => ");
                if (i <= 0) continue;
                String k = line.substring(0, i).trim(), v = line.substring(i + 4).trim();
                if (k.length() > 0 && !dict.containsKey(k)) {
                    dict.put(k, v);
                    keys.add(k);
                }
            }
            r.close();
        } catch (Exception e) {
            // pas de fichier : le jeu reste en francais
        }
        // les plus longs d'abord, pour que les phrases passent avant leurs mots
        Collections.sort(keys, new Comparator<String>() {
            public int compare(String a, String b) {
                return b.length() - a.length();
            }
        });
    }

    static void set(int l) {
        lang = l == EN ? EN : FR;
        cache.clear();
        done.clear();
    }

    private static boolean letter(String s, int i) {
        return i >= 0 && i < s.length() && Character.isLetter(s.charAt(i));
    }

    static String tr(String s) {
        if (s == null || s.isEmpty()) return s;
        if (s.charAt(0) == RAW) return s.substring(1);
        if (lang == FR || done.contains(s)) return s;
        String out = cache.get(s);
        if (out != null) return out;
        int a = 0, b = s.length();
        while (a < b && s.charAt(a) <= ' ') a++;
        while (b > a && s.charAt(b - 1) <= ' ') b--;
        String core = s.substring(a, b), v = dict.get(core);
        if (v == null) {
            // phrase composee (chiffres, noms) : on remplace les morceaux connus, entre deux limites de mots
            v = core;
            StringBuilder sb = null;
            for (int k = 0; k < keys.size(); k++) {
                String key = keys.get(k);
                if (key.length() < 2) continue;
                int at = v.indexOf(key);
                while (at >= 0) {
                    int end = at + key.length();
                    boolean okL = !letter(key, 0) || !letter(v, at - 1), okR = !letter(key, key.length() - 1) || !letter(v, end);
                    if (okL && okR) {
                        String rep = dict.get(key);
                        if (sb == null) sb = new StringBuilder();
                        sb.setLength(0);
                        // les morceaux deja traduits sont proteges par des marqueurs le temps de finir
                        sb.append(v, 0, at).append('\u0001').append(k).append('\u0002').append(v, end, v.length());
                        v = sb.toString();
                        at = v.indexOf(key, at + 2);
                    } else {
                        at = v.indexOf(key, at + 1);
                    }
                }
            }
            if (v.indexOf('\u0001') >= 0) {
                StringBuilder o = new StringBuilder();
                for (int i = 0; i < v.length(); i++) {
                    char c = v.charAt(i);
                    if (c == '\u0001') {
                        int e = v.indexOf('\u0002', i);
                        o.append(dict.get(keys.get(Integer.parseInt(v.substring(i + 1, e)))));
                        i = e;
                    } else {
                        o.append(c);
                    }
                }
                v = o.toString();
            }
        }
        out = s.substring(0, a) + v + s.substring(b);
        if (cache.size() > 4000) {
            cache.clear();
            done.clear();
        }
        cache.put(s, out);
        done.add(out);
        return out;
    }
}
