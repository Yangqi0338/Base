CREATE TABLE `ai_token_account` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT 'id',
  `account_id` bigint NULL COMMENT '账号 ID',
  `identity` varchar(255) NULL COMMENT '身份',
  `remaining_token` bigint NULL COMMENT '剩余 Token',
  `total_purchased` bigint NULL COMMENT '累计购买',
  `total_consumed` bigint NULL COMMENT '累计消耗',
  `executor` json NULL COMMENT '操作人信息',
  `update_time` datetime NULL COMMENT '更新时间',
  `del_flag` int NULL DEFAULT 0 COMMENT '逻辑删除标记(正常 0, 删除为 NULL(确保唯一索引生效))',
  `creator_id` bigint NULL COMMENT '创建人id',
  `create_time` datetime NULL COMMENT '创建时间',
  PRIMARY KEY (`id`)
) COMMENT = 'AI Token 账户 DO';
