#!/usr/bin/env bash
# ---------------------------------------------------------------------------
# End-to-end smoke test for a running RAS stack (docker compose up -d).
#
# Provisions a NAS, users and a group through the REST API, restarts
# FreeRADIUS so it loads the NAS from SQL, then authenticates with radtest
# from a separate container on the compose network (so requests arrive from
# a real NAS address, not localhost) and checks accounting + post-auth.
#
# Usage: scripts/smoke-test.sh            (reads credentials from .env)
# Creates test users smoke-*; re-runnable (cleans up its own data first).
# ---------------------------------------------------------------------------
set -uo pipefail
cd "$(dirname "$0")/.."
set -a; source .env; set +a

API="http://localhost:${APP_HOST_PORT:-8080}/api/v1"
AUTH="${RAS_ADMIN_USERNAME:-admin}:${RAS_ADMIN_PASSWORD}"
IMAGE=freeradius/freeradius-server:latest-3.2
NET=ras_default
SECRET="Smoke-Test-Shared-Secret-$(date +%s)"
pass=0; fail=0

check() { # check <description> <expected> <actual>
    if [[ "$3" == *"$2"* ]]; then echo "  PASS  $1"; pass=$((pass+1)); else echo "  FAIL  $1 (expected '$2', got '$3')"; fail=$((fail+1)); fi
}
api() { curl -s -u "$AUTH" -H 'Content-Type: application/json' "$@"; }
radtest() { docker run --rm --network "$NET" --entrypoint radtest "$IMAGE" "$@" 2>&1; }
acct() { docker run --rm -i --network "$NET" --entrypoint radclient "$IMAGE" -r 2 -t 3 freeradius:1813 acct "$SECRET" 2>&1; }
sql() { docker compose exec -T mysql mysql -uroot -p"$MYSQL_ROOT_PASSWORD" "${DB_NAME:-radius}" -N -e "$1" 2>/dev/null; }

echo "== Cleaning previous smoke-test data"
for u in smoke-ssha smoke-crypt smoke-nt; do api -X DELETE "$API/users/$u" -o /dev/null; done
api -X DELETE "$API/groups/smoke-group" -o /dev/null
SUBNET=$(docker network inspect "$NET" -f '{{(index .IPAM.Config 0).Subnet}}')
NAS_ID=$(sql "select id from nas where nasname='$SUBNET'")
[[ -n "$NAS_ID" ]] && api -X DELETE "$API/nas/$NAS_ID" -o /dev/null
sql "delete from radacct where acctsessionid like 'smoke-%'"

echo "== Provisioning through the REST API"
check "create NAS for $SUBNET" 201 "$(api -o /dev/null -w '%{http_code}' -X POST "$API/nas" \
    -d "{\"nasname\":\"$SUBNET\",\"shortname\":\"smoke\",\"secret\":\"$SECRET\",\"description\":\"smoke test\"}")"
check "create SSHA2-512 user" 201 "$(api -o /dev/null -w '%{http_code}' -X POST "$API/users" \
    -d '{"username":"smoke-ssha","password":"Smoke-Passw0rd!","scheme":"SSHA2_512","groups":["smoke-group"]}')"
check "create SHA-512 crypt user" 201 "$(api -o /dev/null -w '%{http_code}' -X POST "$API/users" \
    -d '{"username":"smoke-crypt","password":"Smoke-Passw0rd!","scheme":"SHA512_CRYPT"}')"
check "create NT-Password user" 201 "$(api -o /dev/null -w '%{http_code}' -X POST "$API/users" \
    -d '{"username":"smoke-nt","password":"Smoke-Passw0rd!","scheme":"SSHA2_512","ntHash":true}')"
check "group reply Session-Timeout" 201 "$(api -o /dev/null -w '%{http_code}' -X POST "$API/radgroupreply" \
    -d '{"groupname":"smoke-group","attribute":"Session-Timeout","op":"=","value":"3600"}')"
check "user reply Framed-IP-Address" 201 "$(api -o /dev/null -w '%{http_code}' -X POST "$API/radreply" \
    -d '{"username":"smoke-ssha","attribute":"Framed-IP-Address","op":":=","value":"10.99.0.10"}')"
check "cleartext password rejected" 400 "$(api -o /dev/null -w '%{http_code}' -X POST "$API/radcheck" \
    -d '{"username":"smoke-x","attribute":"Cleartext-Password","op":":=","value":"plain"}')"
check "no cleartext stored" "0" "$(sql "select count(*) from radcheck where attribute in ('Cleartext-Password','User-Password')")"

echo "== Restarting FreeRADIUS to load the NAS from SQL"
docker compose restart freeradius >/dev/null 2>&1
for _ in $(seq 1 20); do [[ "$(docker compose ps freeradius --format '{{.Health}}')" == healthy ]] && break; sleep 2; done

echo "== Authentication (radtest from the compose network)"
out=$(radtest smoke-ssha 'Smoke-Passw0rd!' freeradius 0 "$SECRET")
check "PAP vs SSHA2-512-Password" "Access-Accept" "$out"
check "group reply merged" "Session-Timeout = 3600" "$out"
check "user reply merged" "Framed-IP-Address = 10.99.0.10" "$out"
check "wrong password rejected" "Access-Reject" "$(radtest smoke-ssha 'wrong-password' freeradius 0 "$SECRET")"
check "PAP vs Crypt-Password (\$6\$)" "Access-Accept" "$(radtest smoke-crypt 'Smoke-Passw0rd!' freeradius 0 "$SECRET")"
check "MS-CHAPv2 vs NT-Password" "Access-Accept" "$(radtest -t mschap smoke-nt 'Smoke-Passw0rd!' freeradius 0 "$SECRET")"
check "MS-CHAPv2 without NT hash rejected" "Access-Reject" "$(radtest -t mschap smoke-crypt 'Smoke-Passw0rd!' freeradius 0 "$SECRET")"
check "unknown user rejected" "Access-Reject" "$(radtest smoke-nobody 'Smoke-Passw0rd!' freeradius 0 "$SECRET")"

echo "== Accounting"
check "Accounting-Start" "Accounting-Response" "$(printf 'User-Name = smoke-ssha\nAcct-Status-Type = Start\nAcct-Session-Id = "smoke-1"\nNAS-IP-Address = 10.0.0.1\nFramed-IP-Address = 10.99.0.10\n' | acct)"
check "open session visible via API" '"online":true' "$(api "$API/radacct?username=smoke-ssha&online=true")"
check "Accounting-Stop" "Accounting-Response" "$(printf 'User-Name = smoke-ssha\nAcct-Status-Type = Stop\nAcct-Session-Id = "smoke-1"\nNAS-IP-Address = 10.0.0.1\nAcct-Session-Time = 120\nAcct-Terminate-Cause = User-Request\n' | acct)"
check "session closed" '"acctsessiontime":120' "$(api "$API/radacct?username=smoke-ssha")"

echo "== Post-auth log"
check "accept logged" "Access-Accept" "$(api "$API/radpostauth?username=smoke-ssha")"
check "no passwords in radpostauth.pass" "0" "$(sql "select count(*) from radpostauth where pass <> ''")"

echo
echo "Result: $pass passed, $fail failed"
[[ $fail -eq 0 ]]
