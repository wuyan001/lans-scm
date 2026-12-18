#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/../../.." && pwd)"
SCM_DIR="$ROOT_DIR/lans-scm/scm"
HYC_DIR="$ROOT_DIR/lans-scm/hyc-sync"
EVIDENCE_OUT="${1:-$ROOT_DIR/.tmp-runtime/hyc-e2e-evidence.json}"

JAVA_HOME="${JAVA_HOME:-/Users/tapp/.local/egg-verify/jdk-17.0.21.1+2/Contents/Home}"
MVN_BIN="${MVN_BIN:-/Users/tapp/.m2/wrapper/dists/apache-maven-3.9.11/a2d47e15/bin/mvn}"
MYSQL_HOME="${MYSQL_HOME:-/Users/tapp/.local/egg-verify/mysql-8.0.46-macos15-arm64}"
WIREMOCK_JAR="${WIREMOCK_JAR:-$HOME/.m2/repository/org/wiremock/wiremock-standalone/3.9.2/wiremock-standalone-3.9.2.jar}"

MYSQL_PORT="${MYSQL_PORT:-13306}"
WIREMOCK_PORT="${WIREMOCK_PORT:-18089}"
APP_PORT="${APP_PORT:-13000}"

TMP_DIR="$(mktemp -d /tmp/hyc-e2e-XXXXXX)"
MYSQL_DATA="$TMP_DIR/mysql-data"
MYSQL_SOCK="$TMP_DIR/mysql.sock"
MYSQL_PID=""
WIREMOCK_PID=""
APP_PID=""

cleanup() {
  set +e
  [ -n "$APP_PID" ] && kill "$APP_PID" 2>/dev/null && wait "$APP_PID" 2>/dev/null
  [ -n "$WIREMOCK_PID" ] && kill "$WIREMOCK_PID" 2>/dev/null && wait "$WIREMOCK_PID" 2>/dev/null
  if [ -n "$MYSQL_PID" ]; then
    "$MYSQL_HOME/bin/mysqladmin" --socket="$MYSQL_SOCK" -u root shutdown 2>/dev/null || kill "$MYSQL_PID" 2>/dev/null
    wait "$MYSQL_PID" 2>/dev/null
  fi
  rm -rf "$TMP_DIR"
}
trap cleanup EXIT

export JAVA_HOME
export PATH="$JAVA_HOME/bin:$MYSQL_HOME/bin:$PATH"

echo "[1/7] Building executable Spring Boot JAR..."
"$MVN_BIN" -f "$SCM_DIR/pom.xml" package -DskipTests -q
APP_JAR="$SCM_DIR/target/scm-0.0.1-SNAPSHOT.jar"

echo "[2/7] Starting ephemeral isolated MySQL 8 on port $MYSQL_PORT..."
mkdir -p "$MYSQL_DATA"
"$MYSQL_HOME/bin/mysqld" --initialize-insecure --datadir="$MYSQL_DATA" --basedir="$MYSQL_HOME" --log-error="$TMP_DIR/mysql-init.log"
"$MYSQL_HOME/bin/mysqld" \
  --datadir="$MYSQL_DATA" \
  --basedir="$MYSQL_HOME" \
  --port="$MYSQL_PORT" \
  --bind-address=127.0.0.1 \
  --socket="$MYSQL_SOCK" \
  --mysqlx=0 \
  --log-error="$TMP_DIR/mysql.log" &
MYSQL_PID=$!

for _ in $(seq 1 40); do
  if "$MYSQL_HOME/bin/mysqladmin" --socket="$MYSQL_SOCK" -u root ping --silent 2>/dev/null; then
    break
  fi
  sleep 0.5
done

echo "[3/7] Applying base schema, production HYC DDL, menu seed, and isolated tenants (9001 & 9002)..."
"$MYSQL_HOME/bin/mysql" --socket="$MYSQL_SOCK" -u root -e "CREATE DATABASE lans_scm_e2e DEFAULT CHARACTER SET utf8mb4;"
"$MYSQL_HOME/bin/mysql" --socket="$MYSQL_SOCK" -u root lans_scm_e2e < "$HYC_DIR/acceptance/00_lans_e2e_base_schema.sql"
"$MYSQL_HOME/bin/mysql" --socket="$MYSQL_SOCK" -u root lans_scm_e2e < "$HYC_DIR/ddl/01_hyc_sync_schema.sql"
"$MYSQL_HOME/bin/mysql" --socket="$MYSQL_SOCK" -u root lans_scm_e2e < "$HYC_DIR/ddl/02_hyc_menu_seed.sql"

