ALTER TABLE
  `settle_record`
ADD
  COLUMN `record_type` int NULL COMMENT '结算单类型(0 正常结算单 / 1 反向结算单 (售后冲正, 金额为负), 见 SettleRecordTypeEnum)' AFTER `label`,
ADD
  COLUMN `reverse_of_record_id` bigint NULL COMMENT '原结算单ID

<p>仅反向结算单使用: 指向被冲正的原结算单, 原单 + 反向单净额 = 实际应结额。正向单为 null。</p>' AFTER `record_type`,
ADD
  INDEX `auto_idx_settle_record_record_type`(`record_type`) COMMENT '结算单类型',
ADD
  INDEX `auto_idx_settle_record_reverse_of_record_id`(`reverse_of_record_id`) COMMENT '原结算单ID

<p>仅反向结算单使用: 指向被冲正的原结算单, 原单 + 反向单净额 = 实际应结额。正向单为 null。</p>';
