ALTER TABLE
  `market_relation` MODIFY COLUMN `target_id` bigint NULL COMMENT '目标id (MARKET_GOODS=spu.id, MARKET_CHANNEL=渠道商账户id)',
  MODIFY COLUMN `market_id` bigint NULL COMMENT '市场id',
  MODIFY COLUMN `relation_type` int NULL COMMENT '关系类型[1市场-渠道,2市场-商品]',
  MODIFY COLUMN `expand` json NULL COMMENT '扩展信息',
  COMMENT = '市场关系 (整合 market_goods_relation + market_bind)

<p>relationType=MARKET_GOODS: targetId=spu.id; relationType=MARKET_CHANNEL:
targetId=渠道商账户id (整合自 market_bind, bindType 业务上仅 CHANNEL)。
绑定人名称/商品编码等附属信息存 expand JSON</p>';
