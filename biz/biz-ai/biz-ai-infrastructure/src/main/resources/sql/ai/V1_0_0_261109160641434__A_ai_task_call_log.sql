ALTER TABLE
  `ai_task_call_log` MODIFY COLUMN `biz_type` varchar(32) NOT NULL COMMENT '业务类型(取 AiEnum.TaskBizType 枚举名)';
