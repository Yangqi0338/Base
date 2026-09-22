CREATE TABLE `ai_token_log` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT 'id',
  `account_id` bigint NULL COMMENT '账号 ID',
  `amount` bigint NULL COMMENT '消耗数量',
  `action` varchar(255) NULL COMMENT '动作（CHAT / IMAGE / VIDEO）',
  `remark` varchar(255) NULL COMMENT '备注',
  `executor` json NULL COMMENT '操作人信息',
  `update_time` datetime NULL COMMENT '更新时间',
  `del_flag` int NULL DEFAULT 0 COMMENT '逻辑删除标记(正常 0, 删除为 NULL(确保唯一索引生效))',
  `creator_id` bigint NULL COMMENT '创建人id',
  `create_time` datetime NULL COMMENT '创建时间',
  PRIMARY KEY (`id`)
) COMMENT = 'AI Token 消耗日志 DO';
