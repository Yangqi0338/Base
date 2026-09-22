ALTER TABLE
  `payment` MODIFY COLUMN `order_no` varchar(255) NULL COMMENT '订单号',
ADD
  COLUMN `pay_type` int NULL COMMENT '支付方式[0直接,1微信,2支付宝,3采购金,4兑换码]' AFTER `consume_type`,
ADD
  COLUMN `pay_info` json NULL COMMENT '支付凭证' AFTER `pay_type`;
