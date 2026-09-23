ALTER TABLE
  `sku_order` MODIFY COLUMN `order_sku_info` text NULL COMMENT '内嵌SPU/SKU信息(下沉自SpuOrder)(JSON 快照长度不定, 用 TEXT 避免 AutoTable 收窄 varchar(255) 时被已有数据撑爆)';
