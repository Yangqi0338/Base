ALTER TABLE
  `ai_call_log` MODIFY COLUMN `call_type` varchar(255) NULL COMMENT '调用类型(本表仅承载 token 计量类调用（对话/嵌入），当前恒为 CHAT)';
