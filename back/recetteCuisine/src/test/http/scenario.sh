#!/bin/bash
# Scénario HTTP de l'API : droits d'accès, recette complète, gel, tags, avis, commentaires, vues, favoris, version, tri, images.
# Prérequis : appli lancée (PostgreSQL démarré), curl, jq et java dans le PATH.
# Usage (depuis n'importe où) : bash src/test/http/scenario.sh [port]   (port par défaut 8080)
# Crée trois comptes et des données ; utiliser une instance/base dédiée (voir docs/tests.md).
# Sortie 0 = assertions réussies, 1 = échec, 2 = préparation/transport impossible.
set -uo pipefail
ICI=$(cd "$(dirname "$0")" && pwd)
# shellcheck source=support.sh
source "$ICI/support.sh"
initialiser "${1:-8080}"
java "$ICI/ImagesDeTest.java" "$TMP" || exit 1
compte a TA
compte b TB
req "me A" 200 GET /auth/me/ "$TA"; IA=$(echo "$R" | jq -r .id); req "me B" 200 GET /auth/me/ "$TB"; IB=$(echo "$R" | jq -r .id)
rec() { req "$1 crée recette $2" 201 POST /recettes/ "$3" "{\"titre\":\"Recette $2\",\"categorie\":\"PLAT\",\"etat\":\"$2\",\"portions\":4}"; }
rec A PUBLIC "$TA"; RPUB=$(echo "$R" | jq -r .id); rec A PRIVE "$TA"; RPRIV=$(echo "$R" | jq -r .id); rec B PRIVE "$TB"; RB=$(echo "$R" | jq -r .id)
echo "--- Recettes"
req "visiteur lit publique" 200 GET /recettes/$RPUB/ ""
req "visiteur lit privée de A" 404 GET /recettes/$RPRIV/ ""
req "B lit privée de A" 404 GET /recettes/$RPRIV/ "$TB"
req "A lit sa privée" 200 GET /recettes/$RPRIV/ "$TA"
req "liste visiteur" 200 GET "/recettes/?size=100&sort=id,desc" ""; echo "    privée A visible par visiteur ? $(echo "$R" | jq "[.content[].id] | index($RPRIV) != null")"
assert_json 'aucune recette privée pour le visiteur' 'all(.content[]; .etat == "PUBLIC")'
req "liste A" 200 GET "/recettes/?size=100&sort=id,desc" "$TA"; echo "    privée A visible par A ? $(echo "$R" | jq "[.content[].id] | index($RPRIV) != null") ; privée B ? $(echo "$R" | jq "[.content[].id] | index($RB) != null")"
assert_json 'A voit sa privée, jamais celle de B' '([.content[].id] | index($privee) != null and index($autre) == null)' --argjson privee "$RPRIV" --argjson autre "$RB"
req "visiteur : recettes de A" 200 GET "/recettes/?auteurId=$IA&size=100" ""; echo "    ids : $(echo "$R" | jq -c '[.content[].id]') (attendu seulement $RPUB) ; pseudo : $(echo "$R" | jq -r '.content[0].auteurPseudo')"
assert_json 'filtre auteur et total publics' '[.content[].id] == [$id] and .page.totalElements == 1 and .content[0].auteurPseudo == $pseudo' --argjson id "$RPUB" --arg pseudo "a$N"
req "A : mes recettes" 200 GET "/recettes/?auteurId=$IA&size=100" "$TA"; echo "    ids : $(echo "$R" | jq -c '[.content[].id] | sort') (attendu $RPUB et $RPRIV)"
assert_json 'mes deux recettes et leur total' '([.content[].id] | sort) == ([$publique, $privee] | sort) and .page.totalElements == 2' --argjson publique "$RPUB" --argjson privee "$RPRIV"
req "B : recettes de A" 200 GET "/recettes/?auteurId=$IA&size=100" "$TB"; echo "    privée de A visible ? $(echo "$R" | jq "[.content[].id] | index($RPRIV) != null") (attendu false)"
assert_json 'B ne voit que la publique de A, total compris' '[.content[].id] == [$id] and .page.totalElements == 1' --argjson id "$RPUB"
req "auteurId invalide" 400 GET "/recettes/?auteurId=abc" ""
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
echo "--- Tags (créés et supprimés par les recettes ; l'API ne fait que les lire)"
TAG="PÂTE_feuilletée$N"
uri() { jq -rn --arg t "$1" '$t|@uri'; }
req "créer un tag seul (route retirée)" 405 POST /tags/ "$TA" "{\"nom\":\"$TAG\"}"
req "A met le tag sur sa privée" 200 PATCH /recettes/$RPRIV/ "$TA" "{\"tags\":[\" $TAG \"]}"; TG=$(echo "$R" | jq -r '.tags[0].id'); echo "    nom enregistré : $(echo "$R" | jq -r '.tags[0].nom')"
req "visiteur ne voit pas le tag (recette privée)" 404 GET /tags/$TG/ ""
req "A voit le tag" 200 GET /tags/$TG/ "$TA"; echo "    nombreRecettesPubliques=$(echo "$R" | jq .nombreRecettesPubliques) (attendu 0)"
assert_json 'tag privé sans recette publique' '.nombreRecettesPubliques == 0'
req "A met le même tag (autre casse) sur sa publique" 200 PATCH /recettes/$RPUB/ "$TA" "{\"tags\":[\"pâte_FEUILLETÉE$N\"]}"; echo "    même id ? $([ "$(echo "$R" | jq -r '.tags[0].id')" = "$TG" ] && echo oui || echo non)"
assert_json 'même tag après normalisation de casse' '.tags | length == 1 and .[0].id == $id' --argjson id "$TG"
req "visiteur voit le tag" 200 GET /tags/$TG/ ""; echo "    nombreRecettesPubliques=$(echo "$R" | jq .nombreRecettesPubliques) (attendu 1)"
assert_json 'tag partagé avec une seule recette publique' '.nombreRecettesPubliques == 1'
req "tag que des chiffres (2e de la liste)" 400 PATCH /recettes/$RPRIV/ "$TA" '{"tags":["correct","123"]}'; echo "    $(echo "$R" | jq -c .errors) (champ attendu tags[1])"
erreur_champ 'tags[1]'
req "tag avec espace" 400 PATCH /recettes/$RPRIV/ "$TA" '{"tags":["a b"]}'
req "autocomplétion (début, casse, _ littéral)" 200 GET "/tags/?nom=$(uri "pâte_f")" ""; echo "    noms : $(echo "$R" | jq -c '[.content[].nom]')"
req "autocomplétion « % » (pas un joker)" 200 GET "/tags/?nom=%25" ""; echo "    nombre : $(echo "$R" | jq .page.totalElements) (attendu 0)"
assert_json 'pourcentage littéral sans résultat' '.page.totalElements == 0 and .content == []'
req "tags les plus utilisés" 200 GET "/tags/?size=3" ""; echo "    $(echo "$R" | jq -c '[.content[] | "\(.nom):\(.nombreRecettesPubliques)"]')"
req "recettes du tag (visiteur)" 200 GET "/recettes/?tag=$(uri "pâte_feuilletée$N")" ""; echo "    ids : $(echo "$R" | jq -c '[.content[].id]') (attendu [$RPUB])"
assert_json 'filtre tag public' '[.content[].id] == [$id] and .page.totalElements == 1' --argjson id "$RPUB"
req "recettes du tag (A)" 200 GET "/recettes/?tag=$(uri "$TAG")" "$TA"; echo "    ids : $(echo "$R" | jq -c '[.content[].id] | sort') (attendu $RPUB et $RPRIV)"
assert_json 'filtre tag propriétaire' '([.content[].id] | sort) == ([$a, $b] | sort) and .page.totalElements == 2' --argjson a "$RPUB" --argjson b "$RPRIV"
req "recettes d'un tag inconnu" 200 GET "/recettes/?tag=inconnu$N" ""; echo "    nombre : $(echo "$R" | jq .page.totalElements) (attendu 0)"
assert_json 'tag inconnu : page vide' '.content == [] and .page.totalElements == 0'
echo "--- Avis (/recettes/{id}/avis/)"
AV=/recettes/$RPUB/avis
req "A avis sur sa recette" 403 POST $AV/ "$TA" '{"etoiles":5,"texte":"Moi"}'
req "B avis sur privée de A" 404 POST /recettes/$RPRIV/avis/ "$TB" '{"etoiles":4,"texte":"Bon"}'
req "visiteur donne un avis" 401 POST $AV/ "" '{"etoiles":4}'
req "B avis 6 étoiles" 400 POST $AV/ "$TB" '{"etoiles":6}'
req "B avis sur publique de A (sans texte)" 201 POST $AV/ "$TB" '{"etoiles":4}'; echo "    auteur=$(echo "$R" | jq .personneId) (attendu $IB) recette=$(echo "$R" | jq .recetteId) texte=$(echo "$R" | jq .texte)"
assert_json 'identité et contenu de l’avis' '.personneId == $auteur and .recetteId == $recette and .etoiles == 4 and .texte == null' --argjson auteur "$IB" --argjson recette "$RPUB"
D1=$(echo "$R" | jq -r .dateAvis)
req "B second avis" 409 POST $AV/ "$TB" '{"etoiles":3}'
req "visiteur lit l'avis" 200 GET $AV/$IB/ ""
req "visiteur liste les avis de la recette" 200 GET $AV/ ""; echo "    $(echo "$R" | jq .page.totalElements) avis (attendu 1)"
assert_json 'second POST sans écrasement ni doublon' '.page.totalElements == 1 and (.content | length) == 1 and .content[0].etoiles == 4'
req "avis de B sous une autre recette" 404 GET /recettes/$RPRIV/avis/$IB/ "$TA"
req "A (auteur recette) modifie l'avis de B" 403 PATCH $AV/$IB/ "$TA" '{"texte":"Censuré"}'
req "B ajoute un texte à son avis" 200 PATCH $AV/$IB/ "$TB" '{"texte":"Très bon"}'; echo "    date mise à jour ? $([ "$(echo "$R" | jq -r .dateAvis)" != "$D1" ] && echo oui || echo non)"
assert_json 'texte, note conservée et date actualisée' '.texte == "Très bon" and .etoiles == 4 and (.dateAvis | type == "string") and .dateAvis != $avant' --arg avant "$D1"
req "note dans la recette" 200 GET /recettes/$RPUB/ ""; echo "    noteMoyenne=$(echo "$R" | jq .noteMoyenne) nombreAvis=$(echo "$R" | jq .nombreAvis) (attendu 4 et 1)"
assert_json 'agrégats avec un avis' '.noteMoyenne == 4 and .nombreAvis == 1'
req "ancienne route /avis/" 404 GET /avis/ ""
echo "--- Recette notée : contenu figé"
req "A change le titre" 409 PATCH /recettes/$RPUB/ "$TA" '{"titre":"Autre titre"}'
req "A renvoie le même titre" 200 PATCH /recettes/$RPUB/ "$TA" '{"titre":"Recette modifiée"}'
req "A passe en privée" 200 PATCH /recettes/$RPUB/ "$TA" '{"etat":"PRIVE"}'
req "A repasse en publique" 200 PATCH /recettes/$RPUB/ "$TA" '{"etat":"PUBLIC"}'
req "A remplace les étapes (PATCH)" 409 PATCH /recettes/$RPUB/ "$TA" '{"etapes":[{"ordre":1,"texte":"x"}]}'
req "A change les tags (recette notée)" 409 PATCH /recettes/$RPUB/ "$TA" '{"tags":[]}'
req "A PUT complet sur recette notée" 409 PUT /recettes/$RPUB/ "$TA" '{"titre":"Recette modifiée","categorie":"PLAT","etat":"PUBLIC","portions":4}'
req "A change les étapes de sa privée (sans avis)" 200 PATCH /recettes/$RPRIV/ "$TA" '{"etapes":[{"ordre":1,"texte":"Couper"},{"ordre":2,"texte":"Cuire"}]}'
req "A supprime l'avis de B" 403 DELETE $AV/$IB/ "$TA"
req "B supprime son avis" 204 DELETE $AV/$IB/ "$TB"
req "plus d'avis : A change le titre" 200 PATCH /recettes/$RPUB/ "$TA" '{"titre":"Recette dégelée"}'
req "note sans avis" 200 GET /recettes/$RPUB/ ""; echo "    noteMoyenne=$(echo "$R" | jq .noteMoyenne) nombreAvis=$(echo "$R" | jq .nombreAvis) (attendu null et 0)"
assert_json 'agrégats sans avis' '.noteMoyenne == null and .nombreAvis == 0'
req "B redonne un avis" 201 POST $AV/ "$TB" '{"etoiles":5,"texte":"Encore mieux"}'
echo "--- Commentaires (/recettes/{id}/commentaires/)"
CO=/recettes/$RPUB/commentaires
req "A commente sa propre recette" 201 POST $CO/ "$TA" '{"texte":"Merci de vos retours"}'
req "B commente" 201 POST $CO/ "$TB" '{"texte":"Premier"}'; CB=$(echo "$R" | jq -r .id)
req "B commente encore" 201 POST $CO/ "$TB" '{"texte":"Second"}'
req "commentaire vide" 400 POST $CO/ "$TB" '{"texte":"  "}'
req "visiteur commente" 401 POST $CO/ "" '{"texte":"x"}'
req "B commente la privée de A" 404 POST /recettes/$RPRIV/commentaires/ "$TB" '{"texte":"x"}'
req "A commente sa privée (sans la figer)" 201 POST /recettes/$RPRIV/commentaires/ "$TA" '{"texte":"Note pour moi"}'
req "A modifie sa privée commentée" 200 PATCH /recettes/$RPRIV/ "$TA" '{"titre":"Privée commentée"}'
req "modifier un commentaire (pas de route)" 405 PATCH $CO/$CB/ "$TB" '{"texte":"Modifié"}'
req "A supprime le commentaire de B" 403 DELETE $CO/$CB/ "$TA"
req "B supprime via une autre recette" 404 DELETE /recettes/$RPRIV/commentaires/$CB/ "$TB"
req "B supprime son commentaire" 204 DELETE $CO/$CB/ "$TB"
req "visiteur lit la discussion" 200 GET $CO/ ""; echo "    $(echo "$R" | jq -c '[.content[] | {texte, supprime}]')"
assert_json 'suppression logique et conservation de la discussion' '.page.totalElements == 3 and ([.content[] | select(.id == $id)] | length == 1 and .[0].supprime == true and .[0].texte == null)' --argjson id "$CB"
echo "--- Consultations (privées)"
req "B regarde la publique de A" 200 POST /recettes/$RPUB/vue/ "$TB"
req "B lit sa consultation" 200 GET /consultations/$RPUB/ "$TB"
req "A n'a pas de consultation de cette recette" 404 GET /consultations/$RPUB/ "$TA"
req "historique de A" 200 GET "/consultations/?size=100" "$TA"; echo "    consultations de B vues par A : $(echo "$R" | jq "[.content[] | select(.personneId == $IB)] | length") (attendu 0)"
assert_json 'historique de A vide, total compris' '.content == [] and .page.totalElements == 0'
req "visiteur lit l'historique" 401 GET /consultations/ ""
req "créer une consultation à la main (route retirée)" 405 POST /consultations/ "$TB" "{\"recetteId\":$RPUB}"
echo "--- Favoris (privés, sa propre recette permise)"
req "A met sa propre recette en favori" 200 PUT /recettes/$RPUB/favori/ "$TA"; echo "    $(echo "$R" | jq -c .)"
req "B met la publique de A en favori" 200 PUT /recettes/$RPUB/favori/ "$TB"
req "B la remet en favori (sans effet)" 200 PUT /recettes/$RPUB/favori/ "$TB"
req "B met la privée de A en favori" 404 PUT /recettes/$RPRIV/favori/ "$TB"
req "visiteur met en favori" 401 PUT /recettes/$RPUB/favori/ ""
req "visiteur demande l'état du favori" 401 GET /recettes/$RPUB/favori/ ""
req "B : état du favori" 200 GET /recettes/$RPUB/favori/ "$TB"; echo "    $(echo "$R" | jq -c .)"
assert_json 'favori actif' '.favori == true'
req "mes favoris (B)" 200 GET /favoris/ "$TB"; echo "    titres : $(echo "$R" | jq -c '[.content[].titre]')"
assert_json 'favori idempotent, une seule recette' '[.content[].id] == [$id] and .page.totalElements == 1' --argjson id "$RPUB"
req "A retire son favori" 200 DELETE /recettes/$RPUB/favori/ "$TA"
req "A retire encore (sans effet)" 200 DELETE /recettes/$RPUB/favori/ "$TA"
req "mes favoris (A)" 200 GET /favoris/ "$TA"; echo "    nombre : $(echo "$R" | jq .page.totalElements) (attendu 0)"
assert_json 'favori réellement retiré' '.content == [] and .page.totalElements == 0'
echo "--- Suppression recette publique par A (avis, commentaires, consultations suivent)"
req "A supprime sa publique (avec avis)" 204 DELETE /recettes/$RPUB/ "$TA"
req "avis de B disparu" 404 GET $AV/$IB/ "$TB"
req "commentaires disparus" 404 GET $CO/ "$TB"
req "consultation de B disparue" 404 GET /consultations/$RPUB/ "$TB"
req "favori de B disparu" 200 GET /favoris/ "$TB"; echo "    nombre : $(echo "$R" | jq .page.totalElements) (attendu 0)"
assert_json 'recette supprimée absente des favoris' '.content == [] and .page.totalElements == 0'
echo "--- Tri : seulement sur les champs renvoyés"
req "tri sur un champ inconnu" 400 GET "/recettes/?sort=inexistant" ""; echo "    $(echo "$R" | jq -r .detail)"
req "tri sur le mot de passe de l'auteur" 400 GET "/recettes/?sort=auteur.motDePasse" ""
req "tri des personnes par mail (caché)" 400 GET "/personnes/?sort=adresseMail" ""
req "tri par titre" 200 GET "/recettes/?sort=titre" ""
req "tri par auteurId" 200 GET "/recettes/?sort=auteurId,desc" ""
req "tri par nombreVues puis noteMoyenne" 200 GET "/recettes/?sort=nombreVues,desc&sort=noteMoyenne,desc" ""
req "tri des personnes par pseudo" 200 GET "/personnes/?sort=pseudo" ""
req "tri des images par date" 200 GET "/images/?sort=dateCreation,desc" ""
echo "--- Version (verrou : la version lue doit être renvoyée)"
req "A lit sa privée" 200 GET /recettes/$RPRIV/ "$TA"; V=$(echo "$R" | jq .version)
req "PATCH avec la bonne version" 200 PATCH /recettes/$RPRIV/ "$TA" "{\"titre\":\"Version ok\",\"version\":$V}"
req "PATCH avec l'ancienne version" 409 PATCH /recettes/$RPRIV/ "$TA" "{\"titre\":\"Écrasée\",\"version\":$V}"; echo "    $(echo "$R" | jq -r .detail)"
req "PUT avec l'ancienne version" 409 PUT /recettes/$RPRIV/ "$TA" "{\"titre\":\"Écrasée\",\"categorie\":\"PLAT\",\"etat\":\"PRIVE\",\"portions\":2,\"version\":$V}"
req "A relit sa privée" 200 GET /recettes/$RPRIV/ "$TA"; V=$(echo "$R" | jq .version)
req "PATCH des ingrédients seuls" 200 PATCH /recettes/$RPRIV/ "$TA" "{\"ingredients\":[{\"texte\":\"Sel\"}],\"version\":$V}"; echo "    version $V -> $(echo "$R" | jq .version) (doit changer)"
assert_json 'version avancée et ingrédients remplacés' '.version > $ancienne and [.ingredients[].texte] == ["Sel"]' --argjson ancienne "$V"
req "ancien onglet : ingrédients avec l'ancienne version" 409 PATCH /recettes/$RPRIV/ "$TA" "{\"ingredients\":[{\"texte\":\"Poivre\"}],\"version\":$V}"
req "B avec une vieille version sur la recette de A" 404 PATCH /recettes/$RPRIV/ "$TB" '{"titre":"Piratée","version":0}'
echo "--- Limites des listes"
ONZE=$(jq -nc --arg n "$N" '[range(1;12) | "lim\($n)_\(.)"]')
req "11 tags" 400 PATCH /recettes/$RPRIV/ "$TA" "{\"tags\":$ONZE}"; echo "    $(echo "$R" | jq -c '.errors')"
req "51 ingrédients" 400 PATCH /recettes/$RPRIV/ "$TA" "{\"ingredients\":$(jq -nc '[range(0;51) | {texte: "x"}]')}"
req "taille de page plafonnée" 200 GET "/recettes/?size=5000" ""; echo "    taille obtenue : $(echo "$R" | jq .page.size) (attendu 100)"
assert_json 'plafond effectif de pagination' '.page.size == 100'
echo "--- Archive retiré"
req "recette en état ARCHIVE" 400 POST /recettes/ "$TA" '{"titre":"Archivée","categorie":"PLAT","etat":"ARCHIVE","portions":1}'
echo "--- Recette complète"
cnt() { echo "ingr=$(echo "$R" | jq '.ingredients|length') etapes=$(echo "$R" | jq -c '[.etapes[]|"\(.ordre):\(.texte)"]') ust=$(echo "$R" | jq '.ustensiles|length') tags=$(echo "$R" | jq -c '[.tags[]?.nom]')"; }
req "POST recette complète" 201 POST /recettes/ "$TA" '{"titre":"Complète","categorie":"DESSERT","etat":"PRIVE","portions":4,"ingredients":[{"texte":"Farine"},{"texte":"Oeufs"}],"etapes":[{"ordre":1,"texte":"Mélanger"},{"ordre":2,"texte":"Cuire"}],"ustensiles":[{"texte":"Fouet"}]}'; RC=$(echo "$R" | jq -r .id); echo "    $(cnt)"
CONTENU=$(jq -c '{ingredients,etapes,ustensiles,tags}' <<< "$R")
req "GET complète" 200 GET /recettes/$RC/ "$TA"; echo "    $(cnt)"
assert_json 'collections persistées identiques à la création' '{ingredients,etapes,ustensiles,tags} == $avant and [.ingredients[].texte] == ["Farine","Oeufs"] and [.etapes[].ordre] == [1,2] and [.ustensiles[].texte] == ["Fouet"]' --argjson avant "$CONTENU"
req "PATCH titre seul (listes inchangées)" 200 PATCH /recettes/$RC/ "$TA" '{"titre":"Complète 2"}'; echo "    $(cnt)"
assert_json 'PATCH scalaire conserve les collections et leurs ID' '.titre == "Complète 2" and {ingredients,etapes,ustensiles,tags} == $avant' --argjson avant "$CONTENU"
req "PATCH étapes seules (ordres échangés)" 200 PATCH /recettes/$RC/ "$TA" '{"etapes":[{"ordre":2,"texte":"Mélanger"},{"ordre":1,"texte":"Préchauffer"}]}'; echo "    $(cnt)"
assert_json 'étapes remplacées et triées, autres listes conservées' '[.etapes[] | {ordre,texte}] == [{ordre:1,texte:"Préchauffer"},{ordre:2,texte:"Mélanger"}] and .ingredients == $avant.ingredients and .ustensiles == $avant.ustensiles' --argjson avant "$CONTENU"
req "PUT complet" 200 PUT /recettes/$RC/ "$TA" '{"titre":"Complète 3","categorie":"DESSERT","etat":"PRIVE","portions":4,"ingredients":[{"texte":"Sucre"}],"etapes":[{"ordre":1,"texte":"Tout"}],"ustensiles":[]}'; echo "    $(cnt)"
assert_json 'PUT remplace toutes les collections' '[.ingredients[].texte] == ["Sucre"] and [.etapes[] | {ordre,texte}] == [{ordre:1,texte:"Tout"}] and .ustensiles == [] and .tags == []'
req "POST complète avec tags (doublon de casse)" 201 POST /recettes/ "$TA" "{\"titre\":\"Taguée\",\"categorie\":\"DESSERT\",\"etat\":\"PRIVE\",\"portions\":2,\"tags\":[\"DESSERT$N\",\"dessert$N\",\"chocolat$N\"]}"; RT=$(echo "$R" | jq -r .id); echo "    $(cnt)"
assert_json 'deux tags après réunion du doublon' '.tags | length == 2'
TDES=$(echo "$R" | jq -r '.tags[0].id'); TCHO=$(echo "$R" | jq -r '.tags[1].id')
req "PATCH tags remplacés" 200 PATCH /recettes/$RT/ "$TA" "{\"tags\":[\"Chocolat$N\",\"vanille$N\"]}"; echo "    $(cnt) ; chocolat garde son id ? $([ "$(echo "$R" | jq -r '.tags[0].id')" = "$TCHO" ] && echo oui || echo non)"
assert_json 'tag conservé garde son identité' '.tags | length == 2 and any(.[]; .id == $id)' --argjson id "$TCHO"
TAGS_AVANT=$(jq -c '.tags' <<< "$R")
req "tag retiré : devenu invisible (pas une preuve de purge SQL)" 404 GET /tags/$TDES/ "$TA"
req "PATCH titre seul garde les tags" 200 PATCH /recettes/$RT/ "$TA" '{"titre":"Taguée 2"}'; echo "    $(cnt)"
assert_json 'PATCH scalaire conserve les tags' '.tags == $avant' --argjson avant "$TAGS_AVANT"
req "PATCH tag invalide" 400 PATCH /recettes/$RT/ "$TA" '{"tags":["a b"]}'
req "GET après tag invalide (rien changé)" 200 GET /recettes/$RT/ "$TA"; echo "    $(cnt)"
assert_json 'tag invalide sans modification des tags existants' '.tags == $avant' --argjson avant "$TAGS_AVANT"
req "PUT sans tags les vide" 200 PUT /recettes/$RT/ "$TA" '{"titre":"Taguée 3","categorie":"DESSERT","etat":"PRIVE","portions":2}'; echo "    $(cnt)"
assert_json 'PUT omettant les listes les vide' '.tags == [] and .ingredients == [] and .etapes == [] and .ustensiles == []'
req "POST ordres en double" 409 POST /recettes/ "$TA" '{"titre":"Doublon","categorie":"PLAT","etat":"PRIVE","portions":1,"etapes":[{"ordre":1,"texte":"a"},{"ordre":1,"texte":"b"}]}'
req "B modifie la complète de A" 404 PATCH /recettes/$RC/ "$TB" '{"etapes":[]}'
req "tags dans la vue complète (privée de A)" 200 GET /recettes/$RPRIV/ "$TA"; echo "    $(cnt)"
echo "--- Personnes"
req "B lit le profil de A" 200 GET /personnes/$IA/ "$TB"; echo "    mail visible ? $(echo "$R" | jq 'has("adresseMail")') ; archive ? $(echo "$R" | jq 'has("archive")')"
assert_json 'profil sans mail, mot de passe ni archive' 'has("adresseMail") == false and has("motDePasse") == false and has("archive") == false'
req "B modifie le profil de A" 403 PATCH /personnes/$IA/ "$TB" '{"pseudo":"pirate"}'
req "suppression de compte (route retirée)" 405 DELETE /personnes/$IA/ "$TA"
req "A modifie son profil" 200 PATCH /personnes/$IA/ "$TA" "{\"pseudo\":\"a2$N\"}"
req "A prend le pseudo de B (autre casse)" 409 PATCH /personnes/$IA/ "$TA" "{\"pseudo\":\"B$N\"}"; echo "    $(echo "$R" | jq -r .detail)"
req "inscription avec le pseudo de B entouré d'espaces" 409 POST /personnes/ "" "{\"pseudo\":\"  b$N \",\"adresseMail\":\"clone$N@test.fr\",\"motDePasse\":\"motdepasse123\"}"
req "inscription avec le pseudo de B" 409 POST /personnes/ "" "{\"pseudo\":\"b$N\",\"adresseMail\":\"clone$N@test.fr\",\"motDePasse\":\"motdepasse123\"}"
req "A change son mail" 501 PATCH /personnes/$IA/ "$TA" "{\"adresseMail\":\"autre$N@test.fr\"}"; echo "    $(echo "$R" | jq -r .detail)"
req "A renvoie son mail inchangé (autre casse)" 200 PATCH /personnes/$IA/ "$TA" "{\"adresseMail\":\"A$N@test.fr\"}"
req "A change son mot de passe" 501 PUT /personnes/$IA/mot-de-passe/ "$TA" '{}'; echo "    $(echo "$R" | jq -r .detail)"
req "login raté" 401 POST /auth/login/ "" "{\"adresseMail\":\"a$N@test.fr\",\"motDePasse\":\"mauvais123\"}"
echo "--- Tags sur recette"
req "B crée sa recette publique" 201 POST /recettes/ "$TB" '{"titre":"Recette B","categorie":"PLAT","etat":"PUBLIC","portions":2}'; RBPUB=$(echo "$R" | jq -r .id)
req "A tague la recette de B" 403 PATCH /recettes/$RBPUB/ "$TA" "{\"tags\":[\"$TAG\"]}"
req "B tague sa recette" 200 PATCH /recettes/$RBPUB/ "$TB" "{\"tags\":[\"$TAG\"]}"
req "route /recette-tags/ retirée" 404 GET /recette-tags/ "$TA"
echo "--- Images"
IMGDIR=$TMP
# envoi LIBELLE ATTENDU JETON FICHIER -> corps dans $R
envoi() { local args=(-sS --connect-timeout 5 --max-time 30 -o "$TMP/r.json" -w '%{http_code}' -X POST "$B/images/" -F "fichier=@$IMGDIR/$4")
  [ -z "$3" ] || args+=(-H "Authorization: Bearer $3")
  local code
  code=$(curl "${args[@]}") || fatal "Transport upload : $1"
  R=$(cat "$TMP/r.json")
  assert_egal "$1 — statut HTTP" "$code" "$2"; }
