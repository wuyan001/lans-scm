-- HYC (Chanjet) sync schema for LANS SCM
-- 1) Minimal additive columns on existing LANS tables (no parallel business tables)
-- 2) Auxiliary hyc_* tables for config, field mapping, idempotency, and audit logs

-- Minimal additive columns on existing LANS tables
ALTER TABLE orders_sale
  ADD COLUMN orderSource VARCHAR(32) NOT NULL DEFAULT 'INTERNAL' COMMENT 'Order source: INTERNAL, EXTERNAL, CHANJET_SYNC',
  ADD COLUMN hycOrderId VARCHAR(64) NULL COMMENT 'HYC sales order ID',
  ADD COLUMN hycOrderCode VARCHAR(64) NULL COMMENT 'HYC sales order code',
  ADD UNIQUE KEY uk_orders_sale_ent_hyc_code (enterpriseId, hycOrderCode),
  ADD KEY idx_orders_sale_ent_source (enterpriseId, orderSource);

ALTER TABLE inventory
  ADD COLUMN code VARCHAR(64) NULL COMMENT 'Warehouse business or HYC external code',
  ADD COLUMN status TINYINT NOT NULL DEFAULT 1 COMMENT 'Status: 1 enabled, 0 disabled',
  ADD COLUMN hycCode VARCHAR(64) NULL COMMENT 'HYC external business code',
  ADD UNIQUE KEY uk_inventory_ent_code (enterpriseId, code),
  ADD UNIQUE KEY uk_inventory_ent_hyc_code (enterpriseId, hycCode);

ALTER TABLE customer
  ADD COLUMN status TINYINT NOT NULL DEFAULT 1 COMMENT 'Status: 1 enabled, 0 disabled',
  ADD COLUMN hycCode VARCHAR(64) NULL COMMENT 'HYC external business code',
  ADD UNIQUE KEY uk_customer_ent_hyc_code (enterpriseId, hycCode);

ALTER TABLE goods
  ADD COLUMN hycCode VARCHAR(64) NULL COMMENT 'HYC external business code',
  ADD UNIQUE KEY uk_goods_ent_hyc_code (enterpriseId, hycCode);

ALTER TABLE supplier
  ADD COLUMN hycCode VARCHAR(64) NULL COMMENT 'HYC external business code',
  ADD UNIQUE KEY uk_supplier_ent_hyc_code (enterpriseId, hycCode);

-- Auxiliary configuration table (one row per enterprise tenant)
CREATE TABLE IF NOT EXISTS hyc_sync_config (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  enterpriseId INT NOT NULL,
  baseUrl VARCHAR(255) NOT NULL,
  bookId VARCHAR(64) NOT NULL,
  appKey VARCHAR(128) NOT NULL,
  appSecretEncrypted VARCHAR(512) NOT NULL,
  adapterMode VARCHAR(16) NOT NULL DEFAULT 'REAL' COMMENT 'REAL or FAKE',
  protocol VARCHAR(16) NOT NULL DEFAULT 'HTTPS',
  timeoutMs INT NOT NULL DEFAULT 10000,
  maxRetries INT NOT NULL DEFAULT 3,
  enabled TINYINT(1) NOT NULL DEFAULT 0,
  syncGoods TINYINT(1) NOT NULL DEFAULT 1,
  syncSupplier TINYINT(1) NOT NULL DEFAULT 1,
  syncWarehouse TINYINT(1) NOT NULL DEFAULT 1,
  syncCustomer TINYINT(1) NOT NULL DEFAULT 1,
  syncSaleOrder TINYINT(1) NOT NULL DEFAULT 1,
  syncSaleOutbound TINYINT(1) NOT NULL DEFAULT 1,
  masterCron VARCHAR(64) NOT NULL DEFAULT '0 */30 * * * ?',
  orderCron VARCHAR(64) NOT NULL DEFAULT '0 */5 * * * ?',
  outboundCron VARCHAR(64) NOT NULL DEFAULT '0 */2 * * * ?',
  lastGoodsSyncAt DATETIME NULL,
  lastSupplierSyncAt DATETIME NULL,
  lastWarehouseSyncAt DATETIME NULL,
  lastCustomerSyncAt DATETIME NULL,
  lastOrderSyncAt DATETIME NULL,
  lastOutboundSyncAt DATETIME NULL,
  createTime DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updateTime DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  createBy VARCHAR(64) NULL,
  updateBy VARCHAR(64) NULL,
  UNIQUE KEY uk_hyc_config_ent (enterpriseId)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='HYC sync tenant configuration';

-- Auxiliary configurable mapping table
CREATE TABLE IF NOT EXISTS hyc_field_mapping (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  enterpriseId INT NOT NULL,
  mappingType VARCHAR(32) NOT NULL COMMENT 'GOODS_USAGE, SUPPLIER_CLASS, WAREHOUSE_CLASS, UNIT, ORDER_STATUS',
  hycKey VARCHAR(128) NOT NULL,
  lansValue VARCHAR(128) NOT NULL,
  lansLabel VARCHAR(128) NULL,
  isDefault TINYINT(1) NOT NULL DEFAULT 0,
  enabled TINYINT(1) NOT NULL DEFAULT 1,
  remark VARCHAR(255) NULL,
  createTime DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updateTime DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  UNIQUE KEY uk_hyc_mapping_ent_type_key (enterpriseId, mappingType, hycKey),
  KEY idx_hyc_mapping_ent_type (enterpriseId, mappingType)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='HYC to LANS field mapping rules';

-- Auxiliary idempotency and key correlation table (no business master data)
CREATE TABLE IF NOT EXISTS hyc_sync_idempotency (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  enterpriseId INT NOT NULL,
  bizType VARCHAR(32) NOT NULL COMMENT 'GOODS, SUPPLIER, WAREHOUSE, CUSTOMER, SALE_ORDER, SALE_OUTBOUND',
  externalKey VARCHAR(128) NOT NULL,
  lansId BIGINT NULL,
  hycBillNo VARCHAR(128) NULL,
  payloadHash VARCHAR(64) NULL,
  status VARCHAR(32) NOT NULL COMMENT 'PROCESSING, SUCCESS, FAILED, SKIPPED',
  retryCount INT NOT NULL DEFAULT 0,
  lastError VARCHAR(1000) NULL,
  createTime DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updateTime DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  UNIQUE KEY uk_hyc_idem_ent_type_key (enterpriseId, bizType, externalKey),
  KEY idx_hyc_idem_ent_status (enterpriseId, bizType, status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='HYC sync idempotency and external key state';

-- Auxiliary sync execution and retry log table
CREATE TABLE IF NOT EXISTS hyc_sync_log (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  enterpriseId INT NOT NULL,
  syncType VARCHAR(32) NOT NULL,
  direction VARCHAR(16) NOT NULL COMMENT 'HYC_TO_LANS or LANS_TO_HYC',
  bizKey VARCHAR(128) NULL,
  status VARCHAR(32) NOT NULL COMMENT 'SUCCESS, FAILED, SKIPPED',
  retryCount INT NOT NULL DEFAULT 0,
  requestPayload TEXT NULL,
  responsePayload TEXT NULL,
  errorMessage VARCHAR(1000) NULL,
  durationMs BIGINT NOT NULL DEFAULT 0,
  createTime DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  KEY idx_hyc_log_ent_time (enterpriseId, createTime),
  KEY idx_hyc_log_ent_type_status (enterpriseId, syncType, status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='HYC sync execution audit logs';
