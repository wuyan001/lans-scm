#!/usr/bin/env bash
set -euo pipefail

HYC_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
SCM_DIR="${HYC_DIR%/src/test/resources/com/lans/scm/hyc-sync}"
ROOT_DIR="$(cd "$SCM_DIR/../.." && pwd)"
CASSETTE_DIR="$SCM_DIR/src/main/resources/com/lans/scm/hyc-sync/cassettes"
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

echo "[1/8] Building executable Spring Boot JAR..."
"$MVN_BIN" -f "$SCM_DIR/pom.xml" package -DskipTests -q
APP_JAR="$SCM_DIR/target/scm-0.0.1-SNAPSHOT.jar"

echo "[2/8] Starting ephemeral isolated MySQL 8 on port $MYSQL_PORT..."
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

echo "[3/8] Applying base schema, production HYC DDL, menu seed, and isolated tenants (9001 & 9002)..."
UPGRADE_DB="lans_scm_e2e_upgrade"
MYSQL_CLI=("$MYSQL_HOME/bin/mysql" "--socket=$MYSQL_SOCK" -u root)
"$MYSQL_HOME/bin/mysql" --socket="$MYSQL_SOCK" -u root -e "CREATE DATABASE lans_scm_e2e DEFAULT CHARACTER SET utf8mb4;"
"$MYSQL_HOME/bin/mysql" --socket="$MYSQL_SOCK" -u root lans_scm_e2e < "$HYC_DIR/acceptance/00_lans_e2e_base_schema.sql"
"$MYSQL_HOME/bin/mysql" --socket="$MYSQL_SOCK" -u root lans_scm_e2e < "$HYC_DIR/ddl/01_hyc_sync_schema.sql"
"$MYSQL_HOME/bin/mysql" --socket="$MYSQL_SOCK" -u root lans_scm_e2e < "$HYC_DIR/ddl/02_hyc_menu_seed.sql"
# The forward migration must be a harmless no-op on a database created from the
# current installation DDL.
"${MYSQL_CLI[@]}" lans_scm_e2e < "$HYC_DIR/ddl/03_hyc_external_code_migration.sql"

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

-- A native warehouse that already owns the business code "HYC-WH01" without any
-- HYC identity: the synced HYC-WH01 warehouse must not collide with it.
INSERT INTO inventory (inventoryName, deptId, enterpriseId, code)
VALUES ('原生同编码仓库', 90011, 9001, 'HYC-WH01');
SQL

echo "[4/8] Verifying forward migration 03 from the legacy 043e0cf schema (idempotent, tenant-scoped backfill, uniqueness guard)..."
"${MYSQL_CLI[@]}" -e "DROP DATABASE IF EXISTS $UPGRADE_DB; CREATE DATABASE $UPGRADE_DB DEFAULT CHARACTER SET utf8mb4;"
"${MYSQL_CLI[@]}" "$UPGRADE_DB" < "$HYC_DIR/acceptance/00_lans_e2e_base_schema.sql"
"${MYSQL_CLI[@]}" "$UPGRADE_DB" < "$HYC_DIR/acceptance/legacy_043e0cf_hyc_sync_schema.sql"
"${MYSQL_CLI[@]}" "$UPGRADE_DB" <<'SQL'
INSERT INTO goods (id, code, name, enterpriseId, deleteStatus) VALUES
  (501, 'HYC-G001', '迁移货品', 9001, 0),
  (502, 'MANUAL-502', '失败记录不绑定', 9001, 0),
  (503, 'HYC-G009', '他租户歧义行', 9002, 0);
