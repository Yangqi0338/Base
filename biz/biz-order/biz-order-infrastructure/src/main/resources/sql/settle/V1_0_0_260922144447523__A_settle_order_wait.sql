ALTER TABLE
  `settle_order_wait` MODIFY COLUMN `refund_state` int NULL COMMENT '售后状态(对齐源 refund_state 列语义, 迁移补映射)';
