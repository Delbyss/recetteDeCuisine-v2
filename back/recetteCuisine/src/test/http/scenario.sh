#!/bin/bash
# Scénario HTTP de l'API : droits d'accès, recette complète, gel, tags, avis, consultations, images.
# Prérequis : appli lancée (PostgreSQL démarré), curl, jq et java dans le PATH.
# Usage (depuis n'importe où) : bash src/test/http/scenario.sh [port]   (port par défaut 8080)
# Crée deux comptes neufs (A, B) à chaque lancement ; n'efface rien. Résumé final : « === N OK, M KO ».
ICI=$(cd "$(dirname "$0")" && pwd)
TMP=$(mktemp -d); trap 'rm -rf "$TMP"' EXIT
java "$ICI/ImagesDeTest.java" "$TMP" || exit 1
B="http://localhost:${1:-8080}/api/v1"; OK=0; KO=0; N=$RANDOM
# req LIBELLE ATTENDU METHODE CHEMIN JETON [CORPS] -> corps de réponse dans $R
req() { local lbl=$1 exp=$2 m=$3 p=$4 t=$5 d=$6 code
  local args=(-s -o $TMP/r.json -w '%{http_code}' -X "$m" "$B$p" -H 'Content-Type: application/json')
  [ -n "$t" ] && args+=(-H "Authorization: Bearer $t"); [ -n "$d" ] && args+=(-d "$d")
  code=$(curl "${args[@]}"); R=$(cat $TMP/r.json)
  if [ "$code" = "$exp" ]; then OK=$((OK+1)); echo "OK  $code $lbl"; else KO=$((KO+1)); echo "KO  $code (attendu $exp) $lbl : ${R:0:200}"; fi; }
compte() { req "inscription $1" 201 POST /personnes/ "" "{\"pseudo\":\"$1$N\",\"adresseMail\":\"$1$N@test.fr\",\"motDePasse\":\"motdepasse123\"}"
  req "login $1" 200 POST /auth/login/ "" "{\"adresseMail\":\"$1$N@test.fr\",\"motDePasse\":\"motdepasse123\"}"; echo "$R" | jq -r .accessToken; }
