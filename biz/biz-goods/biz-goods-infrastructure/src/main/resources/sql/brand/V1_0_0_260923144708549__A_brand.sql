ALTER TABLE
  `brand` MODIFY COLUMN `account_id` bigint NULL COMMENT '用户ID',
  MODIFY COLUMN `name` varchar(255) NULL COMMENT '名称(查询)',
  MODIFY COLUMN `logo` varchar(255) NULL COMMENT '图标',
  MODIFY COLUMN `state` varchar(8) NULL COMMENT '状态[PENDING待审核,APPROVED已通过,REJECTED已拒绝]',
  MODIFY COLUMN `category_id_list` varchar(255) NULL COMMENT '类目ID',
  COMMENT = '品牌';
