ALTER TABLE
  `lecturer` MODIFY COLUMN `lecturer_name` varchar(255) NULL COMMENT '讲师名称(即渠道商名称)',
  MODIFY COLUMN `main_account` varchar(255) NULL COMMENT '主体账号(展示用字符串)',
  MODIFY COLUMN `main_account_id` bigint NULL COMMENT '主体账号ID(关联主体账号表主键)',
  MODIFY COLUMN `lecturer_category_id` bigint NULL COMMENT '讲师分类ID(关联讲师分类表主键)',
  MODIFY COLUMN `lecturer_category_name` varchar(255) NULL COMMENT '讲师分类名称(冗余存储便于展示)',
  MODIFY COLUMN `course_count` int NULL COMMENT '课程数量',
  MODIFY COLUMN `follow_count` int NULL COMMENT '被关注人数累计值',
  MODIFY COLUMN `personal_intro` varchar(255) NULL COMMENT '个人简介',
  MODIFY COLUMN `cover_image_url` varchar(255) NULL COMMENT '封面图URL',
  MODIFY COLUMN `avatar_url` varchar(255) NULL COMMENT '头像URL',
  MODIFY COLUMN `is_enabled` int NULL COMMENT '是否启用(0-禁用, 1-启用)[1是|启用,0否|禁用]',
  MODIFY COLUMN `is_top` int NULL COMMENT '是否金牌(0-否, 1-是)[1是|启用,0否|禁用]',
  COMMENT = '讲师数据对象';
