# Magic MineDiscover

Jeu Android de survie magique, en mode portrait, dessiné à plat dans un style « encre et pierre ».

Tu incarnes un mage face à des vagues de monstres sans fin : glisse le doigt pour te déplacer, les sorts se lancent seuls.

- **8 éléments, 16 sorts, 6 fusions légendaires** : feu, glace, foudre, eau, terre, ombre, lumière, arcane
- **5 royaumes**, chacun avec son sol, ses monstres et son boss à trois phases
- **16 monstres et 5 boss**, des élites, des hordes, des coffres, des sanctuaires, des pluies de météores
- **Cycle jour/nuit et météo** (pluie, orage, cendres, sable, neige)
- **Recherche ADN** : un arbre de 28 talents permanents, payés en points ADN
- **6 mages**, **14 reliques** à équiper, une boutique, un wiki intégré
- Sorts sans limite de nombre, jusqu'au niveau 7 ; trois sorts à **éveil** (Étoiles gardiennes, Rayon arcanique, Rochers gardiens) offrent un pouvoir au choix parmi trois au niveau 7
- Cristaux d'expérience rares : jaunes (double) et blancs (triple)
- **28 artefacts** de quatre raretés : chaque coffre en propose trois, à garder jusqu'à la fin de la partie
- **Interface peinte à la main** : panneaux noirs aux bords déchirés, boutons en coups de pinceau, icônes à la craie
- Sons et musique synthétisés

## Installer

Téléchargez `MagicMineDiscover.apk` depuis l'onglet **Releases**, ouvrez-le et autorisez l'installation.


## Version PC (Windows)

