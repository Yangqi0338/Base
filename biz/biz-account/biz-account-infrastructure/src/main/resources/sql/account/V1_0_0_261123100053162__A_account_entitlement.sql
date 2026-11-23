ALTER TABLE
  `account_entitlement`
ADD
  COLUMN `entitlement_name` varchar(255) NULL COMMENT '权益名称(激活时套餐名称快照)' AFTER `plan_type`,
  COMMENT = '账号权益(account_entitlement)持久化对象

<p>一个账号在一个端、一个权益场景只保留一条当前权益; 激活时保存套餐名称快照,
等级名称与套餐配置实时读取</p>';
