ALTER TABLE
  `project_video` MODIFY COLUMN `project_id` bigint NULL COMMENT '项目 id',
  MODIFY COLUMN `name` varchar(255) NULL COMMENT '名称',
  MODIFY COLUMN `url` varchar(255) NULL COMMENT '视频地址',
  MODIFY COLUMN `index` int NULL COMMENT '顺序({@code index} 为 SQL 保留字, 列名需反引号包裹。)',
  MODIFY COLUMN `extra` varchar(255) NULL COMMENT '视频额外信息',
  COMMENT = '项目视频数据对象';
