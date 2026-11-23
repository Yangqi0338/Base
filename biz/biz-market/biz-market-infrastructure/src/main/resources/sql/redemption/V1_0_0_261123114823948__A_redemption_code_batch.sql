ALTER TABLE
  `redemption_code_batch`
ADD
  COLUMN `association_word` varchar(50) NULL COMMENT '关联词(仅用于内部记录与列表筛选, 不参与业务规则)' AFTER `activity_description`;
