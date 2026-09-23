ALTER TABLE
  `third_party_order_record` MODIFY COLUMN `platform_type` varchar(255) NULL COMMENT '平台类型',
  MODIFY COLUMN `biz_order_no` varchar(255) NULL COMMENT '业务订单号',
  MODIFY COLUMN `third_order_no` varchar(255) NULL COMMENT '第三方订单号',
  MODIFY COLUMN `interface_name` varchar(255) NULL COMMENT '接口名称',
  MODIFY COLUMN `request_json` json NULL COMMENT '请求参数',
  MODIFY COLUMN `response_json` json NULL COMMENT '响应结果',
  MODIFY COLUMN `request_status` int NULL COMMENT '请求状态[1成功,0失败]',
  MODIFY COLUMN `error_message` varchar(255) NULL COMMENT '错误信息',
  MODIFY COLUMN `retry_count` int NULL COMMENT '重试次数',
  MODIFY COLUMN `next_retry_time` datetime NULL COMMENT '下次重试时间',
  COMMENT = '第三方订单请求数据对象 (DO)';
