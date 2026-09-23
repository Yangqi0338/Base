ALTER TABLE
  `industry` MODIFY COLUMN `account_id` bigint NULL COMMENT '用户ID',
  MODIFY COLUMN `name` varchar(255) NULL COMMENT '名称(查询)',
  MODIFY COLUMN `desc` varchar(255) NULL COMMENT '描述',
  MODIFY COLUMN `category_id_list` varchar(255) NULL COMMENT '分类ID集合',
  COMMENT = '行业';
