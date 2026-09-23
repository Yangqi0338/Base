ALTER TABLE
  `settle_record` MODIFY COLUMN `code` varchar(255) NULL COMMENT '结算单号',
  MODIFY COLUMN `supplier_id` bigint NULL COMMENT '供应商ID',
  MODIFY COLUMN `settle_time` datetime NULL COMMENT '结算时间(版本号)',
  MODIFY COLUMN `settle_money` bigint NULL COMMENT '结算金额',
  MODIFY COLUMN `settle_goods_num` int NULL COMMENT '结算商品数量',
  MODIFY COLUMN `goods_amount` bigint NULL COMMENT '货款金额',
  MODIFY COLUMN `freight_amount` bigint NULL COMMENT '运费金额',
  MODIFY COLUMN `refund_amount` bigint NULL COMMENT '售后金额',
  MODIFY COLUMN `label` varchar(255) NULL COMMENT '标签',
  COMMENT = '结算记录表';