"$MYSQL_HOME/bin/mysql" --socket="$MYSQL_SOCK" -u root lans_scm_e2e <<'SQL'
INSERT INTO enterprise (id, enterpriseName, account, password, uid, deptId, expireTime) VALUES
  (9001, 'HYC验收测试租户', 'hyc_admin', 'pass123', 9001, 90010, '2099-12-31 23:59:59'),
  (9002, '隔离旁观租户', 'other_admin', 'pass123', 9002, 90020, '2099-12-31 23:59:59');

INSERT INTO role (id, name, tag, deleteStatus) VALUES
  (1, '超级管理员', 'role_sys', 0),
  (2, '企业管理员', 'role_qygly', 0);

INSERT INTO `user` (id, nickname, username, password, deleteStatus, enterpriseId, enabled) VALUES
  (9001, 'HYC管理员', 'hyc_admin', 'pass123', 0, 9001, 1),
  (9002, '旁观管理员', 'other_admin', 'pass123', 0, 9002, 1);

INSERT INTO user_role (userId, roleId, enterpriseId) VALUES
  (9001, 2, 9001),
  (9002, 2, 9002);

INSERT INTO dept (id, dept_name, parent_id, type, enterpriseId, status, deleteStatus) VALUES
  (90010, '测试总部', 0, 0, 9001, 1, 0),
  (90011, '加工中心(门店)', 90010, 6, 9001, 1, 0),
  (90012, '配送中心', 90010, 3, 9001, 1, 0),
  (90020, '旁观总部', 0, 0, 9002, 1, 0);

INSERT INTO unit (id, name, enterpriseId, parentId, deleteStatus, editable) VALUES
  (1, '数量', 0, 0, 0, 0),
  (2, '重量', 0, 0, 0, 0),
  (10, '盒', 0, 1, 0, 0),
  (11, 'kg', 0, 2, 0, 0),
  (12, '个', 0, 1, 0, 0),
  (13, '袋', 0, 1, 0, 0),
  (14, '桶', 0, 1, 0, 0);

INSERT INTO orders_sale (id, code, customerName, enterpriseId, orderSource, count, sum, executeState, allToChuku)
VALUES (99002, 'LOCAL-9002-001', '旁观租户客户', 9002, 'INTERNAL', 1, 100.00, 0, 0);
SQL

echo "[4/7] Starting real WireMock standalone HTTP server on port $WIREMOCK_PORT..."
java -jar "$WIREMOCK_JAR" --port "$WIREMOCK_PORT" --bind-address 127.0.0.1 > "$TMP_DIR/wiremock.log" 2>&1 &
WIREMOCK_PID=$!

for _ in $(seq 1 40); do
  if curl -fsS "http://127.0.0.1:$WIREMOCK_PORT/__admin/mappings" >/dev/null 2>&1; then
    break
  fi
  sleep 0.3
done

python3 - "$HYC_DIR/cassettes" "http://127.0.0.1:$WIREMOCK_PORT" <<'PY'
import json, pathlib, sys, urllib.request

cassette_dir = pathlib.Path(sys.argv[1])
wm = sys.argv[2]

def add_stub(mapping):
    req = urllib.request.Request(
        f"{wm}/__admin/mappings",
        data=json.dumps(mapping).encode("utf-8"),
        headers={"Content-Type": "application/json"},
        method="POST",
    )
    with urllib.request.urlopen(req) as resp:
        assert resp.status in (200, 201), resp.status

def body(name):
    return (cassette_dir / name).read_text("utf-8")

auth_headers = {
    "Authorization": {"equalTo": "Bearer hyc-tok-recorded-20261218-v2"},
    "X-Hyc-AppKey": {"equalTo": "hyc-app-key-e2e"},
    "X-Hyc-BookId": {"equalTo": "BOOK-9001"},
}

