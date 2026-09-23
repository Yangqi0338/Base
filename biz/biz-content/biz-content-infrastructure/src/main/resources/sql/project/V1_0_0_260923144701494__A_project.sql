ALTER TABLE
  `project` MODIFY COLUMN `name` varchar(255) NULL COMMENT '名称',
  MODIFY COLUMN `desc` varchar(255) NULL COMMENT '简介({@code desc} 为 SQL 保留字, 列名需反引号包裹。)',
  MODIFY COLUMN `province` int NULL COMMENT '省编码',
  MODIFY COLUMN `city` int NULL COMMENT '市编码',
  MODIFY COLUMN `area` int NULL COMMENT '区编码',
  MODIFY COLUMN `basic_amount` bigint NULL COMMENT '合作金额(Money 类型, 落库 BIGINT 分)',
  MODIFY COLUMN `flags` varchar(255) NULL COMMENT '标签(逗号分隔串)',
  MODIFY COLUMN `detail` text NULL COMMENT '详情',
  MODIFY COLUMN `interest_num` int NULL COMMENT '意向人数',
  MODIFY COLUMN `interest_person` varchar(255) NULL COMMENT '意向人',
  COMMENT = '项目数据对象';
