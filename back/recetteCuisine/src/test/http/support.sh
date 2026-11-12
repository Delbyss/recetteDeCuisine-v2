#!/bin/bash
# Fonctions partagées ; ce fichier est sourcé, pas exécuté comme scénario.
OK=0
KO=0
R=''
CODE=''

verdict() {
  local succes=$1 libelle=$2
  if [ "$succes" = true ]; then
    OK=$((OK + 1)); printf 'OK  %s\n' "$libelle"
  else
    KO=$((KO + 1)); printf 'KO  %s\n' "$libelle" >&2
  fi
}

assert_json() {
  local libelle=$1 filtre=$2
  shift 2
  if jq -e "$@" "$filtre" <<< "$R" > /dev/null 2> "$TMP/jq-error.txt"; then
    verdict true "$libelle"
  else
    verdict false "$libelle — réponse : ${R:0:500}"
  fi
}

assert_egal() { verdict "$([ "$2" = "$3" ] && echo true || echo false)" "$1 (obtenu : $2 ; attendu : $3)"; }

erreur_champ() {
  assert_json "erreur de validation sur $1" \
    '.status == 400 and any(.errors[]?; .field == $champ and (.message | length > 0))' --arg champ "$1"
}

fatal() { printf 'ARRÊT : %s\n' "$*" >&2; exit 2; }

initialiser() {
  local port=${1:-8080}
  [[ "$port" =~ ^[0-9]+$ ]] || fatal 'Port numérique attendu.'
  for outil in curl jq java mktemp; do command -v "$outil" > /dev/null || fatal "$outil absent"; done
  TMP=$(mktemp -d "${TMPDIR:-/tmp}/recette-http.XXXXXX") || exit 2
  # Conservé pour diagnostic ; le chemin est annoncé, aucun nettoyage automatique.
  printf 'Fichiers temporaires conservés : %s\n' "$TMP"
  B="http://localhost:$port/api/v1"
  N="$(date +%s)_${RANDOM}_${RANDOM}"
}

# req LIBELLE STATUT METHODE CHEMIN JETON [JSON] [options curl supplémentaires...]
# R = corps ; CODE = statut ; TMP/headers = en-têtes de la dernière réponse.
req() {
  local libelle=$1 attendu=$2 methode=$3 chemin=$4 jeton=$5 corps=${6:-}
  if [ "$#" -ge 6 ]; then shift 6; else shift 5; fi
  local args=(-sS --connect-timeout 5 --max-time 30 -o "$TMP/r.json" -D "$TMP/headers"
    -w '%{http_code}' -X "$methode" "$B$chemin")
  local argument type_fourni=false
  for argument in "$@"; do
    [[ "${argument,,}" != content-type:* ]] || type_fourni=true
  done
  [ "$type_fourni" = true ] || args+=(-H 'Content-Type: application/json')
  [ -z "$jeton" ] || args+=(-H "Authorization: Bearer $jeton")
  [ -z "$corps" ] || args+=(-d "$corps")
  CODE=$(curl "${args[@]}" "$@") || fatal "Transport HTTP : $libelle"
  R=$(cat "$TMP/r.json")
  assert_egal "$libelle — statut HTTP" "$CODE" "$attendu"
}

# Affectation dans le shell courant : les compteurs de préparation sont conservés.
compte() {
  local prefixe=$1 variable=$2
  req "inscription $prefixe" 201 POST /personnes/ '' \
    "{\"pseudo\":\"$prefixe$N\",\"adresseMail\":\"$prefixe$N@test.fr\",\"motDePasse\":\"motdepasse123\"}"
  [ "$CODE" = 201 ] || fatal "Inscription $prefixe impossible"
  assert_json 'profil public sans secrets' 'has("adresseMail") == false and has("motDePasse") == false'
  req "login $prefixe" 200 POST /auth/login/ '' \
    "{\"adresseMail\":\"$prefixe$N@test.fr\",\"motDePasse\":\"motdepasse123\"}"
  [ "$CODE" = 200 ] || fatal "Connexion $prefixe impossible"
  local jeton
  jeton=$(jq -er '.accessToken | select(type == "string" and length > 0)' <<< "$R") || fatal 'Jeton absent'
  printf -v "$variable" '%s' "$jeton"
}

bilan() {
  printf '=== %s OK, %s KO\n' "$OK" "$KO"
  [ "$KO" -eq 0 ]
}