add_stub({
    "request": {"method": "POST", "urlPath": "/hyc/open/v2/auth/token"},
    "response": {"status": 200, "headers": {"Content-Type": "application/json"}, "body": body("auth-token.json")},
})
add_stub({
    "priority": 1,
    "request": {
        "method": "POST",
        "urlPath": "/hyc/open/v2/goods/query",
        "headers": auth_headers,
        "bodyPatterns": [{"matchesJsonPath": "$[?(@.pageIndex == 1)]"}],
    },
    "response": {"status": 200, "headers": {"Content-Type": "application/json"}, "body": body("goods-page1.json")},
})
add_stub({
    "priority": 1,
    "request": {
        "method": "POST",
        "urlPath": "/hyc/open/v2/goods/query",
        "headers": auth_headers,
        "bodyPatterns": [{"matchesJsonPath": "$[?(@.pageIndex == 2)]"}],
    },
    "response": {"status": 200, "headers": {"Content-Type": "application/json"}, "body": body("goods-page2.json")},
})
for path, fname in [
    ("/hyc/open/v2/suppliers/query", "suppliers-page1.json"),
    ("/hyc/open/v2/warehouses/query", "warehouses-page1.json"),
    ("/hyc/open/v2/customers/query", "customers-page1.json"),
    ("/hyc/open/v2/sale-orders/query", "sale-orders-page1.json"),
    ("/hyc/open/v2/sale-outbounds/create", "sale-outbound-create-ok.json"),
]:
    add_stub({
        "request": {"method": "POST", "urlPath": path, "headers": auth_headers},
        "response": {"status": 200, "headers": {"Content-Type": "application/json"}, "body": body(fname)},
    })
print("WireMock cassette stubs registered.")
PY

echo "[5/7] Starting real Spring Boot ScmApplication on http://127.0.0.1:$APP_PORT..."
java -jar "$APP_JAR" \
  --server.port="$APP_PORT" \
  --server.ssl.enabled=false \
  --spring.datasource.url="jdbc:mysql://127.0.0.1:$MYSQL_PORT/lans_scm_e2e?characterEncoding=utf-8&allowMultiQueries=true&useSSL=false&allowPublicKeyRetrieval=true" \
  --spring.datasource.username=root \
  --spring.datasource.password="" \
  --hyc.sync.secret.master-key="e2e-local-acceptance-master-key-2026" \
  --hyc.sync.scheduler.initial-delay-ms=600000 \
  > "$TMP_DIR/app.log" 2>&1 &
APP_PID=$!

for _ in $(seq 1 60); do
  if curl -s -o /dev/null -w "%{http_code}" "http://127.0.0.1:$APP_PORT/hyc/config/get" | grep -qE "200|401|403"; then
    break
  fi
  sleep 0.5
done

echo "[6/7] Running real-HTTP E2E acceptance suite (sync, MRP, outbound, write-back, reconcile, tenant isolation)..."
mkdir -p "$(dirname "$EVIDENCE_OUT")"
python3 - "http://127.0.0.1:$APP_PORT" "http://127.0.0.1:$WIREMOCK_PORT" "$MYSQL_HOME/bin/mysql" "$MYSQL_SOCK" "$EVIDENCE_OUT" <<'PY'
import datetime, json, subprocess, sys, urllib.error, urllib.parse, urllib.request

app, wm, mysql_bin, mysql_sock, evidence_out = sys.argv[1:6]

def http_json(method, url, payload=None, token=None):
    data = json.dumps(payload).encode("utf-8") if payload is not None else None
    headers = {"Content-Type": "application/json"}
    if token:
        headers["Authorization"] = token
    req = urllib.request.Request(url, data=data, headers=headers, method=method)
    try:
        with urllib.request.urlopen(req, timeout=20) as resp:
            return resp.status, json.loads(resp.read().decode("utf-8"))
    except urllib.error.HTTPError as e:
        raw = e.read().decode("utf-8", errors="replace")
        try:
            return e.code, json.loads(raw)
        except Exception:
            return e.code, {"raw": raw}

