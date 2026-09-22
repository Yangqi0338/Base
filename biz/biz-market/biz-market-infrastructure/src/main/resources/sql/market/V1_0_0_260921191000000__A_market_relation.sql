CREATE TABLE `market_relation` (
  `id` bigint NOT NULL COMMENT 'id',
  `target_id` bigint NULL COMMENT '目标id (MARKET_GOODS=spu.id, MARKET_CHANNEL=渠道商账户id)',
  `market_id` bigint NULL COMMENT 'marketId',
  `relation_type` int NULL COMMENT 'relationType[1市场-渠道,2市场-商品]',
  `expand` json NULL COMMENT '扩展信息 (userName/goodsCode/label等)',
  `creator_id` bigint NULL COMMENT 'creatorId',
  `create_time` datetime NULL COMMENT 'createTime',
  PRIMARY KEY (`id`),
  KEY `auto_idx_market_relation_target_id`(`target_id`) COMMENT 'targetId',
  KEY `auto_idx_market_relation_market_id`(`market_id`) COMMENT 'marketId'
) COMMENT = 'MarketRelationDO表';
