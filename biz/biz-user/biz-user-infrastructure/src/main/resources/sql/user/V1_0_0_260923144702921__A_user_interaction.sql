ALTER TABLE
  `user_interaction` MODIFY COLUMN `user_id` bigint NULL COMMENT '操作人ID(关联用户表)',
  MODIFY COLUMN `publisher_id` bigint NULL COMMENT '被操作对象发布者ID(视频/商品的发布者，关联用户表)',
  MODIFY COLUMN `store_id` bigint NULL COMMENT '门店ID',
  MODIFY COLUMN `target_type` varchar(16) NULL COMMENT '被操作对象类型[USER_VIDEO用户视频,PRODUCT商品,PRODUCT_VIDEO商品视频,INFLUENCER_VIDEO达人视频,ARTICLE文章]',
  MODIFY COLUMN `target_id` bigint NULL COMMENT '被操作对象ID(视频ID或商品ID，与targetType对应)',
  MODIFY COLUMN `action_type` varchar(5) NULL COMMENT '操作类型[VIEW浏览,LIKE点赞,SHARE转发]',
  COMMENT = '用户互动操作持久化对象（存储点赞、转发记录）';
