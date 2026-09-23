ALTER TABLE
  `ai_token_account` MODIFY COLUMN `account_id` bigint NULL COMMENT '账号 ID',
  MODIFY COLUMN `identity` varchar(255) NULL COMMENT '身份',
  MODIFY COLUMN `remaining_token` bigint NULL COMMENT '剩余 Token',
  MODIFY COLUMN `total_purchased` bigint NULL COMMENT '累计购买',
  MODIFY COLUMN `total_consumed` bigint NULL COMMENT '累计消耗',
  COMMENT = 'AI Token 账户 DO';
