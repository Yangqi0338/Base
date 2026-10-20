ALTER TABLE
  `refund`
ADD
  COLUMN `channel_margin_amount` bigint NULL COMMENT '渠道商应返毛利 (分)' AFTER `store_amount`;