INSERT INTO supplier (id, code, supplierName, enterpriseId) VALUES (601, 'HYC-S001', '迁移供应商', 9001);
INSERT INTO inventory (id, inventoryName, deptId, enterpriseId, code) VALUES (701, '迁移仓库', 90010, 9001, 'HYC-WH01');
INSERT INTO customer (id, code, name, enterpriseId) VALUES (801, 'HYC-C001', '迁移客户', 9001);
INSERT INTO hyc_sync_idempotency (enterpriseId, bizType, externalKey, lansId, status) VALUES
  (9001, 'GOODS', 'HYC-G001', 501, 'SUCCESS'),
  (9001, 'GOODS', 'HYC-G999', 502, 'FAILED'),
  (9001, 'SUPPLIER', 'HYC-S001', 601, 'SUCCESS'),
  (9001, 'WAREHOUSE', 'HYC-WH01', 701, 'SUCCESS'),
  (9001, 'CUSTOMER', 'HYC-C001', 801, 'SUCCESS'),
  (9001, 'SALE_OUTBOUND', 'FAKE:IO-1', 501, 'SUCCESS'),
  (9002, 'GOODS', 'HYC-G009-A', 503, 'SUCCESS'),
  (9002, 'GOODS', 'HYC-G009-B', 503, 'SUCCESS');
SQL

run_upgrade_migration() {
  run_upgrade_migration_on "$UPGRADE_DB"
}
run_upgrade_migration_on() {
  "${MYSQL_CLI[@]}" "$1" < "$HYC_DIR/ddl/03_hyc_external_code_migration.sql"
}
upgrade_scalar() {
  "${MYSQL_CLI[@]}" -N -B "$UPGRADE_DB" -e "$1" | tr -d '\r\n'
}
expect_equal() {
  local label="$1" expected="$2" actual="$3"
  if [ "$expected" != "$actual" ]; then
    echo "UPGRADE_MIGRATION_FAILED: $label: expected [$expected], got [$actual]" >&2
    exit 1
  fi
}

run_upgrade_migration
expect_equal "hycCode column added on 4 tables" "4" "$(upgrade_scalar "SELECT COUNT(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = '$UPGRADE_DB' AND COLUMN_NAME = 'hycCode' AND TABLE_NAME IN ('goods','supplier','inventory','customer');")"
expect_equal "SUCCESS correlation backfilled (goods 501, tenant 9001)" "HYC-G001" "$(upgrade_scalar "SELECT hycCode FROM goods WHERE id = 501;")"
expect_equal "SUCCESS correlation backfilled (supplier 601)" "HYC-S001" "$(upgrade_scalar "SELECT hycCode FROM supplier WHERE id = 601;")"
expect_equal "SUCCESS correlation backfilled (inventory 701)" "HYC-WH01" "$(upgrade_scalar "SELECT hycCode FROM inventory WHERE id = 701;")"
expect_equal "SUCCESS correlation backfilled (customer 801)" "HYC-C001" "$(upgrade_scalar "SELECT hycCode FROM customer WHERE id = 801;")"
expect_equal "FAILED correlation does not bind (goods 502)" "NULL" "$(upgrade_scalar "SELECT hycCode FROM goods WHERE id = 502;")"
expect_equal "ambiguous lansId is skipped (goods 503)" "NULL" "$(upgrade_scalar "SELECT hycCode FROM goods WHERE id = 503;")"
expect_equal "simulated FAKE key is never used as identity" "HYC-G001" "$(upgrade_scalar "SELECT hycCode FROM goods WHERE id = 501;")"
expect_equal "ambiguous associations are reported" "1" "$(upgrade_scalar "SELECT COUNT(*) FROM (SELECT enterpriseId, bizType, lansId FROM hyc_sync_idempotency WHERE lansId IS NOT NULL GROUP BY enterpriseId, bizType, lansId HAVING COUNT(DISTINCT externalKey) > 1) a;")"
expect_equal "unique hycCode keys created on 4 tables" "4" "$(upgrade_scalar "SELECT COUNT(DISTINCT TABLE_NAME) FROM information_schema.STATISTICS WHERE TABLE_SCHEMA = '$UPGRADE_DB' AND INDEX_NAME IN ('uk_goods_ent_hyc_code','uk_supplier_ent_hyc_code','uk_inventory_ent_hyc_code','uk_customer_ent_hyc_code') AND NON_UNIQUE = 0;")"

# Re-running the migration must be a no-op.
run_upgrade_migration
expect_equal "re-run keeps backfilled identity" "HYC-G001" "$(upgrade_scalar "SELECT hycCode FROM goods WHERE id = 501;")"

# A duplicate (enterpriseId, hycCode) that already exists when the unique key is
# still missing (partially migrated database) must block the migration instead
# of being locked in by the unique key.
DUP_DB="lans_scm_e2e_upgrade_dup"
"${MYSQL_CLI[@]}" -e "DROP DATABASE IF EXISTS $DUP_DB; CREATE DATABASE $DUP_DB DEFAULT CHARACTER SET utf8mb4;"
"${MYSQL_CLI[@]}" "$DUP_DB" < "$HYC_DIR/acceptance/00_lans_e2e_base_schema.sql"
"${MYSQL_CLI[@]}" "$DUP_DB" < "$HYC_DIR/acceptance/legacy_043e0cf_hyc_sync_schema.sql"
"${MYSQL_CLI[@]}" "$DUP_DB" <<'SQL'
ALTER TABLE goods ADD COLUMN hycCode VARCHAR(64) NULL;
INSERT INTO goods (id, code, name, enterpriseId, hycCode) VALUES
  (511, 'DUP-511', '重复外部编码A', 9001, 'HYC-GDUP'),
  (512, 'DUP-512', '重复外部编码B', 9001, 'HYC-GDUP');
SQL
DUP_OUTPUT="$(run_upgrade_migration_on "$DUP_DB" 2>&1)" && {
  echo "UPGRADE_MIGRATION_FAILED: duplicate hycCode was not rejected" >&2
  exit 1
}
case "$DUP_OUTPUT" in
  *"duplicate (enterpriseId, hycCode)"*) echo "Duplicate (enterpriseId, hycCode) correctly rejected by the migration guard." ;;
  *) echo "UPGRADE_MIGRATION_FAILED: unexpected guard output: $DUP_OUTPUT" >&2; exit 1 ;;
