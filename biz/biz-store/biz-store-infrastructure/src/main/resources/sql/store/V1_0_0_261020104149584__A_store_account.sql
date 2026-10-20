ALTER TABLE
  `store_account` MODIFY COLUMN `relation_type` int NULL COMMENT '拉黑状态: 已拉黑 / 未拉黑, 落库 0/1, 见 {@link CommonEnum.YesOrNo}[1是|启用,0否|禁用]';
