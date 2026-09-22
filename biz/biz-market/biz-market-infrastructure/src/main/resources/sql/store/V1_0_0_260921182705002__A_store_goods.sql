ALTER TABLE
  `store_goods` MODIFY COLUMN `goods_id` bigint NULL COMMENT '铺货表SPU ID',
ADD
  COLUMN `spu_id` bigint NULL COMMENT 'spu.id' AFTER `goods_id`,
  MODIFY COLUMN `data_type` int NULL COMMENT '数据类型(0：商品  1：sku)[0spu,1sku]',
ADD
  INDEX `auto_idx_store_goods_spu_id`(`spu_id`) COMMENT 'spu.id';
