-- 学习中心: 内容热度值与阅读量占位列, 本期仅落列, 无计算逻辑
ALTER TABLE `course`
    ADD COLUMN `hot_value` BIGINT NOT NULL DEFAULT 0 COMMENT '热度值(占位, 本期无计算逻辑), 平台学习内容专用' AFTER `sort_value`,
    ADD COLUMN `read_count` BIGINT NOT NULL DEFAULT 0 COMMENT '阅读量(占位, 本期无计算逻辑), 平台学习内容专用' AFTER `hot_value`;
