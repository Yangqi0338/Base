-- 提示词模板能力改由使用场景表达, 下线冗余的 type 列
-- 执行前确认无同名未删除模板: SELECT `name` FROM `ai_prompt_template` WHERE `del_flag` = 0 GROUP BY `name` HAVING COUNT(*) > 1;
ALTER TABLE `ai_prompt_template`
    DROP INDEX `auto_idx_type_name`,
    DROP INDEX `auto_idx_type_status_sort`,
    DROP INDEX `auto_idx_type_status`,
    DROP COLUMN `type`,
    ADD UNIQUE INDEX `auto_idx_name` (`name`, `del_flag`),
    ADD INDEX `auto_idx_status_sort` (`status`, `del_flag`, `sort`, `id`);
