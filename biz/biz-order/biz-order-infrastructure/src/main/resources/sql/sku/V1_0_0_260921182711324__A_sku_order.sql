ALTER TABLE
  `sku_order` MODIFY COLUMN `spu_name` varchar(255) NULL COMMENT 'spu名称(独立列, 与 orderSkuInfo JSON 内快照同源)' AFTER `spu_channel_type`;
