ALTER TABLE
  `order_state_record` DROP INDEX `auto_idx_order_state_record_sku_order_no`,
ADD
  INDEX `auto_idx_order_state_record_spu_order_id`(`spu_order_id`) COMMENT 'SPU订单ID',
ADD
  INDEX `auto_idx_order_state_record_sku_order_id`(`sku_order_id`) COMMENT 'SKU订单ID';