esac
expect_equal "unique key not created while duplicates exist" "0" "$("${MYSQL_CLI[@]}" -N -B "$DUP_DB" -e "SELECT COUNT(DISTINCT INDEX_NAME) FROM information_schema.STATISTICS WHERE TABLE_SCHEMA = '$DUP_DB' AND TABLE_NAME = 'goods' AND INDEX_NAME = 'uk_goods_ent_hyc_code';" | tr -d '\r\n')"
"${MYSQL_CLI[@]}" -e "DROP DATABASE IF EXISTS $DUP_DB;"

"${MYSQL_CLI[@]}" -e "DROP DATABASE IF EXISTS $UPGRADE_DB;"
echo "UPGRADE_MIGRATION_PASSED"

echo "[5/8] Starting real WireMock standalone HTTP server on port $WIREMOCK_PORT..."
java -jar "$WIREMOCK_JAR" --port "$WIREMOCK_PORT" --bind-address 127.0.0.1 > "$TMP_DIR/wiremock.log" 2>&1 &
WIREMOCK_PID=$!

for _ in $(seq 1 40); do
  if curl -fsS "http://127.0.0.1:$WIREMOCK_PORT/__admin/mappings" >/dev/null 2>&1; then
    break
  fi
  sleep 0.3
done

python3 - "$CASSETTE_DIR" "http://127.0.0.1:$WIREMOCK_PORT" <<'PY'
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

echo "[6/8] Starting real Spring Boot ScmApplication on http://127.0.0.1:$APP_PORT..."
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

echo "[7/8] Running real-HTTP E2E acceptance suite (sync, MRP, outbound, write-back, reconcile, tenant isolation)..."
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

def trigger(scope, full_sync=None):
    payload = {"scope": scope}
    if full_sync is not None:
        payload["fullSync"] = full_sync
    return http_json("POST", f"{app}/hyc/sync/trigger", payload, tok9001)

def save_mapping(mapping_type, hyc_key, lans_value, row_id=None):
    payload = {"mappingType": mapping_type, "hycKey": hyc_key, "lansValue": lans_value}
    if row_id is not None:
        payload["id"] = row_id
    return http_json("POST", f"{app}/hyc/mapping/save", payload, tok9001)

