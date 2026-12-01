-- 订单表移除活动扩展三列 (slug46 订单活动数据归属插件化)
-- 背景: activity_id/activity_no/order_category 三列迁出——
--       activity_id 由泛化扩展列 ext_column2 承接 (订单表活动标记唯一真源),
--       order_category 由泛化扩展列 ext_column1 承接 (1=普通, 2=CCI活动),
--       activity_no 迁活动插件 order_activity_relation 表 (支付事件绑定现查冗余落表);
--       余额/分佣金额列 (balance_pay_amount/commission_balance_total/commission_cci_total) 不迁, 保留订单表;
--       cci_pay_amount 回归订单表 (CCI 实扣真源, 前脚本 261201104324103 已删列, 本版随 OrderDO
--       cciPayAmount 字段由 AutoTable 重建), 存量实扣从 order_activity_relation.cci_pay_amount 回填,
--       此后 Base 组合支付直落订单表, 关联表不再回补 (该表 cci_pay_amount 成历史快照)。
-- 执行顺序: ① 应用启动 (AutoTable 按 OrderDO/OrderActivityDO 新字段自动加列:
--           order.ext_column1/ext_column2/cci_pay_amount + order_activity_relation.activity_no)
--           ② 本脚本回填 ext 列与 cci_pay_amount → ③ 对账核对 → ④ 插件仓回填 order_activity_relation.activity_no
--           order-activity/V1_0_1_0_261201162041_U_order_activity_relation_回填活动编号.sql
--           → ⑤ 执行本脚本尾部删列语句。
-- AutoTable 行为: 本脚本只回填 + DROP 存量三列; ext_column1/ext_column2/cci_pay_amount 由 OrderDO 新字段
--                 经 AutoTable 自动建列 (ext_column1 DEFAULT 1, cci_pay_amount DEFAULT 0),
--                 旧三列对应 DO 字段已删, AutoTable 不会重建。
-- 回滚: 删列前旧列数据仍在, 删列后如需回滚从备份恢复并回滚代码版本。
-- 备份 (删列前手工运行):
-- CREATE TABLE `order_activity_column_backup_261201b` AS
--   SELECT `id`, `activity_id`, `activity_no`, `order_category` FROM `order`;

-- ① 回填泛化扩展列 (AutoTable 建列后存量活动单 ext_column1 为 1/ext_column2 为 NULL, 按旧列口径补齐)
UPDATE `order`
SET `ext_column1` = CASE WHEN `activity_id` IS NOT NULL THEN 2 ELSE 1 END,
    `ext_column2` = `activity_id`
WHERE `activity_id` IS NOT NULL AND `ext_column2` IS NULL;

-- ①b 回填 CCI 实扣 (AutoTable 建列后默认 0, 存量活动单从关联表历史快照取实扣, 仅补 0 值, 幂等)
UPDATE `order` o
JOIN `order_activity_relation` r ON o.`id` = r.`order_id`
SET o.`cci_pay_amount` = r.`cci_pay_amount`
WHERE r.`cci_pay_amount` > 0 AND o.`cci_pay_amount` = 0;

-- ② 对账: backfill_count 应等于 source_count, 不等则停下排查, 禁止继续删列
SELECT
    (SELECT COUNT(*) FROM `order` WHERE `activity_id` IS NOT NULL)                       AS source_count,
    (SELECT COUNT(*) FROM `order` WHERE `activity_id` IS NOT NULL AND `ext_column2` = `activity_id`
      AND `ext_column1` = 2)                                                             AS backfill_count,
    (SELECT COUNT(*) FROM `order_activity_relation` WHERE `cci_pay_amount` > 0)          AS cci_source_count,
    (SELECT COUNT(*) FROM `order` o JOIN `order_activity_relation` r ON o.`id` = r.`order_id`
      WHERE r.`cci_pay_amount` > 0 AND o.`cci_pay_amount` = r.`cci_pay_amount`)          AS cci_backfill_count;

-- ③ 删列 (对账一致 + 插件仓 activity_no 回填完成后执行)
ALTER TABLE `order`
  DROP COLUMN `activity_id`,
  DROP COLUMN `activity_no`,
  DROP COLUMN `order_category`;
