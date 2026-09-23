ALTER TABLE
  `settle_goods` MODIFY COLUMN `supplier_id` bigint NULL COMMENT '供应商ID',
  MODIFY COLUMN `spu_id` bigint NULL COMMENT 'SPU_ID',
  MODIFY COLUMN `next_settle_time` datetime NULL COMMENT '下次结算时间',
  MODIFY COLUMN `settle_num` int NULL COMMENT '结算次数',
  MODIFY COLUMN `settle_money` bigint NULL COMMENT '结算金额',
  MODIFY COLUMN `settle_goods_num` int NULL COMMENT '结算商品数量',
  MODIFY COLUMN `up_num` int NULL COMMENT '账期修改次数',
  COMMENT = '结算商品信息表';
