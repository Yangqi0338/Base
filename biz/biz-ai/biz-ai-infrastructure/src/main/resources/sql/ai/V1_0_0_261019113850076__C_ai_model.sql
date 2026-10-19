CREATE TABLE `ai_model` (
  `id` bigint NOT NULL COMMENT '主键ID',
  `model_code` varchar(64) NOT NULL COMMENT '模型编码(全平台唯一)',
  `model_name` varchar(128) NOT NULL COMMENT '模型名称',
  `provider_code` varchar(64) NOT NULL COMMENT '供应商代码(模型归属的供应商通道标识)',
  `model_type` varchar(32) NOT NULL COMMENT '模型能力类型(取 AiModelType 枚举名)',
  `status` tinyint NOT NULL COMMENT '模型运行状态(取 AiModelStatus 状态码)',
  `icon` varchar(500) NULL COMMENT '模型图标',
  `executor` json NULL COMMENT '操作人信息',
  `update_time` datetime NULL COMMENT '更新时间',
  `del_flag` int NULL DEFAULT 0 COMMENT '逻辑删除标记(正常 0, 删除为 NULL(确保唯一索引生效))',
  `creator_id` bigint NULL COMMENT '创建人id',
  `create_time` datetime NULL COMMENT '创建时间',
  PRIMARY KEY (`id`),
  INDEX `auto_idx_type_status`(`model_type`, `status`, `del_flag`),
  UNIQUE INDEX `auto_idx_model_code`(`model_code`)
) COMMENT = 'AI 模型主数据

<p>平台维护的模型清单, 记录模型标识与供应商通道代码; 场景能力参数见场景配置</p>';
