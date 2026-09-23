ALTER TABLE
  `config_channel` MODIFY COLUMN `channel_id` bigint NULL COMMENT '渠道商id',
  MODIFY COLUMN `platform_config` json NULL COMMENT '平台服务费',
  MODIFY COLUMN `operator_config` json NULL COMMENT '运营商服务费',
  MODIFY COLUMN `platform_now_value` double(6, 2) NULL COMMENT '平台当前服务费',
  MODIFY COLUMN `operator_now_value` double(6, 2) NULL COMMENT '运营商当前服务费',
  MODIFY COLUMN `pallet_scope` int NULL COMMENT '选品范围[1全平台商品,2绑定的市场商品]',
  COMMENT = '渠道商服务费配置 DO';
