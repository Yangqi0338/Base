ALTER TABLE
  `store_goods` MODIFY COLUMN `goods_id` bigint NULL COMMENT '商品id',
  MODIFY COLUMN `data_type` int NULL COMMENT '数据类型(0：商品  1：sku)',
  MODIFY COLUMN `unit_price` bigint NULL COMMENT '零售价(Money，落库 BIGINT 分)',
  MODIFY COLUMN `supplier_price` bigint NULL COMMENT '供货价(Money，落库 BIGINT 分)',
  MODIFY COLUMN `goods_info` varchar(255) NULL COMMENT '商品信息',
  MODIFY COLUMN `need_update` int NULL COMMENT '是否需要更新(0不需要，1需要)',
  DROP INDEX `auto_idx_store_goods_spu_id`,
ADD
  INDEX `auto_idx_store_goods_market_id`(`market_id`) COMMENT '来源';