def wm_outbound_push_count():
    st_c, count = http_json("POST", f"{wm}/__admin/requests/count", {
        "method": "POST",
        "urlPath": "/hyc/open/v2/sale-outbounds/create",
    })
    assert st_c == 200, count
    return count["count"]

def save_cfg(**overrides):
    payload = dict(cfg_payload)
    payload.update(overrides)
    return http_json("POST", f"{app}/hyc/config/save", payload, tok9001)

def expect_rejected(label, response, expected_code):
    assert response.get("code") != 200, f"{label}: expected rejection, got {response}"
    assert expected_code in str(response.get("msg", "")), f"{label}: expected {expected_code}, got {response}"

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

sql("""
INSERT INTO goods (enterpriseId, code, name, status, deleteStatus)
VALUES (9001, 'MANUAL-NATIVE-001', '手工原生货品', 1, 0);
""")

st, bad_map = http_json("POST", f"{app}/hyc/mapping/save", {
    "mappingType": "GOODS_USAGE",
    "hycKey": "测试",
    "lansValue": ",",
    "enabled": True,
}, tok9001)
assert bad_map.get("code") != 200, f"Expected comma-only GOODS_USAGE to be rejected, got {bad_map}"

# Integer-coded targets must be real MaterialTypes / SupplierType constants, and
# SUPPLIER_CLASS must be exactly one code.
st, bad_usage = save_mapping("GOODS_USAGE", "销售", "9")
expect_rejected("GOODS_USAGE outside MaterialTypes", bad_usage, "INVALID_MAPPING_VALUE")
st, bad_supplier_class = save_mapping("SUPPLIER_CLASS", "总部供应商", "1,2")
expect_rejected("SUPPLIER_CLASS with several codes", bad_supplier_class, "INVALID_MAPPING_VALUE")

st, master_run1 = http_json("POST", f"{app}/hyc/sync/trigger", {"scope": "MASTER", "fullSync": True}, tok9001)
assert st == 200 and master_run1["code"] == 200, master_run1
assert int(sql("SELECT COUNT(*) FROM goods WHERE enterpriseId = 9001 AND hycCode IS NOT NULL;")) == 5
assert int(sql("SELECT COUNT(*) FROM goods WHERE enterpriseId = 9001 AND code = 'MANUAL-NATIVE-001' AND hycCode IS NULL;")) == 1
assert int(sql("SELECT status FROM goods WHERE enterpriseId = 9001 AND hycCode = 'HYC-G004';")) == 0
assert int(sql("SELECT COUNT(*) FROM supplier WHERE enterpriseId = 9001 AND hycCode IS NOT NULL;")) == 3
assert int(sql("SELECT type FROM supplier WHERE enterpriseId = 9001 AND hycCode = 'HYC-S001';")) == 3
assert int(sql("SELECT COUNT(*) FROM inventory WHERE enterpriseId = 9001 AND hycCode IS NOT NULL;")) == 2
assert int(sql("SELECT deptId FROM inventory WHERE enterpriseId = 9001 AND hycCode = 'HYC-WH01';")) == 90011
# A native warehouse already owns code "HYC-WH01": the synced warehouse gets a
# collision-free local code while hycCode keeps the HYC code.
assert sql("SELECT code FROM inventory WHERE enterpriseId = 9001 AND hycCode = 'HYC-WH01';") == "HYC-WH01-HYC"
assert int(sql("SELECT COUNT(*) FROM inventory WHERE enterpriseId = 9001 AND code = 'HYC-WH01' AND hycCode IS NULL;")) == 1
assert int(sql("SELECT COUNT(*) FROM customer WHERE enterpriseId = 9001 AND hycCode IS NOT NULL;")) == 2
assert int(sql("SELECT COUNT(*) FROM goods WHERE enterpriseId = 9002;")) == 0

st, master_run2 = trigger("MASTER", True)
assert st == 200 and master_run2["code"] == 200
assert int(sql("SELECT COUNT(*) FROM goods WHERE enterpriseId = 9001 AND hycCode IS NOT NULL;")) == 5
# The local warehouse code assigned on first sync is kept on later syncs.
assert sql("SELECT code FROM inventory WHERE enterpriseId = 9001 AND hycCode = 'HYC-WH01';") == "HYC-WH01-HYC"

