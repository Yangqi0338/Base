ALTER TABLE
  `bill_order_award` MODIFY COLUMN `purse_type` int NULL COMMENT '钱包类型[0总账户,11商品分润账户,13商品货款结余账户,2采购金账户,3保证金账户,4营销账户,5商品位,6AI Token 账户]';
