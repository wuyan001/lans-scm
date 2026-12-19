-- HYC (Chanjet) sync: forward migration for installations created from the
-- 043e0cf schema (before the hycCode external identity existed).
--
-- 1) Adds the columns and keys that the current 01_hyc_sync_schema.sql creates,
--    each one only if it is missing, so the script is safe to re-run.
-- 2) Backfills goods/supplier/inventory/customer.hycCode from validated,
--    tenant-scoped correlations in hyc_sync_idempotency:
--      - only SUCCESS records of the same tenant that point at the row (lansId);
--      - a lansId linked to more than one external key is ambiguous and is skipped;
--      - a row is never given a code another row of the tenant already carries;
--      - simulated write-back records ("FAKE:" keys) are never used.
-- 3) Refuses to create the unique keys while duplicates would exist.
--
-- Fresh installations: 01_hyc_sync_schema.sql already contains everything, so
-- running this script afterwards is a harmless no-op.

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

-- Fails (SQLSTATE 45000) when two rows of one tenant already share a hycCode.
DROP PROCEDURE IF EXISTS hyc_assert_hyc_code_unique$$
CREATE PROCEDURE hyc_assert_hyc_code_unique(IN p_table VARCHAR(64))
BEGIN
  SET @hyc_sql = CONCAT(
    'SELECT COUNT(*) INTO @hyc_dup_groups FROM (SELECT enterpriseId, hycCode FROM `', p_table,
    '` WHERE hycCode IS NOT NULL GROUP BY enterpriseId, hycCode HAVING COUNT(*) > 1) d'
  );
  PREPARE hyc_stmt FROM @hyc_sql;
  EXECUTE hyc_stmt;
  DEALLOCATE PREPARE hyc_stmt;
  IF @hyc_dup_groups > 0 THEN
    SET @hyc_msg = CONCAT('hycCode migration: ', @hyc_dup_groups,
      ' duplicate (enterpriseId, hycCode) group(s) in `', p_table, '`; resolve them before adding the unique key');
    SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = @hyc_msg, MYSQL_ERRNO = 1064;
  END IF;
END$$

DROP PROCEDURE IF EXISTS hyc_backfill_hyc_code$$
CREATE PROCEDURE hyc_backfill_hyc_code(IN p_table VARCHAR(64), IN p_biz_type VARCHAR(32))
BEGIN
  -- Codes already bound in this tenant must not be assigned to a second row.
  DROP TEMPORARY TABLE IF EXISTS hyc_mig_bound_codes;
  CREATE TEMPORARY TABLE hyc_mig_bound_codes (enterpriseId INT NOT NULL, hycCode VARCHAR(64) NOT NULL)
    ENGINE = MEMORY;
  SET @hyc_sql = CONCAT(
    'INSERT INTO hyc_mig_bound_codes SELECT DISTINCT enterpriseId, hycCode FROM `', p_table,
    '` WHERE hycCode IS NOT NULL'
  );
  PREPARE hyc_stmt FROM @hyc_sql;
  EXECUTE hyc_stmt;
  DEALLOCATE PREPARE hyc_stmt;

  SET @hyc_sql = CONCAT(
    'UPDATE `', p_table, '` t ',
    'JOIN (',
    '  SELECT i.enterpriseId, i.lansId, MIN(i.externalKey) AS externalKey',
    '  FROM hyc_sync_idempotency i',
    '  WHERE i.bizType = ? AND i.status = ''SUCCESS'' AND i.lansId IS NOT NULL',
    '    AND i.externalKey NOT LIKE ''FAKE:%''',
    '  GROUP BY i.enterpriseId, i.lansId',
    '  HAVING COUNT(DISTINCT i.externalKey) = 1',
    ') k ON k.lansId = t.id AND k.enterpriseId = t.enterpriseId ',
    'LEFT JOIN hyc_mig_bound_codes b ON b.enterpriseId = k.enterpriseId AND b.hycCode = k.externalKey ',
    'SET t.hycCode = k.externalKey ',
    'WHERE t.hycCode IS NULL AND b.hycCode IS NULL'
  );
  PREPARE hyc_stmt FROM @hyc_sql;
  SET @hyc_biz_type = p_biz_type;
  EXECUTE hyc_stmt USING @hyc_biz_type;
  DEALLOCATE PREPARE hyc_stmt;

  DROP TEMPORARY TABLE IF EXISTS hyc_mig_bound_codes;
END$$

DELIMITER ;

-- 1) Additive columns ---------------------------------------------------------

CALL hyc_add_column_if_missing('orders_sale', 'orderSource',
  'VARCHAR(32) NOT NULL DEFAULT ''INTERNAL'' COMMENT ''Order source: INTERNAL, EXTERNAL, CHANJET_SYNC''');
CALL hyc_add_column_if_missing('orders_sale', 'hycOrderId', 'VARCHAR(64) NULL COMMENT ''HYC sales order ID''');
CALL hyc_add_column_if_missing('orders_sale', 'hycOrderCode', 'VARCHAR(64) NULL COMMENT ''HYC sales order code''');

