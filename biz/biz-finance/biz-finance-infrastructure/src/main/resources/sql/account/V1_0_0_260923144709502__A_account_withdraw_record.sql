ALTER TABLE
  `account_withdraw_record` MODIFY COLUMN `account_id` bigint NULL COMMENT '客户id',
  MODIFY COLUMN `amount` bigint NULL COMMENT '金额',
  MODIFY COLUMN `config` json NULL COMMENT '配置',
  MODIFY COLUMN `finish_time` varchar(255) NULL COMMENT '提现时间',
  MODIFY COLUMN `tripartite_trade_no` varchar(255) NULL COMMENT '三方交易单号',
  MODIFY COLUMN `state` int NULL COMMENT '状态[0待审核,1通过,2拒绝,3退汇]';
