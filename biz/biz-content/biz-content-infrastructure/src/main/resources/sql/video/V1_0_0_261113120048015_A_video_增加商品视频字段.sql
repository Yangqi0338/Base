-- 视频表增加商品视频相关字段
-- Author: KC
-- Date: 2026-11-13

ALTER TABLE `video`
ADD COLUMN `type` TINYINT DEFAULT 0 COMMENT '视频类型:0=普通视频,1=商品视频' AFTER `issuer_id`,
ADD COLUMN `material_id` BIGINT DEFAULT NULL COMMENT '素材ID' AFTER `type`,
ADD COLUMN `goods_id` BIGINT DEFAULT NULL COMMENT '商品ID(SPU主键)' AFTER `material_id`,
ADD INDEX `idx_goods_id` (`goods_id`),
ADD INDEX `idx_type_goods` (`type`, `goods_id`);