# P1-4: a comma-separated GOODS_USAGE target is flattened end to end
# (save -> load -> map -> persist).
st, multi_usage = save_mapping("GOODS_USAGE", "销售", " 3, 4 ")
assert st == 200 and multi_usage["code"] == 200, multi_usage
usage_rule_id = multi_usage["data"]["id"]
st, master_run_multi = trigger("MASTER", True)
assert st == 200 and master_run_multi["code"] == 200, master_run_multi
assert master_run_multi["data"]["failed"] == 0, master_run_multi
assert sql("SELECT materialTypes FROM goods WHERE enterpriseId = 9001 AND hycCode = 'HYC-G004';") == "3,4"
assert sql("SELECT materialTypes FROM goods WHERE enterpriseId = 9001 AND hycCode = 'HYC-G001';") == "1,3,4"

# P2-1: mapping edits are guarded (duplicate normalized key, unknown id) and
# never leave the mapping table half-written.
st, purchase_rule = save_mapping("GOODS_USAGE", "采购", "4")
assert purchase_rule["code"] == 200, purchase_rule
# Renaming the 采购 row to " 销售 " collides with the 销售 row after trimming.
st, dup_key = save_mapping("GOODS_USAGE", " 销售 ", "4", purchase_rule["data"]["id"])
expect_rejected("duplicate normalized mapping key", dup_key, "DUPLICATE_MAPPING_KEY")
st, purchase_rows = http_json("GET", f"{app}/hyc/mapping/list?mappingType=GOODS_USAGE", token=tok9001)
assert [r["hycKey"] for r in purchase_rows["data"]] == ["销售", "采购"], purchase_rows
st, del_purchase = http_json("POST", f"{app}/hyc/mapping/delete", {"id": purchase_rule["data"]["id"]}, tok9001)
assert del_purchase["code"] == 200, del_purchase
st, unknown_id = save_mapping("UNIT", "千克", "kg", 99999999)
expect_rejected("unknown mapping id", unknown_id, "MAPPING_NOT_FOUND")
assert sql("SELECT COUNT(*) FROM hyc_field_mapping WHERE enterpriseId = 9001 AND mappingType = 'UNIT';") == "0"
st, usage_rows = http_json("GET", f"{app}/hyc/mapping/list?mappingType=GOODS_USAGE", token=tok9001)
assert [r["hycKey"] for r in usage_rows["data"]] == ["销售"], usage_rows
assert usage_rows["data"][0]["lansValue"] == "3,4"

st, del_usage = http_json("POST", f"{app}/hyc/mapping/delete", {"id": usage_rule_id}, tok9001)
assert st == 200 and del_usage["code"] == 200, del_usage
st, master_run_restored = trigger("MASTER", True)
assert master_run_restored["code"] == 200 and master_run_restored["data"]["failed"] == 0, master_run_restored
assert sql("SELECT materialTypes FROM goods WHERE enterpriseId = 9001 AND hycCode = 'HYC-G004';") == "3"
assert sql("SELECT materialTypes FROM goods WHERE enterpriseId = 9001 AND hycCode = 'HYC-G001';") == "1,3"

# P1-3: a logically deleted goods/supplier row still owns the unique
# (enterpriseId, hycCode) key; a re-sync must revive it, not fail on a new insert.
sql("""
UPDATE goods SET deleteStatus = 1 WHERE enterpriseId = 9001 AND hycCode = 'HYC-G004';
UPDATE supplier SET deleteStatus = 1 WHERE enterpriseId = 9001 AND hycCode = 'HYC-S003';
""")
st, master_run_tombstone = trigger("MASTER", True)
assert master_run_tombstone["code"] == 200, master_run_tombstone
assert master_run_tombstone["data"]["details"]["GOODS"]["failed"] == 0, master_run_tombstone
assert master_run_tombstone["data"]["details"]["SUPPLIER"]["failed"] == 0, master_run_tombstone
assert sql("SELECT deleteStatus FROM goods WHERE enterpriseId = 9001 AND hycCode = 'HYC-G004';") == "0"
assert sql("SELECT deleteStatus FROM supplier WHERE enterpriseId = 9001 AND hycCode = 'HYC-S003';") == "0"
assert sql("SELECT materialTypes FROM goods WHERE enterpriseId = 9001 AND hycCode = 'HYC-G004';") == "3"
assert int(sql("SELECT COUNT(*) FROM goods WHERE enterpriseId = 9001 AND hycCode IS NOT NULL;")) == 5
assert int(sql("SELECT COUNT(*) FROM supplier WHERE enterpriseId = 9001 AND hycCode IS NOT NULL;")) == 3

