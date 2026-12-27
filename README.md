# Magic MineDiscover

Jeu Android de survie magique, en mode portrait, dessiné à plat dans un style « encre et pierre ».

Tu incarnes un mage face à des vagues de monstres sans fin : glisse le doigt pour te déplacer, les sorts se lancent seuls.

- **8 éléments, 16 sorts, 6 fusions légendaires** : feu, glace, foudre, eau, terre, ombre, lumière, arcane
- **5 royaumes**, chacun avec son sol, ses monstres et son boss à trois phases
- **16 monstres et 5 boss**, des élites, des hordes, des coffres, des sanctuaires, des pluies de météores
- **Cycle jour/nuit et météo** (pluie, orage, cendres, sable, neige)
- **Recherche ADN** : un arbre de 28 talents permanents, payés en points ADN
- **6 mages**, **14 reliques** à équiper, une boutique, un wiki intégré
- **Interface peinte à la main** : panneaux noirs aux bords déchirés, boutons en coups de pinceau, icônes à la craie
- Sons et musique synthétisés

## Installer

Téléchargez `MagicMineDiscover.apk` depuis l'onglet **Releases**, ouvrez-le et autorisez l'installation.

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
  - `gen_ui.py` + `chalk.py` : panneaux déchirés, coups de pinceau et trait de craie de l'interface
- `tools/sim/` : un banc d'essai qui fait tourner le jeu sur ordinateur (faux Android dessiné en Java2D),
  avec un robot qui joue, appuie sur les boutons et prend des captures d'écran :
  `tools/sim/run.sh shots 720 1600 0 0` (captures), `tools/sim/run.sh ui 720 1600` (essai des menus)

## Crédits

Polices [Kalam](https://fonts.google.com/specimen/Kalam) et [Protest Revolution](https://fonts.google.com/specimen/Protest+Revolution),
sous licence SIL Open Font License (textes dans `app/src/main/assets/licenses`).
Tous les dessins, sons et musiques sont originaux et générés par les scripts de ce dépôt.
