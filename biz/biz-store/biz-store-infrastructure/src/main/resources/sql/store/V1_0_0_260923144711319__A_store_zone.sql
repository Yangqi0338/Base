ALTER TABLE
  `store_zone` MODIFY COLUMN `zone_code` varchar(255) NULL COMMENT '专区code',
  MODIFY COLUMN `zone_name` varchar(255) NULL COMMENT '专区名称',
  MODIFY COLUMN `zone_subtitle` varchar(255) NULL COMMENT '专区副标题',
  MODIFY COLUMN `zone_describe` varchar(255) NULL COMMENT '描述',
  MODIFY COLUMN `state` int NULL COMMENT '状态：0 禁用,1 启用',
  COMMENT = '门店专区领域对象';
