ALTER TABLE
  `refund`
ADD
  COLUMN `code` varchar(255) NULL COMMENT '售后单号' AFTER `id`,
  MODIFY COLUMN `refund_state` int NULL COMMENT '售后状态[0待渠道商审核,2待供应商审核,4待提交物流,6待确认收货,7待平台介入,8平台介入中,9退款中,10已完成,-2已拒绝,-4已关闭]',
  MODIFY COLUMN `refund_type` int NULL COMMENT '售后类型[0仅退款,1退货退款]',
ADD
  INDEX `auto_idx_refund_code`(`code`) COMMENT '售后单号';
