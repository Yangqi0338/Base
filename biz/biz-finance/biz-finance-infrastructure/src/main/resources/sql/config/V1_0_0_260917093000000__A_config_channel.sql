ALTER TABLE
  `config_channel` ADD COLUMN `pallet_scope` int NULL DEFAULT 1 COMMENT '选品范围: 1=全平台商品, 2=绑定的市场商品' AFTER `operator_now_value`;
