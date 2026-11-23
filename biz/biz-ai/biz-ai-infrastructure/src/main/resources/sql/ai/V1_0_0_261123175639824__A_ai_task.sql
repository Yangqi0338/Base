ALTER TABLE
  `ai_task`
ADD
  COLUMN `batch_no` varchar(64) NULL COMMENT '批次号(批量生成时由服务端分配, 同批次任务共享; 单任务入口为空)' AFTER `task_no`,
ADD
  INDEX `auto_idx_account_batch`(`account_id`, `batch_no`, `del_flag`, `id`);
