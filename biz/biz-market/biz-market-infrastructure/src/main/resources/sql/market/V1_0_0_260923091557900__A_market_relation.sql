ALTER TABLE
  `market_relation` MODIFY COLUMN `id` bigint NOT NULL COMMENT '主键ID',
  MODIFY COLUMN `creator_id` bigint NULL COMMENT '创建人id',
  MODIFY COLUMN `create_time` datetime NULL COMMENT '创建时间',
  COMMENT = '市场关系 (整合 market_goods_relation + market_bind)

<p>relationType=MARKET_GOODS: targetId=spu.id; relationType=MARKET_CHANNEL:
targetId=渠道商账户id (整合自 market_bind, bindType 业务上仅 CHANNEL)。
绑定人名称/商品编码等附属信息存 expand JSON</p>';
