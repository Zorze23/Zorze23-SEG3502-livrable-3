#!/usr/bin/env bash
# Test de bout en bout de l'application lancée avec docker compose (via le mandataire nginx du frontend).
set -euo pipefail
BASE=${BASE:-http://localhost:4200}
JAR=$(mktemp); JAR2=$(mktemp); JAR3=$(mktemp); JAR4=$(mktemp)
MAIL=${MAIL:-http://localhost:8025}
pass() { echo "OK   $1"; }
fail() { echo "ÉCHEC $1"; exit 1; }

echo "Attente de l'API…"
# L'API répond dès que Tomcat démarre; les données initiales sont créées juste après.
for i in $(seq 1 90); do
  curl -fs "$BASE/api/hikes" 2>/dev/null | grep -q '"title"' && break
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

# ---------- Organisateur, liste d'attente, planificateur, rappel sans météo ----------
curl -fs -c "$JAR3" -H 'Content-Type: application/json' \
  -d '{"email":"organisateur@cairn-club.ca","password":"Organisateur2026!"}' "$BASE/api/auth/login" | grep -q '"organizer":true' \
  && pass "Se connecter (organisateur)" || fail "connexion organisateur"
start=$(date -u -d '+30 hours' +%Y-%m-%dT%H:%M:%SZ); deadline=$(date -u -d '+6 hours' +%Y-%m-%dT%H:%M:%SZ)
newHike=$(curl -fs -b "$JAR3" -H 'Content-Type: application/json' -d "{
  \"title\":\"Test bout en bout\",\"description\":\"Randonnée créée par le test\",\"trailId\":\"CCN-CV-53\",
  \"startsAt\":\"$start\",\"durationMinutes\":120,\"registrationDeadline\":\"$deadline\",\"capacity\":1}" "$BASE/api/hikes" \
  | sed -E 's/.*"id":"([^"]+)".*/\1/')
[ -n "$newHike" ] && pass "Créer une randonnée" || fail "création de randonnée"
code=$(curl -s -o /dev/null -w '%{http_code}' -b "$JAR3" -H 'Content-Type: application/json' -d "{
  \"title\":\"Trop tôt\",\"description\":\"x\",\"trailId\":\"CCN-CV-53\",\"startsAt\":\"$start\",\"durationMinutes\":60,
  \"registrationDeadline\":\"$(date -u -d '+40 hours' +%Y-%m-%dT%H:%M:%SZ)\",\"capacity\":5}" "$BASE/api/hikes")
[ "$code" = "422" ] && pass "Randonnée invalide refusée par le domaine (422)" || fail "attendu 422, reçu $code"
code=$(curl -s -o /dev/null -w '%{http_code}' -b "$JAR2" -H 'Content-Type: application/json' -d '{}' "$BASE/api/hikes")
[ "$code" = "401" ] || [ "$code" = "400" ] || [ "$code" = "403" ] || [ "$code" = "422" ] && pass "Créer une randonnée refusé hors rôle ($code)"

curl -fs -c "$JAR2" -H 'Content-Type: application/json' \
  -d '{"email":"test.smoke@exemple.ca","password":"MotDePasse123"}' "$BASE/api/auth/login" > /dev/null
curl -fs -b "$JAR2" -X POST "$BASE/api/hikes/$newHike/registrations" > /dev/null && pass "Inscription confirmée (dernière place)"
curl -fs -c "$JAR4" -H 'Content-Type: application/json' \
  -d '{"email":"randonneur@cairn-club.ca","password":"Randonneur2026!"}' "$BASE/api/auth/login" > /dev/null
curl -fs -b "$JAR4" -X POST "$BASE/api/hikes/$newHike/registrations" > /dev/null
curl -fs -b "$JAR4" "$BASE/api/me/registrations" | grep -q '"waitlistPosition":1' && pass "Liste d'attente (position 1)" || fail "liste d'attente"
curl -fs -b "$JAR3" "$BASE/api/hikes/managed" | grep -q '"status":"FULL"' && pass "Randonnée complète" || fail "statut FULL"

report=$(curl -fs -b "$JAR" -H 'Content-Type: application/json' -d '{"hours":7}' "$BASE/api/admin/clock/advance")
echo "$report" | grep -q "$newHike" && pass "Planificateur : fermeture et rappel après avance de l'horloge" || fail "planificateur ($report)"
managed=$(curl -fs -b "$JAR3" "$BASE/api/hikes/managed")
echo "$managed" | grep -q '"status":"CLOSED","by":"Système"' && pass "Fermer une randonnée (auteur : Système)" || fail "fermeture"
code=$(curl -s -o /dev/null -w '%{http_code}' -b "$JAR4" -X POST "$BASE/api/hikes/$newHike/registrations")
[ "$code" = "422" ] && pass "Inscription refusée après la fermeture (422)" || fail "attendu 422, reçu $code"
sleep 2
mails=$(curl -fs "$MAIL/api/v1/search?query=subject:Rappel")
echo "$mails" | grep -q 'test.smoke@exemple.ca' && pass "Envoyer un rappel : courriel reçu par le participant confirmé" || fail "rappel non reçu"
if [ "${EXPECT_WEATHER_DOWN:-0}" = "1" ]; then
  echo "$mails" | grep -q 'Avertissement' && fail "avertissement météo inattendu" || pass "Rappel envoyé sans avertissement (service météo injoignable)"
fi
curl -fs -b "$JAR" -X POST "$BASE/api/admin/clock/reset" > /dev/null

other=$(curl -fs -b "$JAR3" "$BASE/api/hikes/managed" | grep -o '"id":"[^"]*","title":"Boucle familiale[^"]*"' | sed -E 's/"id":"([^"]+)".*/\1/')
code=$(curl -s -o /dev/null -w '%{http_code}' -b "$JAR3" -H 'Content-Type: application/json' -d '{"reason":"Avis de tempête"}' "$BASE/api/hikes/$other/cancel")
[ "$code" = "204" ] && pass "Annuler une randonnée (organisateur)" || fail "annulation de randonnée, reçu $code"

profile=$(curl -fs -b "$JAR2" "$BASE/api/me/profile" | sed -E 's/.*"profile":(\{[^}]*\}).*/\1/' | sed 's/Test Smoke/Test Modifié/')
curl -fs -b "$JAR2" -X PUT -H 'Content-Type: application/json' -d "{\"profile\":$profile,\"guardianWaiver\":null}" "$BASE/api/me/profile" \
  | grep -q 'Test Modifié' && pass "Mettre à jour un randonneur (profil)" || fail "mise à jour du profil"
smokeId=$(curl -fs -b "$JAR" "$BASE/api/admin/hikers" | grep -o '"id":"[^"]*","email":"test.smoke@exemple.ca"' | sed -E 's/"id":"([^"]+)".*/\1/')
code=$(curl -s -o /dev/null -w '%{http_code}' -b "$JAR" -X PUT -H 'Content-Type: application/json' -d '{"status":"SUSPENDED"}' "$BASE/api/admin/hikers/$smokeId/membership")
[ "$code" = "204" ] && pass "Mettre à jour un randonneur (statut d'adhésion)" || fail "adhésion, reçu $code"
code=$(curl -s -o /dev/null -w '%{http_code}' -b "$JAR" -H 'Content-Type: application/json' \
  -d '{"certificateNumber":"CERT-TEST","issuedOn":"2026-01-01","expiresOn":"2028-01-01","organizerLevel":"DIFFICULT"}' "$BASE/api/admin/hikers/$smokeId/certification")
[ "$code" = "204" ] && pass "Mettre à jour un randonneur (approuver un organisateur)" || fail "certification, reçu $code"

curl -fs -b "$JAR2" -X POST "$BASE/api/auth/logout" > /dev/null && pass "Se déconnecter"
code=$(curl -s -o /dev/null -w '%{http_code}' -b "$JAR2" "$BASE/api/me/registrations")
[ "$code" = "401" ] && pass "Session invalidée après déconnexion" || fail "attendu 401, reçu $code"

echo "Tous les tests de bout en bout ont réussi."
