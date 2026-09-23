ALTER TABLE
  `level` MODIFY COLUMN `type` bigint NULL COMMENT '类型(角色 ID)',
  MODIFY COLUMN `enable` int NULL COMMENT '是否开启(0 否, 1 是)',
  MODIFY COLUMN `value` int NULL COMMENT '等级值(1 2 3 ...)',
  MODIFY COLUMN `name` varchar(255) NULL COMMENT '等级名称',
  MODIFY COLUMN `permission` json NULL COMMENT '等级权限(JSON 列)',
  MODIFY COLUMN `condition` json NULL COMMENT '升级条件(JSON 列)',
  MODIFY COLUMN `condition_judge_type` int NULL COMMENT '条件判断类型(0 满足任意一项, 1 全部满足)',
  COMMENT = '等级持久化对象';
