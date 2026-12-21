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
PEER_PORT="${PEER_PORT:-13001}"

TMP_DIR="$(mktemp -d /tmp/hyc-e2e-XXXXXX)"
MYSQL_DATA="$TMP_DIR/mysql-data"
MYSQL_SOCK="$TMP_DIR/mysql.sock"
MYSQL_PID=""
WIREMOCK_PID=""
APP_PID=""
PEER_PID=""

cleanup() {
  set +e
  [ -n "$PEER_PID" ] && kill "$PEER_PID" 2>/dev/null && wait "$PEER_PID" 2>/dev/null
  [ -n "$APP_PID" ] && kill "$APP_PID" 2>/dev/null && wait "$APP_PID" 2>/dev/null
  [ -n "$WIREMOCK_PID" ] && kill "$WIREMOCK_PID" 2>/dev/null && wait "$WIREMOCK_PID" 2>/dev/null
  if [ -n "$MYSQL_PID" ]; then
    "$MYSQL_HOME/bin/mysqladmin" --socket="$MYSQL_SOCK" -u root shutdown 2>/dev/null || kill "$MYSQL_PID" 2>/dev/null
    wait "$MYSQL_PID" 2>/dev/null
  fi
  if [ -f "$TMP_DIR/app.log" ]; then
    cat "$TMP_DIR/app.log" "$TMP_DIR/peer.log" > "$(dirname "$EVIDENCE_OUT")/hyc-app.log"
  fi
  rm -rf "$TMP_DIR"
}
trap cleanup EXIT

export JAVA_HOME
export PATH="$JAVA_HOME/bin:$MYSQL_HOME/bin:$PATH"

echo "[1/8] Building executable Spring Boot JAR..."
"$MVN_BIN" -f "$SCM_DIR/pom.xml" package -Dmaven.test.skip=true -q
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
for pass in 1 2; do
  for migration in "$HYC_DIR"/ddl/0[1-6]_*.sql; do
    "${MYSQL_CLI[@]}" lans_scm_e2e < "$migration"
  done
done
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
INSERT INTO hyc_sync_config (enterpriseId,baseUrl,bookId,appKey,appSecretEncrypted,syncSaleOutbound)
VALUES (9001,'https://openapi.chanjet.com','9001','legacy','enc:v1:fixture',1);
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
  for migration in "$HYC_DIR"/ddl/0[4-6]_*.sql; do
    "${MYSQL_CLI[@]}" "$UPGRADE_DB" < "$migration"
  done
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
expect_equal "legacy credentials preserved and writes disabled" "enc:v1:fixture/0" "$(upgrade_scalar "SELECT CONCAT(appSecretEncrypted,'/',syncSaleOutbound) FROM hyc_sync_config")"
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

mkdir -p "$TMP_DIR/check"
echo "chanjet-ok" > "$TMP_DIR/check/CHANJET_CHECK_e2e.txt"
echo "[6/8] Starting real Spring Boot ScmApplication on http://127.0.0.1:$APP_PORT..."
start_app() {
  exec java -jar "$APP_JAR" \
  --server.port="$1" \
  --server.ssl.enabled=false --server.address=127.0.0.1 --hyc.sync.real.allow-test-base-url=true --hyc.sync.callback.check-file-dir="$TMP_DIR/check" \
  --spring.datasource.url="jdbc:mysql://127.0.0.1:$MYSQL_PORT/lans_scm_e2e?characterEncoding=utf-8&allowMultiQueries=true&useSSL=false&allowPublicKeyRetrieval=true" \
  --spring.datasource.username=root \
  --spring.datasource.password="" \
  --hyc.sync.secret.master-key="e2e-local-acceptance-master-key-2026" \
  --hyc.sync.scheduler.initial-delay-ms=600000 \
  > "$2" 2>&1
}
start_app "$PEER_PORT" "$TMP_DIR/peer.log" &
PEER_PID=$!
start_app "$APP_PORT" "$TMP_DIR/app.log" &
APP_PID=$!

for port in "$PEER_PORT" "$APP_PORT"; do
for _ in $(seq 1 60); do
  if curl -s -o /dev/null -w "%{http_code}" "http://127.0.0.1:$port/hyc/config/get" | grep -qE "200|401|403"; then
    break
  fi
  sleep 0.5
done
done
kill -0 "$APP_PID" "$PEER_PID"

echo "[7/8] Running real-HTTP E2E acceptance suite (sync, MRP, outbound, write-back, reconcile, tenant isolation)..."
mkdir -p "$(dirname "$EVIDENCE_OUT")"
python3 "$HYC_DIR/acceptance/chanjet_e2e.py" "http://127.0.0.1:$APP_PORT" "http://127.0.0.1:$WIREMOCK_PORT" "$MYSQL_HOME/bin/mysql" "$MYSQL_SOCK" "$EVIDENCE_OUT" "$CASSETTE_DIR" "$TMP_DIR/app.log" "$APP_JAR" "http://127.0.0.1:$PEER_PORT" "$PEER_PID"
wait "$PEER_PID" 2>/dev/null || true
PEER_PID=""

echo "[8/8] Done. Evidence written to $EVIDENCE_OUT"
