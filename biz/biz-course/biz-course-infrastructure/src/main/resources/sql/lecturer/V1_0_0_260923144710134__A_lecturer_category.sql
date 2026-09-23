ALTER TABLE
  `lecturer_category` MODIFY COLUMN `category_name` varchar(255) NULL COMMENT '分类名称',
  MODIFY COLUMN `icon_url` varchar(255) NULL COMMENT '图标URL',
  MODIFY COLUMN `is_enabled` int NULL COMMENT '是否启用[1是|启用,0否|禁用]',
  COMMENT = '讲师分类数据对象';
