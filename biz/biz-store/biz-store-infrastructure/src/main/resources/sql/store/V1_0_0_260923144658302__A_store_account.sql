ALTER TABLE
  `store_account` MODIFY COLUMN `store_id` bigint NULL COMMENT '门店id',
  MODIFY COLUMN `account_id` bigint NULL COMMENT '客户id',
  MODIFY COLUMN `channel_id` bigint NULL COMMENT '渠道商ID',
  MODIFY COLUMN `last_view_time` datetime NULL COMMENT '最后进店时间',
  MODIFY COLUMN `last_pay_time` datetime NULL COMMENT '最后支付时间',
  MODIFY COLUMN `last_pay_amount` bigint NULL COMMENT '最后支付金额',
  MODIFY COLUMN `relation_type` int NULL COMMENT '0:未拉黑，1已拉黑',
  MODIFY COLUMN `defult` int NULL COMMENT '是否默认：1 是[1是|启用,0否|禁用]',
  COMMENT = '门店客户表';
