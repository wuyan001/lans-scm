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
CALL hyc_add_column_if_missing('order_item_sale','hycOrderDetailId','VARCHAR(64) NULL');
DROP PROCEDURE hyc_add_column_if_missing;
