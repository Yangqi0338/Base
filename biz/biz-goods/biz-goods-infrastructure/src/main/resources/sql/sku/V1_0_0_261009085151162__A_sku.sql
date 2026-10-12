ALTER TABLE
  `sku` MODIFY COLUMN `full_name` varchar(255) NULL COMMENT '完整展示名 = spuName + ''-'' + name';
