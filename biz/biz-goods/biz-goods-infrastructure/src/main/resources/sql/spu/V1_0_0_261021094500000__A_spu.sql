-- 用户裁决 (94): 商品类型 goodsType 无业务来源, 后端彻底删除。
-- task-20 曾新增 spu.goods_type 列; 本迁移安全回滚该列:
-- 仅在列存在时 DROP, 未执行过 ADD 的环境 (或已手工删列) 不报错。
SET @col_exists = (
  SELECT COUNT(1)
  FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = DATABASE()
    AND TABLE_NAME = 'spu'
    AND COLUMN_NAME = 'goods_type'
);
SET @ddl = IF(@col_exists > 0, 'ALTER TABLE `spu` DROP COLUMN `goods_type`', 'SELECT 1');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;
