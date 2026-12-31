package com.magicminediscover.game;

/** Tables du jeu : elements, sorts, passifs, ennemis, royaumes, talents, reliques, classes. */
final class Data {
    private Data() {}

    // ------------------------------------------------------------ elements
    static final int FEU = 0, GLACE = 1, FOUDRE = 2, EAU = 3, TERRE = 4, OMBRE = 5, LUMIERE = 6, ARCANE = 7;
    static final String[] ELEM = {"Feu", "Glace", "Foudre", "Eau", "Terre", "Ombre", "Lumière", "Arcane"};
    static final int[] ELEM_COL = {0xFFF07832, 0xFF96DCF5, 0xFFF5E15A, 0xFF469BEB, 0xFFBE8C5A, 0xFFA55FEB, 0xFFFAF0BE, 0xFFE16EF0};

    // ------------------------------------------------------------ sorts
    static final int S_FIREBALL = 0, S_METEOR = 1, S_SHARDS = 2, S_NOVA = 3, S_CHAIN = 4, S_STORM = 5, S_WAVE = 6, S_WHIRL = 7,
            S_QUAKE = 8, S_BOULDER = 9, S_PORTAL = 10, S_MIASMA = 11, S_BEAM = 12, S_SHIELD = 13, S_MISSILE = 14, S_SINGULARITY = 15,
            F_ERUPTION = 16, F_BLIZZARD = 17, F_BLACKHOLE = 18, F_JUDGMENT = 19, F_PLASMA = 20, F_AVALANCHE = 21;
    static final int N_SPELL = 22, N_BASE = 16;
    static final String[] SPELL = {"Boule de feu", "Météore", "Pics de glace", "Nova de givre", "Chaîne d'éclairs", "Orage",
            "Raz-de-marée", "Tourbillon", "Séisme", "Rochers gardiens", "Portail d'ombre", "Miasme", "Rayon céleste",
            "Bouclier divin", "Projectile arcane", "Singularité",
            "Éruption volcanique", "Tempête glaciale", "Trou noir", "Jugement céleste", "Lance plasma", "Avalanche"};
    static final int[] SPELL_ELEM = {FEU, FEU, GLACE, GLACE, FOUDRE, FOUDRE, EAU, EAU, TERRE, TERRE, OMBRE, OMBRE, LUMIERE, LUMIERE, ARCANE, ARCANE,
            FEU, GLACE, OMBRE, LUMIERE, FOUDRE, TERRE};
    static final String[] SPELL_DESC = {
            "Une boule de feu qui explose et enflamme les ennemis.",
            "Des météores tombent du ciel sur les ennemis.",
            "Un éventail de pics qui transpercent et ralentissent.",
            "Une onde de givre qui gèle tout autour de toi.",
            "Un éclair qui rebondit d'ennemi en ennemi.",
            "La foudre frappe plusieurs ennemis au hasard.",
            "Une vague qui repousse et trempe les ennemis.",
            "Un tourbillon qui aspire et noie les ennemis.",
            "Le sol tremble : dégâts et étourdissement autour de toi.",
            "Des rochers tournent autour de toi et écrasent tout.",
            "Un portail qui tire des traits d'ombre sur les ennemis.",
            "Un nuage toxique qui ronge et maudit les ennemis.",
            "Un rayon de lumière frappe l'ennemi le plus fort.",
            "Un bouclier qui absorbe un coup puis explose en lumière.",
            "Des projectiles arcaniques qui suivent leur cible.",
            "Un puits de gravité qui aspire puis implose.",
            "LÉGENDAIRE. Des geysers de lave jaillissent sous les ennemis.",
            "LÉGENDAIRE. Un blizzard permanent t'entoure et gèle les ennemis.",
            "LÉGENDAIRE. Un trou noir géant dévore tout puis implose.",
            "LÉGENDAIRE. Huit rayons s'abattent et se propagent en éclairs.",
            "LÉGENDAIRE. Des lances de plasma transpercent, explosent et libèrent des chaînes d'éclairs.",
            "LÉGENDAIRE. Des blocs de glace tournent autour de toi et tirent des salves de pics."};
    /** Par sort : degats, +degats/niv, recharge, -recharge/niv, zone, +zone/niv, duree, +duree/niv. */
    static final float[][] ST = {
            {20, 7, 2.2f, 0.15f, 62, 7, 0, 0},
            {48, 16, 5.0f, 0.4f, 85, 9, 0, 0},
            {9, 3, 1.4f, 0.1f, 0, 0, 0, 0},
            {14, 6, 5.0f, 0.4f, 110, 14, 1.2f, 0.2f},
            {16, 6, 2.4f, 0.15f, 0, 0, 0, 0},
            {26, 9, 3.2f, 0.25f, 42, 3, 0, 0},
            {13, 5, 3.6f, 0.25f, 220, 24, 0, 0},
            {13, 5, 6.0f, 0.3f, 82, 9, 4.0f, 0.4f},
            {22, 8, 4.2f, 0.3f, 125, 15, 0.6f, 0.1f},
            {14, 5, 0, 0, 78, 5, 0, 0},
            {10, 4, 7.0f, 0.4f, 0, 0, 5.0f, 0.6f},
            {10, 4, 5.0f, 0.3f, 72, 8, 4.5f, 0.3f},
            {36, 12, 3.0f, 0.25f, 46, 4, 0, 0},
            {36, 14, 14.0f, 1.5f, 120, 10, 0, 0},
            {10, 4, 0.7f, 0.05f, 0, 0, 0, 0},
            {48, 18, 8.0f, 0.5f, 96, 8, 2.2f, 0},
            {80, 0, 4.0f, 0, 80, 0, 4.0f, 0},
            {20, 0, 3.0f, 0, 170, 0, 0.8f, 0},
            {220, 0, 9.0f, 0, 200, 0, 3.5f, 0},
            {100, 0, 5.0f, 0, 50, 0, 0, 0},
            {80, 0, 1.3f, 0, 84, 0, 0, 0},
            {70, 0, 3.0f, 0, 0, 0, 0, 0}};
    /** Nombre de projectiles / frappes par niveau (1..5). */
    static final int[][] CNT = {
            {1, 1, 1, 1, 2}, {1, 1, 2, 2, 3}, {3, 4, 5, 6, 7}, {1, 1, 1, 1, 1}, {3, 4, 5, 6, 7}, {2, 3, 4, 5, 6}, {1, 1, 1, 1, 1}, {1, 1, 1, 1, 2},
            {1, 1, 1, 1, 1}, {2, 3, 4, 5, 6}, {1, 1, 1, 2, 2}, {1, 1, 1, 1, 1}, {1, 1, 2, 2, 3}, {1, 1, 1, 1, 1}, {1, 1, 2, 2, 3}, {1, 1, 1, 1, 1}};
    static final String[] CNT_UNIT = {"boule", "météore", "pic", "", "rebond", "éclair", "", "tourbillon", "", "rocher", "portail", "", "rayon", "", "projectile", ""};
    /** Fusions : {resultat, parent A, parent B}. Il faut les deux parents au niveau maximal ; la fusion les remplace. */
    static final int[][] FUSION = {{F_ERUPTION, S_METEOR, S_QUAKE}, {F_BLIZZARD, S_NOVA, S_WHIRL}, {F_BLACKHOLE, S_MIASMA, S_SINGULARITY},
            {F_JUDGMENT, S_BEAM, S_STORM}, {F_PLASMA, S_FIREBALL, S_CHAIN}, {F_AVALANCHE, S_SHARDS, S_BOULDER}};
    /** Niveau maximal : 7 pour les sorts, 5 pour les passifs. Le nombre de sorts et de passifs n'est plus limite. */
    static final int MAX_LV = 5, SPELL_MAX = 7;
    /** Duree d'une partie classique, en secondes : la tenir ouvre le royaume suivant. */
    static final int CLASSIC = 720;

