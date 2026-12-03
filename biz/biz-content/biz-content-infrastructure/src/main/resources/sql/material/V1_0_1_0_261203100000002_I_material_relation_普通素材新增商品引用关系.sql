-- Step 3: 为与 spuVideo 同 URL 的普通素材新增 SPU_MATERIAL 关系，复用 expand 商品快照

SET @rel_id := (SELECT IFNULL(MAX(id), 0) FROM material_relation);

INSERT INTO material_relation (id, material_id, biz_id, type, expand, sort, del_flag, create_time, update_time)
SELECT
    (@rel_id := @rel_id + 1) AS id,
    ordinary.id AS material_id,
    spu_rel.biz_id,
    3 AS type,  -- MaterialEnum.BizType.SPU_MATERIAL
    spu_rel.expand,
    spu_rel.sort,
    0 AS del_flag,
    NOW() AS create_time,
    NOW() AS update_time
FROM material spu_video
JOIN material_relation spu_rel ON spu_rel.material_id = spu_video.id AND spu_rel.type = 1 AND spu_rel.del_flag = 0
JOIN material ordinary ON ordinary.url = spu_video.url
                       AND ordinary.account_id = spu_video.account_id
                       AND ordinary.biz_type IS NULL
                       AND ordinary.del_flag = 0
WHERE spu_video.del_flag = 0 AND spu_video.biz_type = 1
-- 避免重复关系
AND NOT EXISTS (
    SELECT 1 FROM material_relation mr
    WHERE mr.type = 3 AND mr.biz_id = spu_rel.biz_id AND mr.material_id = ordinary.id AND mr.del_flag = 0
);
