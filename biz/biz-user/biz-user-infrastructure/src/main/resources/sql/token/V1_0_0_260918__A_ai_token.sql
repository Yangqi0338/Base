-- AI Token 账户表（biz-user · AI 计费资产）
-- 计费口径：预检门槛 = 余额 > 0；事后按实际 token 扣减，允许透支（负余额平台承担）
CREATE TABLE IF NOT EXISTS `ai_token_account` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `account_id` bigint NOT NULL COMMENT '账号ID',
  `identity` varchar(32) NULL COMMENT '身份（SUPPLIER/CHANNEL/MEMBER/ADMIN）',
  `remaining_token` bigint NOT NULL DEFAULT 0 COMMENT '剩余Token（可为负，负数=平台承担的透支）',
  `total_purchased` bigint NOT NULL DEFAULT 0 COMMENT '累计购买/发放',
  `total_consumed` bigint NOT NULL DEFAULT 0 COMMENT '累计消耗',
  `executor` json NULL COMMENT '操作人信息',
  `creator_id` bigint NULL COMMENT '创建人id',
  `create_time` datetime NULL COMMENT '创建时间',
  `update_time` datetime NULL COMMENT '更新时间',
  `del_flag` int NULL DEFAULT 0 COMMENT '逻辑删除标记(正常 0, 删除为 NULL)',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_account_id` (`account_id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = 'AI Token 账户表';

-- AI Token 动账日志表
CREATE TABLE IF NOT EXISTS `ai_token_log` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `account_id` bigint NOT NULL COMMENT '账号ID',
  `amount` bigint NOT NULL COMMENT '变动数量（消耗为正数，语义=本次用量）',
  `action` varchar(32) NOT NULL COMMENT '动作（PURCHASE/CHAT/EMBEDDING/IMAGE/VIDEO）',
  `remark` varchar(255) NULL COMMENT '备注（建议带 agentType + sessionId）',
  `executor` json NULL COMMENT '操作人信息',
  `creator_id` bigint NULL COMMENT '创建人id',
  `create_time` datetime NULL COMMENT '创建时间',
  `update_time` datetime NULL COMMENT '更新时间',
  `del_flag` int NULL DEFAULT 0 COMMENT '逻辑删除标记(正常 0, 删除为 NULL)',
  PRIMARY KEY (`id`),
  KEY `idx_account_id` (`account_id`),
  KEY `idx_create_time` (`create_time`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = 'AI Token 动账日志表';