def sql(query):
    out = subprocess.check_output(
        [mysql_bin, f"--socket={mysql_sock}", "-u", "root", "-N", "-B", "lans_scm_e2e", "-e", query],
        text=True,
    )
    return out.strip()

status_unauth, body_unauth = http_json("GET", f"{app}/hyc/config/get")
assert status_unauth != 200 or body_unauth.get("code") != 200, f"Expected unauth rejection, got {status_unauth} {body_unauth}"

st, login9001 = http_json("POST", f"{app}/login", {"username": "hyc_admin", "password": "pass123"})
assert st == 200 and login9001.get("code") == 200, f"Login failed: {st} {login9001}"
tok9001 = login9001["data"]["accessToken"]

st, login9002 = http_json("POST", f"{app}/login", {"username": "other_admin", "password": "pass123"})
assert st == 200 and login9002.get("code") == 200
tok9002 = login9002["data"]["accessToken"]

cfg_payload = {
    "baseUrl": wm,
    "bookId": "BOOK-9001",
    "appKey": "hyc-app-key-e2e",
    "appSecret": "super-secret-e2e-2026",
    "adapterMode": "REAL",
    "protocol": "HTTP",
    "timeoutMs": 5000,
    "maxRetries": 2,
    "enabled": True,
    "syncGoods": True,
    "syncSupplier": True,
    "syncWarehouse": True,
    "syncCustomer": True,
    "syncSaleOrder": True,
    "syncSaleOutbound": True,
    "masterCron": "0 */30 * * * ?",
    "orderCron": "0 */5 * * * ?",
    "outboundCron": "0 */2 * * * ?",
}
st, saved_cfg = http_json("POST", f"{app}/hyc/config/save", cfg_payload, tok9001)
assert st == 200 and saved_cfg["code"] == 200, saved_cfg
assert saved_cfg["data"]["hasAppSecret"] is True
assert "super-secret-e2e-2026" not in json.dumps(saved_cfg), "Plaintext secret leaked in response!"

enc_secret = sql("SELECT appSecretEncrypted FROM hyc_sync_config WHERE enterpriseId = 9001;")
assert enc_secret.startswith("enc:v1:") and "super-secret-e2e-2026" not in enc_secret, f"Secret not encrypted: {enc_secret}"

st, got_cfg = http_json("GET", f"{app}/hyc/config/get", token=tok9001)
assert st == 200 and "****" in got_cfg["data"]["appSecretMasked"] and "super-secret-e2e-2026" not in json.dumps(got_cfg), got_cfg

st, test_res = http_json("POST", f"{app}/hyc/config/test", {}, tok9001)
assert st == 200 and test_res["code"] == 200 and test_res["data"]["ok"] is True, test_res

st, ssrf_res = http_json("POST", f"{app}/hyc/config/test", {"baseUrl": "http://127.0.0.1:19999"}, tok9001)
assert ssrf_res.get("code") != 200, f"Expected baseUrl change without appSecret to be rejected, got {ssrf_res}"

st, master_run1 = http_json("POST", f"{app}/hyc/sync/trigger", {"scope": "MASTER", "fullSync": True}, tok9001)
assert st == 200 and master_run1["code"] == 200, master_run1
assert int(sql("SELECT COUNT(*) FROM goods WHERE enterpriseId = 9001;")) == 5
assert int(sql("SELECT status FROM goods WHERE enterpriseId = 9001 AND code = 'HYC-G004';")) == 0
assert int(sql("SELECT COUNT(*) FROM supplier WHERE enterpriseId = 9001;")) == 3
assert int(sql("SELECT type FROM supplier WHERE enterpriseId = 9001 AND code = 'HYC-S001';")) == 3
assert int(sql("SELECT COUNT(*) FROM inventory WHERE enterpriseId = 9001;")) == 2
assert int(sql("SELECT deptId FROM inventory WHERE enterpriseId = 9001 AND code = 'HYC-WH01';")) == 90011
assert int(sql("SELECT COUNT(*) FROM customer WHERE enterpriseId = 9001;")) == 2
assert int(sql("SELECT COUNT(*) FROM goods WHERE enterpriseId = 9002;")) == 0

