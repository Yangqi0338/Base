-- 学习中心: 课程表承载平台学习内容, 扩展身份与学习字段; category_id 改多分类ID串
-- 身份列 NOT NULL DEFAULT 1002(渠道商), ALTER 时存量行自动填充, 无需额外回填; 编码取 AccountEnum.Identity
ALTER TABLE `course`
    MODIFY COLUMN `category_id` VARCHAR(512) NULL DEFAULT NULL COMMENT '分类ID串, 逗号分隔多个分类ID' AFTER `lecturer_id`,
    ADD COLUMN `identity` BIGINT NOT NULL DEFAULT 1002 COMMENT '发布主体身份(AccountEnum.Identity): 1 平台, 1001 供应商, 1002 渠道商' AFTER `category_id`,
    ADD COLUMN `channels` VARCHAR(128) NULL DEFAULT NULL COMMENT '可见渠道, 逗号分隔(SUPPLIER/CHANNEL/CONSUMER), 平台学习内容专用' AFTER `identity`,
    ADD COLUMN `publish_time` DATETIME NULL DEFAULT NULL COMMENT '发布时间, 空则创建时回填当前时间, 平台学习内容专用' AFTER `channels`,
    ADD COLUMN `sort_value` INT NULL DEFAULT 0 COMMENT '综合排序权重 0-999, 越大越靠前, 平台学习内容专用' AFTER `publish_time`,
    ADD UNIQUE INDEX `uk_course_no` (`course_no`, `del_flag`);