    static float dmg(int s, int lv) { return ST[s][0] + ST[s][1] * (lv - 1); }
    static float cd(int s, int lv) { return ST[s][2] - ST[s][3] * (lv - 1); }
    static float area(int s, int lv) { return ST[s][4] + ST[s][5] * (lv - 1); }
    static float dur(int s, int lv) { return ST[s][6] + ST[s][7] * (lv - 1); }
    static int cnt(int s, int lv) { return s < N_BASE ? CNT[s][Math.max(0, Math.min(4, lv - 1))] : 1; }

    static String num(float v) {
        if (v == (int) v) return String.valueOf((int) v);
        float r = v < 0.1f ? Math.round(v * 100) / 100f : Math.round(v * 10) / 10f;
        return String.valueOf(r).replace('.', ',');
    }

    /** Texte d'une amelioration : description au niveau 1, gains ensuite. */
    static String upgradeText(int s, int lv) {
        if (lv <= 1 || s >= N_BASE) return SPELL_DESC[s];
        StringBuilder b = new StringBuilder();
        if (ST[s][1] > 0) b.append("Dégâts +").append(num(ST[s][1]));
        if (ST[s][3] > 0) b.append(b.length() > 0 ? "  ·  " : "").append("Recharge −").append(num(ST[s][3])).append(" s");
        if (ST[s][5] > 0) b.append(b.length() > 0 ? "  ·  " : "").append("Zone +").append(Math.round(ST[s][5] / ST[s][4] * 100)).append(" %");
        if (ST[s][7] > 0) b.append(b.length() > 0 ? "  ·  " : "").append("Durée +").append(num(ST[s][7])).append(" s");
        if (cnt(s, lv) > cnt(s, lv - 1)) b.append(b.length() > 0 ? "  ·  " : "").append("+1 ").append(CNT_UNIT[s]);
        if (s == S_FIREBALL && lv == 3) b.append("  ·  laisse un sol en feu");
        if (lv == SPELL_MAX) b.append("  ·  éveil : un pouvoir au choix parmi trois");
        return b.toString();
    }

    // ------------------------------------------------------------ passifs
    static final int P_VITA = 0, P_SPEED = 1, P_POWER = 2, P_HASTE = 3, P_AREA = 4, P_MAGNET = 5, P_WISDOM = 6, P_CRIT = 7;
    static final int N_PASSIVE = 8;
    static final String[] PASSIVE = {"Vitalité", "Célérité", "Puissance", "Hâte", "Envergure", "Aimant", "Sagesse", "Critique"};
    static final String[] PASSIVE_DESC = {"+15 % de vie max et +0,3 vie/s", "+7 % de vitesse", "+10 % de dégâts", "−6 % de temps de recharge",
            "+9 % de zone d'effet", "+25 % de portée de ramassage", "+8 % d'expérience", "+6 % de chance de coup critique"};

    // ------------------------------------------------------------ ennemis
    static final int B_CHASE = 0, B_RANGED = 1, B_CHARGER = 2, B_EXPLODER = 3, B_GHOST = 4, B_SPORE = 5, B_RANGED3 = 6, B_BRUTE = 7, B_BOSS = 8;
    static final int N_ENEMY = 16, N_BOSS = 5;
    /** Tous les types : 0 a 15 monstres, 16 a 20 boss, puis les Abysses englouties (21 a 27 monstres, 28 boss). Les numeros ne bougent jamais : la sauvegarde s'en sert. */
    static final int N_TYPE = 29;
    /** Ordre d'affichage du bestiaire : les monstres, puis les boss. */
    static final int[] BESTIARY = {0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12, 13, 14, 15, 21, 22, 23, 24, 25, 26, 27, 16, 17, 18, 19, 20, 28};

    static boolean isBoss(int t) { return (t >= N_ENEMY && t < N_ENEMY + N_BOSS) || t == 28; }

