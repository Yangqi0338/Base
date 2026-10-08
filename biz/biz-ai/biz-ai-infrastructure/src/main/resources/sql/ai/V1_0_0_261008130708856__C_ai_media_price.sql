CREATE TABLE `ai_media_price` (
  `id` bigint NOT NULL COMMENT '主键ID',
  `price_code` varchar(32) NOT NULL COMMENT '价格档位编码',
  `model_cost` bigint NOT NULL COMMENT '模型成本(落库单位分)',
  `unit_price` bigint NOT NULL COMMENT '平台售价(落库单位分)',
  `executor` json NULL COMMENT '操作人信息',
  `update_time` datetime NULL COMMENT '更新时间',
  `del_flag` int NULL DEFAULT 0 COMMENT '逻辑删除标记(正常 0, 删除为 NULL(确保唯一索引生效))',
  `creator_id` bigint NULL COMMENT '创建人id',
  `create_time` datetime NULL COMMENT '创建时间',
  PRIMARY KEY (`id`),
  UNIQUE INDEX `auto_idx_price_code`(`price_code`)
) COMMENT = 'AI 媒体价格配置';
