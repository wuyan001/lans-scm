# HYC sync acceptance checklist

## 1. Repository and architecture hygiene

- [ ] `/docs/` is listed in `.gitignore` and remains untracked by git.
- [ ] Runtime cassettes (`lans-scm/scm/src/main/resources/com/lans/scm/hyc-sync/cassettes/`), and test-only assets (DDL, wire contracts, the negative contract cassette, approval baselines, and this checklist under `lans-scm/scm/src/test/resources/com/lans/scm/hyc-sync/{ddl,contracts,cassettes,approvals,acceptance}/`) are committed as tracked engineering assets.
- [ ] All HYC sync logic lives under `com.lans.scm.hycsync` with no edits to existing LANS MRP, procurement, production, stock, or outbound business logic.
- [ ] Master data writes go exclusively into existing `goods`, `supplier`, `inventory`, and `customer` tables with no parallel business master tables.

## 2. Offline contracts and mapping approvals

- [ ] `HycClient` is defined as a port with `RealHttpHycClient` and `FakeCassetteHycClient` adapters.
- [ ] `HycWireMockContractTest` locks every HYC endpoint (auth, goods pagination, suppliers, warehouses, customers, sales orders, outbound write-back, and malformed-payload boundary rejection) over real HTTP against WireMock serving recorded cassettes.
- [ ] `HycMappingApprovalTest` verifies deterministic mapping outputs against checked-in `.approved.json` baselines for goods usage, supplier class, warehouse org, customer, sales order, and outbound write-back payloads.

## 3. Real-process local end-to-end verification

- [ ] Local Spring Boot process boots against a real MySQL 8 database with isolated test tenant (`enterpriseId = 9001`) and real WireMock HTTP server.
- [ ] Admin config save encrypts `appSecret` in `hyc_sync_config` and returns only a masked value from `GET /hyc/config/get`.
- [ ] `POST /hyc/config/test` succeeds against WireMock.
- [ ] Master data sync writes all four domains into existing LANS tables, maps usages/classes/orgs correctly, handles deactivation without physical delete, and is idempotent on re-run.
- [ ] Sales order sync writes eligible `AUDITED` orders into `orders_sale` with `orderSource = 'CHANJET_SYNC'`, skips ineligible `DRAFT` orders, appears in `GET /sale/list?orderSource=CHANJET_SYNC`, and rejects overwrite after MRP starts.
- [ ] Synced sales order completes real LANS downstream MRP generation and sales outbound creation (`POST /sale/mrp/generateMrpOrder` and `POST /sale/mrp/generateInvOutOrder`).
- [ ] Outbound write-back pushes the completed outbound to WireMock with LANS outbound code idempotency and does not double-push on re-run.
- [ ] `GET /hyc/reconcile` returns `balanced: true` with zero missing records and zero field mismatches.
- [ ] A simulated (FAKE) outbound write-back keeps its own `FAKE:` idempotency namespace: it never reaches HYC, is never reported as written back, and a later REAL run still pushes the outbound exactly once.
- [ ] A native warehouse that already owns the HYC warehouse code does not break warehouse sync (a collision-free local `code` is allocated and kept; `hycCode` always stores the HYC code).
- [ ] A logically deleted goods/supplier row is revived by a re-sync instead of failing on the unique `(enterpriseId, hycCode)` key.
- [ ] `GOODS_USAGE` targets are real `MaterialTypes` codes (comma-separated allowed) and `SUPPLIER_CLASS` targets are exactly one `SupplierType` code; validator and mapper share one parser.
- [ ] `POST /hyc/sync/retry` honours the global and per-domain switches (`SYNC_DISABLED`, `SYNC_SCOPE_DISABLED`) before any HYC access.
- [ ] An unchanged upstream sales order is refreshed when its effective mapping result or warehouse department changes, and by a full sync or an explicit retry; downstream-locked orders are never rewritten.
- [ ] An order whose warehouse points at a missing, deleted or foreign-tenant department is rejected (`INVALID_WAREHOUSE_DEPT`) and keeps its last persisted values.
- [ ] An imported order dated D appears in the `/sale/list` query for D only (not for D-1 or D+1).
- [ ] `03_hyc_external_code_migration.sql` upgrades a database created from the `043e0cf` schema idempotently, backfills `hycCode` from same-tenant SUCCESS idempotency records, reports ambiguous/conflicting associations, and refuses to add unique keys while duplicates exist.

## 4. Web UI verification

- [ ] `lans-scm-web` sales order list displays the `订单来源` column (`内部`, `外部`, `畅捷通同步`) and filters by `orderSource`.
- [ ] `lans-scm-web` `好业财同步配置` page supports connection/switches/cron save, connection test, manual trigger, mapping CRUD, log viewing with single-item retry, and reconciliation diff display.
- [ ] `pnpm typecheck` and `pnpm build` succeed in `lans-scm-web`.