    /** Planche de sprites d'un type de monstre. */
    static String sprite(int t) { return t < N_ENEMY ? "spr/e" + t : t < N_ENEMY + N_BOSS ? "spr/b" + (t - N_ENEMY) : t < 28 ? "spr/e" + (t - N_BOSS) : "spr/b5"; }
    static final String[] ENEMY = {"Gelée d'encre", "Chauve-souris", "Squelette", "Goule", "Spectre", "Diablotin", "Araignée",
            "Élémentaire de feu", "Élémentaire de glace", "Golem", "Œil maudit", "Sporelin", "Chevalier maudit", "Loup corrompu",
            "Cultiste", "Démon",
            "Tréant corrompu", "Roi liche", "Seigneur démon", "Colosse gardien", "Titan de glace",
            "Méduse", "Crabe cuirassé", "Piranha d'encre", "Murène", "Oursin", "Triton noyé", "Poisson-lanterne", "Kraken des abysses"};
    static final String[] ENEMY_DESC = {"Lente et fragile.", "Rapide, arrive en nuée.", "Guerrier mort-vivant.", "Lente mais résistante.",
            "Flotte en zigzag.", "Petit démon vif et coriace.", "Charge par bonds.", "Explose en mourant.", "Ralentit au contact.",
            "Très résistant.", "Flotte par-dessus les obstacles et encaisse bien.", "Laisse un nuage de spores.", "Charge avec son épée.", "Chasse en meute.",
            "Fanatique endurant qui fonce au contact.", "Brute très solide qui fonce au contact.",
            "Boss de la Forêt d'encre.", "Boss des Sables du temple.", "Boss des Terres corrompues.", "Boss de la Cour des runes.", "Boss des Monts gelés.",
            "Flotte en zigzag, sa cloche luit.", "Lent, sa carapace encaisse tout.", "Fragile mais très rapide, nage en banc.", "Se détend d'un coup pour mordre.",
            "Explose en mourant.", "Colosse des fonds qui fonce au contact.", "Sa lanterne brille avant qu'on voie ses dents.", "Boss des Abysses englouties."};
    /** Plus aucun monstre ne tire : en echange, tous ont plus de vie (les trois anciens tireurs ont vu la leur doubler dans le tableau). */
    static final float HP_UP = 1.35f;
    /** pv, vitesse, degats, rayon, xp, comportement, taille affichee, vole(0/1). */
    static final float[][] EN = {
            {10, 50, 8, 15, 1, B_CHASE, 56, 0}, {6, 120, 6, 11, 1, B_CHASE, 56, 1}, {16, 70, 10, 13, 2, B_CHASE, 64, 0},
            {30, 46, 14, 15, 3, B_CHASE, 66, 0}, {14, 86, 12, 13, 3, B_GHOST, 64, 1}, {30, 76, 10, 12, 3, B_CHASE, 58, 0},
            {18, 62, 12, 15, 3, B_CHARGER, 64, 0}, {20, 76, 14, 14, 4, B_EXPLODER, 66, 0}, {34, 54, 12, 15, 5, B_CHASE, 68, 0},
            {110, 38, 22, 21, 10, B_CHASE, 84, 0}, {46, 62, 11, 15, 5, B_CHASE, 66, 1}, {18, 56, 9, 14, 3, B_SPORE, 60, 0},
            {70, 60, 20, 15, 9, B_CHARGER, 72, 0}, {20, 135, 11, 14, 3, B_CHASE, 70, 0}, {40, 58, 11, 13, 5, B_CHASE, 66, 0},
            {210, 76, 26, 20, 14, B_BRUTE, 86, 0},
            {1800, 46, 30, 46, 150, B_BOSS, 240, 0}, {1600, 54, 30, 40, 150, B_BOSS, 230, 1}, {2000, 60, 34, 44, 150, B_BOSS, 240, 0},
            {1800, 42, 32, 48, 150, B_BOSS, 250, 0}, {2100, 48, 34, 46, 150, B_BOSS, 240, 0},
            {18, 80, 11, 13, 3, B_GHOST, 64, 1}, {90, 44, 20, 19, 8, B_CHASE, 80, 0}, {8, 125, 7, 11, 1, B_CHASE, 56, 1}, {40, 64, 16, 14, 5, B_CHARGER, 70, 0},
            {24, 70, 14, 14, 4, B_EXPLODER, 62, 0}, {200, 74, 26, 20, 14, B_BRUTE, 86, 0}, {34, 58, 13, 15, 4, B_CHASE, 70, 1},
            {2000, 50, 32, 46, 150, B_BOSS, 250, 0}};
    /** Couleur (index d'element) des projectiles ennemis par type. */
    static final int[] EN_ELEM = {OMBRE, OMBRE, OMBRE, OMBRE, GLACE, FEU, OMBRE, FEU, GLACE, TERRE, OMBRE, EAU, OMBRE, OMBRE, OMBRE, FEU,
            EAU, GLACE, FEU, ARCANE, GLACE,
            FOUDRE, EAU, EAU, EAU, OMBRE, EAU, EAU, EAU};
    static final float ANCHOR = 0.8375f, ANCHOR_BOSS = 0.8184f;

    // ------------------------------------------------------------ royaumes
    static final int N_REALM = 6;
    /** Les cinq premiers royaumes s'ouvrent a la chaine (tenir 12:00 ouvre le suivant) ; les Abysses englouties sont ouvertes a tous des le debut. */
    static final int N_CHAIN = 5, ABYSS = 5;

    static boolean realmOpen(int i, int realmsOpen) { return i == ABYSS || i < Math.min(N_CHAIN, realmsOpen); }
    static final String[] REALM = {"Cour des runes", "Forêt d'encre", "Terres corrompues", "Sables du temple", "Monts gelés", "Abysses englouties"};
    static final String[] REALM_DESC = {"Des dalles anciennes gravées de runes.", "Un sous-bois noyé de racines.", "Une terre fendue de veines magenta.",
            "Des dalles dorées à demi enfouies.", "Des plaques de glace sur une eau noire.", "Une cité noyée sous les coraux."};
    /** Petite description de chaque royaume, affichee sous sa carte. */
    static final String[] REALM_STORY = {
            "Les dalles gardent les runes des premiers mages. La nuit, elles se rallument toutes seules.",
            "Un sous-bois où l'encre coule des arbres. Les racines bougent quand on a le dos tourné.",
            "Une terre fendue de veines mauves. Tout ce qui pousse ici a mal tourné.",
            "Un temple à demi avalé par le sable. Ses gardiens n'ont jamais quitté leur poste.",
            "Des plaques de glace sur une eau noire. Le froid y mord plus fort que les bêtes.",
            "Une cité de mages engloutie par la mer. Ses dalles luisent encore sous les coraux, et quelque chose d'immense dort au fond."};
    /** Par royaume : types d'ennemis et temps d'apparition (s). */
    static final int[][] ROSTER = {{0, 1, 2, 6, 14, 9, 12}, {0, 11, 1, 13, 6, 4, 3}, {0, 5, 13, 7, 10, 14, 15}, {1, 2, 6, 5, 12, 9, 15}, {1, 13, 8, 4, 9, 12, 15},
            {23, 21, 27, 24, 25, 22, 26}};
    static final int[] ROSTER_T = {0, 20, 45, 75, 110, 150, 190};
    static final int[] REALM_BOSS = {19, 16, 18, 17, 20, 28};
    static final float[] REALM_MUL = {1f, 1.25f, 1.55f, 1.9f, 2.3f, 1.4f};
    static final float[] REALM_GOLD = {1f, 1.3f, 1.6f, 2f, 2.5f, 1.45f};
    /** Teinte d'ambiance (meteo) : 0 pluie, 1 feuilles, 2 cendres, 3 sable, 4 neige, 5 bulles qui montent. */
    static final int[] REALM_WEATHER = {0, 1, 2, 3, 4, 5};
    static final int[] REALM_ACCENT = {0xFF30BE9A, 0xFF78E6C8, 0xFFD63CAC, 0xFFE2B046, 0xFF96DCF5, 0xFF4FD8E8};
    static final float BOSS_TIME = 180f;

