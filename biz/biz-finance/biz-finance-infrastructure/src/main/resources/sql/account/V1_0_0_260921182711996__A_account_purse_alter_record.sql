ALTER TABLE
  `account_purse_alter_record` MODIFY COLUMN `purse_type` int NULL COMMENT '账户类型[0总账户,11商品分润账户,13商品货款结余账户,2采购金账户,3保证金账户,4营销账户,5商品位,6AI Token 账户]',
  MODIFY COLUMN `join_record_id` bigint NULL COMMENT '关联记录id (数值主键, 如 spuId)',
ADD
  COLUMN `join_record_key` varchar(255) NULL COMMENT '关联记录键' AFTER `join_record_id`,
ADD
  INDEX `auto_idx_account_purse_alter_record_join_record_key`(`join_record_key`) COMMENT '关联记录键';
