#!/usr/bin/env bash
# Retire l'ancien affichage « VICTOIRE » / « GAME OVER » / « Appuie sur R » de WorldRenderer.
# À lancer depuis la racine du dépôt :  bash fix_worldrenderer.sh
set -euo pipefail

F="src/main/java/io/github/raherinjaka/platformer/render/WorldRenderer.java"
[ -f "$F" ] || { echo "Introuvable : $F (lance le script depuis la racine du dépôt)"; exit 1; }

if ! grep -qE "drawEndMessage|drawMessage|VICTOIRE|GAME OVER|Appuie sur R" "$F"; then
    echo "Déjà propre : rien à faire."
    exit 0
fi

cp "$F" "$F.bak"

# 1) l'appel dans render()
sed -i '/^[[:space:]]*drawEndMessage(gc, world);[[:space:]]*$/d' "$F"

# 2) les deux méthodes (du commentaire « Messages provisoires » jusqu'à la fin de drawMessage)
awk '
BEGIN { skip = 0; depth = 0; seen = 0; closed = 0 }
skip == 0 && /Messages provisoires/ { skip = 1 }
skip == 1 {
    o = gsub(/\{/, "{"); c = gsub(/\}/, "}"); depth += o - c
    if (o > 0) seen = 1
    if (seen && depth == 0) { closed++; seen = 0; if (closed == 2) skip = 2 }
    next
}
skip == 2 { skip = 3; if ($0 ~ /^[[:space:]]*$/) next }
{ print }
' "$F" > "$F.tmp" && mv "$F.tmp" "$F"

# 3) les restes devenus inutiles, supprimés seulement s'ils ne servent plus nulle part
remove_if_unused() {   # $1 = motif du symbole, $2 = nombre d'occurrences restantes attendu
    local n
    n=$(grep -c "$1" "$F" || true)
    if [ "$n" -eq "$2" ]; then
        sed -i "/$1/d" "$F"
    fi
}
if ! grep -q "Font\." "$F"; then sed -i '/^import javafx\.scene\.text\.Font;$/d' "$F"; fi
remove_if_unused "HUD_BG" 1
if [ "$(grep -c "GAME_OVER_DELAY" "$F" || true)" -eq 1 ]; then
    sed -i "/Laisse voir l'animation de mort/d; /GAME_OVER_DELAY/d" "$F"
fi
remove_if_unused "timeSinceGameOver" 3

if grep -nE "VICTOIRE|GAME OVER|Appuie sur R|drawEndMessage|drawMessage" "$F"; then
    echo "ATTENTION : il reste des traces (lignes ci-dessus). Envoie-moi ton WorldRenderer.java."
    exit 2
fi
echo "OK : ancien affichage retiré. Sauvegarde : $F.bak (à supprimer après vérification)."
