ALTER TABLE
  `model_shop_order_record` MODIFY COLUMN `store_id` bigint NULL COMMENT '门店id',
  MODIFY COLUMN `model_shop_id` bigint NULL COMMENT '样板店ID',
  MODIFY COLUMN `type` varchar(255) NULL COMMENT '订单类型',
  MODIFY COLUMN `amount` bigint NULL COMMENT '金额',
  COMMENT = '样板店订单记录(DB 表 model_shop_order_record)';
