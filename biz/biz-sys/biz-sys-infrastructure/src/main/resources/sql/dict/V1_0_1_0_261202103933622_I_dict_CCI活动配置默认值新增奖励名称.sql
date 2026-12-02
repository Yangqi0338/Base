-- CCI 分销活动配置字典默认值更新 (dict code 1015) 新增月度分红奖励名称
-- 在 levels/withdrawSettings/teamSettings/transferSettings/monthlyDividendRatio 基础上新增 monthlyDividendRewardName, 默认 生态共建回馈激励 (C端展示月度分红时的奖励名)
-- 幂等: 唯一索引 (code, del_flag) 冲突时覆盖 value; 覆盖前已通过 cciActivityConfigSet 保存过的环境会一并重置为本默认值
INSERT INTO `dict` (`id`, `code`, `value`, `desc`, `del_flag`)
VALUES (191726112510045001, 1015,
        '{"levels":[{"generation":0,"roleName":"报单者","awardName":"自返奖励"},{"generation":1,"roleName":"一代","awardName":"直推奖"},{"generation":2,"roleName":"二代","awardName":"团队奖"},{"generation":3,"roleName":"三代","awardName":"团队奖"},{"generation":4,"roleName":"四代","awardName":"团队奖"}],"withdrawSettings":{"balanceWithdraw":true,"cciWithdraw":false},"teamSettings":{"showDirect":true,"showIndirect":false},"transferSettings":{"balanceTransfer":true,"cciTransfer":true},"monthlyDividendRatio":5.00,"monthlyDividendRewardName":"生态共建回馈激励"}',
        'CCI分销活动配置', 0)
ON DUPLICATE KEY UPDATE `value` = VALUES(`value`), `desc` = VALUES(`desc`);
