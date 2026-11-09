ALTER TABLE
  `ai_model_scene` MODIFY COLUMN `scene_code` varchar(32) NOT NULL COMMENT '场景编码(取 AiEnum.ModelSceneCode 枚举名)';
