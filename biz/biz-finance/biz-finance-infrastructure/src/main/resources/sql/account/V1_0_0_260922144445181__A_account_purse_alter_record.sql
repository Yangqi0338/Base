ALTER TABLE
  `account_purse_alter_record` MODIFY COLUMN `join_record_id` bigint NULL COMMENT '关联记录id',
  DROP INDEX `auto_idx_account_purse_alter_record_join_record_key`;
