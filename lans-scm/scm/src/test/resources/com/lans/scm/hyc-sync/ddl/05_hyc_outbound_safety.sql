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

DELIMITER ;
CALL hyc_add_column_if_missing('hyc_sync_idempotency','claimToken','VARCHAR(96) NULL');
CALL hyc_add_column_if_missing('hyc_sync_idempotency','claimUntil','DATETIME(3) NULL');
CALL hyc_add_column_if_missing('hyc_sync_idempotency','requestPayload','MEDIUMTEXT NULL');
CALL hyc_add_column_if_missing('hyc_sync_idempotency','hycBillId','VARCHAR(128) NULL');
CALL hyc_add_column_if_missing('hyc_sync_idempotency','targetBookId','VARCHAR(64) NULL');
CALL hyc_add_column_if_missing('hyc_sync_idempotency','sentAt','DATETIME(3) NULL');
CALL hyc_add_column_if_missing('hyc_sync_idempotency','verifiedAt','DATETIME(3) NULL');
CALL hyc_add_column_if_missing('hyc_sync_idempotency','verifiedBy','VARCHAR(128) NULL');
-- Disable historical auto-write only on first upgrade. Preserve operator opt-ins on rerun.
UPDATE hyc_sync_config SET syncSaleOutbound=0
WHERE syncSaleOutbound=1 AND NOT EXISTS (
 SELECT 1 FROM information_schema.columns WHERE table_schema=DATABASE()
 AND table_name='hyc_sync_config' AND column_name='outboundEnabledFrom');
ALTER TABLE hyc_sync_config ALTER COLUMN syncSaleOutbound SET DEFAULT 0;
CALL hyc_add_column_if_missing('hyc_sync_config','outboundEnabledFrom','DATETIME NULL');
DROP PROCEDURE hyc_add_column_if_missing;
