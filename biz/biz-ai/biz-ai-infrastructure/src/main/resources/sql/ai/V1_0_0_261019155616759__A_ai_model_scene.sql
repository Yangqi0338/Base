ALTER TABLE
  `ai_model_scene`
ADD
  COLUMN `scene_prompt` text NULL COMMENT '场景提示(纯文本, 平台按场景维护的提示词内容, 可空)' AFTER `description_limit`;
