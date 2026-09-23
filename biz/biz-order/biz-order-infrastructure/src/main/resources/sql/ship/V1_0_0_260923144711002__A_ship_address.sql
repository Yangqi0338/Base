ALTER TABLE
  `ship_address` MODIFY COLUMN `ship_area` varchar(255) NULL COMMENT '收货地区, 例如: 辽宁省,沈阳市,铁西区,XXX镇',
  MODIFY COLUMN `ship_name` varchar(255) NULL COMMENT '收货联系人姓名',
  MODIFY COLUMN `ship_address` varchar(255) NULL COMMENT '收货地址, 如创业路东',
  MODIFY COLUMN `ship_phone` bigint NULL COMMENT '联系方式',
  MODIFY COLUMN `ship_zip_code` varchar(255) NULL COMMENT '收货邮编',
  MODIFY COLUMN `ship_province_code` int NULL COMMENT '收货地址编码, 省 CODE, 6 位',
  MODIFY COLUMN `ship_city_code` int NULL COMMENT '收货地址编码, 市 CODE, 6 位',
  MODIFY COLUMN `ship_area_code` int NULL COMMENT '收货地址编码, 区 CODE, 6 位',
  MODIFY COLUMN `is_default` int NULL COMMENT '是否默认(0 否, 1 是)',
  MODIFY COLUMN `identity` int NULL COMMENT '角色类型 ID[1平台管理员,2平台员工,1000会员,1001供应商,1002渠道商,1003服务商,1004脉脉通渠道商]',
  MODIFY COLUMN `account_id` bigint NULL COMMENT '账号 ID',
  COMMENT = '收货地址持久化对象';
