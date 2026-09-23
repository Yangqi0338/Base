ALTER TABLE
  `video` MODIFY COLUMN `name` varchar(255) NULL COMMENT '视频名称',
  MODIFY COLUMN `category_id` bigint NULL COMMENT '分类ID',
  MODIFY COLUMN `is_visible` int NULL COMMENT '是否显示(0-不显示, 1-显示)[1是|启用,0否|禁用]',
  MODIFY COLUMN `video_url` varchar(255) NULL COMMENT '视频地址',
  MODIFY COLUMN `video_cover_url` varchar(255) NULL COMMENT '视频封面地址',
  MODIFY COLUMN `issuer_id` bigint NULL COMMENT '发布人id',
  COMMENT = '视频数据实体';
