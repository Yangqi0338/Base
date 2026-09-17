ALTER TABLE
  `sku_order` ADD COLUMN `spu_name` varchar(255) NULL COMMENT 'spu名称(独立列, 与 order_sku_info JSON 内快照同源)' AFTER `spu_channel_type`;
