ALTER TABLE
  `report` MODIFY COLUMN `name` varchar(255) NULL COMMENT '名称',
  MODIFY COLUMN `path` varchar(255) NULL COMMENT '路径',
  MODIFY COLUMN `category_id_list` varchar(255) NULL COMMENT '分类id列表',
  MODIFY COLUMN `spu_id_list` varchar(255) NULL COMMENT '商品id列表',
  COMMENT = '测试报告';
