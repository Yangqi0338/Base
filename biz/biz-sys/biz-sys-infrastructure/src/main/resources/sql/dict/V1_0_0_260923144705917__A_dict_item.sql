ALTER TABLE
  `dict_item` MODIFY COLUMN `dict_id` bigint NULL COMMENT '父字典 id',
  MODIFY COLUMN `item_key` varchar(255) NULL COMMENT '条目键',
  MODIFY COLUMN `item_value` varchar(255) NULL COMMENT '条目值',
  MODIFY COLUMN `sort` int NULL COMMENT '排序(升序)',
  COMMENT = '字典条目数据对象';
