ALTER TABLE
  `account_purse_alter_record` MODIFY COLUMN `join_record_id` bigint NULL COMMENT '关联记录id (数值主键, 如 spuId)',
ADD
  INDEX `auto_idx_account_purse_alter_record_join_record_key`(`join_record_key`) COMMENT '关联记录键';
