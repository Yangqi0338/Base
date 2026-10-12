ALTER TABLE `spu`
  CHANGE COLUMN `sale_num` `sell_num` int NULL COMMENT '销量',
  DROP COLUMN `virtual_sale_num`;
