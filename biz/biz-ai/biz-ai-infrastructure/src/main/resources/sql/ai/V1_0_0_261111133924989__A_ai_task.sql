ALTER TABLE
  `ai_task` MODIFY COLUMN `cost` bigint NOT NULL COMMENT '冻结消耗(算力(个); 返还与核销一律读此快照)',
  MODIFY COLUMN `model_cost` bigint NULL COMMENT '模型成本(算力(个); 平台成本冻结快照, 仅用于调用日志计费展示)';
