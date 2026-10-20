ALTER TABLE
  `freight_template` MODIFY COLUMN `is_free_post_condition` int NULL COMMENT '是否指定条件包邮; 落库 0/1, 见 {@link CommonEnum.YesOrNo}[1是|启用,0否|禁用]';
