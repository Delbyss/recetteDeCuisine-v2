#!/bin/bash
# Sourcé par scenario.sh : assertions de contrat sur une recette dédiée.
echo '--- Validation POST / PUT / PATCH et rollback'
req 'recette dédiée aux contrats' 201 POST /recettes/ "$TA" \
  '{"titre":"Contrats","categorie":"PLAT","etat":"PRIVE","portions":2,"description":"À conserver","ingredients":[{"texte":"Sel"}],"etapes":[{"ordre":1,"texte":"Mélanger"}]}'
RX=$(jq -er '.id' <<< "$R") || fatal 'Recette de contrat absente'
req 'état initial des contrats' 200 GET /recettes/$RX/ "$TA"
AVANT_CONTRAT=$R
assert_json 'publication initialement absente' '.datePublication == null'
req 'PATCH vide' 200 PATCH /recettes/$RX/ "$TA" '{}'
req 'relecture après PATCH vide' 200 GET /recettes/$RX/ "$TA"
assert_json 'PATCH vide conserve tout, version comprise' '. == $avant' --argjson avant "$AVANT_CONTRAT"

for corps in '[]' '42' 'null' '{"titre":null}' '{"titre":"  "}' '{"titre":"ab"}' \
    '{"titre":"ligne\nsuivante"}' '{"portions":0}' '{"portions":1001}' \
    '{"preparationMinutes":-1}' '{"preparationMinutes":10081}' '{"etat":null}' \
    '{"categorie":"INCONNUE"}' '{"portions":{"valeur":2}}'; do
  req "PATCH invalide : $corps" 400 PATCH /recettes/$RX/ "$TA" "$corps"
done
req 'PUT sans titre obligatoire' 400 PUT /recettes/$RX/ "$TA" '{"categorie":"PLAT","etat":"PRIVE","portions":2}'
erreur_champ titre
req 'POST sans titre obligatoire' 400 POST /recettes/ "$TA" '{"categorie":"PLAT","etat":"PRIVE","portions":2}'
erreur_champ titre
req 'relecture après erreurs de validation' 200 GET /recettes/$RX/ "$TA"
assert_json 'aucune erreur de validation ne modifie la recette' '. == $avant' --argjson avant "$AVANT_CONTRAT"

req 'titre nettoyé et durée nulle autorisée' 200 PATCH /recettes/$RX/ "$TA" '{"titre":"  Cafe\u0301  ","preparationMinutes":0}'
assert_json 'normalisation NFC, trim, zéro et absents conservés' '.titre == "Café" and .preparationMinutes == 0 and .description == "À conserver" and [.ingredients[].texte] == ["Sel"]'
req 'null explicite sur facultatif' 200 PATCH /recettes/$RX/ "$TA" '{"description":null}'
req 'relecture du null explicite' 200 GET /recettes/$RX/ "$TA"
assert_json 'description réellement effacée' '.description == null and .titre == "Café"'

for champ in ingredients etapes ustensiles tags; do
  req "$champ null interdit" 400 PATCH /recettes/$RX/ "$TA" "{\"$champ\":null}"
  erreur_champ "$champ"
  req "$champ élément nul interdit" 400 PATCH /recettes/$RX/ "$TA" "{\"$champ\":[null]}"
done
for champ in ingredients etapes ustensiles; do
  req "$champ objet enfant incomplet" 400 PATCH /recettes/$RX/ "$TA" "{\"$champ\":[{}]}"
done

