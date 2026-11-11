ALTER TABLE
  `payment` MODIFY COLUMN `pay_type` int NULL COMMENT '支付方式[0直接,1微信,2支付宝,3采购金,4兑换码,5微信网页支付,6营销金]';