    // ------------------------------------------------------------ talents (recherche ADN)
    static final int T_POWER = 0, T_CRIT = 1, T_BRUTAL = 2, T_AREA = 3, T_MULTI = 4, T_EXEC = 5, T_VITA = 6, T_REGEN = 7, T_ARMOR = 8,
            T_REVIVE = 9, T_SPEED = 10, T_GAS = 11, T_WISDOM = 12, T_FORTUNE = 13, T_MAGNET = 14, T_HASTE = 15, T_REROLL = 16,
            T_SCHOLAR = 17, T_SAT = 18, T_CHOICE = 19, T_ELEM = 20;
    static final int N_TALENT = 28;
    static final String[] TALENT = {"Puissance", "Critique", "Brutalité", "Envergure", "Multitir", "Exécution", "Vitalité", "Soin", "Armure",
            "Seconde chance", "Célérité", "Gaz", "Sagesse", "Fortune", "Aimant", "Hâte", "Relance", "Érudit", "Satellite", "Choix élargi",
            "Maîtrise du feu", "Maîtrise de la glace", "Maîtrise de la foudre", "Maîtrise de l'eau", "Maîtrise de la terre",
            "Maîtrise de l'ombre", "Maîtrise de la lumière", "Maîtrise arcanique"};
    static final String[] TALENT_DESC = {"+5 % de dégâts par rang.", "+3 % de chance de critique par rang.", "+15 % de dégâts critiques par rang.",
            "+5 % de zone d'effet par rang.", "+1 projectile à tous les sorts à projectiles.", "+10 % de dégâts contre les élites et les boss par rang.",
            "+10 points de vie par rang.", "Régénère +0,3 vie par seconde par rang.", "−1 dégât subi par rang.", "Ressuscite une fois par partie.",
            "+3 % de vitesse par rang.", "Commence avec le Miasme. +10 % de dégâts du Miasme par rang.", "+5 % d'expérience par rang.",
            "+8 % de pièces par rang.", "+12 % de portée de ramassage par rang.", "−3 % de temps de recharge par rang.",
            "+1 relance des choix par partie et par rang.", "Commence la partie avec un niveau d'avance par rang.",
            "Commence avec les Rochers gardiens. +10 % de leurs dégâts par rang.", "Un choix de plus à chaque niveau.",
            "+6 % de dégâts de feu par rang.", "+6 % de dégâts de glace par rang.", "+6 % de dégâts de foudre par rang.", "+6 % de dégâts d'eau par rang.",
            "+6 % de dégâts de terre par rang.", "+6 % de dégâts d'ombre par rang.", "+6 % de dégâts de lumière par rang.", "+6 % de dégâts arcaniques par rang."};
    static final int[] TALENT_MAX = {5, 5, 3, 5, 1, 5, 10, 5, 5, 1, 5, 3, 5, 5, 5, 5, 3, 2, 3, 1, 5, 5, 5, 5, 5, 5, 5, 5};
    static final int[] TALENT_BASE = {1, 1, 2, 1, 8, 2, 1, 1, 2, 8, 1, 3, 1, 1, 1, 2, 3, 4, 3, 10, 1, 1, 1, 1, 1, 1, 1, 1};
    static final int[] TALENT_REQ = {-1, 0, 1, 0, 3, 2, -1, 6, 6, 7, 6, -1, -1, 12, 12, 12, 13, 15, -1, 16, -1, -1, -1, -1, -1, -1, -1, -1};
    /** Icone de chaque talent (nom de fichier dans ico/). */
    static final String[] TALENT_ICO = {"pa2", "pa7", "ui_sword", "pa4", "sp14", "ui_skull", "pa0", "ui_potion", "sp13", "re13", "pa1", "sp11",
            "pa6", "ui_coin", "pa5", "pa3", "ui_dice", "ui_book", "sp9", "ui_star", "el0", "el1", "el2", "el3", "el4", "el5", "el6", "el7"};
    static final String[] TAB = {"Destruction", "Survie", "Savoir"};
    static final int[][] TAB_NODES = {{0, 1, 3, 2, 4, 5}, {6, 7, 8, 10, 9}, {12, 13, 14, 15, 16, 17, 19}};

    /** Talents de l'ancienne branche « Pouvoirs » (Gaz, Satellite, maitrises d'element) : retires de l'ADN, leurs points sont rendus. */
    static boolean talentGone(int i) {
        return i == T_GAS || i == T_SAT || i >= T_ELEM;
    }
    /** Prix du prochain point ADN : 60 pieces au depart, 5 de plus a chaque point jusqu'a 400, puis 100 de plus a chaque point, sans plafond. */
    static int adnPrice(int bought) {
        return bought <= 68 ? 60 + 5 * bought : 400 + 100 * (bought - 68);
    }

    /** Couleur de chaque branche de talents. */
    static final int[] TAB_COL = {0xFFEF5A4E, 0xFF5BD38A, 0xFF5AA9F0, 0xFFB57BFF};

    static int talentCost(int i, int rank) { return TALENT_BASE[i] * (rank + 1); }

    // ------------------------------------------------------------ reliques
    // ---- sorts a eveil : au niveau 7, on choisit un pouvoir parmi trois (0 etoiles, 1 rayon arcanique, 2 rochers gardiens)
    static final int STAR_MAX = 7;
    static final String STAR = "Étoiles gardiennes", RAY = "Rayon arcanique", FIELD = "Champ d'orage", SLASH = "Éclat fulgurant";
    static final String[] EVO_TITLE = {"Éveil des étoiles", "Éveil du rayon", "Éveil des rochers", "Éveil du champ", "Éveil de l'éclat"};
    static final String[][] EVO = {{"Astre veilleur", "Constellation", "Supernova"}, {"Prisme", "Lance écarlate", "Phare"}, {"Ceinture de pierre", "Colosses", "Éboulement"},
            {"Surtension", "Paralysie", "Onde de braise"}, {"Cœur blanc", "Déluge", "Griffes"}};
    /** Pour chaque eveil : deux lignes de description, le bonus (bleu), le defaut (rouge). */
    static final String[][][] EVO_DESC = {{
            {"Toutes les étoiles fusionnent en un astre au-dessus de ta tête.", "Son rayon brûle sans arrêt l'ennemi le plus proche.", "Dégâts en continu, sans temps mort", "Une seule cible à la fois"},
            {"Les six étoiles restent autour de toi et tirent chacune à leur tour.", "Chaque tir traverse plusieurs ennemis.", "Dégâts des tirs ×2,5", "Un seul tir à la fois"},
            {"Les étoiles tirent comme avant, puis s'écartent toutes ensemble.", "Elles explosent en cercle autour de toi.", "Grande explosion toutes les 4,5 s", "Pas de tir pendant qu'elles s'écartent"}}, {
            {"Le rayon se divise en six lasers.", "Chacun vise un ennemi différent.", "Six cibles à chaque tir", "Chaque laser fait 10 % de dégâts en moins"},
            {"Tous les lasers se réunissent en un seul, énorme.", "Il transperce tout ce qui se trouve sur sa ligne.", "Dégâts ×3,5 et rayon trois fois plus large", "Recharge 30 % plus longue"},
            {"Un laser permanent tourne autour de toi comme un phare.", "Il brûle tous les ennemis qu'il balaie.", "Ne s'arrête jamais", "Portée plus courte"}}, {
            {"Deux fois plus de rochers, sur un cercle plus large.", "Ils tournent une fois et demie plus vite.", "Rochers ×2", "Dégâts de chaque rocher inchangés"},
            {"Les rochers fusionnent en trois colosses.", "Ils repoussent très fort les ennemis.", "Dégâts ×3", "Trois rochers seulement"},
            {"Les rochers continuent de tourner.", "Toutes les 2,5 s, chacun lance un éclat perforant.", "Attaque à distance en plus", "Éclats moins puissants que les rochers"}}, {
            {"Le champ se charge et s'élargit.", "Chaque décharge frappe bien plus fort.", "Dégâts +80 % et taille +30 %", "Rythme inchangé"},
            {"Le champ engourdit ceux qui y restent.", "Au quatrième coup reçu, l'ennemi est étourdi.", "Étourdit · décharges 10 % plus rapides", "Dégâts inchangés"},
            {"Le champ ne frappe plus en continu.", "Il part de toi en une onde de feu qui s'étend.", "Dégâts ×5", "Trois fois plus de temps entre deux ondes"}}, {
            {"Le cœur de l'éclat devient aveuglant.", "Les ennemis pris dans son axe sont foudroyés.", "Dégâts ×3 au centre · taille +30 %", "Les bords frappent comme avant"},
            {"Les éclats partent sur un front bien plus large.", "Ils balaient tout ce qui se trouve devant toi.", "+5 éclats à chaque lancer", "Recharge deux fois plus longue"},
            {"Les éclats naissent au hasard autour de toi, par trois.", "Chaque lancer en ajoute un, jusqu'au quatrième.", "Dégâts +33 %", "Éclats deux fois plus petits"}}};
    static final int[] EVO_COL = {0xFFFFE2A6, 0xFF53E6CF, 0xFFFF7FB0};
    static final String[][] EVO_ICO = {{"ui_sun", "ui_star", "sp1"}, {"sp4", "ray", "ui_clock"}, {"sp9", "sp8", "sp2"}, {"zone", "ui_clock", "sp0"}, {"ui_sun", "flash", "sp2"}};

