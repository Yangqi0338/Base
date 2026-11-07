-- 学习中心: 分类表承载平台学习分类, 扩展身份与图标列
-- 身份列 NOT NULL DEFAULT 1002(渠道商), ALTER 时存量行自动填充, 无需额外回填; 编码取 AccountEnum.Identity
ALTER TABLE `course_category`
    ADD COLUMN `identity` BIGINT NOT NULL DEFAULT 1002 COMMENT '发布主体身份(AccountEnum.Identity): 1 平台, 1001 供应商, 1002 渠道商' AFTER `course_count`,
    ADD COLUMN `icon_url` VARCHAR(512) NULL DEFAULT NULL COMMENT '分类图标URL' AFTER `identity`;
