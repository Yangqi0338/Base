ALTER TABLE
  `material`
ADD
  COLUMN `biz_type` tinyint NULL COMMENT '素材业务类型(1 商品短视频, 2 项目视频; 普通素材为空)' AFTER `source`,
ADD
  INDEX `auto_idx_account_biz_id`(`account_id`, `biz_type`, `del_flag`, `id`);

-- 旧「商品短视频来源」迁移为业务类型: source 2 → 本地(0) + bizType 1
UPDATE
  `material`
SET
  `source` = 0,
  `biz_type` = 1
WHERE
  `source` = 2;
