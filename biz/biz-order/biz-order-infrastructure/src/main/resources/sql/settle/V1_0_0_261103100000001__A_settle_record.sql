ALTER TABLE
  `settle_record`
ADD
  COLUMN `deposit_amount` bigint NULL COMMENT '保证金抽成金额(打款时按 depositSettleSub% 划入保证金的部分, 实际到收益账户 = settle_money - deposit_amount)' AFTER `refund_amount`;
