ALTER TABLE
  `model_shop_use_record` MODIFY COLUMN `store_id` bigint NULL COMMENT '门店id',
  MODIFY COLUMN `model_shop_id` bigint NULL COMMENT '样板店ID',
  COMMENT = '样板店使用记录(DB 表 model_shop_use_record)';
