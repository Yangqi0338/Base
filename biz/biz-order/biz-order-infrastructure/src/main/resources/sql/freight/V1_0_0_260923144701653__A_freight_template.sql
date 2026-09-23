ALTER TABLE
  `freight_template` MODIFY COLUMN `name` varchar(255) NULL COMMENT '名称(查询)',
  MODIFY COLUMN `free_post` int NULL COMMENT '是否包邮(0 不包邮，1 包邮)',
  MODIFY COLUMN `pricing_manner` int NULL COMMENT '计价方式(1 按件数，2 按重量，3 按体积)',
  MODIFY COLUMN `is_free_post_condition` int NULL COMMENT '是否指定条件包邮(0 否，1 是)',
  MODIFY COLUMN `is_default` int NULL COMMENT '是否默认模板',
  MODIFY COLUMN `free_post_condition` json NULL COMMENT '包邮条件',
  MODIFY COLUMN `region_spec` json NULL COMMENT '地区运费规则',
  MODIFY COLUMN `account_id` bigint NULL COMMENT '账号ID(查询)',
  COMMENT = '运费模板实体';
