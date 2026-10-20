ALTER TABLE
  `ship_address` MODIFY COLUMN `is_default` int NULL COMMENT '是否默认地址; 落库 0/1, 见 {@link CommonEnum.YesOrNo}[1是|启用,0否|禁用]';
