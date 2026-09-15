ALTER TABLE
  `sku_order`
ADD
  INDEX `auto_idx_sku_order_order_no`(`order_no`) COMMENT '交易单号';
