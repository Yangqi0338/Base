ALTER TABLE
  `settle_order_wait` MODIFY COLUMN `supplier_id` bigint NULL COMMENT '供应商ID',
  MODIFY COLUMN `order_no` varchar(255) NULL COMMENT '交易单号

<p>原 spu_order_id 列, slug42 起已存 order 主键值, 本次改名并转业务单号</p>',
  MODIFY COLUMN `sku_order_id` bigint NULL COMMENT 'sku订单ID',
  MODIFY COLUMN `type` int NULL COMMENT '类型(0 商品 1 运费 2 售后)',
  MODIFY COLUMN `order_money` bigint NULL COMMENT '订单结算金额',
  MODIFY COLUMN `spu_id` bigint NULL COMMENT 'SPU_ID',
  MODIFY COLUMN `sku_id` bigint NULL COMMENT 'SKU_ID',
  MODIFY COLUMN `sku_count` int NULL COMMENT 'sku数量',
  MODIFY COLUMN `settle_state` int NULL COMMENT '结算状态[1是|启用,0否|禁用]',
  MODIFY COLUMN `settle_time` datetime NULL COMMENT '结算时间',
  MODIFY COLUMN `refund_id` bigint NULL COMMENT '售后单ID',
  MODIFY COLUMN `refund_state` int NULL COMMENT '售后状态(对齐源 refund_state 列语义, 迁移补映射)[0待渠道商审核,2待供应商审核,4待提交物流,6待确认收货,7待平台介入,8平台介入中,9退款中,10已完成,-2已拒绝,-4已关闭]',
  MODIFY COLUMN `settle_record_id` bigint NULL COMMENT '结算单ID',
  MODIFY COLUMN `refund_amount` bigint NULL COMMENT '售后金额 默认0',
  MODIFY COLUMN `settle_time_node` bigint NULL COMMENT '结算时间节点(时间戳)',
  COMMENT = '待结算订单信息表';
