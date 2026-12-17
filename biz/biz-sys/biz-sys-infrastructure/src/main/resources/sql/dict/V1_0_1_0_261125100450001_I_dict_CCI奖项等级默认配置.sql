-- CCI 分销奖项等级配置字典默认值 (dict code 1015, 五档 generation 0-4)
-- 幂等: 唯一索引 (code, del_flag) 冲突时覆盖 value; 字典未配置时 cciAwardLevelGet 返回空配置, 故以本脚本预置默认值
INSERT INTO `dict` (`id`, `code`, `value`, `desc`, `del_flag`)
VALUES (191726112510045001, 1015,
        '{"levels":[{"generation":0,"roleName":"报单者","awardName":"自返奖励"},{"generation":1,"roleName":"一代","awardName":"直推奖"},{"generation":2,"roleName":"二代","awardName":"团队奖"},{"generation":3,"roleName":"三代","awardName":"团队奖"},{"generation":4,"roleName":"四代","awardName":"团队奖"}]}',
        'CCI分销奖项等级配置', 0)
ON DUPLICATE KEY UPDATE `value` = VALUES(`value`), `desc` = VALUES(`desc`);
