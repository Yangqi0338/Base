-- AI 算力账户表
CREATE TABLE IF NOT EXISTS `ai_compute_account` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
    `account_id` BIGINT NOT NULL COMMENT '用户账号 ID',
    `identity` VARCHAR(32) NOT NULL COMMENT '用户身份（supplier/channel/member/admin）',
    `remaining_compute` BIGINT NOT NULL DEFAULT 0 COMMENT '剩余算力（单位：1000 = 基本单位）',
    `total_purchased` BIGINT NOT NULL DEFAULT 0 COMMENT '总购买算力',
    `total_consumed` BIGINT NOT NULL DEFAULT 0 COMMENT '总消耗算力',
    `last_consume_time` DATETIME COMMENT '最后消耗时间',
    `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_account_id` (`account_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='AI 算力账户表';

-- AI 算力动账日志表
CREATE TABLE IF NOT EXISTS `ai_compute_log` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
    `account_id` BIGINT NOT NULL COMMENT '用户账号 ID',
    `action_type` VARCHAR(16) NOT NULL COMMENT '动作类型（PURCHASE/CONSUME/REFUND）',
    `amount` BIGINT NOT NULL COMMENT '变动数量（正数增加，负数减少）',
    `balance_after` BIGINT NOT NULL COMMENT '变动后余额',
    `biz_id` VARCHAR(64) COMMENT '关联业务 ID（订单号/调用日志 ID）',
    `remark` VARCHAR(255) COMMENT '备注',
    `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (`id`),
    KEY `idx_account_id` (`account_id`),
    KEY `idx_create_time` (`create_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='AI 算力动账日志表';

-- 全局配置：算力单价（1000单位 = 多少钱）
-- INSERT INTO `dict` (`code`, `name`, `value`, `remark`) VALUES
-- ('ai.compute.unit.price', '算力单价', '10.00', '1000算力单位 = 10元');