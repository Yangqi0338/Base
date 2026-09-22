ALTER TABLE
  `account_purse_roll_out`
ADD
  COLUMN `code` varchar(255) NULL COMMENT '转出申请号' AFTER `account_name`,
  MODIFY COLUMN `purse_type` int NULL COMMENT '账户类型[0总账户,11商品分润账户,13商品货款结余账户,2采购金账户,3保证金账户,4营销账户,5商品位,6AI Token 账户]',
  MODIFY COLUMN `tripartite_trade_state` int NULL COMMENT '三方交易状态[1是|启用,0否|禁用]';
