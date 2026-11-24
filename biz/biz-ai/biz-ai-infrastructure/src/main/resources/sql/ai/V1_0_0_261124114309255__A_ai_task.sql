ALTER TABLE
  `ai_task` MODIFY COLUMN `batch_no` varchar(64) NULL COMMENT '批次号(服务端分配, 同批次任务共享; 单任务入口按批次 1 分配)';
