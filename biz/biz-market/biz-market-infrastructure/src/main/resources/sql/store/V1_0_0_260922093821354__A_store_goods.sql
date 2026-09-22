ALTER TABLE
  `store_goods` MODIFY COLUMN `goods_id` bigint NULL COMMENT '铺货表SPU ID',
  MODIFY COLUMN `data_type` int NULL COMMENT '数据类型(0：商品  1：sku)[0spu,1sku]',
  MODIFY COLUMN `unit_price` bigint NULL COMMENT '零售价',
  MODIFY COLUMN `supplier_price` bigint NULL COMMENT '供货价',
  MODIFY COLUMN `goods_info` json NULL COMMENT '商品信息',
  MODIFY COLUMN `need_update` int NULL COMMENT '是否需要更新[1是|启用,0否|禁用]',
  DROP INDEX `auto_idx_store_goods_market_id`,
ADD
  INDEX `auto_idx_store_goods_spu_id`(`spu_id`) COMMENT 'spu.id';
