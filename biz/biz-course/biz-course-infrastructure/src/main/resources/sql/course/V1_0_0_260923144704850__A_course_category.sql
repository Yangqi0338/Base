ALTER TABLE
  `course_category` MODIFY COLUMN `category_code` varchar(255) NULL COMMENT '分类编码',
  MODIFY COLUMN `category_name` varchar(255) NULL COMMENT '分类名称',
  MODIFY COLUMN `sub_title` varchar(255) NULL COMMENT '小标题',
  MODIFY COLUMN `sort` int NULL COMMENT '排序值(越小越靠前)',
  MODIFY COLUMN `course_count` int NULL COMMENT '该分类下课程总数',
  MODIFY COLUMN `is_enabled` int NULL COMMENT '是否启用[1是|启用,0否|禁用]',
  COMMENT = '课程分类数据对象';
