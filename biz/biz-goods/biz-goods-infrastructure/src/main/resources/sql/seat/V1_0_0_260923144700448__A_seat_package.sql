ALTER TABLE
  `seat_package` MODIFY COLUMN `seat_package_code` varchar(255) NULL COMMENT '席位套餐code',
  MODIFY COLUMN `seat_package_name` varchar(255) NULL COMMENT '席位套餐名称',
  MODIFY COLUMN `seat_num` int NULL COMMENT '席位个数',
  MODIFY COLUMN `package_price` bigint NULL COMMENT '套餐价格',
  MODIFY COLUMN `package_describe` varchar(255) NULL COMMENT '描述',
  MODIFY COLUMN `state` int NULL COMMENT '状态[1是|启用,0否|禁用]',
  COMMENT = '席位套餐数据对象 (DO)';
