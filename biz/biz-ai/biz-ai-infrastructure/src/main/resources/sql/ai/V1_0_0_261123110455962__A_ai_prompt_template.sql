ALTER TABLE
  `ai_prompt_template`
ADD
  COLUMN `category` varchar(32) NULL COMMENT 'category[PRODUCT_DEMO产品演示,TRUST_ENDORSEMENT信任背书,EXPERIENCE_TEST体验实测,STORY_DRAMA剧情演绎]' AFTER `type`,
ADD
  COLUMN `subtitle` varchar(50) NULL COMMENT 'subtitle' AFTER `name`,
ADD
  COLUMN `image_urls` json NULL COMMENT 'imageUrls' AFTER `content`,
ADD
  COLUMN `videos` json NULL COMMENT 'videos' AFTER `image_urls`;
