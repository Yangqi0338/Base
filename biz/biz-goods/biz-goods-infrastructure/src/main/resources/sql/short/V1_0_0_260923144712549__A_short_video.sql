ALTER TABLE
  `short_video` MODIFY COLUMN `path` varchar(255) NULL COMMENT '视频路径',
  MODIFY COLUMN `cover_path` varchar(255) NULL COMMENT '封面路径',
  COMMENT = '商品-短视频数据对象';
