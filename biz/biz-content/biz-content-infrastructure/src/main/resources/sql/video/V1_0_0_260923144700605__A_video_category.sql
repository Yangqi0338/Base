ALTER TABLE
  `video_category` MODIFY COLUMN `name` varchar(255) NULL COMMENT '分类名称',
  MODIFY COLUMN `sort` int NULL COMMENT '排序值(小于100)',
  MODIFY COLUMN `is_enabled` int NULL COMMENT '是否启用(0-禁用, 1-启用)[1是|启用,0否|禁用]',
  MODIFY COLUMN `recommend_groups` varchar(255) NULL COMMENT '推荐人群(逗号分隔)',
  MODIFY COLUMN `weight` int NULL COMMENT '权重值',
  MODIFY COLUMN `video_count` int NULL COMMENT '视频数量',
  COMMENT = '视频分类数据实体';
