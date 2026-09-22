ALTER TABLE
  `settle_record`
ADD
  COLUMN `code` varchar(255) NULL COMMENT '结算单号' AFTER `id`,
ADD
  INDEX `auto_idx_settle_record_code`(`code`) COMMENT '结算单号';
