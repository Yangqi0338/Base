CREATE TABLE `ai_prompt_template_scene` (
  `id` bigint NOT NULL COMMENT '主键ID',
  `template_id` bigint NOT NULL COMMENT '提示词模板主键',
  `scene_code` varchar(32) NOT NULL COMMENT 'AI 使用场景编码',
  `executor` json NULL COMMENT '操作人信息',
  `update_time` datetime NULL COMMENT '更新时间',
  `del_flag` int NULL DEFAULT 0 COMMENT '逻辑删除标记(正常 0, 删除为 NULL(确保唯一索引生效))',
  `creator_id` bigint NULL COMMENT '创建人id',
  `create_time` datetime NULL COMMENT '创建时间',
  PRIMARY KEY (`id`),
  INDEX `auto_idx_scene`(`scene_code`, `del_flag`),
  UNIQUE INDEX `auto_idx_template_scene`(`template_id`, `scene_code`, `del_flag`)
) COMMENT = 'AI 提示词模板与使用场景关联';
