ALTER TABLE
  `user_lecturer_follow` MODIFY COLUMN `user_id` bigint NULL COMMENT '用户ID',
  MODIFY COLUMN `lecturer_id` bigint NULL COMMENT '讲师ID(关联讲师表主键)',
  MODIFY COLUMN `follow_time` datetime NULL COMMENT '关注时间',
  COMMENT = '用户关注讲师数据对象';
