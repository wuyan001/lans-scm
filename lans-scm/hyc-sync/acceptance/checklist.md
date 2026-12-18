# HYC sync acceptance checklist

## 1. Repository and architecture hygiene

- [ ] `/docs/` is listed in `.gitignore` and remains untracked by git.
- [ ] DDL (`lans-scm/hyc-sync/ddl/`), wire contracts (`lans-scm/hyc-sync/contracts/`), cassettes (`lans-scm/hyc-sync/cassettes/`), approval baselines (`lans-scm/hyc-sync/approvals/`), and this checklist are committed as tracked engineering assets.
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

## 4. Web UI verification

- [ ] `lans-scm-web` sales order list displays the `订单来源` column (`内部`, `外部`, `畅捷通同步`) and filters by `orderSource`.
- [ ] `lans-scm-web` `好业财同步配置` page supports connection/switches/cron save, connection test, manual trigger, mapping CRUD, log viewing with single-item retry, and reconciliation diff display.
- [ ] `pnpm typecheck` and `pnpm build` succeed in `lans-scm-web`.
