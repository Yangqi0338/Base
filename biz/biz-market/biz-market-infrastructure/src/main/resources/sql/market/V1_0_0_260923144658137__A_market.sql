ALTER TABLE
  `market` MODIFY COLUMN `market_name` varchar(255) NULL COMMENT '市场名称',
  MODIFY COLUMN `market_logo` varchar(255) NULL COMMENT '市场logo',
  MODIFY COLUMN `market_desc` varchar(255) NULL COMMENT '市场简介',
  MODIFY COLUMN `category_id` bigint NULL COMMENT '分类id',
  MODIFY COLUMN `goods_num` int NULL COMMENT '商品数量',
  MODIFY COLUMN `sub_bind_num` int NULL COMMENT '渠道商绑定数',
  MODIFY COLUMN `sell_num` int NULL COMMENT '商品总销量',
  MODIFY COLUMN `sell_amount` bigint NULL COMMENT '总销售额',
  MODIFY COLUMN `market_type` varchar(9) NULL COMMENT '市场类型[GENERAL普通市场,SPECIAL专区市场,GOLD_ZONE黄金专区]';
