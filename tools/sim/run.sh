#!/bin/sh
# Banc d'essai hors telephone : compile le jeu avec un faux Android (dessin Java2D) puis lance le robot.
#   ./run.sh shots 720 1600 0 0    captures de tous les ecrans (royaume 0, mage 0) dans ./shots
#   ./run.sh sim 360 800           30 parties automatiques (tous les royaumes et mages)
#   ./run.sh stats 360 800 0 god   courbe de progression par mage dans le royaume 0
#   ./run.sh events 720 1600       captures des evenements, de la meteo et des cinq royaumes
#   ./run.sh ui 720 1600           essai des menus avec de vrais appuis (achats, talents, mages, reglages, ecran de niveau)
#   ./run.sh flow 720 1600         essai d'une partie avec de vrais appuis (joystick, pause, abandon, rejouer)
cd "$(dirname "$0")" || exit 1
rm -rf out && mkdir -p out shots
javac -nowarn -encoding UTF-8 -d out $(find src -name '*.java') $(find ../../app/src/main/java -name '*.java') || exit 1
java -Djava.awt.headless=true -cp out com.magicminediscover.game.Harness "$@"
