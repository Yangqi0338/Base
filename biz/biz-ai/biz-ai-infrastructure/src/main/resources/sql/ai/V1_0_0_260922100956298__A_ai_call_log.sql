ALTER TABLE
  `ai_call_log` MODIFY COLUMN `account_id` bigint NULL COMMENT '账号 ID(租户隔离字段)',
  MODIFY COLUMN `identity` varchar(255) NULL COMMENT '身份',
  MODIFY COLUMN `client` varchar(255) NULL COMMENT '端',
  MODIFY COLUMN `agent_type` varchar(255) NULL COMMENT 'Agent 类型(取 AiAgentType 枚举名)',
  MODIFY COLUMN `session_id` varchar(255) NULL COMMENT '会话 ID(会话为内存态, 服务重启后失效更换)',
  MODIFY COLUMN `call_id` varchar(255) NULL COMMENT '单次调用 ID(每次 AI 调用生成一个雪花, 用于区分同一会话内的多次调用)',
  MODIFY COLUMN `call_type` varchar(255) NULL COMMENT '调用类型(CHAT/EMBEDDING/IMAGE/VIDEO)',
  MODIFY COLUMN `model_name` varchar(255) NULL COMMENT '模型名',
  COMMENT = 'AI 调用日志（每次 AI 调用自动记录 token 消耗）';
