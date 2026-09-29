ALTER TABLE
  `sku_order` MODIFY COLUMN `supplier_amount` bigint NULL COMMENT '货款金额' AFTER `freight_amount`,
ADD
  COLUMN `service_amount` bigint NULL COMMENT '服务费: 渠道商应付' AFTER `discount_amount`,
ADD
  COLUMN `channel_pay_amount` bigint NULL COMMENT '渠道商支付金额 = goodsAmount + serviceAmount' AFTER `service_amount`,
ADD
  COLUMN `pay_amount` bigint NULL COMMENT '会员支付金额' AFTER `total_amount`,
ADD
  COLUMN `account_id` bigint NULL COMMENT '供应商ID' AFTER `order_state`,
ADD
  COLUMN `platform_type` varchar(255) NULL COMMENT '订单来源平台(null=内部单, 三方单必有值)' AFTER `account_id`,
  MODIFY COLUMN `spu_name` varchar(255) NULL COMMENT 'spu名称',
  MODIFY COLUMN `order_sku_info` json NULL COMMENT 'SKU信息',
  MODIFY COLUMN `order_state_log` varchar(255) NULL COMMENT '订单状态流转日志(逗号隔开, 元素 name/code 双兼容解析)',
  DROP INDEX `auto_idx_sku_order_supplier_id`,
ADD
  INDEX `auto_idx_sku_order_account_id`(`account_id`) COMMENT '供应商ID';
