ALTER TABLE
  `store_zone_goods_relation` MODIFY COLUMN `zone_code` varchar(255) NULL COMMENT '专区code',
  MODIFY COLUMN `goods_id` bigint NULL COMMENT '商品id',
  MODIFY COLUMN `store_id` bigint NULL COMMENT '门店id',
  MODIFY COLUMN `store_name` varchar(255) NULL COMMENT '门店名称',
  COMMENT = '门店专区商品关系领域对象';