CALL hyc_add_column_if_missing('inventory', 'code', 'VARCHAR(64) NULL COMMENT ''Warehouse business or HYC external code''');
CALL hyc_add_column_if_missing('inventory', 'status', 'TINYINT NOT NULL DEFAULT 1 COMMENT ''Status: 1 enabled, 0 disabled''');
CALL hyc_add_column_if_missing('inventory', 'hycCode', 'VARCHAR(64) NULL COMMENT ''HYC external business code''');

CALL hyc_add_column_if_missing('customer', 'status', 'TINYINT NOT NULL DEFAULT 1 COMMENT ''Status: 1 enabled, 0 disabled''');
CALL hyc_add_column_if_missing('customer', 'hycCode', 'VARCHAR(64) NULL COMMENT ''HYC external business code''');

CALL hyc_add_column_if_missing('goods', 'hycCode', 'VARCHAR(64) NULL COMMENT ''HYC external business code''');
CALL hyc_add_column_if_missing('supplier', 'hycCode', 'VARCHAR(64) NULL COMMENT ''HYC external business code''');

-- 2) Tenant-scoped backfill from validated idempotency correlations ------------

CALL hyc_backfill_hyc_code('goods', 'GOODS');
CALL hyc_backfill_hyc_code('supplier', 'SUPPLIER');
CALL hyc_backfill_hyc_code('inventory', 'WAREHOUSE');
CALL hyc_backfill_hyc_code('customer', 'CUSTOMER');

-- 3) Keys, only after uniqueness is proven -------------------------------------

CALL hyc_assert_hyc_code_unique('goods');
CALL hyc_assert_hyc_code_unique('supplier');
CALL hyc_assert_hyc_code_unique('inventory');
CALL hyc_assert_hyc_code_unique('customer');

CALL hyc_add_key_if_missing('orders_sale', 'uk_orders_sale_ent_hyc_code', 'enterpriseId, hycOrderCode', 1);
CALL hyc_add_key_if_missing('orders_sale', 'idx_orders_sale_ent_source', 'enterpriseId, orderSource', 0);
CALL hyc_add_key_if_missing('inventory', 'uk_inventory_ent_code', 'enterpriseId, code', 1);
CALL hyc_add_key_if_missing('inventory', 'uk_inventory_ent_hyc_code', 'enterpriseId, hycCode', 1);
CALL hyc_add_key_if_missing('customer', 'uk_customer_ent_hyc_code', 'enterpriseId, hycCode', 1);
CALL hyc_add_key_if_missing('goods', 'uk_goods_ent_hyc_code', 'enterpriseId, hycCode', 1);
CALL hyc_add_key_if_missing('supplier', 'uk_supplier_ent_hyc_code', 'enterpriseId, hycCode', 1);

-- 4) Report: associations that could not be backfilled automatically ------------
--    Ambiguous: one LANS row linked to several HYC codes for one tenant.

SELECT 'AMBIGUOUS_LANS_ID' AS finding, i.enterpriseId, i.bizType, i.lansId,
       GROUP_CONCAT(i.externalKey ORDER BY i.externalKey) AS externalKeys
FROM hyc_sync_idempotency i
WHERE i.lansId IS NOT NULL
GROUP BY i.enterpriseId, i.bizType, i.lansId
HAVING COUNT(DISTINCT i.externalKey) > 1;

--    Conflict: a SUCCESS correlation whose HYC code is already bound to another
--    row of the tenant, so the row was left without hycCode.

SELECT 'CONFLICT_CODE_ALREADY_BOUND' AS finding, i.enterpriseId, i.bizType, i.externalKey, i.lansId
FROM hyc_sync_idempotency i
WHERE i.status = 'SUCCESS' AND i.lansId IS NOT NULL AND i.externalKey NOT LIKE 'FAKE:%'
  AND i.bizType IN ('GOODS', 'SUPPLIER', 'WAREHOUSE', 'CUSTOMER')
  AND (
    (i.bizType = 'GOODS'      AND EXISTS (SELECT 1 FROM goods      g WHERE g.id = i.lansId AND g.enterpriseId = i.enterpriseId AND g.hycCode IS NULL))
    OR (i.bizType = 'SUPPLIER' AND EXISTS (SELECT 1 FROM supplier   s WHERE s.id = i.lansId AND s.enterpriseId = i.enterpriseId AND s.hycCode IS NULL))
    OR (i.bizType = 'WAREHOUSE' AND EXISTS (SELECT 1 FROM inventory  w WHERE w.id = i.lansId AND w.enterpriseId = i.enterpriseId AND w.hycCode IS NULL))
    OR (i.bizType = 'CUSTOMER' AND EXISTS (SELECT 1 FROM customer   c WHERE c.id = i.lansId AND c.enterpriseId = i.enterpriseId AND c.hycCode IS NULL))
  )
ORDER BY i.enterpriseId, i.bizType, i.externalKey;

DROP PROCEDURE IF EXISTS hyc_add_column_if_missing;
DROP PROCEDURE IF EXISTS hyc_add_key_if_missing;
DROP PROCEDURE IF EXISTS hyc_assert_hyc_code_unique;
DROP PROCEDURE IF EXISTS hyc_backfill_hyc_code;
