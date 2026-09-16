ALTER TABLE
  `order`
ADD
  COLUMN `store_sku_id` varchar(255) NULL COMMENT '门店SKU ID集合(逗号分隔)' AFTER `order_ext`,
ADD
  COLUMN `store_goods_id` varchar(255) NULL COMMENT '门店SPU ID集合(逗号分隔)' AFTER `store_sku_id`;
