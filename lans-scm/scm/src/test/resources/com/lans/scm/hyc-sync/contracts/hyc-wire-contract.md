# HYC sync wire and HTTP contract reference

This reference defines the outbound Chanjet HYC OpenAPI wire contracts locked by WireMock tests and the LANS HTTP API contracts consumed by `lans-scm-web`.

Cassette resource roots: runtime cassettes ship from `src/main/resources/com/lans/scm/hyc-sync/cassettes/` (classpath `com/lans/scm/hyc-sync/cassettes/`) inside the production JAR for the FAKE adapter. The negative contract cassette `error-invalid-goods.json` lives at `src/test/resources/com/lans/scm/hyc-sync/cassettes/error-invalid-goods.json` on the test classpath only and is excluded from the production JAR. The `cassettes/<file>` references below resolve against these roots.

## 1. HYC OpenAPI wire contracts

All HYC endpoints accept JSON `POST` requests and return a JSON envelope:

```json
{
	"code": "200",
	"message": "success",
	"data": {}
}
```

Every business endpoint requires these headers:

- `Content-Type: application/json`
- `Authorization: Bearer <openToken>`
- `X-Hyc-AppKey: <appKey>`
- `X-Hyc-BookId: <bookId>`

### 1.1 Acquire access token

- Endpoint: `POST /hyc/open/v2/auth/token`
- Request:

```json
{
	"appKey": "hyc-app-key-demo",
	"appSecret": "hyc-app-secret-demo",
	"bookId": "BOOK-9001"
}
```

- Response `data`: `openToken` (string, required), `expiresIn` (int seconds, positive).
- Cassette: `cassettes/auth-token.json`.

### 1.2 Query goods

- Endpoint: `POST /hyc/open/v2/goods/query`
- Request: `{ "bookId", "pageIndex", "pageSize", "modifiedSince" }`
- Response `data`: `{ "pageIndex", "pageSize", "totalCount", "hasMore", "list": [...] }`
- Item fields: `inventoryCode` (required), `inventoryName` (required), `specification`, `barCode`, `unitName` (required), `categoryName`, `usages` (string array of HYC usage names such as `销售`, `采购`, `自制`, `耗用`), `taxRate`, `status` (`ENABLED` or `DISABLED`), `updatedAt`.
- Cassettes: `cassettes/goods-page1.json`, `cassettes/goods-page2.json`, `cassettes/error-invalid-goods.json`.

### 1.3 Query suppliers

- Endpoint: `POST /hyc/open/v2/suppliers/query`
- Request: `{ "bookId", "pageIndex", "pageSize", "modifiedSince" }`
- Item fields: `supplierCode` (required), `supplierName` (required), `supplierClass` (required), `linkman`, `mobile`, `address`, `status` (`ENABLED` or `DISABLED`), `updatedAt`.
- Cassette: `cassettes/suppliers-page1.json`.

### 1.4 Query warehouses

- Endpoint: `POST /hyc/open/v2/warehouses/query`
- Request: `{ "bookId", "pageIndex", "pageSize", "modifiedSince" }`
- Item fields: `warehouseCode` (required), `warehouseName` (required), `warehouseClass` (required), `linkman`, `mobile`, `status` (`ENABLED` or `DISABLED`), `updatedAt`.
- Cassette: `cassettes/warehouses-page1.json`.

### 1.5 Query customers

- Endpoint: `POST /hyc/open/v2/customers/query`
- Request: `{ "bookId", "pageIndex", "pageSize", "modifiedSince" }`
- Item fields: `customerCode` (required), `customerName` (required), `customerClass`, `linkman`, `mobile`, `address`, `remark`, `status` (`ENABLED` or `DISABLED`), `updatedAt`.
- Cassette: `cassettes/customers-page1.json`.

### 1.6 Query sales orders