    // ---- eveils des sorts de base : au niveau 7, chaque sort propose lui aussi trois pouvoirs (les rochers gardent EVO[2])
    static final String[][] SEVO = {
            {"Fournaise", "Comète", "Essaim ardent"}, {"Pluie d'étoiles", "Astéroïde", "Cratère de lave"}, {"Rosace de givre", "Javelot polaire", "Éclats ricochants"},
            {"Hiver éternel", "Double onde", "Brise-glace"}, {"Arc sans fin", "Trident", "Surcharge"}, {"Déchaînement", "Foudre de titan", "Sol chargé"},
            {"Marée haute", "Tsunami", "Ressac"}, {"Maelström", "Tourbillons jumeaux", "Abysse"}, {"Répliques", "Faille béante", "Pics de pierre"},
            EVO[2], {"Portail béant", "Nuée d'ombres", "Portail dévorant"}, {"Peste", "Brume épaisse", "Venin"},
            {"Chœur céleste", "Colonne solaire", "Sentence"}, {"Riposte sacrée", "Double rempart", "Aura bénie"}, {"Salve", "Orbe perforant", "Charge instable"},
            {"Horizon", "Effondrement", "Jumelles"}};
    static final String[][][] SEVO_DESC = {{
            {"L'explosion laisse un brasier plus large.", "Le sol brûle deux fois plus longtemps et deux fois plus fort.", "Sol en feu ×2 en durée et en dégâts", "Explosion inchangée"},
            {"Les boules fusionnent en une comète géante.", "Elle traverse la foule et explose trois fois sur sa route.", "Dégâts +60 % · zone +50 %", "Une seule boule, plus lente"},
            {"Les boules se divisent en un essaim rapide.", "Elles partent en éventail et couvrent tout l'avant.", "Deux fois plus de boules, plus une", "Dégâts −20 % et zone −15 % par boule"}}, {
            {"Les météores tombent en averse.", "Neuf petits impacts au lieu de trois.", "Météores ×3", "Dégâts et zone −30 % par impact"},
            {"Un seul rocher colossal tombe du ciel.", "Il écrase tout et étourdit les survivants.", "Dégâts ×3,5 · zone +90 %", "Un seul impact, long à tomber"},
            {"Chaque impact ouvre un cratère de lave.", "La lave brûle ceux qui la traversent pendant 4 s.", "Flaque de lave à chaque impact", "Recharge 15 % plus longue"}}, {
            {"Les pics partent dans toutes les directions.", "Trois fois plus de pics, tout autour de toi.", "Pics ×3", "Moins de pics sur une même cible"},
            {"Tous les pics se fondent en un javelot géant.", "Il traverse tout et gèle ceux qu'il touche.", "Traverse tout · gèle 1 s", "Un seul tir"},
            {"Chaque pic se brise au premier contact.", "Trois fragments repartent en éventail.", "3 fragments par pic", "Fragments à 60 % des dégâts"}}, {
            {"Le gel dure deux fois plus longtemps.", "Le sol reste gelé 4 s : il ralentit et blesse.", "Gel ×2 · sol gelé", "Dégâts de l'onde inchangés"},
            {"Une seconde onde part juste après la première.", "Elle est moitié plus large.", "Seconde onde à 70 % des dégâts", "Recharge 15 % plus longue"},
            {"L'onde fait éclater les ennemis déjà gelés.", "Ils encaissent le triple, puis se libèrent.", "Dégâts ×3 sur les ennemis gelés · gel +40 %", "Un ennemi brisé n'est plus gelé"}}, {
            {"L'éclair saute deux fois plus de fois.", "Chaque saut porte plus loin.", "Rebonds ×2 · portée +50 %", "Dégâts inchangés"},
            {"Trois chaînes partent en même temps.", "Chacune vise une cible différente.", "Trois chaînes", "Chaînes 30 % plus courtes"},
            {"Chaque ennemi touché est étourdi.", "Le dernier de la chaîne explose.", "Étourdit · explosion finale ×1,5", "Recharge 20 % plus longue"}}, {
            {"Le ciel se déchaîne.", "Deux fois plus d'éclairs tombent.", "Éclairs ×2", "Dégâts −15 % par éclair"},
            {"Tous les éclairs se réunissent en un seul.", "Il s'abat sur l'ennemi le plus coriace et l'étourdit.", "Dégâts ×5,4 · zone ×2,2", "Un seul éclair"},
            {"Chaque éclair laisse un champ qui crépite.", "Il blesse ceux qui y restent pendant 3 s.", "Champ électrique à chaque éclair", "Dégâts de l'éclair inchangés"}}, {
            {"La vague part dans toutes les directions.", "Elle repousse tout ce qui t'entoure.", "Frappe tout autour", "Portée −15 %"},
            {"Une vague géante balaie l'avant.", "Elle repousse deux fois plus loin.", "Dégâts +60 % · portée +50 %", "Recharge 25 % plus longue"},
            {"La vague revient après avoir frappé.", "Elle ramène les ennemis et les ralentit.", "Deuxième coup à 80 %", "Les ennemis reviennent vers toi"}}, {
            {"Les tourbillons s'unissent en un seul, immense.", "Il aspire bien plus fort.", "Zone +90 % · dégâts +50 %", "Un seul tourbillon"},
            {"Deux tourbillons de plus à chaque lancer.", "Ils couvrent tout le champ de bataille.", "+2 tourbillons", "Durée −20 %"},
            {"Le tourbillon implose quand il se referme.", "Tout ce qu'il a aspiré encaisse le choc.", "Implosion finale ×6", "Aspiration inchangée"}}, {
            {"Deux répliques suivent la secousse.", "Chacune est plus large que la précédente.", "3 secousses", "Répliques à 40 % des dégâts"},
            {"Le sol s'ouvre plus loin et plus longtemps.", "Même les ennemis qui volent sont touchés.", "Zone +40 % · étourdissement ×2", "Recharge 20 % plus longue"},
            {"Des pointes jaillissent sous les ennemis.", "Jusqu'à huit cibles, même loin de toi.", "8 pics à 120 % des dégâts", "Zone du séisme inchangée"}},
            EVO_DESC[2], {
            {"Les portails s'unissent en un seul, grand ouvert.", "Il tire deux fois plus vite et ses tirs traversent.", "Cadence ×2 · dégâts +30 %", "Un seul portail"},
            {"Deux portails de plus à chaque lancer.", "Ils t'entourent de tirs.", "+2 portails", "Dégâts inchangés"},
            {"Chaque portail aspire les ennemis proches.", "Il explose en se refermant.", "Aspire · explosion finale ×4", "Durée −20 %"}}, {
            {"Un ennemi qui meurt dans le miasme le propage.", "Il laisse un petit nuage à son tour.", "Le miasme se répand", "Petits nuages de 3 s"},
            {"Le miasme s'étend bien plus loin.", "Il ralentit tous ceux qui le traversent.", "Zone +45 % · ralentit", "Dégâts inchangés"},
            {"Le miasme se concentre en un poison violent.", "Il ronge ceux qui y restent.", "Dégâts ×2,2", "Zone −15 %"}}, {
            {"Deux fois plus de rayons tombent du ciel.", "Ils visent les ennemis les plus coriaces.", "Rayons ×2", "Dégâts −20 % par rayon"},
            {"Le rayon devient une large colonne.", "Sa lumière reste 2,5 s et brûle.", "Zone +80 % · lumière qui reste", "Recharge 15 % plus longue"},
            {"Le rayon achève les ennemis affaiblis.", "Sous 30 % de vie, ils meurent sur le coup.", "Exécute · +50 % sur élites et boss", "Zone inchangée"}}, {
            {"Le bouclier explose bien plus fort en se brisant.", "Les ennemis proches sont étourdis 1 s.", "Explosion ×3 · zone +50 %", "Recharge inchangée"},
            {"Tu portes deux boucliers à la fois.", "Le second se recharge pendant que le premier tient.", "Deux coups bloqués", "Recharge 30 % plus longue"},
            {"Tant que le bouclier tient, il rayonne.", "Il brûle les ennemis proches et te soigne.", "Brûlure autour de toi · +1,5 vie/s", "S'éteint quand le bouclier tombe"}}, {
            {"Deux fois plus de projectiles à chaque lancer.", "Ils poursuivent toujours leur cible.", "Projectiles ×2", "Dégâts −20 % par projectile"},
            {"Les projectiles se fondent en gros orbes.", "Chaque orbe traverse jusqu'à quatre ennemis.", "Dégâts +40 % · traverse", "Ne poursuit plus sa cible"},
            {"Chaque projectile explose à l'impact.", "L'explosion touche les ennemis voisins.", "Explosion à chaque coup", "Recharge 20 % plus longue"}}, {
            {"La singularité s'étend et aspire de plus loin.", "Rien ne lui échappe.", "Zone +60 % · aspiration +60 %", "Dégâts inchangés"},
            {"L'implosion finale est dévastatrice.", "Les survivants restent sonnés.", "Implosion ×2,4 · étourdit", "Recharge 20 % plus longue"},
            {"Deux singularités s'ouvrent à la fois.", "La seconde vise un autre ennemi.", "Deux singularités", "Implosion −25 % chacune"}}};
    static final String[][] SEVO_ICO = {{"el0", "sp1", "sp0"}, {"sp1", "sp8", "sp16"}, {"sp3", "sp2", "el1"}, {"ui_clock", "sp3", "sp2"}, {"sp4", "ray", "sp5"}, {"sp5", "flash", "zone"},
            {"sp6", "el3", "sp7"}, {"sp7", "sp6", "sp15"}, {"sp8", "el4", "sp9"}, EVO_ICO[2], {"sp10", "sp14", "sp15"}, {"sp11", "el5", "ui_skull"},
            {"sp12", "ui_sun", "ui_sword"}, {"ui_sword", "sp13", "ui_sun"}, {"sp14", "sp15", "sp0"}, {"sp15", "sp18", "ui_moon"}};
    /** Recharge multipliee par l'eveil choisi (le defaut de certains eveils). */
    static final float[][] SEVO_CD = {{1, 1, 1}, {1, 1, 1.15f}, {1, 1, 1}, {1, 1.15f, 1}, {1, 1, 1.2f}, {1, 1, 1}, {1, 1.25f, 1}, {1, 1, 1}, {1, 1.2f, 1}, {1, 1, 1},
            {1, 1, 1}, {1, 1, 1}, {1, 1.15f, 1}, {1, 1.3f, 1}, {1, 1, 1.2f}, {1, 1.2f, 1}};

