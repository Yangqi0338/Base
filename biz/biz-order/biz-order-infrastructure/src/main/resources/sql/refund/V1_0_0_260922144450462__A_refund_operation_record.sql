ALTER TABLE
  `refund_operation_record` MODIFY COLUMN `before_state` int NULL COMMENT '操作前售后单状态',
  MODIFY COLUMN `after_state` int NULL COMMENT '操作后售后单状态';
