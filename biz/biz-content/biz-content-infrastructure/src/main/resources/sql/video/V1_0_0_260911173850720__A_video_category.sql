ALTER TABLE
  `video_category`
ADD
  COLUMN `video_count` int NULL COMMENT '视频数量' AFTER `weight`;
