ALTER TABLE
  `ai_task` MODIFY COLUMN `biz_type` varchar(32) NOT NULL COMMENT '业务类型(取 AiEnum.TaskBizType 枚举名)',
  MODIFY COLUMN `status` tinyint NOT NULL COMMENT '任务状态(取 AiEnum.TaskStatus 状态码)';
