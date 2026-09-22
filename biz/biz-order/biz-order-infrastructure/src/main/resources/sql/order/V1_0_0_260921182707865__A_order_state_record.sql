ALTER TABLE
  `order_state_record`
ADD
  COLUMN `sku_order_no` varchar(255) NULL COMMENT 'SKU订单号' AFTER `order_no`,
  DROP INDEX `auto_idx_order_state_record_spu_order_id`,
  DROP INDEX `auto_idx_order_state_record_sku_order_id`,
ADD
  INDEX `auto_idx_order_state_record_sku_order_no`(`sku_order_no`) COMMENT 'SKU订单号';