Le même jeu, dans une fenêtre, avec son propre Java (rien d'autre à installer) :

1. Télécharge [MagicMineDiscover-Setup.msi](https://github.com/martinmattis555-collab/pixel-fox/releases/latest/download/MagicMineDiscover-Setup.msi)
2. Ouvre-le : le jeu s'installe (sans droits d'administrateur) avec un raccourci dans le menu Démarrer et sur le bureau
   (si Windows affiche « Windows a protégé votre ordinateur » : *Informations complémentaires* → *Exécuter quand même*)

Les mises à jour sont automatiques : au lancement, le jeu télécharge la nouvelle version en arrière-plan ;
elle est utilisée au lancement suivant (ou tout de suite avec le bouton « Mise à jour prête : relancer » de l'accueil).
Sans installer : [MagicMineDiscover-PC-Windows.zip](https://github.com/martinmattis555-collab/pixel-fox/releases/latest/download/MagicMineDiscover-PC-Windows.zip), à décompresser.

Commandes : **ZQSD**, **WASD** ou les **flèches** pour bouger (ou glisser avec la souris), **Échap** pour la pause et le retour,
**1 à 4** pour choisir une carte, molette pour faire défiler, **F11** pour le plein écran.
La sauvegarde est dans `%APPDATA%\MagicMineDiscover` ; elle est séparée de celle du téléphone.

Sur Mac ou Linux avec Java 17 ou plus : `java -jar MagicMineDiscover-PC.jar` (même page de téléchargement).

Construction : `pc/build.sh` (le code du jeu est celui d'Android ; `tools/sim/src/android` fournit un faux Android dessiné
avec Java2D, `pc/src` la fenêtre, le clavier et la souris, `pc/snd` les sons en .wav). Essais : `pc/test`.

## Mises à jour

L'APK est reconstruit par GitHub Actions à chaque modification de `main`.
Au lancement, le jeu compare sa version à la dernière publiée et affiche un bouton « Mise à jour » sur l'accueil.

La clé de signature (`keystore.jks`) est volontairement dans le dépôt : elle sert seulement à ce que les mises à jour s'installent par-dessus l'ancienne version.

## Organisation

- `app/src/main/java` : le jeu (Java, sans bibliothèque externe)
  - `Game.java` la partie (sorts, ennemis, boss, événements), `Render.java` le dessin du monde,
    `GameView.java` les écrans et les commandes, `Ui.java` la boîte à outils de l'interface,
    `Data.java` toutes les tables d'équilibrage
- `app/src/main/assets` : images, sons et polices, tous générés par les scripts de `tools/`
- `tools/` : la fabrique des graphismes et des sons (Python : numpy, scipy, Pillow, ffmpeg)
  - `sdf.py` + `models.py` + `gen_sprites.py` : personnages modélisés en 3D puis rendus en silhouettes à l'encre
  - `gen_floors.py`, `gen_fx.py`, `gen_icons.py`, `gen_sfx.py` : sols, effets, icônes, sons et musique
  - `gen_artifacts.py` : icônes en couleur des artefacts
  - `gen_ui.py` + `chalk.py` : panneaux déchirés, coups de pinceau et trait de craie de l'interface
- `tools/sim/` : un banc d'essai qui fait tourner le jeu sur ordinateur (faux Android dessiné en Java2D),
  avec un robot qui joue, appuie sur les boutons et prend des captures d'écran :
  `tools/sim/run.sh shots 720 1600 0 0` (captures), `tools/sim/run.sh ui 720 1600` (essai des menus)

## Crédits

Polices [Kalam](https://fonts.google.com/specimen/Kalam) et [Protest Revolution](https://fonts.google.com/specimen/Protest+Revolution),
sous licence SIL Open Font License (textes dans `app/src/main/assets/licenses`).
Tous les dessins, sons et musiques sont originaux et générés par les scripts de ce dépôt.

## Multijoueur

`server/` contient le serveur relais (Node.js, sans dépendance) : liste des parties ouvertes, 4 joueurs par partie,
relais des messages entre l'hôte et les joueurs. `render.yaml` le déploie sur l'offre gratuite de Render.
Essai local : `PORT=18123 node server/server.js`, puis `tools/net/NetTest.java` (trois clients réels).
Côté jeu : `Net.java` (client WebSocket), `Lobby.java` (salon) et l'écran Multijoueur (pseudo, créer ou rejoindre une partie, difficulté).
Essai du salon avec de vrais appuis : `tools/sim/run.sh multi 720 1600` (serveur local lancé). 
Partie à plusieurs (`Mp.java`) : l'hôte fait vivre les monstres et envoie leur état 8 fois par seconde ; chaque joueur fait
vivre son propre mage (sorts, niveaux, butin) et signale à l'hôte les dégâts qu'il inflige. Les monstres visent le joueur
le plus proche ; leur nombre et leur vie montent avec le nombre de joueurs et la difficulté. Un joueur tombé revient
12 secondes plus tard près d'un équipier ; la partie finit quand tout le monde est à terre ou quand l'hôte part.
Essai à deux joueurs : `tools/sim/run.sh mp 720 1600 ws://127.0.0.1:18123/ 60`.

## Règles récentes

- 8 pouvoirs différents au maximum par partie (les passifs ne comptent pas).
- Fusions : les deux sorts au niveau 7 ; une rangée dorée les propose au niveau suivant et la fusion remplace les deux sorts.
- Royaumes : un par écran ; « Jouer classique » (12:00, victoire) ou « Jouer infini ». Tenir 12:00 ouvre le royaume suivant.
- ADN : bouton « Dissoudre » qui retire un rang et rend ses points.
- Boutique : uniquement des pièces contre des gemmes (25 → 3000, 180 → 22000, 620 → 78000).
Essai : `tools/sim/run.sh new 720 1600`.

## Langues

Les textes sont écrits en français dans le code. En anglais, tout texte affiché passe par `Lang.tr()` (voir `Lang.java`),
qui lit `app/src/main/assets/lang/en.txt` (`français => anglais`). Réglage dans Paramètres ; au premier lancement, la langue
du téléphone est utilisée (français si le téléphone est en français, anglais sinon).
Vérifier qu'aucun texte n'est oublié : `tools/sim/run.sh langcheck 360 800 <liste de textes>` ; captures en anglais : `run.sh lang 720 1600`.

## Butin, cristaux et reprise de partie

- Un monstre ordinaire laisse un cristal d'XP 35 % du temps (élites et boss : toujours). Cœur 0,6 %, aimant 0,2 %.
- Des cristaux sont posés d'avance sur la carte (40 % des cases de 260 unités), à mesure que le joueur avance.
- La partie solo en cours est gardée toutes les 5 secondes et à la mise en veille (`Game.snapshot` / `restore`) :
  le bouton JOUER propose de la reprendre. Essai : `tools/sim/run.sh save 720 1600`.

## Arène de boss (solo) et sorts des équipiers

- Toutes les 3 minutes, en solo : le chrono s'arrête, une arène ronde (rayon 900) se referme autour du joueur et tout
  le reste devient une zone noire qui blesse. Après le boss, une vague de 30 s (chaque monstre vaincu retire 0,25 s),
  puis, trois secondes plus tard, un totem magique tombe du ciel tout près du mage (voir 2.42) : le rejoindre attire tout le butin et ouvre un choix d'artefact. Essai : `run.sh arena 720 1600`.
- Multijoueur : chaque joueur envoie ses projectiles, zones et lasers ; les autres les voient (réglage « Sorts des coéquipiers »).

## Équilibrage (version 2.28)

- Vie des monstres : `1 + t/110 + (t/400)² + 5·(t/720)³` (× royaume) ; leurs dégâts : `1 + t/300 + (t/900)²`.
- Plus de limite au nombre de pouvoirs. En échange, les bonus empilés sont adoucis (`Game.soft`) : pleins jusqu'à +50 %,
  moitié jusqu'à +150 %, un quart au-delà ; recharge plafonnée à −50 % ; critique à 60 % ; +4 projectiles au plus.
- Artefacts d'élément +20 % (au lieu de +35 %), Couronne du néant +25 % / +15 %, Pendule −12 %.
- Multijoueur : ce qui tourne autour de chaque joueur (rochers, étoiles, bouclier, tempête) est envoyé aux autres
  (réglage « Effets des coéquipiers »).

## Sorts de fusion (2.29)

- Chaque fusion a maintenant son propre spectacle : colonne de lave et bombes (Éruption), tempête d'éclats de glace en orbite (Tempête glaciale), disque en spirale qui éclate à la fin (Trou noir), colonne dorée avec sceau et éclairs (Jugement céleste), lances de feu et d'éclair qui explosent en chaînes (Lance plasma), blocs de glace lumineux qui tirent des salves (Avalanche).
- Lance plasma et Avalanche fonctionnent seules : elles ne dépendent plus des deux sorts consommés par la fusion.
- Écran de niveau : la rangée « FUSION PRÊTE » est un bandeau doré animé, avec les deux sorts qui tournent autour de la fusion.
- Chaque monstre tué donne tout de suite la moitié de l'XP d'un cristal bleu, même s'il ne laisse pas de cristal.

## Salle des mages (2.30)

- Douze mages (six nouveaux : Chronomage, Alchimiste, Géomancien, Paladin de l'aube, Oracle, Astromancienne), sur deux rangs en haut de l'écran des personnages.
- Les mages s'achètent en gemmes (30 à 260 ; une partie classique rapporte environ 25 gemmes). Les mages déjà possédés restent acquis.
- Correction : les deux sorts consommés par une fusion ne sont plus jamais reproposés.

## Nouveaux pouvoirs (2.35)

- Étoiles gardiennes : éclats blancs immobiles, en arc au-dessus du mage (elles ne tournent plus).
- Champ d'orage (foudre) : cercle d'éclairs autour du mage, niveau 7 max. Éveils : Surtension, Paralysie, Onde de braise.
- Éclat fulgurant (lumière) : gerbe de rayons qui fauche un cône, niveau 7 max. Éveils : Cœur blanc, Déluge, Griffes.

## Fusions d'éveil (2.36)

- Chaque éveil (niveau 7 des étoiles, du rayon, des rochers, du champ et de l'éclat) ouvre ses propres fusions : le pouvoir éveillé absorbe un sort de niveau 7 et le relâche là où il frappe (22 fusions). L'écran d'éveil montre les fusions de chaque choix ; le livre des fusions a un onglet par pouvoir.
- Éclat fulgurant refait : un éclat de lumière qui file dans la direction où marche le mage.
- Étoiles gardiennes : petits éclats fixes autour du mage.
- Le message « Royaume purifié » n'existe plus (un royaume se termine en tenant 12:00).

## Bac à sable (2.37)

- Paramètres → « Bac à sable » : un code d'accès à six chiffres l'ouvre. Il est redemandé chaque fois qu'on a quitté le jeu (le code n'est pas écrit dans le dépôt : seule son empreinte SHA-256 y figure).
- Partie d'essai dans le dernier royaume joué, avec un panneau pour régler à la main chaque sort, pouvoir, éveil, fusion et passif, et des outils : invincibilité, monstres coupés, cibles d'entraînement, boss, niveau, temps, coffre.
- Rien n'y est gagné ni enregistré : ni pièces, ni gemmes, ni record, ni royaume, ni relique, ni bestiaire. Les compteurs de pièces et de gemmes restent à zéro pendant la partie d'essai.

## Pouvoirs à cartes (2.40)

- Le personnage se choisit sur l'écran des personnages, comme avant (achat en gemmes).
- JOUER ouvre d'abord « Choisis ton pouvoir » : vingt pouvoirs de départ (les seize sorts, les étoiles, le rayon, le champ et l'éclat). Le pouvoir choisi s'ajoute au départ de la partie, quel que soit le personnage.
- Les pouvoirs s'obtiennent et montent avec des cartes ouvertes à la Boutique contre des gemmes (20 la carte, 180 les dix). Une carte donne un pouvoir au hasard ; les doublons remplissent sa jauge : 3, 6, 9 puis 12 cartes jusqu'au niveau 5.
- Niveaux d'un pouvoir : 1 commence avec lui, 2 un niveau de départ de plus, 3 dégâts +20 %, 4 recharge −15 %, 5 encore un niveau de départ et +5 % de dégâts de son élément dans toutes les parties.
- ADN : la branche « Pouvoirs » (Gaz, Satellite, maîtrises d'élément) est retirée ; les points qui y étaient dépensés sont rendus.
- La version 2.39 rangeait ces cartes par personnage : à la mise à jour, elles passent au pouvoir de ce personnage.

## Éveils des sorts et effets peints (2.41)

- Chaque sort de base s'éveille au niveau 7, comme les étoiles, le rayon, les rochers, le champ et l'éclat : trois pouvoirs au choix, un seul gardé. 15 sorts × 3 éveils (les rochers gardent les leurs), décrits dans `Data.SEVO` et `Data.SEVO_DESC`.
- L'éveil change la règle du sort et son apparence : la Boule de feu devient une Comète qui traverse et explose trois fois, le Météore un Astéroïde, les Pics de glace un Javelot polaire, l'Orage une Foudre de titan, etc. Certains éveils allongent la recharge (`Data.SEVO_CD`).
- Une fusion (de deux sorts, ou d'éveil) remplace toujours le sort : son éveil disparaît avec lui. L'écran d'éveil rappelle les fusions encore possibles pour ce sort.
- Une partie gardée avant cette version qui contient déjà des sorts au niveau 7 leur fait choisir leur éveil à la reprise.
- Bac à sable : sous chaque sort de l'onglet Sorts, ses trois éveils se posent ou se retirent d'un appui.
- Effets peints : `tools/gen_vfx.py` génère `assets/vfx` (explosions animées en six images pour chacun des huit éléments, boule de feu, météore, pic à facettes, éclairs, lame d'eau, tourbillon, portail, singularité, colonne de lumière, bulle du bouclier, lave, givre…). Ces images portent déjà leurs couleurs, contrairement à `assets/fx` (silhouettes blanches teintées).
- En qualité basse (réglage, ou automatique sur un téléphone lent), les couches de lumière ajoutée de ces effets ne sont pas dessinées.
- Parties à plusieurs : la variante d'éveil voyage avec chaque tir et chaque zone ; le numéro de version du salon passe à 6.
- Banc d'essai : `./run.sh sevo 720 1600` (chaque sort avec chaque éveil : dégâts, captures) et `./run.sh sevoflow 720 1600` (niveau 7, choix, reprise, fusion, règles propres à certains éveils).

## Champ d'orage, monstres sans tirs, totem magique (2.42)

- Champ d'orage redessiné : air chargé qui tourne au sol, brume d'orage au bord, anneau d'éclairs peint (trois boucles qui se relaient, cœur blanc et halo teinté), arcs qui traversent le champ à chaque décharge, et de petits éclairs qui tombent du ciel sur six ennemis du champ (huit avec la Surtension). Les dégâts ne changent pas. La Paralysie garde sa teinte de glace, une fusion d'éveil la teinte de son élément.
- Plus aucun monstre ne tire. Le Diablotin, l'Œil maudit et le Cultiste foncent au contact et ont environ deux fois plus de vie ; tous les monstres et les boss ont 35 % de vie en plus (`Data.HP_UP`).
- Boss : les salves de projectiles sont remplacées par des zones annoncées au sol (onde autour de lui, fissure qui avance vers le mage) ; la charge, les zones visées et les renforts restent.
- Totem de fin de vague : il arrive trois secondes après la vague (« Le totem arrive · 3 »), choisit sa place à cet instant tout près du mage, tombe en 0,8 s, souffle et sonne les monstres autour. C'est un grand cristal arcanique qui flotte au-dessus d'un cercle de runes, ceint de deux anneaux, entouré d'éclats en orbite, sous une colonne de lumière.
- Banc d'essai : `./run.sh champ 720 1600`, `./run.sh totem 720 1600`, `./run.sh equil 360 800 8` (parties automatiques : survie sans invincibilité, monstres vaincus et en vie à 6:00).

## Abysses englouties : sixième royaume (2.43)

- Nouveau royaume sous-marin (`Data.ABYSS`), sixième de la chaîne : il s'ouvre en tenant 12:00 dans les Monts gelés (2.44 ; la 2.43 l'ouvrait à tous par erreur). Une sauvegarde qui avait déjà fini les Monts gelés le trouve ouvert. Difficulté ×2,75, or ×3.
- Sept nouveaux monstres : Piranha d'encre, Méduse, Poisson-lanterne, Murène, Oursin, Crabe cuirassé, Triton noyé (types 21 à 27). Boss : Kraken des abysses (type 28). Aucun ne tire.
- Les numéros de type ne bougent pas (0 à 15 monstres, 16 à 20 boss) : `Data.isBoss`, `Data.sprite`, `Data.BESTIARY` remplacent les calculs sur `N_ENEMY`.
- Sol `floor/f5.jpg` (`tools/gen_floors.py 5`), décors corail et bénitier, bulles qui montent en guise de météo. Sprites : `python3 tools/gen_sprites.py e16 … e22 b5 d10 d11`.
- Le Kraken ne lâche pas de relique. Salons à plusieurs : version 7.
- Banc d'essai : `./run.sh abyss 720 1600`.

## Administrateur et crédits (2.45)

- Paramètres → Administrateur : code à huit chiffres (seule son empreinte est dans le code, comme pour le bac à sable ; à redonner après avoir quitté le jeu). Le cadre règle le pouvoir, l'invincibilité et les dégâts (×1, ×3, ×10).
- En partie, seul ou à plusieurs : couronne au-dessus du mage (visible des coéquipiers, bit 8 des drapeaux du joueur), bouton couronne en bas à droite pour le Jugement (tout l'écran foudroyé, un boss perd un quart de sa vie, soin complet, recharge de 8 s).
- Crédits en bas des Paramètres : éditeur et créateur Martin Mattis, Communauté MineDiscover.
- Banc d'essai : `./run.sh admin 720 1600 <code>`.

## Écran de chargement (2.46)

- Au lancement, le jeu affiche tout de suite un écran de chargement : cristal qui flotte dans son anneau de runes, titre, barre de progression avec pourcentage, étape en cours et une astuce qui change toutes les trois secondes.
- Les images, les sons et le moteur se chargent en arrière-plan (`GameView.loadAll`) ; la barre suit le nombre d'images réellement lues (`Assets.count`) et n'avance jamais en arrière. L'accueil s'ouvre quand la barre atteint 100 %.
- Tant que le chargement n'est pas fini, les appuis, la touche retour et le clavier sont ignorés (`GameView.ready()`).
- Même écran sur PC. Essai : `./run.sh loading 720 1600` (captures `shots/load_0.png` à `load_3.png`). Les autres essais chargent tout d'un coup (`GameView.syncLoad`).
