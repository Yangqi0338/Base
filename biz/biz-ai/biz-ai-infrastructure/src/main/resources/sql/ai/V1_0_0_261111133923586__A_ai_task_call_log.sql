ALTER TABLE
  `ai_task_call_log` MODIFY COLUMN `model_cost` bigint NULL COMMENT '模型成本(算力(个))',
  MODIFY COLUMN `revenue` bigint NULL COMMENT '营收(算力(个))',
  COMMENT = 'AI 调用日志数据实体

<p>追加写入, 一行 = 一次模型调用尝试; 生图/生视频共用</p>';
