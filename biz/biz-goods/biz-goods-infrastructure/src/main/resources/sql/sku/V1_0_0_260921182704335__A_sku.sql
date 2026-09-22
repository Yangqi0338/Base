ALTER TABLE
  `sku`
ADD
  COLUMN `full_name` varchar(255) NULL COMMENT '完整展示名 = spuName + ''-'' + name' AFTER `out_sku_id`,
ADD
  COLUMN `account_id` bigint NULL COMMENT '账号ID(归属供应商)' AFTER `buy_start_qty`,
ADD
  COLUMN `identity` varchar(255) NULL COMMENT '归属身份' AFTER `account_id`;
