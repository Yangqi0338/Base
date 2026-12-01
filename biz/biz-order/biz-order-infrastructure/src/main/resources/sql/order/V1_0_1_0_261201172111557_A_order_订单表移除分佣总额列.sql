-- 订单表移除分佣总额两列 (slug47 分佣总额真源移活动插件 cci_activity_order_relation 表)
-- 背景: commission_balance_total / commission_cci_total 两冗余列迁出订单表, 落活动插件
--       cci_activity_order_relation 表 (下单人/支付快照/分佣总额同表记录);
--       分佣发放回填链路改插件内直写关联表, 不再经 OrderFacade 回填订单。
-- 执行顺序: ① 应用启动 (AutoTable 按 CciActivityOrderRelationDO 新字段自动加列)
--           ② 插件仓 order-activity/V1_0_1_0_261201172110556_A_cci_activity_order_relation_关联表重命名与支付分佣快照回填.sql
--              (rename + 快照回填) → ③ 本脚本对账 → ④ 对账全零后执行删列语句。
-- AutoTable 行为: 本脚本只对账 + DROP 两列; 关联表新列由 AutoTable 自动建列, 订单表两列
--                 对应 DO 字段已删, AutoTable 不会重建。
-- 回滚: 删列前旧列数据仍在, 删列后如需回滚从备份恢复并回滚代码版本。
-- 备份 (删列前手工运行):
-- CREATE TABLE `order_commission_column_backup_261201` AS
--   SELECT `id`, `commission_balance_total`, `commission_cci_total` FROM `order`;

-- ③ 对账: 各 miss_count 应为 0 (订单表两列非零值均已回填关联表), 非零则停下排查, 禁止删列
SELECT
    (SELECT COUNT(*) FROM `order` o JOIN `cci_activity_order_relation` r ON o.`id` = r.`order_id`
      WHERE (o.`commission_balance_total` > 0 OR o.`commission_cci_total` > 0)
        AND r.`commission_balance_total` = 0 AND r.`commission_cci_total` = 0)             AS commission_miss_count,
    (SELECT COUNT(*) FROM `order`
      WHERE (`commission_balance_total` > 0 OR `commission_cci_total` > 0)
        AND `id` NOT IN (SELECT `order_id` FROM `cci_activity_order_relation`))           AS relation_miss_count;

-- ④ 删列 (对账全零后执行)
ALTER TABLE `order`
  DROP COLUMN `commission_balance_total`,
  DROP COLUMN `commission_cci_total`;
