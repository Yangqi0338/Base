ALTER TABLE
  `refund` MODIFY COLUMN `refund_state` int NULL COMMENT '售后状态',
  MODIFY COLUMN `refund_type` int NULL COMMENT '售后类型',
  DROP INDEX `auto_idx_refund_code`;
