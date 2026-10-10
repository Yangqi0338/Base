ALTER TABLE
  `ai_video_slot`
ADD
  COLUMN `slot_no` int NULL COMMENT '全局槽位编号(取值 1 至全局上限，释放后为空以保留占用历史)' AFTER `id`,
ADD
  UNIQUE INDEX `auto_idx_slotNo_unique`(`slot_no`);
