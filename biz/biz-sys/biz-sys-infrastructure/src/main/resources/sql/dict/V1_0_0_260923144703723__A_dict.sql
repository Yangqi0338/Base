ALTER TABLE
  `dict` MODIFY COLUMN `code` bigint NULL COMMENT '字典业务键

<p>稳定业务键, 对应 DictEnum.Key 写死码值, 与物理主键 id 解耦</p>',
  MODIFY COLUMN `value` json NULL COMMENT '字典值',
  MODIFY COLUMN `desc` varchar(255) NULL COMMENT '字典描述',
  COMMENT = '字典数据对象';
