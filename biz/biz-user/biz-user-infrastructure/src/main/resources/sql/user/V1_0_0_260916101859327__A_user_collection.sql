ALTER TABLE
  `user_collection`
ADD
  COLUMN `collection_time` datetime NULL COMMENT '收藏时间' AFTER `main_image`;
