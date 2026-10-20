-- 门店专区单表融合：专区头行 + 商品快照行（pid 关联），背景图并入逗号列
-- 执行顺序：先 ALTER，再数据迁移，最后人工确认后 DROP 旧表

ALTER TABLE `store_zone`
  ADD COLUMN `data_type` int NULL DEFAULT 0 COMMENT '数据类型: 0=专区本地数据, 1=商品快照' AFTER `state`,
  ADD COLUMN `pid` bigint NULL DEFAULT 0 COMMENT '上级专区id(专区行为0, 商品快照行为专区id)' AFTER `data_type`,
  ADD COLUMN `background_images` varchar(2000) NULL COMMENT '背景图(逗号拼接)' AFTER `order_num`,
  ADD COLUMN `goods_id` bigint NULL COMMENT '商品id(快照)' AFTER `pid`,
  ADD COLUMN `store_id` bigint NULL COMMENT '门店id(快照)' AFTER `goods_id`,
  ADD COLUMN `store_name` varchar(255) NULL COMMENT '门店名称(快照)' AFTER `store_id`,
  ADD COLUMN `goods_info` json NULL COMMENT '商品信息快照' AFTER `store_name`,
  ADD INDEX `auto_idx_store_zone_data_type`(`data_type`) COMMENT '数据类型',
  ADD INDEX `auto_idx_store_zone_pid`(`pid`) COMMENT '上级专区id',
  ADD INDEX `auto_idx_store_zone_goods_id`(`goods_id`) COMMENT '商品id',
  ADD INDEX `auto_idx_store_zone_store_id`(`store_id`) COMMENT '门店id';

-- 存量背景图 -> 逗号列
UPDATE `store_zone` z
JOIN (
  SELECT `zone_code`, GROUP_CONCAT(`background_image` ORDER BY `id` SEPARATOR ',') AS images
  FROM `store_zone_background_image`
  WHERE `del_flag` = 0
  GROUP BY `zone_code`
) b ON b.`zone_code` = z.`zone_code`
SET z.`background_images` = b.`images`;

-- 存量商品关系 -> 商品快照行（pid 关联专区头；快照 id 用 UUID_SHORT 生成，避免与专区头主键冲突）
INSERT INTO `store_zone`
  (`id`, `data_type`, `pid`, `zone_code`, `goods_id`, `store_id`, `store_name`,
   `create_time`, `update_time`, `del_flag`)
SELECT UUID_SHORT(), 1, z.`id`, r.`zone_code`, r.`goods_id`, r.`store_id`, r.`store_name`,
       NOW(), NOW(), 0
FROM `store_zone_goods_relation` r
JOIN `store_zone` z ON z.`zone_code` = r.`zone_code` AND z.`data_type` = 0
WHERE r.`del_flag` = 0;

-- 商品个数回填
UPDATE `store_zone` z
SET z.`goods_num` = (
  SELECT COUNT(1) FROM `store_zone` c WHERE c.`pid` = z.`id` AND c.`data_type` = 1 AND c.`del_flag` = 0
)
WHERE z.`data_type` = 0;

-- 旧表清理：人工确认数据迁移无误后执行
-- DROP TABLE `store_zone_background_image`;
-- DROP TABLE `store_zone_goods_relation`;