st, order_run1 = http_json("POST", f"{app}/hyc/sync/trigger", {"scope": "SALE_ORDER", "fullSync": True}, tok9001)
assert st == 200 and order_run1["code"] == 200, order_run1
assert order_run1["data"]["details"]["SALE_ORDER"]["synced"] == 1
assert order_run1["data"]["details"]["SALE_ORDER"]["skipped"] == 1

today = datetime.date.today().isoformat()
qs = urllib.parse.urlencode({
    "currentPage": 1, "pageSize": 20,
    "startDate": "2026-12-18", "endDate": "2026-12-18",
    "orderSource": "CHANJET_SYNC",
})
st, sale_list_hyc = http_json("GET", f"{app}/sale/list?{qs}", token=tok9001)
assert st == 200 and sale_list_hyc["code"] == 200, sale_list_hyc
records = sale_list_hyc["data"]["records"]
assert len(records) == 1 and records[0]["hycOrderCode"] == "HYC-SO-20261218-001", records
assert records[0]["mdId"] == 90012 and records[0]["mdName"], records
sale_order_id = records[0]["id"]
# The imported order must not leak into the previous or next day's list (the
# existing /sale/list uses a closed interval up to the next midnight).
for day in ("2026-12-17", "2026-12-19"):
    qs_single_day = urllib.parse.urlencode({
        "currentPage": 1, "pageSize": 20,
        "startDate": day, "endDate": day,
        "orderSource": "CHANJET_SYNC",
    })
    st, sale_list_other_day = http_json("GET", f"{app}/sale/list?{qs_single_day}", token=tok9001)
    assert st == 200 and len(sale_list_other_day["data"]["records"]) == 0, (day, sale_list_other_day)
assert sql(f"SELECT HOUR(createTime) FROM orders_sale WHERE id = {sale_order_id};") == "12"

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

# P1-6: an unchanged upstream payload is still refreshed when the effective
# mapping result changes, and again when the mapping is corrected back.
st, unit_rule = save_mapping("UNIT", "盒", "箱")
assert st == 200 and unit_rule["code"] == 200, unit_rule
st, order_run_remapped = trigger("SALE_ORDER", True)
assert order_run_remapped["code"] == 200, order_run_remapped
assert order_run_remapped["data"]["details"]["SALE_ORDER"]["synced"] == 1, order_run_remapped
assert order_run_remapped["data"]["failed"] == 0, order_run_remapped
assert sql(f"SELECT goodsUnit FROM order_item_sale WHERE orderId = {sale_order_id} AND goodsId = {g001_id};") == "箱"
st, del_unit_rule = http_json("POST", f"{app}/hyc/mapping/delete", {"id": unit_rule["data"]["id"]}, tok9001)
assert del_unit_rule["code"] == 200, del_unit_rule
st, order_run_restored = trigger("SALE_ORDER", True)
assert order_run_restored["data"]["details"]["SALE_ORDER"]["synced"] == 1, order_run_restored
assert sql(f"SELECT goodsUnit FROM order_item_sale WHERE orderId = {sale_order_id} AND goodsId = {g001_id};") == "盒"

# An explicit retry refreshes an unlocked order.
st, retry_order = http_json("POST", f"{app}/hyc/sync/retry", {
    "bizType": "SALE_ORDER", "externalKey": "HYC-SO-20261218-001",
}, tok9001)
assert st == 200 and retry_order["code"] == 200 and retry_order["data"]["ok"] is True, retry_order
assert retry_order["data"]["status"] == "SUCCESS", retry_order

