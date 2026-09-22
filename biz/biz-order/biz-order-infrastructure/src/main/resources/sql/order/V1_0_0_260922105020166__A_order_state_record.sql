ALTER TABLE
  `order_state_record` DROP INDEX `auto_idx_order_state_record_spu_order_id`,
  DROP INDEX `auto_idx_order_state_record_sku_order_id`,
ADD
  INDEX `auto_idx_order_state_record_sku_order_no`(`sku_order_no`) COMMENT 'SKU订单号';
