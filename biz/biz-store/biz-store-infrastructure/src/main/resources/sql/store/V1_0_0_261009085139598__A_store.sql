ALTER TABLE
  `store`
ADD
  COLUMN `ext_info` json NULL COMMENT '额外信息' AFTER `category_id`,
  DROP INDEX `auto_idx_store_model_shop_id`;
