ALTER TABLE
  `payment` ADD COLUMN `cancel_time` datetime NULL COMMENT '支付单取消时间(创建时间+配置TTL), 超时任务按此列关闭' AFTER `pay_time`,
ADD
  INDEX `auto_idx_payment_cancel_time`(`cancel_time`) COMMENT '支付单取消时间';

-- 存量待支付单回填: 缺 cancel_time 时 SQL 三值逻辑下不会命中 `cancel_time <= now`, 这些单将永不自动关闭
UPDATE `payment`
SET `cancel_time` = DATE_ADD(`create_time`, INTERVAL 60 MINUTE)
WHERE `cancel_time` IS NULL
  AND `pay_state` = 0;
