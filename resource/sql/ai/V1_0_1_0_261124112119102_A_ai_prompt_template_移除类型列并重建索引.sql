-- 提示词模板能力改由使用场景表达, 下线冗余的 type 列与旧索引, 并补齐新索引
-- 每步先查 information_schema 再执行, 可在 AutoTable 已补索引或已部分执行的环境重复运行
-- 执行前确认无同名未删除模板: SELECT `name` FROM `ai_prompt_template` WHERE `del_flag` = 0 GROUP BY `name` HAVING COUNT(*) > 1;

-- 删除旧类型唯一索引
SET @ddl = (
  SELECT IF(COUNT(1) > 0, 'ALTER TABLE `ai_prompt_template` DROP INDEX `auto_idx_type_name`', 'SELECT 1')
  FROM information_schema.STATISTICS
  WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'ai_prompt_template' AND INDEX_NAME = 'auto_idx_type_name'
);
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- 删除旧类型状态排序索引
SET @ddl = (
  SELECT IF(COUNT(1) > 0, 'ALTER TABLE `ai_prompt_template` DROP INDEX `auto_idx_type_status_sort`', 'SELECT 1')
  FROM information_schema.STATISTICS
  WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'ai_prompt_template' AND INDEX_NAME = 'auto_idx_type_status_sort'
);
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- 删除旧类型状态索引
SET @ddl = (
  SELECT IF(COUNT(1) > 0, 'ALTER TABLE `ai_prompt_template` DROP INDEX `auto_idx_type_status`', 'SELECT 1')
  FROM information_schema.STATISTICS
  WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'ai_prompt_template' AND INDEX_NAME = 'auto_idx_type_status'
);
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- 删除 type 列
SET @col_exists = (
  SELECT COUNT(1)
  FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'ai_prompt_template' AND COLUMN_NAME = 'type'
);
SET @ddl = IF(@col_exists > 0, 'ALTER TABLE `ai_prompt_template` DROP COLUMN `type`', 'SELECT 1');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- 补全局唯一名称索引
SET @idx_exists = (
  SELECT COUNT(1)
  FROM information_schema.STATISTICS
  WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'ai_prompt_template' AND INDEX_NAME = 'auto_idx_name'
);
SET @ddl = IF(@idx_exists = 0,
  'ALTER TABLE `ai_prompt_template` ADD UNIQUE INDEX `auto_idx_name` (`name`, `del_flag`)', 'SELECT 1');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- 补状态排序索引
SET @idx_exists = (
  SELECT COUNT(1)
  FROM information_schema.STATISTICS
  WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'ai_prompt_template' AND INDEX_NAME = 'auto_idx_status_sort'
);
SET @ddl = IF(@idx_exists = 0,
  'ALTER TABLE `ai_prompt_template` ADD INDEX `auto_idx_status_sort` (`status`, `del_flag`, `sort`, `id`)', 'SELECT 1');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;
