ALTER TABLE
  `refund_operation_record` MODIFY COLUMN `operator_client` varchar(11) NULL COMMENT '操作方客户端类型[admin平台端,partner服务商端,channel渠道商端,supplier供应商端,mmt_channel脉脉通渠道商端,user用户端]',
  MODIFY COLUMN `before_state` int NULL COMMENT '操作前售后单状态[0待渠道商审核,2待供应商审核,4待提交物流,6待确认收货,7待平台介入,8平台介入中,9退款中,10已完成,-2已拒绝,-4已关闭]',
  MODIFY COLUMN `after_state` int NULL COMMENT '操作后售后单状态[0待渠道商审核,2待供应商审核,4待提交物流,6待确认收货,7待平台介入,8平台介入中,9退款中,10已完成,-2已拒绝,-4已关闭]';
