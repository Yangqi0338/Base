ALTER TABLE `store_goods`
  MODIFY COLUMN `virtual_sale_num` int NULL COMMENT '虚拟销量(创建时随机 0~1000)';
