ALTER TABLE
  `order`
ADD
  COLUMN `channel_pay_amount` bigint NULL COMMENT '渠道商支付金额 = goodsAmount + serviceAmount' AFTER `service_amount`,
  MODIFY COLUMN `total_amount` bigint NULL COMMENT '订单金额(会员显示) = storeAmount + freightAmount - discountAmount',
ADD
  COLUMN `pay_amount` bigint NULL COMMENT '会员支付金额' AFTER `total_amount`;
