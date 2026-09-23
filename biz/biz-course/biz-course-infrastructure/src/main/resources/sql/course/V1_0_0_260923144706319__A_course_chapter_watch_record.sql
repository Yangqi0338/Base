ALTER TABLE
  `course_chapter_watch_record` MODIFY COLUMN `user_id` bigint NULL COMMENT '用户ID',
  MODIFY COLUMN `course_id` bigint NULL COMMENT '课程ID(关联课程表主键)',
  MODIFY COLUMN `course_chapter_id` bigint NULL COMMENT '章节ID(关联课程章节表主键)',
  MODIFY COLUMN `course_no` varchar(255) NULL COMMENT '课程编码(冗余字段)',
  MODIFY COLUMN `chapter_num` int NULL COMMENT '章节数(冗余字段)',
  MODIFY COLUMN `is_watched` int NULL COMMENT '是否观看过[1是|启用,0否|禁用]',
  MODIFY COLUMN `watch_duration_centisecond` int NULL COMMENT '累计观看时长(单位百分秒, 预留字段)',
  MODIFY COLUMN `last_watch_position_centisecond` int NULL COMMENT '上次观看位置(单位百分秒, 断点续播预留字段)',
  MODIFY COLUMN `watch_time` datetime NULL COMMENT '首次观看时间(即完成时间)',
  MODIFY COLUMN `total_watch_times` int NULL COMMENT '累计观看次数',
  COMMENT = '课程章节观看记录数据对象';