TA=$(compte a | tee /dev/stderr | tail -1); TB=$(compte b | tee /dev/stderr | tail -1)
req "me A" 200 GET /auth/me/ "$TA"; IA=$(echo "$R" | jq -r .id); req "me B" 200 GET /auth/me/ "$TB"; IB=$(echo "$R" | jq -r .id)
rec() { req "$1 crée recette $2" 201 POST /recettes/ "$3" "{\"titre\":\"Recette $2\",\"categorie\":\"PLAT\",\"etat\":\"$2\",\"portions\":4}"; }
rec A PUBLIC "$TA"; RPUB=$(echo "$R" | jq -r .id); rec A PRIVE "$TA"; RPRIV=$(echo "$R" | jq -r .id); rec B PRIVE "$TB"; RB=$(echo "$R" | jq -r .id)
echo "--- Recettes"
req "visiteur lit publique" 200 GET /recettes/$RPUB/ ""
req "visiteur lit privée de A" 404 GET /recettes/$RPRIV/ ""
req "B lit privée de A" 404 GET /recettes/$RPRIV/ "$TB"
req "A lit sa privée" 200 GET /recettes/$RPRIV/ "$TA"
req "liste visiteur" 200 GET "/recettes/?size=1000" ""; echo "    privée A visible par visiteur ? $(echo "$R" | jq "[.content[].id] | index($RPRIV) != null")"
req "liste A" 200 GET "/recettes/?size=1000" "$TA"; echo "    privée A visible par A ? $(echo "$R" | jq "[.content[].id] | index($RPRIV) != null") ; privée B ? $(echo "$R" | jq "[.content[].id] | index($RB) != null")"
req "B modifie publique de A" 403 PATCH /recettes/$RPUB/ "$TB" '{"titre":"Piratée"}'
req "B supprime publique de A" 403 DELETE /recettes/$RPUB/ "$TB"
req "B supprime privée de A" 404 DELETE /recettes/$RPRIV/ "$TB"
req "A modifie sa publique" 200 PATCH /recettes/$RPUB/ "$TA" '{"titre":"Recette modifiée"}'
echo "--- Étapes (via la recette ; routes individuelles retirées)"
req "A met des étapes dans sa privée" 200 PATCH /recettes/$RPRIV/ "$TA" '{"etapes":[{"ordre":1,"texte":"Couper"}]}'
req "B met des étapes dans la publique de A" 403 PATCH /recettes/$RPUB/ "$TB" '{"etapes":[{"ordre":1,"texte":"Intrus"}]}'
req "route /etapes/ retirée" 404 GET /etapes/ "$TA"; echo "    $(echo "$R" | jq -r .detail)"
req "route /ingredients/ retirée" 404 GET /ingredients/ "$TA"
req "route /ustensiles/ retirée" 404 GET /ustensiles/ "$TA"
echo "--- Tags"
TAG="PÂTE_feuilletée$N"
req "créer tag $TAG" 201 POST /tags/ "$TA" "{\"nom\":\"$TAG\"}"; TG=$(echo "$R" | jq -r .id); echo "    nom enregistré : $(echo "$R" | jq -r .nom)"
req "même tag autre casse" 200 POST /tags/ "$TB" "{\"nom\":\"pâte_FEUILLETÉE$N\"}"; echo "    même id ? $([ "$(echo "$R" | jq -r .id)" = "$TG" ] && echo oui || echo non)"
req "tag que des chiffres" 400 POST /tags/ "$TA" '{"nom":"123"}'
req "tag avec espace" 400 POST /tags/ "$TA" '{"nom":"a b"}'
req "tag sans recette invisible" 404 GET /tags/$TG/ "$TA"
req "A met le tag sur sa privée" 200 PATCH /recettes/$RPRIV/ "$TA" "{\"tags\":[\"$TAG\"]}"
req "visiteur ne voit pas le tag (recette privée)" 404 GET /tags/$TG/ ""
req "A voit le tag" 200 GET /tags/$TG/ "$TA"
req "A met le tag sur sa publique" 200 PATCH /recettes/$RPUB/ "$TA" "{\"tags\":[\"$TAG\"]}"
req "visiteur voit le tag" 200 GET /tags/$TG/ ""
echo "--- Avis"
req "A avis sur sa recette" 403 POST /avis/ "$TA" "{\"personneId\":$IA,\"recetteId\":$RPUB,\"etoiles\":5,\"commentaire\":\"Moi\"}"
req "B avis sur privée de A" 404 POST /avis/ "$TB" "{\"personneId\":$IB,\"recetteId\":$RPRIV,\"etoiles\":4,\"commentaire\":\"Bon\"}"
req "B avis au nom de A" 403 POST /avis/ "$TB" "{\"personneId\":$IA,\"recetteId\":$RPUB,\"etoiles\":4,\"commentaire\":\"Bon\"}"
req "B avis sur publique de A" 201 POST /avis/ "$TB" "{\"personneId\":$IB,\"recetteId\":$RPUB,\"etoiles\":4,\"commentaire\":\"Bon\"}"
req "B second avis" 409 POST /avis/ "$TB" "{\"personneId\":$IB,\"recetteId\":$RPUB,\"etoiles\":4,\"commentaire\":\"Bon\"}"
req "visiteur lit l'avis" 200 GET /avis/$IB/$RPUB/ ""
req "A (auteur recette) modifie l'avis de B" 403 PATCH /avis/$IB/$RPUB/ "$TA" '{"commentaire":"Censuré"}'
req "B modifie son avis" 200 PATCH /avis/$IB/$RPUB/ "$TB" '{"commentaire":"Très bon"}'
echo "--- Recette commentée : contenu figé"
req "A change le titre" 409 PATCH /recettes/$RPUB/ "$TA" '{"titre":"Autre titre"}'
req "A renvoie le même titre" 200 PATCH /recettes/$RPUB/ "$TA" '{"titre":"Recette modifiée"}'
req "A passe en privée" 200 PATCH /recettes/$RPUB/ "$TA" '{"etat":"PRIVE"}'
req "A repasse en publique" 200 PATCH /recettes/$RPUB/ "$TA" '{"etat":"PUBLIC"}'
req "A remplace les étapes (PATCH)" 409 PATCH /recettes/$RPUB/ "$TA" '{"etapes":[{"ordre":1,"texte":"x"}]}'
req "A change les tags (recette commentée)" 409 PATCH /recettes/$RPUB/ "$TA" '{"tags":[]}'
req "A PUT complet sur recette commentée" 409 PUT /recettes/$RPUB/ "$TA" '{"titre":"Recette modifiée","categorie":"PLAT","etat":"PUBLIC","portions":4}'
req "A change les étapes de sa privée (sans avis)" 200 PATCH /recettes/$RPRIV/ "$TA" '{"etapes":[{"ordre":1,"texte":"Couper"},{"ordre":2,"texte":"Cuire"}]}' 
req "B supprime son avis (route retirée)" 405 DELETE /avis/$IB/$RPUB/ "$TB"
echo "--- Consultations"
req "A consulte sa recette" 403 POST /consultations/ "$TA" "{\"personneId\":$IA,\"recetteId\":$RPUB,\"favori\":true}"
req "B consulte publique de A" 201 POST /consultations/ "$TB" "{\"personneId\":$IB,\"recetteId\":$RPUB,\"favori\":true}"
req "A lit la consultation de B sur sa recette" 200 GET /consultations/$IB/$RPUB/ "$TA"
req "A modifie la consultation de B" 403 PATCH /consultations/$IB/$RPUB/ "$TA" '{"favori":false}'
req "suppression consultation (route retirée)" 405 DELETE /consultations/$IB/$RPUB/ "$TB"
echo "--- Suppression recette publique par A (avis/consultation suivent)"
req "A supprime sa publique" 204 DELETE /recettes/$RPUB/ "$TA"
req "avis de B disparu" 404 GET /avis/$IB/$RPUB/ "$TB"
echo "--- Recette complète"
cnt() { echo "ingr=$(echo "$R" | jq '.ingredients|length') etapes=$(echo "$R" | jq -c '[.etapes[]|"\(.ordre):\(.texte)"]') ust=$(echo "$R" | jq '.ustensiles|length') tags=$(echo "$R" | jq -c '[.tags[]?.nom]')"; }
req "POST recette complète" 201 POST /recettes/ "$TA" '{"titre":"Complète","categorie":"DESSERT","etat":"PRIVE","portions":4,"ingredients":[{"texte":"Farine"},{"texte":"Oeufs"}],"etapes":[{"ordre":1,"texte":"Mélanger"},{"ordre":2,"texte":"Cuire"}],"ustensiles":[{"texte":"Fouet"}]}'; RC=$(echo "$R" | jq -r .id); echo "    $(cnt)"
req "GET complète" 200 GET /recettes/$RC/ "$TA"; echo "    $(cnt)"
req "PATCH titre seul (listes inchangées)" 200 PATCH /recettes/$RC/ "$TA" '{"titre":"Complète 2"}'; echo "    $(cnt)"
req "PATCH étapes seules (ordres échangés)" 200 PATCH /recettes/$RC/ "$TA" '{"etapes":[{"ordre":2,"texte":"Mélanger"},{"ordre":1,"texte":"Préchauffer"}]}'; echo "    $(cnt)"
req "PUT complet" 200 PUT /recettes/$RC/ "$TA" '{"titre":"Complète 3","categorie":"DESSERT","etat":"PRIVE","portions":4,"ingredients":[{"texte":"Sucre"}],"etapes":[{"ordre":1,"texte":"Tout"}],"ustensiles":[]}'; echo "    $(cnt)"
req "POST complète avec tags (doublon de casse)" 201 POST /recettes/ "$TA" "{\"titre\":\"Taguée\",\"categorie\":\"DESSERT\",\"etat\":\"PRIVE\",\"portions\":2,\"tags\":[\"DESSERT$N\",\"dessert$N\",\"chocolat$N\"]}"; RT=$(echo "$R" | jq -r .id); echo "    $(cnt)"
req "PATCH tags remplacés" 200 PATCH /recettes/$RT/ "$TA" "{\"tags\":[\"Chocolat$N\",\"vanille$N\"]}"; echo "    $(cnt)"
req "PATCH titre seul garde les tags" 200 PATCH /recettes/$RT/ "$TA" '{"titre":"Taguée 2"}'; echo "    $(cnt)"
req "PATCH tag invalide" 400 PATCH /recettes/$RT/ "$TA" '{"tags":["a b"]}'
req "GET après tag invalide (rien changé)" 200 GET /recettes/$RT/ "$TA"; echo "    $(cnt)"
req "PUT sans tags les vide" 200 PUT /recettes/$RT/ "$TA" '{"titre":"Taguée 3","categorie":"DESSERT","etat":"PRIVE","portions":2}'; echo "    $(cnt)"
req "POST ordres en double" 409 POST /recettes/ "$TA" '{"titre":"Doublon","categorie":"PLAT","etat":"PRIVE","portions":1,"etapes":[{"ordre":1,"texte":"a"},{"ordre":1,"texte":"b"}]}'
req "B modifie la complète de A" 404 PATCH /recettes/$RC/ "$TB" '{"etapes":[]}'
req "tags dans la vue complète (privée de A)" 200 GET /recettes/$RPRIV/ "$TA"; echo "    $(cnt)"
echo "--- Personnes"
req "B lit le profil de A" 200 GET /personnes/$IA/ "$TB"; echo "    mail visible ? $(echo "$R" | jq 'has("adresseMail")')"
req "B modifie le profil de A" 403 PATCH /personnes/$IA/ "$TB" '{"pseudo":"pirate"}'
req "suppression de compte (route retirée)" 405 DELETE /personnes/$IA/ "$TA"
req "A modifie son profil" 200 PATCH /personnes/$IA/ "$TA" "{\"pseudo\":\"a2$N\"}"
echo "--- Tags sur recette"
req "B crée sa recette publique" 201 POST /recettes/ "$TB" '{"titre":"Recette B","categorie":"PLAT","etat":"PUBLIC","portions":2}'; RBPUB=$(echo "$R" | jq -r .id)
req "A tague la recette de B" 403 PATCH /recettes/$RBPUB/ "$TA" "{\"tags\":[\"$TAG\"]}"
req "B tague sa recette" 200 PATCH /recettes/$RBPUB/ "$TB" "{\"tags\":[\"$TAG\"]}"
req "route /recette-tags/ retirée" 404 GET /recette-tags/ "$TA"
echo "--- Images"
IMGDIR=$TMP
# Dossier des fichiers : celui de l'appli lancée depuis back/recetteCuisine (sinon : IMAGE_DIRECTORY=... bash scenario.sh)
DISQUE=${IMAGE_DIRECTORY:-$ICI/../../../.data/images}
# envoi LIBELLE ATTENDU JETON FICHIER -> corps dans $R
envoi() { local args=(-s -o $TMP/r.json -w '%{http_code}' -X POST "$B/images/" -F "fichier=@$IMGDIR/$4")
  [ -n "$3" ] && args+=(-H "Authorization: Bearer $3"); local code=$(curl "${args[@]}"); R=$(cat $TMP/r.json)
  if [ "$code" = "$2" ]; then OK=$((OK+1)); echo "OK  $code $1"; else KO=$((KO+1)); echo "KO  $code (attendu $2) $1 : ${R:0:200}"; fi; }
