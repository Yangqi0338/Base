ALTER TABLE
  `account_purse_roll_out` MODIFY COLUMN `purse_type` bigint NULL COMMENT '账户类型[0总账户,11商品分润账户,13商品货款结余账户,2采购金账户,3保证金账户,4营销账户,5商品位,6区块链账户,7算力账户,14CCI账户,15余额账户,16CCI币账户]';
