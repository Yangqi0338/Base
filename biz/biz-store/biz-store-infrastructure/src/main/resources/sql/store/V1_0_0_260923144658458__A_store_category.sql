ALTER TABLE
  `store_category` MODIFY COLUMN `name` varchar(255) NULL COMMENT '门店名称',
  MODIFY COLUMN `logo` varchar(255) NULL COMMENT '图标',
  MODIFY COLUMN `index` int NULL COMMENT '排序',
  COMMENT = '门店分类 #store';
