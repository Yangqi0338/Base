ALTER TABLE
  `order` MODIFY COLUMN `total_amount` bigint NULL COMMENT '订单金额(会员显示) = storeAmount + freightAmount - discountAmount';