# fichier LIBELLE ATTENDU("code type") ID [JETON]
fichier() { local args=(-sS --connect-timeout 5 --max-time 30 -o /dev/null -w '%{http_code} %{content_type}' "$B/images/$3/fichier/")
  [ -z "${4:-}" ] || args+=(-H "Authorization: Bearer $4")
  local got
  got=$(curl "${args[@]}") || fatal "Transport fichier : $1"
  assert_egal "$1 — statut et type" "$got" "$2"; }
req "visiteur : galerie" 200 GET "/images/?size=100" ""; echo "    rôles=$(echo "$R" | jq -c '[.content[].role]|unique') nb=$(echo "$R" | jq '.content|length')"
assert_json 'galerie anonyme STANDARD uniquement' '(.content | length > 0) and all(.content[]; .role == "STANDARD")'
STD=$(echo "$R" | jq -er '.content[] | select(.role == "STANDARD" and .type == "PNG") | .id' | head -1)
[ -n "$STD" ] || fatal 'Image STANDARD PNG requise pour ce scénario'
fichier "visiteur lit une image par défaut" "200 image/png" $STD
envoi "A envoie un PNG" 201 "$TA" petite.png; IMGA=$(echo "$R" | jq -r .id); echo "    role=$(echo "$R" | jq -r .role) utilisee=$(echo "$R" | jq -r .utilisee) type=$(echo "$R" | jq -r .type)"
envoi "A envoie un JPEG" 201 "$TA" petite.jpg; IMGJ=$(echo "$R" | jq -r .id)
envoi "faux PNG (texte)" 400 "$TA" faux.png
envoi "PNG de 5000 px de large" 400 "$TA" trop-large.png
envoi "5,5 Mo (limite du service)" 413 "$TA" lourde.png; echo "    $(echo "$R" | jq -r .detail)"
envoi "8 Mo (limite de Spring)" 413 "$TA" enorme.png; echo "    $(echo "$R" | jq -r .detail)"
envoi "visiteur envoie" 401 "" petite.png
code=$(curl -sS --connect-timeout 5 --max-time 30 -o "$TMP/r.json" -w '%{http_code}' -X POST "$B/images/" -H "Authorization: Bearer $TA" -F "autre=x") || fatal 'Transport multipart sans fichier'
R=$(cat "$TMP/r.json")
if [ "$code" = 400 ]; then OK=$((OK+1)); echo "OK  400 envoi sans fichier"; else KO=$((KO+1)); echo "KO  $code (attendu 400) envoi sans fichier : ${R:0:200}"; fi
echo "    $(echo "$R" | jq -c .errors)"
erreur_champ fichier
req "B lit l'image libre de A" 404 GET /images/$IMGA/ "$TB"
req "A lit son image" 200 GET /images/$IMGA/ "$TA"
fichier "A lit son fichier" "200 image/png" $IMGA "$TA"
fichier "A lit son JPEG" "200 image/jpeg" $IMGJ "$TA"
req "galerie de A" 200 GET "/images/?size=100" "$TA"; echo "    contient son image ? $(echo "$R" | jq "[.content[].id] | index($IMGA) != null")"
assert_json 'image personnelle dans ma galerie' 'any(.content[]; .id == $id)' --argjson id "$IMGA"
req "galerie de B" 200 GET "/images/?size=100" "$TB"; echo "    contient l'image de A ? $(echo "$R" | jq "[.content[].id] | index($IMGA) != null")"
assert_json 'image de A absente de la galerie de B' 'all(.content[]; .id != $id)' --argjson id "$IMGA"
req "B met l'image de A sur sa recette" 403 POST /recettes/ "$TB" "{\"titre\":\"Vol\",\"categorie\":\"PLAT\",\"etat\":\"PRIVE\",\"portions\":1,\"imgId\":$IMGA}"
req "A crée une recette privée avec son image" 201 POST /recettes/ "$TA" "{\"titre\":\"Illustrée\",\"categorie\":\"PLAT\",\"etat\":\"PRIVE\",\"portions\":1,\"imgId\":$IMGA}"; RI=$(echo "$R" | jq -r .id)
req "B lit l'image (recette privée)" 404 GET /images/$IMGA/ "$TB"
req "A publie la recette" 200 PATCH /recettes/$RI/ "$TA" '{"etat":"PUBLIC"}'
req "visiteur lit l'image (recette publique)" 200 GET /images/$IMGA/ ""; echo "    utilisee=$(echo "$R" | jq -r .utilisee)"
assert_json 'image réellement marquée utilisée' '.utilisee == true'
fichier "visiteur lit le fichier" "200 image/png" $IMGA
req "A supprime son image utilisée" 409 DELETE /images/$IMGA/ "$TA"
req "A supprime une image par défaut" 403 DELETE /images/$STD/ "$TA"
req "B supprime l'image de A" 403 DELETE /images/$IMGA/ "$TB"
req "A retire l'image de la recette" 200 PATCH /recettes/$RI/ "$TA" '{"imgId":null}'
req "visiteur ne voit plus l'image" 404 GET /images/$IMGA/ ""
req "A supprime son image libre" 204 DELETE /images/$IMGA/ "$TA"
req "image supprimée" 404 GET /images/$IMGA/ "$TA"
fichier "fichier supprimé inaccessible par HTTP (disque non vérifié)" "404 application/problem+json" "$IMGA" "$TA"
req "A met une image par défaut sur son profil" 200 PATCH /personnes/$IA/ "$TA" "{\"imgId\":$STD}"
envoi "B envoie un PNG" 201 "$TB" petite.png; IMGB=$(echo "$R" | jq -r .id)
req "B met son image sur son profil" 200 PATCH /personnes/$IB/ "$TB" "{\"imgId\":$IMGB}"
req "visiteur voit l'image de profil de B" 200 GET /images/$IMGB/ ""
req "inscription avec l'image de B" 403 POST /personnes/ "" "{\"pseudo\":\"c$N\",\"adresseMail\":\"c$N@test.fr\",\"motDePasse\":\"motdepasse123\",\"imgId\":$IMGB}"
req "inscription avec une image par défaut" 201 POST /personnes/ "" "{\"pseudo\":\"c$N\",\"adresseMail\":\"c$N@test.fr\",\"motDePasse\":\"motdepasse123\",\"imgId\":$STD}"
req "B donne un avis" 201 POST /recettes/$RI/avis/ "$TB" '{"etoiles":5,"texte":"Belle photo"}'
req "avis de la recette" 200 GET /recettes/$RI/avis/ ""; echo "    avis de B : $(echo "$R" | jq -c "[.content[] | {auteurPseudo, auteurImgId}]") (image attendue $IMGB)"
assert_json 'auteur de l’avis et image du profil' 'any(.content[]; .personneId == $auteur and .auteurImgId == $image and .auteurPseudo == $pseudo)' --argjson auteur "$IB" --argjson image "$IMGB" --arg pseudo "b$N"
echo "--- Vues"
vues() { req "$1" 200 GET /recettes/$RI/ "$TA"; assert_json "$1 : compteur de vues" '.nombreVues == $nombre' --argjson nombre "$2"; }
vues "au départ" 0
req "visiteur signale une vue" 401 POST /recettes/$RI/vue/ ""
req "A regarde sa propre recette" 403 POST /recettes/$RI/vue/ "$TA"
req "B regarde la privée de A" 404 POST /recettes/$RPRIV/vue/ "$TB"
req "B regarde la recette" 200 POST /recettes/$RI/vue/ "$TB"
vues "après B" 1
req "B regarde encore (pas une erreur)" 200 POST /recettes/$RI/vue/ "$TB"
vues "B revient (une seule fois par personne)" 1
req "login C" 200 POST /auth/login/ "" "{\"adresseMail\":\"c$N@test.fr\",\"motDePasse\":\"motdepasse123\"}"; TC=$(echo "$R" | jq -r .accessToken)
VUES=$(for i in 1 2; do curl -sS --connect-timeout 5 --max-time 30 -o /dev/null -w '%{http_code}\n' -X POST "$B/recettes/$RI/vue/" -H "Authorization: Bearer $TC" & done; wait)
VUES=$(echo $VUES)
if [ "$VUES" = "200 200" ]; then OK=$((OK+1)); echo "OK  $VUES C regarde deux fois en même temps"; else KO=$((KO+1)); echo "KO  $VUES (attendu 200 200) C regarde deux fois en même temps"; fi
vues "après C" 2
req "liste des recettes" 200 GET "/recettes/?size=100&sort=id,desc" ""; echo "    nombreVues dans la liste : $(echo "$R" | jq "[.content[] | select(.id == $RI) | .nombreVues][0]") (attendu 2)"
assert_json 'compteur de vues dans le résumé' 'any(.content[]; .id == $id and .nombreVues == 2)' --argjson id "$RI"
# Scénarios supplémentaires sur des données dédiées, comptes A/B/C déjà préparés.
source "$ICI/contrats.sh"
bilan
