ALTER TABLE
  `ai_prompt_template` MODIFY COLUMN `category` varchar(32) NULL COMMENT '提示词分类[PRODUCT_DEMO产品演示,TRUST_ENDORSEMENT信任背书,EXPERIENCE_TEST体验实测,STORY_DRAMA剧情演绎]',
  MODIFY COLUMN `name` varchar(15) NOT NULL COMMENT '提示词标题',
  MODIFY COLUMN `subtitle` varchar(50) NULL COMMENT '提示词副标题',
  MODIFY COLUMN `content` text NOT NULL COMMENT '提示词描述',
  MODIFY COLUMN `image_urls` json NULL COMMENT '关联素材图片地址列表',
  MODIFY COLUMN `videos` json NULL COMMENT '关联素材视频列表';
