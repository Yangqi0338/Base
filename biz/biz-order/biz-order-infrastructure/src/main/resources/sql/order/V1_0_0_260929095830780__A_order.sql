ALTER TABLE
  `order` MODIFY COLUMN `service_amount` bigint NULL COMMENT '服务费: 渠道商应付' AFTER `store_amount`,
  MODIFY COLUMN `order_state_log` varchar(255) NULL COMMENT '订单状态流转日志(逗号分隔, 元素 name/code 双兼容解析)',
  MODIFY COLUMN `order_ext` json NULL COMMENT '订单拓展信息',
ADD
  COLUMN `spu_info_list` json NULL COMMENT 'SPU快照信息' AFTER `order_ext`;
