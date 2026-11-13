-- 链账户赠送槽位存量补零
-- 背景: 建户 insert 不初始化 term_amount, 存量行落 NULL; NULL 参与自增
-- (term_amount = term_amount + N) 结果仍为 NULL, 赠送增量静默丢失
-- (流水照写、UPDATE 命中不报错, 账面赠送有记录、槽位实际为 0)。
-- 列默认值 0 由 AccountPurseDO#termAmount 的 @ColumnDefault("0") 经 AutoTable 调整,
-- 本脚本只回填存量 NULL 行, 不回补历史赠送量 (赠送/基础拆分从补零时点重新累计)。
UPDATE account_purse SET term_amount = 0 WHERE term_amount IS NULL;
