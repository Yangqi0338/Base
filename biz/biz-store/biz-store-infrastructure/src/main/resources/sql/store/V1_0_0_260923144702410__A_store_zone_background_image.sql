ALTER TABLE
  `store_zone_background_image` MODIFY COLUMN `zone_code` varchar(255) NULL COMMENT '专区code',
  MODIFY COLUMN `background_image` varchar(255) NULL COMMENT '图片链接',
  COMMENT = '门店专区背景图领域对象';