    static float evoCd(int s, int ev) { return s < N_BASE && ev >= 1 && ev <= 3 ? SEVO_CD[s][ev - 1] : 1f; }

    /** Eveils : w vaut 0 a 4 pour les pouvoirs (etoiles, rayon, rochers, champ, eclat), 10 + sort pour un sort de base. */
    static String evoName(int w, int i) { return w >= 10 ? SEVO[w - 10][i] : EVO[w][i]; }
    static String[] evoDesc(int w, int i) { return w >= 10 ? SEVO_DESC[w - 10][i] : EVO_DESC[w][i]; }
    static String evoIco(int w, int i) { return w >= 10 ? SEVO_ICO[w - 10][i] : EVO_ICO[w][i]; }

    static String starText(int lv) {
        if (lv <= 1) return "Une étoile veille près de toi et tire sur l'ennemi le plus proche.";
        if (lv >= STAR_MAX) return "Éveil : choisis un pouvoir parmi trois.";
        return "+1 étoile  ·  Dégâts +2";
    }

    // ---- fusions d'eveil : un pouvoir eveille absorbe un sort de niveau 7 et le relache la ou il frappe
    static final String[] POWER = {STAR, RAY, "Rochers gardiens", FIELD, SLASH};
    static final String[] POWER_ICO = {"ui_star", "ray", "sp9", "zone", "flash"};
    static final int[] POWER_ELEM = {LUMIERE, ARCANE, TERRE, FOUDRE, LUMIERE};
    /** {pouvoir (0 etoiles, 1 rayon, 2 rochers, 3 champ, 4 eclat), eveil (1 a 3), sort absorbe}. Chaque eveil ouvre ses propres fusions. */
    static final int[][] XFUSION = {
            {0, 1, S_BEAM}, {0, 1, S_FIREBALL}, {0, 2, S_SHARDS}, {0, 3, S_METEOR}, {0, 3, S_SINGULARITY},
            {1, 1, S_FIREBALL}, {1, 1, S_CHAIN}, {1, 2, S_SINGULARITY}, {1, 3, S_MIASMA}, {1, 3, S_BEAM},
            {2, 1, S_WHIRL}, {2, 1, S_NOVA}, {2, 2, S_QUAKE}, {2, 3, S_STORM},
            {3, 1, S_STORM}, {3, 1, S_WAVE}, {3, 2, S_NOVA}, {3, 3, S_FIREBALL},
            {4, 1, S_BEAM}, {4, 1, S_MISSILE}, {4, 2, S_SHARDS}, {4, 3, S_MIASMA}};
    static final String[] XFUSION_NAME = {
            "Soleil de midi", "Astre ardent", "Constellation de givre", "Pluie d'astres", "Étoile effondrée",
            "Prisme ardent", "Prisme d'orage", "Lance du néant", "Phare maudit", "Phare solaire",
            "Ceinture des marées", "Ceinture de givre", "Titans", "Roches de foudre",
            "Œil du cyclone", "Champ des marées", "Zéro absolu", "Brasier",
            "Verdict", "Éclat chercheur", "Déluge de verre", "Griffes d'ombre"};
    static final String[] XFUSION_DESC = {
            "L'astre appelle des colonnes de lumière sur sa cible.",
            "Le rayon de l'astre fait exploser sa cible en flammes.",
            "Chaque tir d'étoile éclate en pics de glace.",
            "Chaque supernova fait tomber des météores.",
            "Chaque supernova ouvre des singularités qui aspirent.",
            "Chaque laser fait exploser sa cible.",
            "Chaque laser rebondit en éclairs d'ennemi en ennemi.",
            "La lance ouvre une singularité là où elle frappe.",
            "Le faisceau sème des nuages de miasme.",
            "Le faisceau appelle des colonnes de lumière.",
            "Les rochers ouvrent des tourbillons là où ils frappent.",
            "Les rochers gèlent tout ce qu'ils touchent.",
            "Chaque coup des colosses fait trembler le sol.",
            "La foudre tombe là où frappent les rochers.",
            "La foudre tombe sans cesse dans le champ.",
            "Le champ repousse et trempe les ennemis.",
            "Les ennemis pris dans le champ gèlent sur place.",
            "Chaque onde fait exploser les ennemis touchés.",
            "Des colonnes de lumière tombent sur les ennemis fauchés.",
            "Chaque ennemi fauché libère des projectiles arcaniques.",
            "Les éclats projettent des pics de glace.",
            "Les griffes laissent des nuages de miasme."};

