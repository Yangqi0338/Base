-- 学习中心: 讲师表承载平台发布人, 扩展身份列
-- 身份列 NOT NULL DEFAULT 1002(渠道商), ALTER 时存量行自动填充, 无需额外回填; 编码取 AccountEnum.Identity
ALTER TABLE `lecturer`
    ADD COLUMN `identity` BIGINT NOT NULL DEFAULT 1002 COMMENT '发布主体身份(AccountEnum.Identity): 1 平台, 1001 供应商, 1002 渠道商' AFTER `is_top`;