# fichier LIBELLE ATTENDU("code type") ID [JETON]
fichier() { local args=(-s -o /dev/null -w '%{http_code} %{content_type}' "$B/images/$3/fichier/"); [ -n "$4" ] && args+=(-H "Authorization: Bearer $4")
  local got=$(curl "${args[@]}"); if [ "$got" = "$2" ]; then OK=$((OK+1)); echo "OK  $got $1"; else KO=$((KO+1)); echo "KO  $got (attendu $2) $1"; fi; }
req "visiteur : galerie" 200 GET "/images/?size=100" ""; echo "    rôles=$(echo "$R" | jq -c '[.content[].role]|unique') nb=$(echo "$R" | jq '.content|length')"
STD=$(echo "$R" | jq -r '.content[0].id')
fichier "visiteur lit une image par défaut" "200 image/png" $STD
envoi "A envoie un PNG" 201 "$TA" petite.png; IMGA=$(echo "$R" | jq -r .id); echo "    role=$(echo "$R" | jq -r .role) utilisee=$(echo "$R" | jq -r .utilisee) type=$(echo "$R" | jq -r .type)"
envoi "A envoie un JPEG" 201 "$TA" petite.jpg; IMGJ=$(echo "$R" | jq -r .id)
envoi "faux PNG (texte)" 400 "$TA" faux.png
envoi "PNG de 5000 px de large" 400 "$TA" trop-large.png
envoi "5,5 Mo (limite du service)" 413 "$TA" lourde.png; echo "    $(echo "$R" | jq -r .detail)"
envoi "8 Mo (limite de Spring)" 413 "$TA" enorme.png; echo "    $(echo "$R" | jq -r .detail)"
envoi "visiteur envoie" 401 "" petite.png
code=$(curl -s -o $TMP/r.json -w '%{http_code}' -X POST "$B/images/" -H "Authorization: Bearer $TA" -F "autre=x"); R=$(cat $TMP/r.json)
if [ "$code" = 400 ]; then OK=$((OK+1)); echo "OK  400 envoi sans fichier"; else KO=$((KO+1)); echo "KO  $code (attendu 400) envoi sans fichier : ${R:0:200}"; fi
echo "    $(echo "$R" | jq -c .errors)"
req "B lit l'image libre de A" 404 GET /images/$IMGA/ "$TB"
req "A lit son image" 200 GET /images/$IMGA/ "$TA"
fichier "A lit son fichier" "200 image/png" $IMGA "$TA"
fichier "A lit son JPEG" "200 image/jpeg" $IMGJ "$TA"
req "galerie de A" 200 GET "/images/?size=100" "$TA"; echo "    contient son image ? $(echo "$R" | jq "[.content[].id] | index($IMGA) != null")"
req "galerie de B" 200 GET "/images/?size=100" "$TB"; echo "    contient l'image de A ? $(echo "$R" | jq "[.content[].id] | index($IMGA) != null")"
req "B met l'image de A sur sa recette" 403 POST /recettes/ "$TB" "{\"titre\":\"Vol\",\"categorie\":\"PLAT\",\"etat\":\"PRIVE\",\"portions\":1,\"imgId\":$IMGA}"
req "A crée une recette privée avec son image" 201 POST /recettes/ "$TA" "{\"titre\":\"Illustrée\",\"categorie\":\"PLAT\",\"etat\":\"PRIVE\",\"portions\":1,\"imgId\":$IMGA}"; RI=$(echo "$R" | jq -r .id)
req "B lit l'image (recette privée)" 404 GET /images/$IMGA/ "$TB"
req "A publie la recette" 200 PATCH /recettes/$RI/ "$TA" '{"etat":"PUBLIC"}'
req "visiteur lit l'image (recette publique)" 200 GET /images/$IMGA/ ""; echo "    utilisee=$(echo "$R" | jq -r .utilisee)"
fichier "visiteur lit le fichier" "200 image/png" $IMGA
req "A supprime son image utilisée" 409 DELETE /images/$IMGA/ "$TA"
req "A supprime une image par défaut" 403 DELETE /images/$STD/ "$TA"
req "B supprime l'image de A" 403 DELETE /images/$IMGA/ "$TB"
req "A retire l'image de la recette" 200 PATCH /recettes/$RI/ "$TA" '{"imgId":null}'
req "visiteur ne voit plus l'image" 404 GET /images/$IMGA/ ""
AVANT=$(ls $DISQUE | wc -l)
req "A supprime son image libre" 204 DELETE /images/$IMGA/ "$TA"
echo "    fichiers sur le disque : $AVANT -> $(ls $DISQUE | wc -l)"
req "image supprimée" 404 GET /images/$IMGA/ "$TA"
req "A met une image par défaut sur son profil" 200 PATCH /personnes/$IA/ "$TA" "{\"imgId\":$STD}"
envoi "B envoie un PNG" 201 "$TB" petite.png; IMGB=$(echo "$R" | jq -r .id)
req "B met son image sur son profil" 200 PATCH /personnes/$IB/ "$TB" "{\"imgId\":$IMGB}"
req "visiteur voit l'image de profil de B" 200 GET /images/$IMGB/ ""
req "inscription avec l'image de B" 403 POST /personnes/ "" "{\"pseudo\":\"c$N\",\"adresseMail\":\"c$N@test.fr\",\"motDePasse\":\"motdepasse123\",\"imgId\":$IMGB}"
req "inscription avec une image par défaut" 201 POST /personnes/ "" "{\"pseudo\":\"c$N\",\"adresseMail\":\"c$N@test.fr\",\"motDePasse\":\"motdepasse123\",\"imgId\":$STD}"
req "B donne un avis" 201 POST /avis/ "$TB" "{\"personneId\":$IB,\"recetteId\":$RI,\"etoiles\":5,\"commentaire\":\"Belle photo\"}"
req "liste des avis" 200 GET "/avis/?size=1000" ""; echo "    avis de B : $(echo "$R" | jq -c "[.content[] | select(.recetteId == $RI) | {auteurPseudo, auteurImgId}]") (image attendue $IMGB)"
echo "=== $OK OK, $KO KO"