    static String fieldText(int lv) {
        if (lv <= 1) return "Un cercle d'éclairs t'entoure et frappe sans arrêt les ennemis proches.";
        if (lv >= STAR_MAX) return "Éveil : choisis un pouvoir parmi trois.";
        return "Dégâts +2  ·  Champ plus large";
    }

    static String slashText(int lv) {
        if (lv <= 1) return "Un grand éclat de lumière traverse l'écran dans la direction où tu marches et fauche tout sur son passage.";
        if (lv >= STAR_MAX) return "Éveil : choisis un pouvoir parmi trois.";
        return "Dégâts +6  ·  Recharge −0,3 s" + (lv == 4 || lv == 6 ? "  ·  +1 éclat" : "");
    }

    static String rayText(int lv) {
        if (lv <= 1) return "Un laser rouge transperce tous les ennemis sur sa ligne.";
        if (lv >= STAR_MAX) return "Éveil : choisis un pouvoir parmi trois.";
        return "Dégâts +3  ·  Recharge −0,1 s" + (lv == 3 || lv == 5 ? "  ·  +1 laser" : "");
    }

    // ---- artefacts : bonus choisis dans les coffres, valables jusqu'a la fin de la partie
    static final int N_ART = 28;
    static final String[] ART = {"Pierre à aiguiser", "Plume légère", "Fer à cheval", "Métronome", "Écaille de tortue", "Champignon rouge", "Boussole", "Longue-vue",
            "Bâton d'encens", "Marque-page", "Braise vive", "Stalactite", "Bobine", "Coquillage", "Géode", "Œil d'obsidienne", "Médaillon solaire", "Astrolabe",
            "Dé pipé", "Pomme d'or", "Lames jumelles", "Hache du bourreau", "Cœur de troll", "Pendule", "Croc de vampire", "Couronne du néant", "Plume de phénix", "Comète"};
    static final String[] ART_DESC = {"+12 % de dégâts.", "+10 % de vitesse.", "+8 % de chance de critique.", "−8 % de temps de recharge.", "+2 d'armure.",
            "+25 vie max et +0,5 vie/s.", "+40 % de portée de ramassage.", "+12 % de zone d'effet.", "+20 % de durée des sorts.", "+12 % d'expérience.",
            "Feu : +20 % de dégâts.", "Glace : +20 % de dégâts.", "Foudre : +20 % de dégâts.", "Eau : +20 % de dégâts.", "Terre : +20 % de dégâts.",
            "Ombre : +20 % de dégâts.", "Lumière : +20 % de dégâts.", "Arcane : +20 % de dégâts.", "+2 relances aux montées de niveau.", "+40 vie max et soigne toute ta vie.",
            "+1 projectile.", "Les critiques frappent 50 % plus fort.", "+60 vie max et +3 vie/s.", "−12 % de temps de recharge.", "Vol de vie et +10 % de dégâts.",
            "+25 % de dégâts et +15 % de zone.", "+1 résurrection.", "+2 projectiles et −10 % de recharge."};
    /** Rarete : 0 commun, 1 rare, 2 epique, 3 legendaire. */
    static final int[] ART_RARITY = {0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 2, 2, 2, 2, 2, 3, 3, 3};
    static final String[] RARITY = {"Commun", "Rare", "Épique", "Légendaire"};
    static final int[] RARITY_COL = {0xFF9AA5A0, 0xFF4FA8FF, 0xFFB06CFF, 0xFFF5C445};

