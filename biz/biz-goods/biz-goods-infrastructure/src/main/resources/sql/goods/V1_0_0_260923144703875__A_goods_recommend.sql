ALTER TABLE
  `goods_recommend` MODIFY COLUMN `account_id` bigint NULL COMMENT '渠道商账号ID',
  MODIFY COLUMN `type` int NULL COMMENT '推荐位类型[1好物推荐,2超值团购]',
  MODIFY COLUMN `spu_id` bigint NULL COMMENT '商品SPU ID',
  MODIFY COLUMN `sort` int NULL COMMENT '排序号(0起, 越小越靠前)',
  COMMENT = '商品推荐位数据对象 (DO)';
