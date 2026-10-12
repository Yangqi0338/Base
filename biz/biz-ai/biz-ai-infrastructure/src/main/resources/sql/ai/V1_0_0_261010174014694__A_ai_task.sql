ALTER TABLE
  `ai_task`
ADD
  INDEX `auto_idx_video_due`(
    `biz_type`,
    `status`,
    `next_action_at`,
    `del_flag`,
    `id`
  ),
  COMMENT = 'AI 生成任务数据实体

<p>生图/生视频共用一张任务表, 差异只在产出载体与供应商通道</p>';
