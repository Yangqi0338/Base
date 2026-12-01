-- 订单表移除活动快照三列 (任务 45 plans/03 Task 5)
-- 背景: settle_node/refund_limit_list/cci_pay_amount 三列迁出至活动插件 order_activity_relation 关联表,
--       订单表只留 order_category (AutoTable 按 OrderDO 新字段自动增列) + activity_id 两扩展字段。
-- 前置条件: 必须先执行并核对插件仓回填脚本
--           order-activity/V1_0_1_0_261201104324103_I_order_activity_relation_订单活动数据回填.sql,
--           对账两数相等后才可执行本脚本。
-- AutoTable 行为: 本脚本只 DROP 存量三列; order_category 由 OrderDO 新字段经 AutoTable 自动建列,
--                 旧三列对应 DO 字段已删, AutoTable 不会重建。
-- 回滚: 本脚本执行前请先备份三列 (下方注释语句), 删列后如需回滚从备份表恢复并回滚代码版本。
-- 备份 (执行前手工运行):
-- CREATE TABLE `order_activity_column_backup_261201` AS
--   SELECT `id`, `settle_node`, `refund_limit_list`, `cci_pay_amount` FROM `order` WHERE `activity_id` IS NOT NULL;

ALTER TABLE `order`
  DROP COLUMN `cci_pay_amount`,
  DROP COLUMN `settle_node`,
  DROP COLUMN `refund_limit_list`;
