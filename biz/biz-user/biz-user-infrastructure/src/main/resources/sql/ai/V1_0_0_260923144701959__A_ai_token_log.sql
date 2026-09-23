ALTER TABLE
  `ai_token_log` MODIFY COLUMN `account_id` bigint NULL COMMENT '账号 ID',
  MODIFY COLUMN `amount` bigint NULL COMMENT '消耗数量',
  MODIFY COLUMN `action` varchar(255) NULL COMMENT '动作（CHAT / IMAGE / VIDEO）',
  MODIFY COLUMN `remark` varchar(255) NULL COMMENT '备注',
  COMMENT = 'AI Token 消耗日志 DO';
