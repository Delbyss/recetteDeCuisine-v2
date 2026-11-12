#!/bin/bash
# Instance dédiée, comme scenario.sh. Ne dépend pas de son ordre d'exécution.
set -uo pipefail
ICI=$(cd "$(dirname "$0")" && pwd)
source "$ICI/support.sh"
initialiser "${1:-8080}"
compte auth TA

cookie() {
  sed -nE 's/^[Ss]et-[Cc]ookie: recette_refresh=([^;]*).*/\1/p' "$TMP/headers" | tr -d '\r' | tail -1
}
entete() {
  if grep -Eiq "$2" "$TMP/headers"; then verdict true "$1"; else verdict false "$1"; fi
}

ANCIEN=$(cookie)
[ -n "$ANCIEN" ] || fatal 'Cookie refresh absent au login'
assert_json 'réponse de connexion sans refresh ni secret' \
  '.tokenType == "Bearer" and (.accessToken | length > 0) and (.expiresAt | type == "string") and has("refreshToken") == false and has("motDePasse") == false'
entete 'cookie HttpOnly' '^set-cookie: recette_refresh=.*; HttpOnly'
entete 'cookie SameSite Strict' '^set-cookie: recette_refresh=.*; SameSite=Strict'
entete 'cookie limité à auth' '^set-cookie: recette_refresh=.*; Path=/api/v1/auth/'
entete 'réponse non stockable' '^cache-control:.*no-store'
entete 'JWT dans Authorization' '^authorization: Bearer '

req 'refresh cookie ne suffit pas pour une route privée' 401 GET /auth/me/ '' '' -H "Cookie: recette_refresh=$ANCIEN"
req 'Bearer invalide sur route privée' 401 GET /auth/me/ 'invalide'
req 'Bearer invalide même sur route publique' 401 GET /personnes/ 'invalide'
req 'Bearer vide' 401 GET /auth/me/ '' '' -H 'Authorization: Bearer'
req 'Basic ne bloque pas une route publique' 200 GET /personnes/ '' '' -H 'Authorization: Basic quelconque'
req 'Basic ne connecte pas une route privée' 401 GET /auth/me/ '' '' -H 'Authorization: Basic quelconque'

req 'origine étrangère refusée' 403 POST /auth/refresh/ '' '{}' \
  -H "Cookie: recette_refresh=$ANCIEN" -H 'Origin: https://autre.example'
req 'Fetch Metadata cross-site refusé' 403 POST /auth/refresh/ '' '{}' \
  -H "Cookie: recette_refresh=$ANCIEN" -H 'Sec-Fetch-Site: cross-site'
req 'type formulaire refusé' 403 POST /auth/refresh/ '' '{}' \
  -H "Cookie: recette_refresh=$ANCIEN" -H 'Content-Type: application/x-www-form-urlencoded'
req 'rotation malgré un ancien Bearer invalide' 200 POST /auth/refresh/ 'invalide' '{}' \
  -H "Cookie: recette_refresh=$ANCIEN" -H "Origin: http://localhost:${1:-8080}"
NOUVEAU=$(cookie)
assert_egal 'cookie réellement remplacé' "$([ -n "$NOUVEAU" ] && [ "$NOUVEAU" != "$ANCIEN" ] && echo oui || echo non)" oui
req 'rejeu de l’ancien cookie' 401 POST /auth/refresh/ '' '{}' -H "Cookie: recette_refresh=$ANCIEN"
entete 'cookie effacé après refus' '^set-cookie: recette_refresh=.*; Max-Age=0'
req 'révocation de famille persistée malgré le 401' 401 POST /auth/refresh/ '' '{}' -H "Cookie: recette_refresh=$NOUVEAU"

req 'nouvelle session pour logout' 200 POST /auth/login/ '' \
  "{\"adresseMail\":\"auth$N@test.fr\",\"motDePasse\":\"motdepasse123\"}"
SESSION=$(cookie)
ACCES=$(jq -er '.accessToken' <<< "$R") || fatal 'JWT de seconde session absent'
req 'logout' 204 POST /auth/logout/ '' '{}' -H "Cookie: recette_refresh=$SESSION"
entete 'logout efface le cookie' '^set-cookie: recette_refresh=.*; Max-Age=0'
req 'refresh révoqué après logout' 401 POST /auth/refresh/ '' '{}' -H "Cookie: recette_refresh=$SESSION"
req 'JWT déjà émis encore valide après logout' 200 GET /auth/me/ "$ACCES"
assert_json 'compte privé contient son mail' '.adresseMail == $mail and has("motDePasse") == false' --arg mail "auth$N@test.fr"
req 'logout sans cookie idempotent' 204 POST /auth/logout/ '' '{}'
req 'refresh sans cookie' 401 POST /auth/refresh/ '' '{}'
req 'refresh malformé' 401 POST /auth/refresh/ '' '{}' -H 'Cookie: recette_refresh=invalide'

# Le nettoyage global des textes ne doit pas altérer un mot de passe @TexteBrut.
req 'inscription avec espaces significatifs dans le mot de passe' 201 POST /personnes/ '' \
  "{\"pseudo\":\"brut$N\",\"adresseMail\":\"brut$N@test.fr\",\"motDePasse\":\"  motdepasse123  \"}"
req 'mot de passe exact accepté' 200 POST /auth/login/ '' \
  "{\"adresseMail\":\"brut$N@test.fr\",\"motDePasse\":\"  motdepasse123  \"}"
req 'mot de passe sans espaces différent' 401 POST /auth/login/ '' \
  "{\"adresseMail\":\"brut$N@test.fr\",\"motDePasse\":\"motdepasse123\"}"
bilan
