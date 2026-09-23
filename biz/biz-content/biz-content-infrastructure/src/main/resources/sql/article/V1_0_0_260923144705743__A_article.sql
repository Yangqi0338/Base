ALTER TABLE
  `article` MODIFY COLUMN `title` varchar(255) NULL COMMENT '文章标题',
  MODIFY COLUMN `content` text NULL COMMENT '文章内容',
  MODIFY COLUMN `cover_image` varchar(255) NULL COMMENT '封面图URL',
  MODIFY COLUMN `poster_images` varchar(255) NULL COMMENT '海报轮播图URL列表(JSON数组, 源列 poster_images)',
  MODIFY COLUMN `category_id` bigint NULL COMMENT '分类ID',
  MODIFY COLUMN `is_visible` int NULL COMMENT '是否显示(0-不显示, 1-显示)[1是|启用,0否|禁用]',
  MODIFY COLUMN `issuer` json NULL COMMENT '发布人信息',
  COMMENT = '文章数据实体';
