ALTER TABLE
  `settle_record_item` MODIFY COLUMN `settle_record_id` bigint NULL COMMENT '结算记录ID',
  MODIFY COLUMN `spu_id` bigint NULL COMMENT 'SPU_ID',
  MODIFY COLUMN `spu_name` varchar(255) NULL COMMENT 'spu名称',
  MODIFY COLUMN `spu_img` varchar(255) NULL COMMENT 'spu图片',
  MODIFY COLUMN `sku_settle_detail` varchar(255) NULL COMMENT 'sku订单结算信息',
  MODIFY COLUMN `settle_money` bigint NULL COMMENT '结算金额',
  MODIFY COLUMN `settle_goods_num` int NULL COMMENT '结算商品数量',
  MODIFY COLUMN `spu_freight` bigint NULL COMMENT '结算运费',
  COMMENT = '结算记录明细表';
