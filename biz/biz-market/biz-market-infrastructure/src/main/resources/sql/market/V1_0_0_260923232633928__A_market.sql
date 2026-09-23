-- 计数列 NULL 根治: NULL + n 在 MySQL 中仍为 NULL, 累加更新"成功"但值不变
-- ① 存量 NULL 回填 0  ② 四个计数列改 NOT NULL DEFAULT 0, 新行落库即有初值
UPDATE `market` SET
  `sub_bind_num` = 0 WHERE `sub_bind_num` IS NULL;
UPDATE `market` SET
  `goods_num` = 0 WHERE `goods_num` IS NULL;
UPDATE `market` SET
  `sell_num` = 0 WHERE `sell_num` IS NULL;
UPDATE `market` SET
  `sell_amount` = 0 WHERE `sell_amount` IS NULL;

ALTER TABLE
  `market` MODIFY COLUMN `goods_num` int NOT NULL DEFAULT 0 COMMENT '商品数量',
  MODIFY COLUMN `sub_bind_num` int NOT NULL DEFAULT 0 COMMENT '渠道商绑定数',
  MODIFY COLUMN `sell_num` int NOT NULL DEFAULT 0 COMMENT '商品总销量',
  MODIFY COLUMN `sell_amount` bigint NOT NULL DEFAULT 0 COMMENT '总销售额';