# P1-7: an order must never be persisted with a department of another tenant (or
# a missing one); the order keeps its last good values instead.
sql(f"UPDATE inventory SET deptId = 90020 WHERE enterpriseId = 9001 AND hycCode = 'HYC-WH02';")
st, order_run_foreign_dept = trigger("SALE_ORDER", True)
assert order_run_foreign_dept["code"] == 200, order_run_foreign_dept
assert order_run_foreign_dept["data"]["details"]["SALE_ORDER"]["failed"] == 1, order_run_foreign_dept
assert sql(f"SELECT mdId FROM orders_sale WHERE id = {sale_order_id};") == "90012"
assert sql(f"SELECT mdName FROM orders_sale WHERE id = {sale_order_id};") == "配送中心"
assert sql(f"SELECT COUNT(*) FROM order_item_sale WHERE orderId = {sale_order_id} AND mdId = 90020;") == "0"
sql(f"UPDATE inventory SET deptId = 90011 WHERE enterpriseId = 9001 AND hycCode = 'HYC-WH02';")
st, order_run_own_dept = trigger("SALE_ORDER", True)
assert order_run_own_dept["data"]["details"]["SALE_ORDER"]["failed"] == 0, order_run_own_dept
assert sql(f"SELECT mdId FROM orders_sale WHERE id = {sale_order_id};") == "90011"
assert sql(f"SELECT mdName FROM orders_sale WHERE id = {sale_order_id};") == "加工中心(门店)"
# Back to the original department so the downstream steps keep their fixture.
sql(f"UPDATE inventory SET deptId = 90012 WHERE enterpriseId = 9001 AND hycCode = 'HYC-WH02';")
st, order_run_dept_restored = trigger("SALE_ORDER", True)
assert order_run_dept_restored["data"]["failed"] == 0, order_run_dept_restored
assert sql(f"SELECT mdId FROM orders_sale WHERE id = {sale_order_id};") == "90012"

# P1-5: retry enforces the same switches as trigger, before any HYC access.
st, cfg_off = save_cfg(enabled=False)
assert st == 200 and cfg_off["code"] == 200, cfg_off
st, retry_disabled = http_json("POST", f"{app}/hyc/sync/retry", {
    "bizType": "GOODS", "externalKey": "HYC-G001",
}, tok9001)
expect_rejected("retry while sync is disabled", retry_disabled, "SYNC_DISABLED")
st, trigger_disabled = trigger("GOODS")
expect_rejected("trigger while sync is disabled", trigger_disabled, "SYNC_DISABLED")
st, cfg_goods_off = save_cfg(enabled=True, syncGoods=False, syncSaleOutbound=False)
assert cfg_goods_off["code"] == 200, cfg_goods_off
st, retry_goods_off = http_json("POST", f"{app}/hyc/sync/retry", {
    "bizType": "GOODS", "externalKey": "HYC-G001",
}, tok9001)
expect_rejected("retry with goods switch off", retry_goods_off, "SYNC_SCOPE_DISABLED")
st, retry_outbound_off = http_json("POST", f"{app}/hyc/sync/retry", {
    "bizType": "SALE_OUTBOUND", "externalKey": "IO-NOT-PUSHED",
}, tok9001)
expect_rejected("retry with outbound switch off", retry_outbound_off, "SYNC_SCOPE_DISABLED")
st, cfg_restored = save_cfg()
assert cfg_restored["code"] == 200, cfg_restored
st, retry_goods_ok = http_json("POST", f"{app}/hyc/sync/retry", {
    "bizType": "GOODS", "externalKey": "HYC-G001",
}, tok9001)
assert retry_goods_ok["code"] == 200 and retry_goods_ok["data"]["ok"] is True, retry_goods_ok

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

outbound_code = sql("SELECT code FROM orders_sale_outinv WHERE enterpriseId = 9001;")

