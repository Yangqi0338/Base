ALTER TABLE
  `refund`
ADD
  COLUMN `order_id` bigint NULL COMMENT '订单ID' AFTER `member_id`;
