ALTER TABLE
  `ai_task`
ADD
  COLUMN `video_version` bigint NULL COMMENT '视频并发版本' AFTER `finish_time`,
ADD
  COLUMN `video_submit_params` text NULL COMMENT '视频最终提交参数(已补齐模型默认值的 JSON 快照)' AFTER `video_version`,
ADD
  COLUMN `next_action_at` datetime NULL COMMENT '下次推进时间' AFTER `video_submit_params`,
ADD
  COLUMN `provider_submitted_at` datetime NULL COMMENT '供应商提交开始时间' AFTER `next_action_at`,
ADD
  COLUMN `hard_deadline` datetime NULL COMMENT '供应商结果有效截止时间' AFTER `provider_submitted_at`,
ADD
  COLUMN `provider_trace_id` varchar(255) NULL COMMENT '供应商追踪号' AFTER `hard_deadline`,
ADD
  INDEX `auto_idx_video_due`(
    `biz_type`,
    `status`,
    `next_action_at`,
    `del_flag`,
    `id`
  );