# P1-1: a FAKE (simulated) drill must never mark the real outbound as pushed.
st, cfg_fake = save_cfg(adapterMode="FAKE")
assert cfg_fake["code"] == 200, cfg_fake
st, wb_fake = trigger("SALE_OUTBOUND")
assert wb_fake["code"] == 200, wb_fake
assert wb_fake["data"]["details"]["SALE_OUTBOUND"]["synced"] == 1, wb_fake
assert wm_outbound_push_count() == 0, "FAKE write-back must not reach HYC"
st, reconcile_fake = http_json("GET", f"{app}/hyc/reconcile", token=tok9001)
assert reconcile_fake["code"] == 200, reconcile_fake
assert reconcile_fake["data"]["outboundWriteback"]["writtenBackCount"] == 0, reconcile_fake
assert reconcile_fake["data"]["outboundWriteback"]["pendingOrFailedCodes"] == [outbound_code], reconcile_fake
assert sql(f"SELECT externalKey FROM hyc_sync_idempotency WHERE enterpriseId = 9001 AND bizType = 'SALE_OUTBOUND';") == "FAKE:" + outbound_code

st, cfg_real = save_cfg(adapterMode="REAL")
assert cfg_real["code"] == 200, cfg_real
st, wb_run1 = trigger("SALE_OUTBOUND")
assert st == 200 and wb_run1["code"] == 200, wb_run1
assert wb_run1["data"]["details"]["SALE_OUTBOUND"]["synced"] == 1, wb_run1
assert wm_outbound_push_count() == 1, "REAL write-back must reach HYC exactly once"

st, wb_run2 = trigger("SALE_OUTBOUND")
assert st == 200 and wb_run2["data"]["details"]["SALE_OUTBOUND"]["synced"] == 0
assert wb_run2["data"]["details"]["SALE_OUTBOUND"]["skipped"] == 1

# Back to FAKE: the simulated record is idempotent on its own and the real
# outbound is still reported as written back by the REAL run.
st, cfg_fake_again = save_cfg(adapterMode="FAKE")
assert cfg_fake_again["code"] == 200, cfg_fake_again
st, wb_fake_again = trigger("SALE_OUTBOUND")
assert wb_fake_again["data"]["details"]["SALE_OUTBOUND"]["synced"] == 0, wb_fake_again
assert wb_fake_again["data"]["details"]["SALE_OUTBOUND"]["skipped"] == 1, wb_fake_again
assert wm_outbound_push_count() == 1, "FAKE re-run must not push again"
st, cfg_real_again = save_cfg(adapterMode="REAL")
assert cfg_real_again["code"] == 200, cfg_real_again
wm_count = {"count": wm_outbound_push_count()}
assert wm_count["count"] == 1, f"Expected exactly 1 outbound push, got {wm_count}"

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
    "forwardMigrationFrom043e0cf": "UPGRADE_MIGRATION_PASSED",
    "nativeWarehouseCodeCollisionAllocated": sql("SELECT code FROM inventory WHERE enterpriseId = 9001 AND hycCode = 'HYC-WH01';"),
    "tombstoneRestore": {
        "goodsHyc004DeleteStatus": int(sql("SELECT deleteStatus FROM goods WHERE enterpriseId = 9001 AND hycCode = 'HYC-G004';")),
        "supplierHycS003DeleteStatus": int(sql("SELECT deleteStatus FROM supplier WHERE enterpriseId = 9001 AND hycCode = 'HYC-S003';")),
    },
    "mappingChangeRefreshesUnchangedOrder": True,
    "foreignTenantDepartmentRejected": True,
    "retryEnforcesSyncSwitches": True,
    "fakeWritebackIsolated": {
        "simulatedIdempotencyKey": "FAKE:" + outbound_code,
        "wireMockPushCountAfterFakeDrill": 0,
        "realWriteback": wb_run1["data"],
    },
    "orderDateNoonConvention": True,
}
with open(evidence_out, "w", encoding="utf-8") as f:
    json.dump(evidence, f, ensure_ascii=False, indent=2)
print("E2E_ACCEPTANCE_PASSED")
print(json.dumps(reconcile["data"], ensure_ascii=False, indent=2))
PY

echo "[8/8] Done. Evidence written to $EVIDENCE_OUT"