st, master_run2 = http_json("POST", f"{app}/hyc/sync/trigger", {"scope": "MASTER", "fullSync": True}, tok9001)
assert st == 200 and master_run2["code"] == 200
assert int(sql("SELECT COUNT(*) FROM goods WHERE enterpriseId = 9001;")) == 5

st, order_run1 = http_json("POST", f"{app}/hyc/sync/trigger", {"scope": "SALE_ORDER", "fullSync": True}, tok9001)
assert st == 200 and order_run1["code"] == 200, order_run1
assert order_run1["data"]["details"]["SALE_ORDER"]["synced"] == 1
assert order_run1["data"]["details"]["SALE_ORDER"]["skipped"] == 1

today = datetime.date.today().isoformat()
qs = urllib.parse.urlencode({
    "currentPage": 1, "pageSize": 20,
    "startDate": today, "endDate": today,
    "orderSource": "CHANJET_SYNC",
})
st, sale_list_hyc = http_json("GET", f"{app}/sale/list?{qs}", token=tok9001)
assert st == 200 and sale_list_hyc["code"] == 200, sale_list_hyc
records = sale_list_hyc["data"]["records"]
assert len(records) == 1 and records[0]["hycOrderCode"] == "HYC-SO-20261218-001", records
sale_order_id = records[0]["id"]

qs_internal = urllib.parse.urlencode({
    "currentPage": 1, "pageSize": 20,
    "startDate": today, "endDate": today,
    "orderSource": "INTERNAL",
})
st, sale_list_int = http_json("GET", f"{app}/sale/list?{qs_internal}", token=tok9001)
assert st == 200 and len(sale_list_int["data"]["records"]) == 0

st, sale_list_9002 = http_json("GET", f"{app}/sale/list?{qs_internal}", token=tok9002)
assert st == 200 and len(sale_list_9002["data"]["records"]) == 1

g001_id = int(sql("SELECT id FROM goods WHERE enterpriseId = 9001 AND code = 'HYC-G001';"))
g002_id = int(sql("SELECT id FROM goods WHERE enterpriseId = 9001 AND code = 'HYC-G002';"))
g005_id = int(sql("SELECT id FROM goods WHERE enterpriseId = 9001 AND code = 'HYC-G005';"))
wh02_id = int(sql("SELECT id FROM inventory WHERE enterpriseId = 9001 AND code = 'HYC-WH02';"))

sql(f"""
INSERT INTO bom (id, goodsId, active, description, enterpriseId) VALUES (9001, {g001_id}, 1, '卤牛肉BOM', 9001);
INSERT INTO bom_item (pid, hasReplace, goodsId, count) VALUES (9001, 0, {g002_id}, 2.0);
""")

st, mrp_preview = http_json("GET", f"{app}/sale/mrp/getMrpBySaleOutItems?orderSaleIds={sale_order_id}", token=tok9001)
assert st == 200 and mrp_preview["code"] == 200 and len(mrp_preview["data"]) == 2, mrp_preview

st, mrp_gen = http_json(
    "POST",
    f"{app}/sale/mrp/generateMrpOrder?projectName=HYC-E2E-MRP&orderSaleIds={sale_order_id}",
    mrp_preview["data"],
    tok9001,
)
assert st == 200 and mrp_gen["code"] == 200, mrp_gen
mrp_id_after = sql(f"SELECT saleMrpId FROM orders_sale WHERE id = {sale_order_id};")
assert mrp_id_after and mrp_id_after != "NULL", f"MRP did not bind saleMrpId: {mrp_id_after}"
assert int(sql("SELECT COUNT(*) FROM pretask WHERE enterpriseId = 9001;")) == 1
assert int(sql("SELECT COUNT(*) FROM orders_purchase WHERE enterpriseId = 9001;")) == 1

st, order_run_locked = http_json("POST", f"{app}/hyc/sync/trigger", {"scope": "SALE_ORDER", "fullSync": True}, tok9001)
assert st == 200 and order_run_locked["data"]["details"]["SALE_ORDER"]["synced"] == 0
assert order_run_locked["data"]["details"]["SALE_ORDER"]["skipped"] == 2
assert sql(f"SELECT saleMrpId FROM orders_sale WHERE id = {sale_order_id};") == mrp_id_after

