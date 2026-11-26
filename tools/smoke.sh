#!/usr/bin/env bash
# Быстрая проверка стека после docker compose up -d.
# Запуск: bash tools/smoke.sh   (BASE_URL можно переопределить, если nginx на другом порту)
set -euo pipefail

BASE="${BASE_URL:-http://localhost}"
CATALOG="${CATALOG_URL:-http://localhost:8081}"
PROVIDER="${PROVIDER_URL:-http://localhost:8082}"

fail() { echo "SMOKE FAIL: $*" >&2; exit 1; }
expect() { # expect <название> <подстрока> <строка>
  case "$3" in
    *"$2"*) echo "OK  $1" ;;
    *) fail "$1: не найдено '$2' в: $3" ;;
  esac
}

for name in gateway catalog provider; do
  url="$BASE/actuator/health"
  [ "$name" = catalog ] && url="$CATALOG/actuator/health"
  [ "$name" = provider ] && url="$PROVIDER/actuator/health"
  body=$(curl -fsS --max-time 20 "$url" || fail "$name: /actuator/health недоступен")
  expect "$name health" '"status":"UP"' "$body"
done

login=$(curl -fsS --max-time 20 -X POST "$BASE/api/auth/login" \
  -H 'Content-Type: application/json' \
  -d '{"email":"demo@example.com","password":"demopass123"}' || fail 'логин не удался')
token=$(printf '%s' "$login" | sed -n 's/.*"access_token":"\([^"]*\)".*/\1/p')
[ -n "$token" ] || fail "в ответе логина нет access_token: $login"

topology=$(curl -fsS --max-time 40 "$BASE/api/topology" -H "Authorization: Bearer $token" || fail '/api/topology упал')
expect 'topology gateway' '"service":"gateway"' "$topology"
expect 'topology catalog' '"service":"catalog"' "$topology"
expect 'topology provider' '"service":"provider"' "$topology"
expect 'topology status' '"status":"UP"' "$topology"

courses=$(curl -fsS --max-time 40 "$BASE/api/courses?limit=3" -H "Authorization: Bearer $token" || fail '/api/courses упал')
expect 'courses payload' '"returned"' "$courses"

plan=$(curl -sS --max-time 40 -w '\n%{http_code}' -X POST "$BASE/api/plan" \
  -H "Authorization: Bearer $token" -H 'Content-Type: application/json' \
  -d '{"goal":"Java","weeks":12,"hoursPerWeek":6,"courseCount":3,"priority":"speed"}' || fail '/api/plan упал')
expect 'plan status 200' '200' "${plan##*$'\n'}"

bad_plan=$(curl -sS --max-time 40 -w '\n%{http_code}' -X POST "$BASE/api/plan" \
  -H "Authorization: Bearer $token" -H 'Content-Type: application/json' \
  -d '{"goal":"Java","weeks":12,"hoursPerWeek":1,"courseCount":20}' || fail 'граничный план упал')
expect 'bad plan status 400' '400' "${bad_plan##*$'\n'}"
expect 'bad plan JSON error' 'invalid_request' "${bad_plan%$'\n'*}"

recommend=$(curl -fsS --max-time 40 -X POST "$BASE/api/recommend" \
  -H "Authorization: Bearer $token" -H 'Content-Type: application/json' \
  -d '{"goal":"Java","hoursPerWeek":6}' || fail '/api/recommend упал')
expect 'recommend score' '"score"' "$recommend"

cache_metric=$(curl -fsS --max-time 20 "$CATALOG/actuator/metrics/pt.cache.access" || fail 'метрика кэша недоступна')
expect 'pt.cache.access' 'pt.cache.access' "$cache_metric"
source_metric=$(curl -fsS --max-time 20 "$PROVIDER/actuator/metrics/pt.source.requests" || fail 'метрика источника недоступна')
expect 'pt.source.requests' 'pt.source.requests' "$source_metric"

internal_code=$(curl -sS --max-time 20 -o /dev/null -w '%{http_code}' "$BASE/internal/ping" || true)
[ "$internal_code" = "404" ] || fail "/internal/** должен быть закрыт nginx, получен HTTP $internal_code"
echo "OK  internal blocked"

echo 'SMOKE OK: health, login, topology, courses, plan(200/400), recommend, metrics, internal blocked'
