ALTER TABLE `order`
  ADD COLUMN `supplier_id` bigint NULL COMMENT '供应商ID' AFTER `channel_id`;
