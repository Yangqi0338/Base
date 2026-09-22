ALTER TABLE
  `settle_order_wait` MODIFY COLUMN `refund_state` int NULL COMMENT '售后状态(对齐源 refund_state 列语义, 迁移补映射)[0待渠道商审核,2待供应商审核,4待提交物流,6待确认收货,7待平台介入,8平台介入中,9退款中,10已完成,-2已拒绝,-4已关闭]';
