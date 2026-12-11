-- Step 1: 为每个 accountId 生成默认素材文件夹（ID 顺序 1,2,3,4...），count 设为对应普通素材数量

INSERT INTO folder (id, account_id, type, name, icon, count, sort, is_default, del_flag, create_time, update_time)
SELECT
    (@row := @row + 1) AS id,
    t.account_id,
    1 AS type,  -- FolderEnum.Type.MATERIAL
    '未分组' AS name,
    NULL AS icon,
    t.mat_count AS count,
    0 AS sort,
    1 AS is_default,  -- CommonEnum.YesOrNo.YES
    0 AS del_flag,
    NOW() AS create_time,
    NOW() AS update_time
FROM (
    SELECT account_id, COUNT(*) AS mat_count
    FROM material
    WHERE del_flag = 0 AND biz_type IS NULL
    GROUP BY account_id
    ORDER BY account_id
) t, (SELECT @row := 0) r;
