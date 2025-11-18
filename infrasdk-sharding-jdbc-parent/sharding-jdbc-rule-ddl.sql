-- 四个业务库
CREATE
DATABASE IF NOT EXISTS `order_0` DEFAULT CHARSET = utf8mb4;
CREATE
DATABASE IF NOT EXISTS `order_1` DEFAULT CHARSET = utf8mb4;
CREATE
DATABASE IF NOT EXISTS `order_2` DEFAULT CHARSET = utf8mb4;
CREATE
DATABASE IF NOT EXISTS `order_3` DEFAULT CHARSET = utf8mb4;

-- 存储过程：批量建 16 张表
DELIMITER
//
CREATE PROCEDURE IF NOT EXISTS create_order_tables(IN dbname VARCHAR(64))
BEGIN
  DECLARE
i INT DEFAULT 0;
  WHILE
i < 16 DO
    SET @sql = CONCAT(
      'CREATE TABLE IF NOT EXISTS `', dbname, '`.`t_order_', i, '` (',
      '  `id` BIGINT NOT NULL,',
      '  `user_id` BIGINT NOT NULL,',
      '  `amount` DECIMAL(10,2) NOT NULL,',
      '  `status` VARCHAR(32) NOT NULL,',
      '  `create_time` DATETIME NOT NULL,',
      '  PRIMARY KEY (`id`),',
      '  KEY `idx_user` (`user_id`)',
      ') ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;'
    );
PREPARE s FROM @sql;
EXECUTE s;
DEALLOCATE PREPARE s;
SET
i = i + 1;
END WHILE;
END
//
DELIMITER ;

CALL create_order_tables('order_0');
CALL create_order_tables('order_1');
CALL create_order_tables('order_2');
CALL create_order_tables('order_3');
DROP PROCEDURE IF EXISTS create_order_tables;
