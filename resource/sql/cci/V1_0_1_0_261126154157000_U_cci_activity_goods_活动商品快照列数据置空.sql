-- CCI 活动商品去快照改造 (slug 35): goods_snapshot 不再写入与读取, 展示信息查询时实时关联铺货侧
-- 存量快照数据置 NULL, 物理列保留 (DDL 由 AutoTable 管理, 留待后续清理任务)
UPDATE cci_activity_goods SET goods_snapshot = NULL WHERE goods_snapshot IS NOT NULL;
