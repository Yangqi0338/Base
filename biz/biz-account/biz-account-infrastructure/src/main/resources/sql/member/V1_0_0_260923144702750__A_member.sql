ALTER TABLE
  `member` MODIFY COLUMN `name` varchar(255) NULL COMMENT '用户名称',
  MODIFY COLUMN `background_img` varchar(255) NULL COMMENT '背景图',
  MODIFY COLUMN `gender` int NULL COMMENT '性别[0男,1女]',
  MODIFY COLUMN `birthday` date NULL COMMENT '生日',
  MODIFY COLUMN `residence` varchar(255) NULL COMMENT '常住地(省份, 城市, 区县)',
  MODIFY COLUMN `wx_id` varchar(255) NULL COMMENT '微信ID',
  MODIFY COLUMN `channel_id` bigint NULL COMMENT '渠道商ID',
  COMMENT = 'c端客户';
