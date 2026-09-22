ALTER TABLE
  `channel` MODIFY COLUMN `state` int NULL COMMENT '状态[-1已注销,0申请中,1已入驻,2已开通]';
