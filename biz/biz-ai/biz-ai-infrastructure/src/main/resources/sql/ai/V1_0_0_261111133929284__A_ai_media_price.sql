ALTER TABLE
  `ai_media_price` MODIFY COLUMN `model_cost` bigint NOT NULL COMMENT '模型成本(算力(个))',
  MODIFY COLUMN `unit_price` bigint NOT NULL COMMENT '平台售价(算力(个))';
