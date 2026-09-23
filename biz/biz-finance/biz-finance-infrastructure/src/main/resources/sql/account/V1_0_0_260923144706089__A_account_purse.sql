ALTER TABLE
  `account_purse` MODIFY COLUMN `account_id` bigint NULL COMMENT '客户id',
  MODIFY COLUMN `account_name` varchar(255) NULL COMMENT '客户名称',
  MODIFY COLUMN `purse_type` int NULL COMMENT '账户类型[0总账户,11商品分润账户,13商品货款结余账户,2采购金账户,3保证金账户,4营销账户,5商品位,6AI Token 账户]',
  MODIFY COLUMN `account_type` int NULL COMMENT '客户类型[0会员,1供应商,2渠道商,3脉脉通渠道商]',
  MODIFY COLUMN `amount` bigint NULL COMMENT '账户余额',
  MODIFY COLUMN `total_amount` bigint NULL COMMENT '累计入账总额';
