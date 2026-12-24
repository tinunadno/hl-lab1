#!/usr/bin/env bash
# Лабораторная №4: Kafka (3 брокера, репликация), уведомления, файловый сервис.
set -euo pipefail
BASE="${BASE:-http://localhost:8080}/api/v1"
SUPERVISOR_USERNAME="${SUPERVISOR_USERNAME:-supervisor}"
SUPERVISOR_PASSWORD="${SUPERVISOR_PASSWORD:-supervisor-pass}"
PASS="demo-password-1"
J='Content-Type: application/json'

field() { python3 -c "import sys,json; print(json.load(sys.stdin)['$1'])"; }
say()   { printf '\n=== %s ===\n' "$1"; }
login() {
  curl -fsS -X POST "$BASE/auth/login" -H "$J" \
    -d '{"username":"'"$1"'","password":"'"$2"'"}' | field accessToken
}

say "топики и репликация (RF=3, min.insync.replicas=2)"
docker compose exec -T kafka-1 /opt/kafka/bin/kafka-topics.sh \
  --bootstrap-server kafka-1:19092 --describe \
  | grep -E '^Topic: (catalog|billing|notifications)' || true

SUP=$(login "$SUPERVISOR_USERNAME" "$SUPERVISOR_PASSWORD")
CLIENT="lab4-$RANDOM"
OPERATOR="op4-$RANDOM"

say "супервайзер создаёт клиента и оператора -> событие USER_CREATED в notifications.users"
CLIENT_ID=$(curl -fsS -X POST "$BASE/users" -H "$J" -H "Authorization: Bearer $SUP" \
  -d '{"username":"'"$CLIENT"'","email":"'"$CLIENT"'@example.com","role":"USER_PRO","balance":"20.00","password":"'"$PASS"'"}' | field id)
curl -fsS -X POST "$BASE/users" -H "$J" -H "Authorization: Bearer $SUP" \
  -d '{"username":"'"$OPERATOR"'","email":"'"$OPERATOR"'@example.com","role":"BUY_OPERATOR","password":"'"$PASS"'"}' >/dev/null
echo "клиент $CLIENT_ID"

say "оператор заводит сервис -> outbox -> catalog.services -> реплики в user- и dispatch-service"
OP=$(login "$OPERATOR" "$PASS")
SVC_ID=$(curl -fsS -X POST "$BASE/services" -H "$J" -H "Authorization: Bearer $OP" \
  -d '{"name":"lab4-'"$RANDOM"'","description":"demo","pricePerMessage":"2.0000"}' | field id)
sleep 3

USR=$(login "$CLIENT" "$PASS")
say "клиент подписывается и отправляет сообщение -> SUBSCRIPTION_CREATED, SPAM_SENT"
curl -fsS -X POST "$BASE/subscriptions" -H "$J" -H "Authorization: Bearer $USR" \
  -d '{"userId":"'"$CLIENT_ID"'","serviceId":"'"$SVC_ID"'"}' >/dev/null || echo "(подписка уже есть)"
curl -fsS -X POST "$BASE/spam/send" -H "$J" -H "Authorization: Bearer $USR" \
  -d '{"serviceId":"'"$SVC_ID"'","victimContact":"demo@example.com","messageBody":"lab4","messageCount":1}' \
  | python3 -m json.tool || echo "(отправка не удалась: возврат уйдёт через billing.refunds)"

say "клиент загружает файл -> MinIO + FILE_UPLOADED"
TMP=$(mktemp); echo "hello from lab 4 $(date)" > "$TMP"
FILE_ID=$(curl -fsS -X POST "$BASE/files" -H "Authorization: Bearer $USR" -F "file=@$TMP;filename=hello.txt;type=text/plain" | field id)
echo "файл $FILE_ID"
echo "скачивание:"; curl -fsS "$BASE/files/$FILE_ID/content" -H "Authorization: Bearer $USR"; echo
echo "чужой пользователь (оператор) получает: $(curl -s -o /dev/null -w '%{http_code}' "$BASE/files/$FILE_ID" -H "Authorization: Bearer $OP")"

sleep 2
say "уведомления клиента (из notifications.users/.dispatch/.files)"
curl -fsS "$BASE/notifications" -H "Authorization: Bearer $USR" \
  | python3 -c "import sys,json; [print(n['createdAt'], n['type'], '-', n['title']) for n in json.load(sys.stdin)]"
curl -fsS "$BASE/notifications/unread-count" -H "Authorization: Bearer $USR"; echo

say "отказ одного брокера: запись продолжается (2 из 3 реплик в ISR)"
echo "docker compose stop kafka-2 && ./demo/lab4.sh  # всё работает; docker compose start kafka-2"
echo "Kafka UI: http://localhost:8090   MinIO: http://localhost:9011"
rm -f "$TMP"