# Chaque borne est testée à max puis max+1, avec des objets autrement valides.
for specification in ingredients:50 etapes:50 ustensiles:30 tags:10; do
  champ=${specification%:*}; maximum=${specification#*:}
  for nombre in "$maximum" "$((maximum + 1))"; do
    corps=$(jq -nc --arg champ "$champ" --arg n "$N" --argjson taille "$nombre" \
      '{($champ): [range(1; $taille + 1) | if $champ == "etapes" then {ordre:.,texte:"Étape"} elif $champ == "tags" then "borne_\($n)_\(.)" else {texte:"Élément"} end]}')
    if [ "$nombre" -eq "$maximum" ]; then
      req "$champ borne $maximum acceptée" 200 PATCH /recettes/$RX/ "$TA" "$corps"
      req "$champ borne persistée" 200 GET /recettes/$RX/ "$TA"
      assert_json "$champ contient exactement $maximum éléments" '.[$champ] | length == $taille' --arg champ "$champ" --argjson taille "$maximum"
      AVANT_BORNE=$R
    else
      req "$champ dépassement refusé" 400 PATCH /recettes/$RX/ "$TA" "$corps"
      erreur_champ "$champ"
      req "$champ relecture après dépassement" 200 GET /recettes/$RX/ "$TA"
      assert_json 'dépassement sans écriture partielle' '. == $avant' --argjson avant "$AVANT_BORNE"
    fi
  done
done

req 'préparation du rollback après flush' 200 PATCH /recettes/$RX/ "$TA" \
  "{\"titre\":\"Avant rollback\",\"ingredients\":[{\"texte\":\"Ancien\"}],\"etapes\":[{\"ordre\":1,\"texte\":\"Ancienne étape\"}],\"tags\":[\"rollback$N\"]}"
req 'instantané avant rollback' 200 GET /recettes/$RX/ "$TA"
AVANT_ROLLBACK=$R
req 'doublon SQL après mutation et remplacement des listes' 409 PATCH /recettes/$RX/ "$TA" \
  "{\"titre\":\"Ne doit pas rester\",\"ingredients\":[{\"texte\":\"Nouveau\"}],\"etapes\":[{\"ordre\":1,\"texte\":\"a\"},{\"ordre\":1,\"texte\":\"b\"}],\"tags\":[\"annule$N\"]}"
req 'relecture après conflit SQL' 200 GET /recettes/$RX/ "$TA"
assert_json 'rollback intégral : titre, listes, ID, tags et version' '. == $avant' --argjson avant "$AVANT_ROLLBACK"

req 'tentative de forcer auteur et données serveur' 200 PATCH /recettes/$RX/ "$TA" \
  "{\"auteurId\":$IB,\"id\":$RB,\"datePublication\":\"2000-01-01T00:00:00Z\",\"nombreVues\":999}"
req 'relecture des données serveur protégées' 200 GET /recettes/$RX/ "$TA"
assert_json 'auteur, ID, date et compteurs non injectables' '.auteurId == $auteur and .id == $id and .datePublication == null and .nombreVues == 0' --argjson auteur "$IA" --argjson id "$RX"

echo '--- Plusieurs avis, gel et visibilité après retrait'
req 'identité du troisième auteur' 200 GET /auth/me/ "$TC"
IC=$(jq -er '.id' <<< "$R") || fatal 'Identité C absente'
req 'première publication' 200 PATCH /recettes/$RX/ "$TA" '{"etat":"PUBLIC"}'
PUBLICATION=$(jq -er '.datePublication | select(type == "string")' <<< "$R") || fatal 'Date de publication absente'
req 'B note 1' 201 POST /recettes/$RX/avis/ "$TB" '{"etoiles":1}'
req 'C note 4' 201 POST /recettes/$RX/avis/ "$TC" '{"etoiles":4}'
req 'moyenne de deux avis' 200 GET /recettes/$RX/ ''
assert_json 'moyenne non entière et nombre des avis' '.nombreAvis == 2 and .noteMoyenne == 2.5'
for corps in '{"description":"Changement interdit"}' '{"portions":3}' '{"preparationMinutes":1}' \
    '{"ingredients":[]}' '{"ustensiles":[]}' '{"conseils":"Autres conseils"}'; do
  req "gel : $corps" 409 PATCH /recettes/$RX/ "$TA" "$corps"
done
req 'B ajoute la recette en favori' 200 PUT /recettes/$RX/favori/ "$TB"
req 'B enregistre une vue' 200 POST /recettes/$RX/vue/ "$TB"
req 'retrait en privé' 200 PATCH /recettes/$RX/ "$TA" '{"etat":"PRIVE"}'
req 'avis masqués au visiteur' 404 GET /recettes/$RX/avis/ ''
req 'avis masqués même à leur auteur B' 404 GET /recettes/$RX/avis/$IB/ "$TB"
req 'consultation masquée à B' 404 GET /consultations/$RX/ "$TB"
req 'favoris de B après retrait' 200 GET /favoris/ "$TB"
assert_json 'recette retirée absente des favoris visibles' 'all(.content[]; .id != $id)' --argjson id "$RX"
req 'B peut retirer le favori masqué' 200 DELETE /recettes/$RX/favori/ "$TB"
req 'republication' 200 PATCH /recettes/$RX/ "$TA" '{"etat":"PUBLIC"}'
assert_json 'date de première publication conservée' '.datePublication == $date' --arg date "$PUBLICATION"
req 'suppression du premier des deux avis' 204 DELETE /recettes/$RX/avis/$IB/ "$TB"
req 'un avis restant maintient le gel' 409 PATCH /recettes/$RX/ "$TA" '{"titre":"Toujours interdit"}'
req 'agrégats après une suppression' 200 GET /recettes/$RX/ ''
assert_json 'un avis restant, moyenne recalculée' '.nombreAvis == 1 and .noteMoyenne == 4'
req 'avis déjà supprimé' 404 DELETE /recettes/$RX/avis/$IB/ "$TB"
req 'suppression du dernier avis' 204 DELETE /recettes/$RX/avis/$IC/ "$TC"
req 'dernier avis supprimé : contenu modifiable' 200 PATCH /recettes/$RX/ "$TA" '{"titre":"Dégel confirmé"}'
req 'état après dégel' 200 GET /recettes/$RX/ ''
assert_json 'dégel, agrégats et date conservée' '.titre == "Dégel confirmé" and .nombreAvis == 0 and .noteMoyenne == null and .datePublication == $date' --arg date "$PUBLICATION"

echo '--- Préfixe de tag : underscore littéral et filtres combinés'
req 'tag témoin avec underscore' 200 PATCH /recettes/$RX/ "$TA" "{\"tags\":[\"temoin_${N}\"]}"
TAG_LITTERAL=$(jq -er '.tags[0].id' <<< "$R") || fatal 'Tag témoin absent'
req 'tag concurrent qui ne doit pas correspondre' 201 POST /recettes/ "$TA" \
  "{\"titre\":\"Témoin joker\",\"categorie\":\"PLAT\",\"etat\":\"PUBLIC\",\"portions\":1,\"tags\":[\"temoinX${N}\"]}"
req 'underscore non interprété comme joker' 200 GET "/tags/?nom=$(uri "temoin_$N")" ''
assert_json 'seul le tag littéral est renvoyé' '[.content[].id] == [$id] and .page.totalElements == 1' --argjson id "$TAG_LITTERAL"
req 'auteur et tag combinés : auteur différent' 200 GET "/recettes/?auteurId=$IB&tag=$(uri "temoin_$N")" ''
assert_json 'les filtres sont combinés avec ET' '.content == [] and .page.totalElements == 0'
