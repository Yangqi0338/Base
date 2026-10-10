CREATE TABLE `ai_video_slot` (
  `id` bigint NOT NULL COMMENT '主键ID',
  `task_no` varchar(64) NOT NULL COMMENT '平台任务号',
  `slot_no` int NULL COMMENT '全局槽位编号，释放后为空',
  `released` int NOT NULL COMMENT '是否已经释放',
  `executor` json NULL COMMENT '操作人信息',
  `update_time` datetime NULL COMMENT '更新时间',
  `del_flag` int NULL DEFAULT 0 COMMENT '逻辑删除标记(正常 0, 删除为 NULL(确保唯一索引生效))',
  `creator_id` bigint NULL COMMENT '创建人id',
  `create_time` datetime NULL COMMENT '创建时间',
  PRIMARY KEY (`id`),
  INDEX `auto_idx_held`(`released`),
  UNIQUE INDEX `auto_idx_slotNo_unique`(`slot_no`),
  UNIQUE INDEX `auto_idx_taskNo_unique`(`task_no`)
) COMMENT = '视频生成槽位';
