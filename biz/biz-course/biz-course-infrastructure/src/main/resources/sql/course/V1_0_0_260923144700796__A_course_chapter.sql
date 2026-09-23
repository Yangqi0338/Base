ALTER TABLE
  `course_chapter` MODIFY COLUMN `course_id` bigint NULL COMMENT '所属课程ID(关联课程表主键)',
  MODIFY COLUMN `title` varchar(255) NULL COMMENT '章节标题',
  MODIFY COLUMN `chapter_num` int NULL COMMENT '章节数(从1开始, 同一课程下不重复)',
  MODIFY COLUMN `virtual_study_count` int NULL COMMENT '虚拟学习人数',
  MODIFY COLUMN `is_free` int NULL COMMENT '是否免费[1是|启用,0否|禁用]',
  MODIFY COLUMN `self_media_url` varchar(255) NULL COMMENT '自媒体上传视频URL',
  MODIFY COLUMN `external_media_url` varchar(255) NULL COMMENT '外部自媒体链接',
  MODIFY COLUMN `publish_time` datetime NULL COMMENT '发布时间',
  MODIFY COLUMN `duration_centisecond` int NULL COMMENT '章节视频时长(单位百分秒)',
  MODIFY COLUMN `duration_desc` varchar(255) NULL COMMENT '时长描述(冗余字段用于前端展示)',
  MODIFY COLUMN `is_enabled` int NULL COMMENT '是否启用[1是|启用,0否|禁用]',
  COMMENT = '课程章节数据对象

<p>{@code courseId} 指向 {@code course.id}(源字段注释写"课程编号", 实际类型与用法均为课程主键)。
时长列单位为百分秒, 入参单位为秒, 换算在仓储实现完成。</p>';
