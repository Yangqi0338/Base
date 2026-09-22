CREATE TABLE `market_relation` (
  `id` bigint NOT NULL COMMENT '主键ID',
  `target_id` bigint NULL COMMENT '目标id (MARKET_GOODS=spu.id, MARKET_CHANNEL=渠道商账户id)',
  `market_id` bigint NULL COMMENT '市场id',
  `relation_type` int NULL COMMENT '关系类型[1市场-渠道,2市场-商品]',
  `expand` json NULL COMMENT '扩展信息',
  `creator_id` bigint NULL COMMENT '创建人id',
  `create_time` datetime NULL COMMENT '创建时间',
  PRIMARY KEY (`id`),
  INDEX `auto_idx_market_relation_market_id`(`market_id`) COMMENT '市场id',
  INDEX `auto_idx_market_relation_target_id`(`target_id`) COMMENT '目标id (MARKET_GOODS=spu.id, MARKET_CHANNEL=渠道商账户id)'
) COMMENT = '市场关系 (整合 market_goods_relation + market_bind)

<p>relationType=MARKET_GOODS: targetId=spu.id; relationType=MARKET_CHANNEL:
targetId=渠道商账户id (整合自 market_bind, bindType 业务上仅 CHANNEL)。
绑定人名称/商品编码等附属信息存 expand JSON</p>';
