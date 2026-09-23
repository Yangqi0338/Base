ALTER TABLE
  `user_follow` MODIFY COLUMN `follower_id` bigint NULL COMMENT '关注者',
  MODIFY COLUMN `following_id` bigint NULL COMMENT '被关注者',
  COMMENT = '用户关注持久化对象';
