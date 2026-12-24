#!/usr/bin/env bash
# Демо рассылки на локальный приёмник: python3 demo/receiver.py (порт 9000).
# Из контейнера dispatch-service хост виден как шлюз сети Compose 172.29.10.1.
set -euo pipefail
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
cd "$ROOT"

BASE="${BASE:-http://localhost:8080}/api/v1"
COUNT="${1:-${COUNT:-3}}"
PRICE=2
BALANCE=$(( COUNT * PRICE + 50 ))
SUPERVISOR_USERNAME="${SUPERVISOR_USERNAME:-supervisor}"
SUPERVISOR_PASSWORD="${SUPERVISOR_PASSWORD:-supervisor-pass}"
PASS="demo-password-1"
J='Content-Type: application/json'
RECEIVER_BASE="${RECEIVER_BASE:-http://localhost:9000}"
# localhost внутри контейнера — сам контейнер, не хост с receiver.py
SENDER_TARGET_URL="${SENDER_TARGET_URL:-http://172.29.10.1:9000/inbox}"

field() { python3 -c "import sys,json; print(json.load(sys.stdin)['$1'])"; }
say()   { printf '\n=== %s ===\n' "$1"; }
login() {
  curl -fsS -X POST "$BASE/auth/login" -H "$J" \
    -d '{"username":"'"$1"'","password":"'"$2"'"}' | field accessToken
}

say "приёмник на $RECEIVER_BASE (python3 demo/receiver.py)"
if ! curl -fsS -m 2 "$RECEIVER_BASE/" | grep -q 'receiver is up'; then
  echo "Приёмник не отвечает. Запусти в другом терминале: python3 demo/receiver.py" >&2
  exit 1
fi
echo "receiver is up"

say "dispatch-service должен слать на $SENDER_TARGET_URL"
CURRENT_TARGET="$(docker compose exec -T dispatch-service printenv SENDER_TARGET_URL || true)"
if [ "$CURRENT_TARGET" != "$SENDER_TARGET_URL" ]; then
  echo "сейчас: ${CURRENT_TARGET:-не задан}"
  echo "пересоздаю dispatch-service с адресом локального приёмника"
  SENDER_TARGET_URL="$SENDER_TARGET_URL" docker compose up -d --force-recreate --no-deps dispatch-service
  until [ "$(docker compose ps --format '{{.Health}}' dispatch-service)" = "healthy" ]; do
    sleep 2
  done
fi
echo "SENDER_TARGET_URL=$(docker compose exec -T dispatch-service printenv SENDER_TARGET_URL)"

say "health"
curl -fsS "${BASE%/api/v1}/actuator/health"; echo

say "вход супервайзера ($SUPERVISOR_USERNAME)"
SUP=$(login "$SUPERVISOR_USERNAME" "$SUPERVISOR_PASSWORD")
echo "токен получен: ${SUP:0:24}..."

say "супервайзер создаёт клиента USER_PRO (balance=$BALANCE) и оператора закупок"
CLIENT="demo-$RANDOM"
OPERATOR="op-$RANDOM"
curl -fsS -X POST "$BASE/users" -H "$J" -H "Authorization: Bearer $SUP" \
  -d '{"username":"'"$CLIENT"'","email":"'"$CLIENT"'@example.com","role":"USER_PRO","balance":"'"$BALANCE"'.00","password":"'"$PASS"'"}'
echo "   <- в ответе нет пароля"
curl -fsS -X POST "$BASE/users" -H "$J" -H "Authorization: Bearer $SUP" \
  -d '{"username":"'"$OPERATOR"'","email":"'"$OPERATOR"'@example.com","role":"BUY_OPERATOR","password":"'"$PASS"'"}' >/dev/null
echo "оператор $OPERATOR создан"

say "оператор входит и заводит сервис (цена $PRICE) и прокси"
OP=$(login "$OPERATOR" "$PASS")
SVC_ID=$(curl -fsS -X POST "$BASE/services" -H "$J" -H "Authorization: Bearer $OP" \
  -d '{"name":"bulk-'"$RANDOM"'","description":"demo","pricePerMessage":"'"$PRICE"'.0000"}' | field id)
curl -fsS -X POST "$BASE/proxy" -H "$J" -H "Authorization: Bearer $OP" \
  -d '{"host":"localhost","port":9000,"protocol":"HTTP","status":"ACTIVE"}' >/dev/null
echo "сервис $SVC_ID, прокси добавлен"
# цена доходит до dispatch-service через Kafka (catalog.services) — даём событию дойти
sleep "${REPLICA_WAIT:-3}"

say "клиент входит и отправляет $COUNT сообщ. со своего баланса (userId не передаёт)"
USR=$(login "$CLIENT" "$PASS")
SEND_JSON=$(curl -fsS -X POST "$BASE/spam/send" -H "$J" -H "Authorization: Bearer $USR" \
  -d '{"serviceId":"'"$SVC_ID"'","victimContact":"demo@example.com","messageBody":"hello from lab","messageCount":'"$COUNT"'}')
printf '%s\n' "$SEND_JSON" | python3 -m json.tool
printf '%s\n' "$SEND_JSON" | COUNT="$COUNT" TARGET="$SENDER_TARGET_URL" python3 -c "
import json, os, sys
body = json.load(sys.stdin)
count = int(os.environ['COUNT'])
target = os.environ['TARGET']
if body.get('status') != 'SENT' or body.get('delivered') != count or body.get('target') != target:
    sys.exit('отправка не дошла до локального приёмника: ' + json.dumps(body, ensure_ascii=False))
"

say "баланс клиента после отправки (должен стать $(( BALANCE - COUNT * PRICE )))"
curl -fsS "$BASE/users/me" -H "Authorization: Bearer $USR" \
  | python3 -c "import sys,json; print('balance =', json.load(sys.stdin)['balance'])"

echo
echo "Смотри терминал receiver.py: там должно появиться сообщений: $COUNT."
echo "Проверки запретов по ролям: ./demo/roles.sh"
