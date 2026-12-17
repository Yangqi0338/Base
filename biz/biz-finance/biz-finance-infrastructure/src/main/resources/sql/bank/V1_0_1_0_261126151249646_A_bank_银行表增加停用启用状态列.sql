-- 银行表增加停用启用状态列
-- 口径: status 1=启用 / 0=停用; 老数据默认启用
-- 新列由 AutoTable 兜底加列, 本脚本供存量环境手工执行
ALTER TABLE `bank`
    ADD COLUMN `status` TINYINT NOT NULL DEFAULT 1 COMMENT '停用启用状态 1启用 0停用';
