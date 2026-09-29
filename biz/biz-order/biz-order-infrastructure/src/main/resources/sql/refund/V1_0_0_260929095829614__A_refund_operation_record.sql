ALTER TABLE
  `refund_operation_record`
ADD
  COLUMN `order_id` bigint NULL COMMENT '订单id' AFTER `id`;
