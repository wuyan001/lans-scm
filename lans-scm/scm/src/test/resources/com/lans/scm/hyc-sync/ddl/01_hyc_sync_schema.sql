-- HYC (Chanjet) sync schema for LANS SCM
-- 1) Minimal additive columns on existing LANS tables (no parallel business tables)
-- 2) Auxiliary hyc_* tables for config, field mapping, idempotency, and audit logs

-- Minimal additive columns on existing LANS tables
DELIMITER $$

DROP PROCEDURE IF EXISTS hyc_add_column_if_missing$$
CREATE PROCEDURE hyc_add_column_if_missing(IN p_table VARCHAR(64), IN p_column VARCHAR(64), IN p_definition TEXT)
BEGIN
  IF NOT EXISTS (
    SELECT 1 FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = p_table AND COLUMN_NAME = p_column
  ) THEN
    SET @hyc_ddl = CONCAT('ALTER TABLE `', p_table, '` ADD COLUMN `', p_column, '` ', p_definition);
    PREPARE hyc_stmt FROM @hyc_ddl;
    EXECUTE hyc_stmt;
    DEALLOCATE PREPARE hyc_stmt;
  END IF;
END$$

DROP PROCEDURE IF EXISTS hyc_add_key_if_missing$$
CREATE PROCEDURE hyc_add_key_if_missing(
  IN p_table VARCHAR(64), IN p_key VARCHAR(64), IN p_columns TEXT, IN p_unique TINYINT
)
BEGIN
  IF NOT EXISTS (
    SELECT 1 FROM information_schema.STATISTICS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = p_table AND INDEX_NAME = p_key
  ) THEN
    SET @hyc_ddl = CONCAT(
      'ALTER TABLE `', p_table, '` ADD ', IF(p_unique = 1, 'UNIQUE ', ''), 'KEY `', p_key, '` (', p_columns, ')'
    );
    PREPARE hyc_stmt FROM @hyc_ddl;
    EXECUTE hyc_stmt;
    DEALLOCATE PREPARE hyc_stmt;
  END IF;
END$$

DELIMITER ;
CALL hyc_add_column_if_missing('orders_sale','orderSource','VARCHAR(32) NOT NULL DEFAULT ''INTERNAL'' COMMENT ''Order source: INTERNAL, EXTERNAL, CHANJET_SYNC''');
CALL hyc_add_column_if_missing('orders_sale','hycOrderId','VARCHAR(64) NULL COMMENT ''HYC sales order ID''');
CALL hyc_add_column_if_missing('orders_sale','hycOrderCode','VARCHAR(64) NULL COMMENT ''HYC sales order code''');
CALL hyc_add_key_if_missing('orders_sale','uk_orders_sale_ent_hyc_code','enterpriseId, hycOrderCode',1);
CALL hyc_add_key_if_missing('orders_sale','idx_orders_sale_ent_source','enterpriseId, orderSource',0);
CALL hyc_add_column_if_missing('inventory','code','VARCHAR(64) NULL COMMENT ''Warehouse business or HYC external code''');
CALL hyc_add_column_if_missing('inventory','status','TINYINT NOT NULL DEFAULT 1 COMMENT ''Status: 1 enabled, 0 disabled''');
CALL hyc_add_column_if_missing('inventory','hycCode','VARCHAR(64) NULL COMMENT ''HYC external business code''');
CALL hyc_add_key_if_missing('inventory','uk_inventory_ent_code','enterpriseId, code',1);
CALL hyc_add_key_if_missing('inventory','uk_inventory_ent_hyc_code','enterpriseId, hycCode',1);
CALL hyc_add_column_if_missing('customer','status','TINYINT NOT NULL DEFAULT 1 COMMENT ''Status: 1 enabled, 0 disabled''');
CALL hyc_add_column_if_missing('customer','hycCode','VARCHAR(64) NULL COMMENT ''HYC external business code''');
CALL hyc_add_key_if_missing('customer','uk_customer_ent_hyc_code','enterpriseId, hycCode',1);
CALL hyc_add_column_if_missing('goods','hycCode','VARCHAR(64) NULL COMMENT ''HYC external business code''');
CALL hyc_add_key_if_missing('goods','uk_goods_ent_hyc_code','enterpriseId, hycCode',1);
CALL hyc_add_column_if_missing('supplier','hycCode','VARCHAR(64) NULL COMMENT ''HYC external business code''');
CALL hyc_add_key_if_missing('supplier','uk_supplier_ent_hyc_code','enterpriseId, hycCode',1);
CALL hyc_add_column_if_missing('order_item_sale','hycOrderDetailId','VARCHAR(64) NULL');
DROP PROCEDURE hyc_add_column_if_missing;
DROP PROCEDURE hyc_add_key_if_missing;

-- Auxiliary configuration table (one row per enterprise tenant)
CREATE TABLE IF NOT EXISTS hyc_sync_config (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  enterpriseId INT NOT NULL,
  baseUrl VARCHAR(255) NOT NULL,
  bookId VARCHAR(64) NOT NULL,
  appKey VARCHAR(128) NOT NULL,
  appSecretEncrypted TEXT NOT NULL,
  tokenMode VARCHAR(16) NOT NULL DEFAULT 'AUTO',
  certificateEncrypted TEXT NULL,
  encryptKeyEncrypted TEXT NULL,
  openTokenEncrypted TEXT NULL,
  credentialVersion BIGINT NOT NULL DEFAULT 0,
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
  syncSaleOutbound TINYINT(1) NOT NULL DEFAULT 0,
  outboundEnabledFrom DATETIME NULL,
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
  claimToken VARCHAR(96) NULL,
  claimUntil DATETIME(3) NULL,
  requestPayload MEDIUMTEXT NULL,
  hycBillId VARCHAR(128) NULL,
  targetBookId VARCHAR(64) NULL,
  sentAt DATETIME(3) NULL,
  verifiedAt DATETIME(3) NULL,
  verifiedBy VARCHAR(128) NULL,
  payloadHash VARCHAR(64) NULL,
  status VARCHAR(32) NOT NULL COMMENT 'PROCESSING, SENDING, VERIFY_REQUIRED, SUCCESS, FAILED, SKIPPED',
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

CREATE TABLE IF NOT EXISTS hyc_auth_state (
  enterpriseId INT PRIMARY KEY,
  appKey VARCHAR(128) COLLATE utf8mb4_bin NOT NULL,
  credentialVersion BIGINT NOT NULL DEFAULT 0,
  orgId VARCHAR(128), userId VARCHAR(128),
  UNIQUE KEY uk_hyc_auth_identity (appKey, orgId, userId),
  appTicketEncrypted TEXT, ticketAt DATETIME(3), ticketMessageId VARCHAR(128) COLLATE utf8mb4_bin,
  accessTokenEncrypted TEXT, accessUntil DATETIME(3),
  refreshTokenEncrypted TEXT, refreshUntil DATETIME(3),
  tokenVersion BIGINT NOT NULL DEFAULT 0,
  lockOwner VARCHAR(96), lockUntil DATETIME(3),
  lastErrorCode VARCHAR(64), lastErrorAt DATETIME,
  createTime DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updateTime DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
