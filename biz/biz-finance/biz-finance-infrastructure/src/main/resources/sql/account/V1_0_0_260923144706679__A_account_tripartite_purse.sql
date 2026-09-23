ALTER TABLE
  `account_tripartite_purse` MODIFY COLUMN `account_id` bigint NULL COMMENT '客户id',
  MODIFY COLUMN `oid_user_no` varchar(255) NULL COMMENT '三方用户id',
  MODIFY COLUMN `oid_apply_seq_no` varchar(255) NULL COMMENT '三方申请id',
  MODIFY COLUMN `user_status` varchar(255) NULL COMMENT '状态',
  MODIFY COLUMN `account_name` varchar(255) NULL COMMENT '账户姓名',
  MODIFY COLUMN `amount` bigint NULL COMMENT '三方账户余额',
  MODIFY COLUMN `remark` varchar(255) NULL COMMENT '备注',
  MODIFY COLUMN `account_type` varchar(255) NULL COMMENT '类型',
  MODIFY COLUMN `bank_name` varchar(255) NULL COMMENT '银行名称（源 account_tripartite_purse.bank_name 列）',
  MODIFY COLUMN `bank_no` varchar(255) NULL COMMENT '银行卡号',
  MODIFY COLUMN `commit_info` json NULL COMMENT '资料信息';
