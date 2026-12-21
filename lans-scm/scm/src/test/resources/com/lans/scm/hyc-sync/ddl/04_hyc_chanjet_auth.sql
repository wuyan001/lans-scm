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
CALL hyc_add_column_if_missing('hyc_sync_config','tokenMode','VARCHAR(16) NOT NULL DEFAULT ''AUTO''');
CALL hyc_add_column_if_missing('hyc_sync_config','certificateEncrypted','TEXT NULL');
CALL hyc_add_column_if_missing('hyc_sync_config','encryptKeyEncrypted','TEXT NULL');
CALL hyc_add_column_if_missing('hyc_sync_config','openTokenEncrypted','TEXT NULL');
CALL hyc_add_column_if_missing('hyc_sync_config','credentialVersion','BIGINT NOT NULL DEFAULT 0');
DROP PROCEDURE hyc_add_column_if_missing;
ALTER TABLE hyc_sync_config MODIFY appSecretEncrypted TEXT NOT NULL;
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
