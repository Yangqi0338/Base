ALTER TABLE
  `order`
ADD
  COLUMN `delivered_time` datetime NULL COMMENT '发货完成时间' AFTER `close_time`,
  COLUMN `receive_time` datetime NULL COMMENT '确认收货时间' AFTER `delivered_time`;
