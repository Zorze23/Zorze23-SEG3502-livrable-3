#!/usr/bin/env bash
# Test de bout en bout de l'application lancée avec docker compose (via le mandataire nginx du frontend).
set -euo pipefail
BASE=${BASE:-http://localhost:4200}
JAR=$(mktemp); JAR2=$(mktemp)
pass() { echo "OK   $1"; }
fail() { echo "ÉCHEC $1"; exit 1; }

echo "Attente de l'API…"
for i in $(seq 1 90); do
  curl -fs "$BASE/api/hikes" > /dev/null && break
  sleep 2
done
curl -fs "$BASE/api/hikes" > /dev/null || fail "API injoignable"

hikes=$(curl -fs "$BASE/api/hikes")
echo "$hikes" | grep -q '"title"' && pass "Parcourir les randonnées (visiteur)" || fail "aucune randonnée de démonstration"

code=$(curl -s -o /dev/null -w '%{http_code}' "$BASE/api/me/registrations")
[ "$code" = "401" ] && pass "Accès refusé sans connexion (401)" || fail "attendu 401, reçu $code"

curl -fs -c "$JAR" -H 'Content-Type: application/json' \
  -d '{"email":"admin@cairn-club.ca","password":"Admin2026!"}' "$BASE/api/auth/login" | grep -q ADMINISTRATOR \
  && pass "Se connecter (administrateur)" || fail "connexion administrateur"
curl -fs -b "$JAR" "$BASE/api/admin/hikers" | grep -q 'randonneur@cairn-club.ca' && pass "Liste des randonneurs (admin)" || fail "liste des randonneurs"
trail=$(curl -fs -b "$JAR" "$BASE/api/trails" | sed -E 's/.*"id":"([^"]+)".*/\1/' | head -1)
curl -fs -b "$JAR" "$BASE/api/admin/reports/trail-usage?trailId=$trail&from=2026-01-01&to=2027-12-31" | grep -q hikeCount \
  && pass "Générer un rapport d'utilisation des sentiers" || fail "rapport"
curl -fs -b "$JAR" -X POST "$BASE/api/admin/scheduler/run" | grep -q closedHikes && pass "Planificateur déclenché manuellement" || fail "planificateur"

code=$(curl -s -o /dev/null -w '%{http_code}' -H 'Content-Type: application/json' \
  -d '{"email":"admin@cairn-club.ca","password":"mauvais"}' "$BASE/api/auth/login")
[ "$code" = "401" ] && pass "Mot de passe invalide refusé (401)" || fail "attendu 401, reçu $code"

curl -fs -H 'Content-Type: application/json' -d '{
  "invitationCode":"CAIRN-2026-10","email":"test.smoke@exemple.ca","password":"MotDePasse123",
  "profile":{"name":"Test Smoke","phone":"613-555-0000","address":"1 rue Test","birthDate":"1990-01-01",
             "emergencyContactName":"Urgence","emergencyContactPhone":"613-555-0001","skillLevel":"EXPERT"},
  "waiver":{"accepted":true,"guardianAccepted":false,"guardianName":null}}' "$BASE/api/hikers/register" | grep -q '"id"' \
  && pass "Enregistrer un randonneur (code d'invitation)" || fail "enregistrement"

curl -fs -c "$JAR2" -H 'Content-Type: application/json' \
  -d '{"email":"test.smoke@exemple.ca","password":"MotDePasse123"}' "$BASE/api/auth/login" | grep -q HIKER \
  && pass "Se connecter (randonneur)" || fail "connexion randonneur"
code=$(curl -s -o /dev/null -w '%{http_code}' -b "$JAR2" "$BASE/api/admin/hikers")
[ "$code" = "403" ] && pass "Fonction d'administrateur refusée au randonneur (403)" || fail "attendu 403, reçu $code"

hike=$(curl -fs -b "$JAR2" "$BASE/api/hikes" | sed -E 's/^\[\{"id":"([^"]+)".*/\1/')
curl -fs -b "$JAR2" -X POST "$BASE/api/hikes/$hike/registrations" | grep -q '"id"' && pass "S'inscrire à une randonnée" || fail "inscription"
reg=$(curl -fs -b "$JAR2" "$BASE/api/me/registrations")
echo "$reg" | grep -q '"status"' && pass "Mes inscriptions" || fail "mes inscriptions"
regId=$(echo "$reg" | sed -E 's/^\[\{"registrationId":"([^"]+)".*/\1/')
code=$(curl -s -o /dev/null -w '%{http_code}' -b "$JAR2" -X DELETE "$BASE/api/registrations/$regId")
[ "$code" = "204" ] && pass "Annuler une inscription" || fail "annulation, reçu $code"

curl -fs -b "$JAR2" -X POST "$BASE/api/auth/logout" > /dev/null && pass "Se déconnecter"
code=$(curl -s -o /dev/null -w '%{http_code}' -b "$JAR2" "$BASE/api/me/registrations")
[ "$code" = "401" ] && pass "Session invalidée après déconnexion" || fail "attendu 401, reçu $code"

echo "Tous les tests de bout en bout ont réussi."