sql(f"""
INSERT INTO inventory_items (goodsId, inventoryId, deptId, count, costPrice, lastPrice, enterpriseId)
VALUES
  ({g001_id}, {wh02_id}, 90012, '50', '40', '40', 9001),
  ({g005_id}, {wh02_id}, 90012, '50', '70', '70', 9001);
""")
st, out_preview = http_json("GET", f"{app}/sale/mrp/getSaleOUtItemsByOrderIds?orderSaleIds={sale_order_id}", token=tok9001)
assert st == 200 and out_preview["code"] == 200 and len(out_preview["data"]) == 2, out_preview
for item in out_preview["data"]:
    item["currInvOutCount"] = item["noOutCount"]

st, out_gen = http_json("POST", f"{app}/sale/mrp/generateInvOutOrder?lineClosed=true", out_preview["data"], tok9001)
assert st == 200 and out_gen["code"] == 200, out_gen
assert int(sql("SELECT COUNT(*) FROM orders_sale_outinv WHERE enterpriseId = 9001;")) == 1

st, wb_run1 = http_json("POST", f"{app}/hyc/sync/trigger", {"scope": "SALE_OUTBOUND"}, tok9001)
assert st == 200 and wb_run1["code"] == 200, wb_run1
assert wb_run1["data"]["details"]["SALE_OUTBOUND"]["synced"] == 1

st, wb_run2 = http_json("POST", f"{app}/hyc/sync/trigger", {"scope": "SALE_OUTBOUND"}, tok9001)
assert st == 200 and wb_run2["data"]["details"]["SALE_OUTBOUND"]["synced"] == 0
assert wb_run2["data"]["details"]["SALE_OUTBOUND"]["skipped"] == 1

st, wm_count = http_json("POST", f"{wm}/__admin/requests/count", {
    "method": "POST",
    "urlPath": "/hyc/open/v2/sale-outbounds/create",
})
assert st == 200 and wm_count["count"] == 1, f"Expected exactly 1 outbound push, got {wm_count}"

st, reconcile = http_json("GET", f"{app}/hyc/reconcile", token=tok9001)
assert st == 200 and reconcile["code"] == 200, reconcile
assert reconcile["data"]["balanced"] is True, reconcile
assert reconcile["data"]["outboundWriteback"]["totalSyncOutbounds"] == 1
assert reconcile["data"]["outboundWriteback"]["writtenBackCount"] == 1
assert reconcile["data"]["outboundWriteback"]["pendingOrFailedCodes"] == []

st, logs = http_json("GET", f"{app}/hyc/log/list?currentPage=1&pageSize=50", token=tok9001)
assert st == 200 and logs["data"]["total"] >= 14, logs

evidence = {
    "verifiedAt": datetime.datetime.now().isoformat(timespec="seconds"),
    "tenantId": 9001,
    "bystanderTenantIsolated": True,
    "configSecretEncryptedPrefix": enc_secret[:7],
    "configMaskedResponse": got_cfg["data"]["appSecretMasked"],
    "connectionTest": test_res["data"],
    "masterSync": master_run1["data"],
    "saleOrderSync": order_run1["data"],
    "downstreamMrpCreated": {"saleMrpId": int(mrp_id_after), "pretaskCount": 1, "purchaseRequestCount": 1},
    "downstreamLockBlockedOverwrite": True,
    "outboundWriteback": wb_run1["data"],
    "outboundWritebackIdempotentRerun": wb_run2["data"],
    "wireMockOutboundPushCount": wm_count["count"],
    "reconcileReport": reconcile["data"],
    "syncLogTotal": logs["data"]["total"],
}
with open(evidence_out, "w", encoding="utf-8") as f:
    json.dump(evidence, f, ensure_ascii=False, indent=2)
print("E2E_ACCEPTANCE_PASSED")
print(json.dumps(reconcile["data"], ensure_ascii=False, indent=2))
PY

echo "[7/7] Done. Evidence written to $EVIDENCE_OUT"
