ALTER TABLE
  `spu_attribute` MODIFY COLUMN `spu_id` bigint NULL COMMENT 'spuId(查询)',
  MODIFY COLUMN `type` int NULL COMMENT '类型(查询)[0销售属性,1参数属性]',
  MODIFY COLUMN `name` varchar(255) NULL COMMENT '名称',
  MODIFY COLUMN `value` text NULL COMMENT '手动添加规格或参数的值，参数单值',
  COMMENT = 'spu属性';
