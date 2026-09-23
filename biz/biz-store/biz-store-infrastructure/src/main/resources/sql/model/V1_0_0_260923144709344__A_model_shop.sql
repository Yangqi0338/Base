ALTER TABLE
  `model_shop` MODIFY COLUMN `channel_id` bigint NULL COMMENT '渠道商id',
  MODIFY COLUMN `model_shop_name` varchar(255) NULL COMMENT '样板店名称',
  MODIFY COLUMN `model_description` varchar(255) NULL COMMENT '样板店描述',
  MODIFY COLUMN `audit_state` int NULL COMMENT '审核状态[0待用户提交,1待审核,2通过,3未通过,4终止]',
  MODIFY COLUMN `audit_info` varchar(255) NULL COMMENT '审核信息',
  MODIFY COLUMN `style_code` varchar(255) NULL COMMENT '样式code',
  MODIFY COLUMN `state` int NULL COMMENT '状态:0正常，1已禁用[1是|启用,0否|禁用]',
  COMMENT = '样板店';
