ALTER TABLE
  `level` MODIFY COLUMN `enable` int NULL COMMENT '是否开启: 是 / 否, 落库 0/1, 见 {@link CommonEnum.YesOrNo}[1是|启用,0否|禁用]';
