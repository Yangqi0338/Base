ALTER TABLE
  `ai_model` MODIFY COLUMN `status` tinyint NOT NULL COMMENT '模型运行状态(取 AiModelStatus 状态码)[0已停用,1运行中]';