- Endpoint: `POST /hyc/open/v2/sale-orders/query`
- Request: `{ "bookId", "pageIndex", "pageSize", "modifiedSince" }`
- Item fields: `orderId` (required), `orderCode` (required), `orderStatus` (required), `customerCode` (required), `warehouseCode` (required), `orderDate` (`yyyy-MM-dd`, required), `deliveryDate` (`yyyy-MM-dd`), `remark`, `updatedAt`, `details` (non-empty array).
- Detail fields: `lineNo`, `inventoryCode` (required), `unitName` (required), `quantity` (decimal > 0, required), `unitPrice` (decimal >= 0, required), `amount` (decimal >= 0, required).
- Cassette: `cassettes/sale-orders-page1.json`.

### 1.7 Write back sales outbound delivery

- Endpoint: `POST /hyc/open/v2/sale-outbounds/create`
- Request:

```json
{
	"bookId": "BOOK-9001",
	"idempotencyKey": "IO-20261218100001",
	"lansOutboundCode": "IO-20261218100001",
	"lansSaleOrderCode": "HYC-SO-20261218-001",
	"hycOrderId": "HYC-ORD-1001",
	"hycOrderCode": "HYC-SO-20261218-001",
	"customerCode": "HYC-C001",
	"billDate": "2026-12-18",
	"details": [
		{
			"inventoryCode": "HYC-G001",
			"warehouseCode": "HYC-WH01",
			"unitName": "件",
			"quantity": 10,
			"unitPrice": 120.00,
			"amount": 1200.00
		}
	]
}
```

- Response `data`: `hycBillId` (string, required), `hycBillNo` (string, required), `duplicate` (boolean).
- Cassette: `cassettes/sale-outbound-create-ok.json`.

## 2. LANS backend admin and query HTTP contracts

All endpoints under `/hyc/**` require a valid JWT with `role_sys` or `role_qygly` and scope strictly to `LansTools.getEnterPriseId()`. All responses use `com.lans.scm.util.Result` (`{ code: 200, data, msg }`).

| Method and path | Purpose | Request payload or params | Response `data` |
| --- | --- | --- | --- |
| `GET /hyc/config/get` | Read tenant config | None | Config view with `appSecretMasked` and `hasAppSecret` (never plaintext secret) |
| `POST /hyc/config/save` | Save tenant config | Config payload; blank or masked `appSecret` retains stored ciphertext | Saved masked config view |
| `POST /hyc/config/test` | Test HYC connectivity | Optional unsaved connection override or empty `{}` to use saved config | `{ ok, latencyMs, message, adapterMode }` |
| `GET /hyc/mapping/list` | List field mappings | Optional `mappingType` | Array of `HycFieldMapping` rows |
| `POST /hyc/mapping/save` | Upsert field mapping | `{ id?, mappingType, hycKey, lansValue, lansLabel?, isDefault, enabled, remark? }` | Saved `HycFieldMapping` |
| `POST /hyc/mapping/delete` | Delete field mapping | `{ id }` | `true` |
| `POST /hyc/sync/trigger` | Manual sync execution | `{ scope: "ALL"\|"MASTER"\|"GOODS"\|"SUPPLIER"\|"WAREHOUSE"\|"CUSTOMER"\|"SALE_ORDER"\|"SALE_OUTBOUND", fullSync?: boolean }` | Summary map with synced/skipped/failed counts per scope |
| `POST /hyc/sync/retry` | Retry one failed item | `{ logId }` or `{ bizType, externalKey }` | Single retry result |
| `GET /hyc/log/list` | Paginated sync logs | `currentPage`, `pageSize`, optional `syncType`, `status`, `bizKey` | MyBatis-Plus `Page<HycSyncLog>` (`records`, `total`, `size`) |
| `GET /hyc/reconcile` | HYC vs LANS diff report | None | `{ balanced, checkedAt, enterpriseId, entities: [...], outboundWriteback: {...} }` |
| `GET /sale/list` | Existing sales order list | Existing params plus optional `orderSource` (`INTERNAL`, `EXTERNAL`, `CHANJET_SYNC`) | Existing `Page<OrdersSale>` with `orderSource`, `hycOrderId`, `hycOrderCode` |