    static final int N_RELIC = 14;
    static final String[] RELIC = {"Anneau du sage", "Bottes du vent", "Grimoire ancien", "Amulette de vie", "Bourse du marchand", "Loupe arcanique",
            "Orbe du néant", "Sablier fêlé", "Cœur du tréant", "Couronne de la liche", "Corne du démon", "Noyau du gardien", "Larme du titan", "Plume de phénix"};
    static final String[] RELIC_DESC = {"+15 % d'expérience.", "+12 % de vitesse.", "−10 % de temps de recharge.", "+30 vie max et +0,5 vie/s.",
            "+25 % de pièces gagnées.", "+15 % de zone d'effet.", "+1 projectile.", "+25 % de durée des effets.",
            "+20 vie max et +1,5 vie/s.", "+10 % de critique. Ombre et glace +20 %.", "+25 % de dégâts, mais −15 % de vie max.",
            "−3 dégâts subis. Commence avec le Bouclier divin.", "Les ennemis gelés subissent +50 %. Glace et eau +20 %.", "Ressuscite une fois par partie."};
    /** Prix : positif = pieces, negatif = gemmes, 0 = butin de boss. */
    static final int[] RELIC_PRICE = {400, 400, 800, 600, 500, 800, -40, -40, 0, 0, 0, 0, 0, -60};
    /** Relique lachee par le boss de chaque royaume (-1 : aucune). */
    static final int[] REALM_RELIC = {11, 8, 10, 9, 12, -1};
    static final int RELIC_SLOTS = 3;

    // ------------------------------------------------------------ classes
    static final int N_CLASS = 12;
    static final String[] CLASS = {"Archimage", "Pyromancien", "Cryomancienne", "Tempestaire", "Ombremage", "Druide",
            "Chronomage", "Alchimiste", "Géomancien", "Paladin de l'aube", "Oracle", "Astromancienne"};
    static final String[] CLASS_DESC = {"Équilibré. +10 % à tous les dégâts. Projectile arcane niveau 2.", "Feu et terre +25 %.", "Glace et eau +25 %. Effets +10 % plus longs.",
            "Foudre et lumière +25 %. +10 % de vitesse.", "Ombre et arcane +25 %. Soigné parfois en tuant.", "Terre et eau +20 %. +30 vie et régénération.",
            "Recharge des sorts -12 %. Effets +10 % plus longs.", "+20 % d'expérience et +25 % de pièces.", "Terre +25 %. Zone des sorts +15 %.",
            "Lumière +25 %. +3 d'armure et +25 vie.", "+10 % de chance de critique. Critiques plus forts.", "Lumière et arcane +20 %. Commence avec les étoiles gardiennes."};
    /** Sort de depart ; -1 = etoiles gardiennes. */
    static final int[] CLASS_START = {S_MISSILE, S_FIREBALL, S_SHARDS, S_CHAIN, S_PORTAL, S_QUAKE, S_WHIRL, S_MIASMA, S_BOULDER, S_BEAM, S_SINGULARITY, -1};
    static final int[] CLASS_COL = {0xFFAA82FF, 0xFFFF8C28, 0xFF82E1FF, 0xFFFFF06E, 0xFFE15FFF, 0xFF87F06E,
            0xFFFFD678, 0xFF96FFAA, 0xFFE8A860, 0xFFFFF4BE, 0xFFFF78AA, 0xFF96BEFF};
    static final int[][] CLASS_ELEM = {{}, {FEU, TERRE}, {GLACE, EAU}, {FOUDRE, LUMIERE}, {OMBRE, ARCANE}, {TERRE, EAU},
            {}, {}, {TERRE}, {LUMIERE}, {}, {LUMIERE, ARCANE}};

    /** Prix des personnages en gemmes (negatif = gemmes) : une partie classique rapporte environ 25 gemmes. */
    static final int[] CLASS_PRICE = {0, -30, -30, -60, -40, -80, -100, -120, -150, -180, -220, -260};

    // ---- pouvoirs a cartes : avant de jouer, on choisit le pouvoir avec lequel on commence ; ses cartes s'ouvrent a la boutique contre des gemmes.
    // Vingt pouvoirs : les seize sorts, puis les etoiles (16), le rayon (17), le champ (18) et l'eclat (19). Rien a voir avec le personnage.
    static final int PW_N = 20, PW_MAX = 5, CARD_GEMS_1 = 20, CARD_GEMS_10 = 180;
    static final String[] ELEM_DMG = {"dégâts de feu", "dégâts de glace", "dégâts de foudre", "dégâts d'eau", "dégâts de terre", "dégâts d'ombre",
            "dégâts de lumière", "dégâts arcaniques"};

    /** Ordre d'affichage : le Projectile arcane (toujours possede) d'abord, puis les autres sorts, puis les quatre pouvoirs a eveil. */
    static final int[] PW_ORDER = {S_MISSILE, 0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12, 13, 15, 16, 17, 18, 19};

    /** Cartes a reunir pour passer du niveau lv (1 a 4) au suivant : 3, 6, 9, 12. */
    static int cardNeed(int lv) {
        return 3 * lv;
    }

    static String pwName(int p) {
        return p < N_BASE ? SPELL[p] : p == 16 ? STAR : p == 17 ? RAY : p == 18 ? FIELD : SLASH;
    }

    static String pwIco(int p) {
        return p < N_BASE ? "sp" + p : p == 16 ? "ui_star" : p == 17 ? "ray" : p == 18 ? "zone" : "flash";
    }

    static int pwElem(int p) {
        return p < N_BASE ? SPELL_ELEM[p] : p == 17 ? ARCANE : p == 18 ? FOUDRE : LUMIERE;
    }

    /** Bonus du niveau lv (1 a 5) du pouvoir p, deja traduit. */
    static String pwBonus(int p, int lv) {
        String sp = Lang.tr(pwName(p));
        switch (lv) {
            case 1:
                return Lang.RAW + (p == S_MISSILE ? sp + " : " + Lang.tr("un niveau de plus au départ") : Lang.tr("Commence avec") + " " + sp);
            case 2:
                return Lang.RAW + sp + " : " + Lang.tr("commence un niveau plus haut");
            case 3:
                return Lang.RAW + sp + " : " + Lang.tr("dégâts +20 %");
            case 4:
                return Lang.RAW + sp + " : " + Lang.tr(p == S_BOULDER ? "un rocher de plus" : p == 16 ? "tirs 15 % plus rapides" : p == 18 ? "décharges 15 % plus rapides" : "recharge −15 %");
            default:
                return Lang.RAW + sp + " : " + Lang.tr("encore un niveau de départ");
        }
    }

    /** Second bonus du niveau 5 : il vaut dans toutes les parties, quel que soit le pouvoir choisi. */
    static String pwBonusAll(int p) {
        return Lang.RAW + Lang.tr("Toutes les parties :") + " " + Lang.tr(ELEM_DMG[pwElem(p)]) + " +5 %";
    }

    static int classLevel(int xp) { return Math.min(20, (int) Math.sqrt(xp / 60f)); }

    static String clock(int s) {
        return (s / 60 < 10 ? "0" : "") + (s / 60) + ":" + (s % 60 < 10 ? "0" : "") + (s % 60);
    }
}
