ALTER TABLE
  `spu` MODIFY COLUMN `video` text NULL COMMENT '视频(JSON数组, 兼容单URL字符串)',
ADD
  COLUMN `image` text NULL COMMENT '图片素材(JSON数组, 兼容单URL字符串)';
