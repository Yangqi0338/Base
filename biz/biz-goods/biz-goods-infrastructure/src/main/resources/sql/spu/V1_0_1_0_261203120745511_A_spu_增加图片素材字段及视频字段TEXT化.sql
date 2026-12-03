ALTER TABLE `spu`
  MODIFY COLUMN `video` text NULL COMMENT '视频(JSON数组, 兼容单URL字符串)',
  MODIFY COLUMN `scrollImg` text NULL COMMENT '轮播图(JSON数组)',
  MODIFY COLUMN `detail` text NULL COMMENT '详情(JSON数组)';
