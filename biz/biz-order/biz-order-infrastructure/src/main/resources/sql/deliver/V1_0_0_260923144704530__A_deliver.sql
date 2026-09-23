ALTER TABLE
  `deliver` MODIFY COLUMN `order_no` varchar(255) NULL COMMENT 'SPU订单ID',
  MODIFY COLUMN `deliver_username` varchar(255) NULL COMMENT '发货人用户名',
  MODIFY COLUMN `express_company_name` varchar(255) NULL COMMENT '物流公司名称',
  MODIFY COLUMN `express_no` varchar(255) NULL COMMENT '物流单号',
  MODIFY COLUMN `express_mobile` varchar(255) NULL COMMENT '快递联系电话',
  MODIFY COLUMN `item` json NULL COMMENT '发货明细';
