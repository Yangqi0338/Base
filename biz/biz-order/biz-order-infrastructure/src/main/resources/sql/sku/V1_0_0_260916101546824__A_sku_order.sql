ALTER TABLE
  `sku_order`
ADD
  COLUMN `store_spu_id` bigint NULL COMMENT '门店SPU ID(store_goods 表, dataType=0)' AFTER `supplier_price`,
ADD
  COLUMN `store_sku_id` bigint NULL COMMENT '门店SKU ID(store_goods 表, dataType=1)' AFTER `store_spu_id`;
